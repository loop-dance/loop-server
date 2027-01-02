#!/usr/bin/env node
// 초안을 검사해(draft) 저장소 문서로 옮기고(add), 노션에서 내보낸 Markdown을 저장소 문서로 옮기고(plan → convert), 저장소 문서를 검사한다(check).
//   node docs.mjs draft <초안 폴더> [--long]
//   node docs.mjs add <초안 폴더> [docs]
//   node docs.mjs plan <내보낸 폴더> <계획.json> [docs]
//   node docs.mjs convert <내보낸 폴더> <계획.json> [docs]
//   node docs.mjs index [docs]
//   node docs.mjs check [docs]
import { createHash } from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const DIRS = { 표준: "standards", ADR: "adr", 학습: "learning" };
const REQUIRED = {
  표준: ["결정"],
  ADR: ["배경", "결정", "후보 비교", "트레이드오프", "다시 볼 때"],
  학습: ["동작 원리", "참고"],
};
const INDEX = ["<!-- 목록 시작: docs.mjs index가 쓴다 -->", "<!-- 목록 끝 -->"];
const SLUG = /^[a-z0-9]+(-[a-z0-9]+)*$/;

const fail = (lines) => {
  console.error([lines].flat().join("\n"));
  process.exit(1);
};
const nfc = (s) => s.normalize("NFC");
const walk = (dir) =>
  fs.existsSync(dir)
    ? fs.readdirSync(dir, { withFileTypes: true }).flatMap((e) => (e.isDirectory() ? walk(path.join(dir, e.name)) : [path.join(dir, e.name)]))
    : [];
const idOf = (s) => s.replace(/-/g, "").match(/[0-9a-f]{32}(?![0-9a-f])/)?.[0];
const decode = (s) => {
  try {
    return nfc(decodeURIComponent(s));
  } catch {
    return nfc(s);
  }
};
// 코드 블록은 그대로 두고 본문만 바꾼다.
const FENCE = /(^[ \t]*(`{3,}|~{3,})[^\n]*\n[\s\S]*?^[ \t]*\2[ \t]*$)/m;
const outsideFence = (text, change = (t) => t, code = (t) => t) =>
  text
    .split(FENCE)
    .map((part, i) => (i % 3 === 2 ? "" : i % 3 === 1 ? code(part) : change(part)))
    .join("");
const prose = (text) => outsideFence(text, undefined, () => "");
const read = (file) => outsideFence(fs.readFileSync(file, "utf8").replace(/^\uFEFF/, "").replace(/\r\n/g, "\n"), nfc);
const noCode = (text) => text.replace(/`[^`\n]*`/g, "");
const cells = (row) => row.trim().replace(/^\||(?<!\\)\|$/g, "").split(/(?<!\\)\|/).map((c) => c.trim());
const tables = (text) => (text.match(/(^\|[^\n]*\n?)+/gm) ?? []).map((t) => t.trim().split("\n"));
// 표에서는 코드 안의 |도 칸을 나눈다.
const escapeBars = (text) => text.replace(/^\|.*$/gm, (row) => row.replace(/`[^`]*`/g, (code) => code.replace(/(?<!\\)\|/g, "\\|")));
// 노션은 표 칸 안의 줄바꿈을 그대로 내보내 행을 끊는다.
const joinRows = (text) => text.replace(/^\|[^\n]*[^|\s][ \t]*\n(?:(?!\|)[^\n]*[^|\s][ \t]*\n)*(?!\|)[^\n]+\|[ \t]*$/gm, (row) => row.split("\n").map((l) => l.trim()).filter(Boolean).join("<br>"));
const LINK = /(!?)\[((?:\\.|[^\[\]]|\[[^\]]*\])*)\]\((?:<([^>]+)>|((?:[^()\s]|\([^()\s]*\))+))(\s+(?:"[^"\n]*"|'[^'\n]*'))?\s*\)/g;

const CODE_OR_LINK = new RegExp(`\`[^\`\\n]*\`|${LINK.source}`, "g");
const REF = /^ {0,3}\[[^\]]+\]:\s+(\S+)/gm;
// 주소와 태그를 뺀 글자만 남긴다. 옮기기 전후를 비교해 사라진 내용을 찾는다.
const words = (text) => text.replace(CODE_OR_LINK, (all, _, label) => label ?? all).replace(/<[^>\n]*>/g, (tag) => (/^<https?:/.test(tag) ? tag : " ")).match(/[\p{L}\p{M}\p{N}]+/gu) ?? [];

// 이 가운데 하나가 있어야 속성으로 본다. "주의: …"로 시작하는 본문을 지우지 않기 위해서다.
const PROPS = ["유형", "상태", "카테고리", "작성자", "관련 표준", "ADR / 아티클", "생성 일시", "최종 편집 일시"];

const STATUS = ["초안", "결정 중", "확정"];

// 본문 첫 줄 `날짜: 2026-12-23`을 떼어 낸다. 같은 줄에 덧붙인 내용은 옮길 자리가 없어 extra로 알린다.
function headLine(body) {
  const line = body.split("\n", 1)[0].trim();
  const [, date, extra] = line.match(/^날짜:\s*(\d{4}-\d{2}-\d{2})(?!\d)\s*(.*)$/) ?? [];
  return date ? { date, extra, rest: body.slice(body.split("\n", 1)[0].length).trim() } : { rest: body };
}

function parseExport(root) {
  const pages = [];
  for (const file of walk(root).filter((f) => f.endsWith(".md"))) {
    const id = idOf(path.basename(file, ".md"));
    const lines = read(file).split("\n");
    const title = lines[0].replace(/^#\s+/, "").trim();
    let i = 1;
    while (lines[i]?.trim() === "") i++;
    const props = {};
    // 노션 속성은 제목 다음 문단에 `이름: 값`으로 나온다. 본문 첫 줄에는 `·`가 있다.
    const block = [];
    for (let j = i; j < lines.length && lines[j].trim(); j++) block.push(lines[j]);
    if (block.length && block.every((l) => /^[^:|#>`*-][^:]{0,40}:(\s|$)/.test(l)) && block.some((l) => PROPS.includes(l.slice(0, l.indexOf(":")).trim()))) {
      for (const l of block) props[l.slice(0, l.indexOf(":")).trim()] = l.slice(l.indexOf(":") + 1).trim();
      i += block.length;
    }
    const untitled = (text) => (text.match(/^#\s+(.*)/)?.[1].trim() === title ? text.replace(/^#\s[^\n]*\n*/, "") : text); // 본문에 되풀이한 제목
    let body = untitled(lines.slice(i).join("\n").trim());
    const { date, extra, rest } = props["유형"] === "Learning Note" ? { rest: body } : headLine(body);
    body = untitled(rest);
    const has = (h) => new RegExp(`^##\\s+${h}\\s*$`, "m").test(prose(body));
    const kind =
      { ADR: "ADR", "Learning Note": "학습" }[props["유형"]] ??
      (props["유형"] ? null : has("후보 비교") ? "ADR" : has("결정") ? "표준" : has("동작 원리") ? "학습" : null);
    pages.push({
      id,
      file,
      title,
      props,
      body,
      kind,
      status: props["상태"] || null,
      date: date ?? null,
      extra: extra || null,
    });
  }
  // 두 번 내보내 겹친 페이지는 하나만 쓴다. 내용이 다르면 어느 쪽이 최신인지 알 수 없다.
  const byId = new Map();
  for (const p of pages) {
    const other = p.id && byId.get(p.id);
    const same = (x) => JSON.stringify([x.title, x.body, x.kind, x.status, x.date]);
    if (other && same(other) !== same(p)) fail(`같은 노션 문서가 서로 다른 내용으로 두 번 있다. 하나만 남긴다.\n- ${other.file}\n- ${p.file}`);
    byId.set(p.id ?? p.file, p);
  }
  if (!pages.length) fail(`${root}에 .md 파일이 없다. 압축을 풀었는지 확인한다.`);
  return [...byId.values()];
}

// 옮기지 않는 이유. 옮길 수 있으면 null
function blocked(p) {
  if (!p.id) return "파일 이름에 노션 ID가 없음";
  if (!Object.keys(p.props).length) return "노션 속성을 읽지 못함. 여러 줄로 쓴 속성이 있는지 확인한다";
  if (!p.kind) return "표준, ADR, Learning Note 양식이 아님";
  if (p.kind === "학습") return null;
  if (!p.status) return "`상태` 속성이 비어 있음";
  if (!STATUS.includes(p.status)) return `쓸 수 없는 상태 "${p.status}". ${STATUS.join(", ")} 가운데 하나로 고친다`;
  if (p.status !== "확정") return `상태가 ${p.status}. 확정한 뒤 옮긴다`;
  if (p.extra) return `첫 줄에 날짜 말고 다른 내용이 있음: "${p.extra}". 본문으로 옮긴다`;
  return p.date ? null : "본문 첫 줄에 `날짜: YYYY-MM-DD`가 없음";
}

// 승인받은 계획과 다른 내용을 옮기지 않게 비교한다.
const version = (p) => createHash("sha256").update(JSON.stringify([p.title, p.kind, p.status, p.date, p.body])).digest("hex").slice(0, 12);

function plan(root, out, docs) {
  if (fs.existsSync(out)) fail(`${out}이 이미 있다. 이어서 쓰거나 지우고 다시 만든다.`);
  const moved = new Set(walk(docs).filter((f) => f.endsWith(".md")).map((f) => frontMatter(read(f)).meta.notion).filter(Boolean).map(idOf));
  let number = Math.max(0, ...walk(path.join(docs, DIRS.ADR)).map((f) => Number(path.basename(f).slice(0, 4)) || 0));
  const rows = parseExport(root)
    .sort((a, b) => (a.date ?? "9").localeCompare(b.date ?? "9") || a.title.localeCompare(b.title, "ko"))
    .map((p) => {
      const skip = moved.has(p.id) ? "이미 옮김" : blocked(p);
      const row = { title: p.title, id: p.id, kind: p.kind, version: version(p) };
      if (skip) return { ...row, skip };
      return p.kind === "ADR" ? { ...row, number: ++number, slug: "" } : { ...row, slug: "" };
    });
  fs.mkdirSync(path.dirname(out), { recursive: true });
  fs.writeFileSync(out, JSON.stringify(rows, null, 2) + "\n");
  for (const r of rows) console.log(r.skip ? `건너뜀  ${r.title} — ${r.skip}` : `옮김    [${r.kind}] ${r.title}`);
  console.log(`\n${out}의 빈 slug를 영문 소문자와 하이픈으로 채운다.`);
}

function convert(root, planFile, docs) {
  const rows = JSON.parse(read(planFile)).filter((r) => !r.skip);
  if (!rows.length) fail("옮길 문서가 없다. 계획의 건너뛴 이유를 확인한다.");
  const pages = new Map(parseExport(root).map((p) => [p.id, p]));
  const errors = [];
  const target = new Map();
  for (const f of walk(docs).filter((f) => f.endsWith(".md"))) {
    const old = frontMatter(read(f)).meta.notion;
    if (old) target.set(idOf(old), f);
  }
  for (const r of rows) {
    if (!SLUG.test(r.slug ?? "")) errors.push(`${r.title}: slug는 영문 소문자와 숫자를 하이픈 하나로 잇는다. 예: aws-s3 ("${r.slug ?? ""}")`);
    const page = pages.get(r.id);
    if (!page) errors.push(`${r.title}: 내보낸 폴더에 없다`);
    else if (blocked(page) || version(page) !== r.version) errors.push(`${r.title}: 계획을 만든 뒤 문서가 바뀌었다. 계획을 지우고 다시 만든다`);
    const file = path.join(docs, DIRS[r.kind] ?? "", `${r.kind === "ADR" ? String(r.number).padStart(4, "0") + "-" : ""}${r.slug}.md`);
    if (fs.existsSync(file) || [...target.values()].includes(file)) errors.push(`${file}: 같은 파일이 이미 있다`);
    target.set(r.id, file);
  }
  if (errors.length) fail(errors);

  const files = [];
  const notes = [];
  for (const r of rows) {
    const source = pages.get(r.id);
    const file = target.get(r.id);
    const relative = (to) => path.relative(path.dirname(file), to).split(path.sep).join("/");
    const relink = (text) =>
      text.replace(CODE_OR_LINK, (all, image, label, angled, plain, hint = "") => {
        if (label === undefined) return all;
        const url = angled ?? plain;
        const web = /^https?:\/\//.test(url);
        if (web && !/^https?:\/\/([a-z0-9-]+\.)*notion\.(so|com|site)\//.test(url)) return all;
        if (/^(#|mailto:)/.test(url)) return all;
        const local = decode(url.split("#")[0]);
        // 노션 페이지와 DB는 `제목 <32자리 ID>`로 나온다. 하이픈이 든 ID는 첨부파일 이름이다.
        const page = web || /(^|\s)[0-9a-f]{32}\.(md|csv)$/.test(local);
        const id = page && idOf(web ? local.split("?")[0] : path.basename(local));
        if (id && target.has(id) && url.includes("#")) notes.push(`${source.title}: "${label}" 링크가 문서 안의 특정 위치 대신 문서 맨 위로 간다`);
        if (id && target.has(id)) return `[${label}](${relative(target.get(id))}${hint})`;
        if (web) return all;
        if (id) return `[${label}](https://app.notion.com/p/${id}${hint})`; // 옮기지 않은 페이지는 노션을 가리킨다
        const asset = path.resolve(path.dirname(source.file), local);
        const inside = !path.relative(path.resolve(root), asset).startsWith("..");
        const found = inside && walk(path.dirname(asset)).find((f) => nfc(f) === nfc(asset));
        if (!found) {
          errors.push(`${source.title}: 링크 대상을 찾지 못함 ${local}`);
          return all;
        }
        let n = 1;
        const name = () => path.join(docs, "assets", `${DIRS[r.kind]}-${path.basename(file, ".md")}-${n}${path.extname(found)}`);
        while (fs.existsSync(name()) || files.some((f) => f.file === name())) n++;
        const copy = name();
        files.push({ file: copy, from: found });
        return `${image}[${label}](${relative(copy)}${url.includes("#") ? url.slice(url.indexOf("#")) : ""}${hint})`;
      });
    const body = outsideFence(
      source.body,
      (t) =>
        relink(escapeBars(joinRows(t)))
          .replace(/^([ \t]*)<aside>[ \t]*\n\s*([\s\S]*?)\s*<\/aside>/gm, (_, indent, inner) => inner.replace(/<img src="https?:\/\/[^>]*>\s*/g, "").split("\n").map((l) => `${indent}> ${l.trim()}`.trimEnd()).join("\n"))
          .replace(/^>[ \t]*\n(?!>)/gm, "\n")
          .replace(/\n{3,}/g, "\n\n"),
      (code) => code.replace(/<(https?:\/\/[^>\s]+)>(?!\s*;)/g, "$1"), // 노션은 코드 안의 주소도 <주소>로 감싼다. `Link: <주소>; rel`은 원래 문법이다
    );
    if (/<img (?![^>]*src="https?:)/.test(noCode(prose(body)))) errors.push(`${source.title}: HTML로 넣은 이미지는 옮길 수 없다. 노션 이미지 블록으로 바꾼다`);
    const [was, now] = [words(source.body), words(body)];
    const lost = was.findIndex((w, i) => w !== now[i]);
    if (lost >= 0 || was.length !== now.length) errors.push(`${source.title}: 옮기면서 내용이 달라졌다. "${was.slice(Math.max(0, lost - 3), lost + 5).join(" ")}" 근처를 확인한다`);
    const head = [];
    if (r.kind !== "학습") head.push(`date: ${source.date}`);
    head.push(`notion: https://app.notion.com/p/${r.id}`);
    files.push({ file, text: `---\n${head.join("\n")}\n---\n\n# ${source.title}\n\n${body.trim()}\n` });
  }
  if (errors.length) fail(["아무 파일도 쓰지 않았다.", ...errors]);

  place(files, docs, notes);
  fs.rmSync(planFile);
  console.log(`문서 ${files.filter((f) => f.text).length}개를 ${docs}에 쓰고 검사를 통과했다. 계획 파일은 지웠다.`);
  if (notes.length) console.log(["확인할 것", ...notes.map((n) => `- ${n}`)].join("\n"));
}

// 옆 폴더에서 검사까지 통과한 뒤에만 docs를 바꾼다. 옆에 두어야 docs 밖을 가리키는 상대 링크도 확인된다.
function place(files, docs, notes) {
  const stage = `${docs.replace(/[\\/]+$/, "")}.tmp`;
  if (fs.existsSync(stage)) fail(`${stage}가 이미 있다. 내용을 확인하고 옮기거나 지운 뒤 다시 한다.`);
  let problems;
  try {
    if (fs.existsSync(docs)) fs.cpSync(docs, stage, { recursive: true });
    for (const f of files) {
      const to = path.join(stage, path.relative(docs, f.file));
      fs.mkdirSync(path.dirname(to), { recursive: true });
      if (f.from) fs.copyFileSync(f.from, to);
      else fs.writeFileSync(to, f.text);
    }
    const readme = path.join(stage, "README.md");
    if (!fs.existsSync(readme)) fs.copyFileSync(path.join(path.dirname(fileURLToPath(import.meta.url)), "../assets/docs-readme.md"), readme);
    writeIndex(stage);
    const found = inspect(stage);
    problems = found.errors.map((e) => `- ${e.replaceAll(stage, docs)}`);
    notes.push(...[...found.unused, ...skills(docs, stage)].map((e) => e.replaceAll(stage, docs))); // 옮긴 뒤에 고칠 것
    if (!problems.length) fs.cpSync(stage, docs, { recursive: true });
  } catch (e) {
    problems = [`- ${e.message.replaceAll(stage, docs)}`];
  } finally {
    fs.rmSync(stage, { recursive: true, force: true });
  }
  if (problems.length) fail(["아무 파일도 쓰지 않았다. 옮긴 결과에 문제가 있다.", ...problems]);
}

const KINDS = [[/^standard\.md$/, "표준"], [/^adr-(.+)\.md$/, "ADR"], [/^note-(.+)\.md$/, "학습"]];
const kindOf = (file) => KINDS.find(([name]) => name.test(path.basename(file)))?.[1] ?? null;

// 승인받은 초안을 저장소 문서로 옮긴다. 초안끼리의 링크는 옮긴 파일로 잇는다.
function add(dir, docs) {
  const drafts = walk(dir).filter((f) => f.endsWith(".md"));
  if (!drafts.length) throw new Error(`${dir}에 초안이 없다.`);
  let number = Math.max(0, ...walk(path.join(docs, DIRS.ADR)).map((f) => Number(path.basename(f).slice(0, 4)) || 0));
  const target = new Map();
  for (const file of drafts) {
    const kind = kindOf(file);
    if (!kind) fail(`${file}: 초안 이름이 아니다. draft로 먼저 검사한다`);
    const slug = kind === "표준" ? path.basename(path.resolve(dir)) : path.basename(file, ".md").replace(/^(adr|note)-/, "");
    const to = path.join(docs, DIRS[kind], `${kind === "ADR" ? `${String(++number).padStart(4, "0")}-` : ""}${slug}.md`);
    if (fs.existsSync(to)) fail(`${to}가 이미 있다. 있던 문서는 초안 없이 그 파일을 고친다`);
    target.set(path.resolve(file), to);
  }
  const files = drafts.map((from) => {
    const to = target.get(path.resolve(from));
    const [title, ...rest] = read(from).trim().split("\n");
    const { date, rest: body } = kindOf(from) === "학습" ? { rest: rest.join("\n").trim() } : headLine(rest.join("\n").trim());
    const relink = (text) =>
      text.replace(CODE_OR_LINK, (all, image, label, angled, plain, hint = "") => {
        const url = angled ?? plain;
        if (label === undefined || /^([a-z][a-z0-9+.-]*:|#)/i.test(url)) return all;
        const [name, hash] = url.split("#");
        const old = path.resolve(path.dirname(from), decode(name));
        const link = path.relative(path.dirname(path.resolve(to)), path.resolve(target.get(old) ?? old)).split(path.sep).join("/");
        return `${image}[${label}](${link}${hash ? `#${hash}` : ""}${hint})`;
      });
    return { file: to, text: `${date ? `---\ndate: ${date}\n---\n\n` : ""}${title}\n\n${outsideFence(body, relink)}\n` };
  });
  const notes = [];
  place(files, docs, notes);
  console.log(["아래 파일을 쓰고 검사를 통과했다.", ...files.map((f) => `- ${f.file}`)].join("\n"));
  if (notes.length) console.log(["이어서 고칠 것", ...notes.map((n) => `- ${n}`)].join("\n"));
}

// loop-dev의 표에서 빠진 표준은 구현할 때 읽히지 않고, 머리말이 원본과 다른 스킬은 Claude에서 다르게 불린다.
function skills(docs, from = docs) {
  const root = path.dirname(path.resolve(docs));
  const errors = [];
  const dev = path.join(root, ".agents/skills/loop-dev/SKILL.md");
  if (fs.existsSync(dev)) {
    const named = new Set([...read(dev).matchAll(/`([a-z0-9-]+\.md)`/g)].map((m) => m[1]));
    const have = new Set(walk(path.join(from, DIRS.표준)).map((f) => path.basename(f)));
    for (const f of have) if (!named.has(f)) errors.push(`.agents/skills/loop-dev/SKILL.md: ${f}를 언제 읽을지 표에 없다`);
    for (const f of named) if (!have.has(f)) errors.push(`.agents/skills/loop-dev/SKILL.md: 없는 표준 ${f}를 읽으라고 한다`);
  }
  const claude = path.join(root, ".claude/skills");
  for (const name of fs.existsSync(claude) ? fs.readdirSync(claude) : []) {
    const [copy, original] = [claude, path.join(root, ".agents/skills")].map((d) => path.join(d, name, "SKILL.md"));
    if (!fs.existsSync(copy) || !fs.existsSync(original)) continue;
    const [a, b] = [copy, original].map((f) => frontMatter(read(f)).meta);
    if (a.name !== b.name || a.description !== b.description) errors.push(`.claude/skills/${name}/SKILL.md: name과 description을 원본과 같게 쓴다`);
  }
  return errors;
}

function frontMatter(text) {
  const m = text.match(/^---\n([\s\S]*?)\n---\n/);
  const meta = {};
  for (const l of m?.[1].split("\n") ?? []) if (l.includes(":")) meta[l.slice(0, l.indexOf(":")).trim()] = l.slice(l.indexOf(":") + 1).trim();
  return { meta, body: m ? text.slice(m[0].length) : text };
}

const load = (docs) =>
  Object.entries(DIRS).flatMap(([kind, dir]) =>
    walk(path.join(docs, dir))
      .filter((f) => f.endsWith(".md"))
      .sort()
      .map((file) => {
        const { meta, body } = frontMatter(read(file));
        return { kind, file, meta, body, title: body.match(/^#\s+(.+)$/m)?.[1].trim() ?? "" };
      }),
  );

function indexText(docs) {
  const list = load(docs);
  const link = (d) => `[${d.title.replace(/[[\]|]/g, "\\$&")}](${path.relative(docs, d.file).split(path.sep).join("/")})`;
  const out = [];
  const standards = list.filter((d) => d.kind === "표준");
  const adrs = list.filter((d) => d.kind === "ADR");
  const notes = list.filter((d) => d.kind === "학습");
  if (standards.length) out.push("### 개발 표준", "", ...standards.map((d) => `- ${link(d)}`), "");
  if (adrs.length) out.push("### ADR", "", ...adrs.map((d) => `- ${path.basename(d.file).slice(0, 4)} ${link(d)}`), "");
  if (notes.length) out.push("### Learning Note", "", ...notes.map((d) => `- ${link(d)}`), "");
  return `${INDEX[0]}\n\n${out.join("\n")}\n${INDEX[1]}`;
}

function splitIndex(docs) {
  const file = path.join(docs, "README.md");
  if (!fs.existsSync(file)) throw new Error(`${file}가 없다.`);
  const text = read(file);
  const [from, to] = [text.indexOf(INDEX[0]), text.indexOf(INDEX[1])];
  if (from < 0 || to < from) throw new Error(`${file}에 목록 표시(${INDEX.join(" … ")})가 없다.`);
  return { file, before: text.slice(0, from), now: text.slice(from, to + INDEX[1].length), after: text.slice(to + INDEX[1].length) };
}

function writeIndex(docs) {
  const { file, before, after } = splitIndex(docs);
  fs.writeFileSync(file, before + indexText(docs) + after);
}

// GitHub이 제목에 붙이는 앵커
const anchors = (body) => {
  const seen = new Map();
  return prose(body)
    .split("\n")
    .filter((l) => /^#{1,6}\s/.test(l))
    .map((l) => {
      const base = l.replace(/^#+\s+/, "").replace(/\[([^\]]*)\]\([^)]*\)/g, "$1").trim().toLowerCase().replace(/[^\p{L}\p{M}\p{N}\p{Pc}\- ]/gu, "").replace(/ /g, "-");
      const n = seen.get(base) ?? 0;
      seen.set(base, n + 1);
      return n ? `${base}-${n}` : base;
    });
};

// 양식에 있는 {빈칸}이 문서에 그대로 남았는지 본다.
const blanks = () =>
  walk(path.join(path.dirname(fileURLToPath(import.meta.url)), "../references"))
    .filter((f) => /(adr|standard|learning-note)\.md$/.test(f))
    .flatMap((f) => read(f).match(/\{[^}\n]+\}/g) ?? []);

const visible = (body) => prose(body).replace(/<!--[\s\S]*?-->/g, "");
const section = (text, name) => text.split(/^##\s+/m).find((s) => s.split("\n")[0].trim() === name)?.split("\n").slice(1).join("\n");

// 문서 하나가 양식을 지키는지 본다.
function form(d, forms) {
  const errors = [];
  const bad = (why) => errors.push(why);
  const plain = visible(d.body);
  if ((plain.match(/^#\s/gm) ?? []).length !== 1) bad("맨 위 제목(#)은 하나만 둔다");
  for (const h of REQUIRED[d.kind]) {
    const part = section(outsideFence(d.body, undefined, () => "코드").replace(/<!--[\s\S]*?-->/g, ""), h);
    if (part === undefined) bad(`'## ${h}'가 없다`);
    else if (!part.trim()) bad(`'## ${h}'가 비어 있다`);
  }
  const blank = forms.find((f) => plain.includes(f));
  if (blank) bad(`채우지 않은 빈칸 ${blank}이 있다`);
  for (const rows of tables(plain)) {
    const broken = rows.length < 2 ? rows[0] : rows.find((row) => cells(row).length !== cells(rows[0]).length);
    if (broken) bad(`표의 칸 수가 맞지 않는다: ${broken.slice(0, 60)}`);
  }
  const decision = section(plain, "결정") ?? "";
  if (d.kind === "표준") {
    const rows = tables(decision).flatMap((t) => t.slice(2).map(cells));
    if (!rows.length) bad("'결정' 표에 정한 내용이 없다");
    for (const row of rows) if (row.some((c) => !c)) bad(`'결정' 표에 빈 칸이 있다: ${row.join(" | ").slice(0, 60)}`);
    if (noCode(decision + (section(plain, "규칙") ?? "")).includes("(예시)")) bad("'결정'과 '규칙'에 (예시)가 있다. 정한 값이면 표시를 떼고, 아니면 뺀다");
  }
  // 여러 선택을 묶은 ADR은 질문(###)마다 비교표가 있다.
  const [whole, ...each] = (section(plain, "후보 비교") ?? "").split(/^###\s+/m);
  for (const part of d.kind === "ADR" ? (each.length ? each : [whole]) : [])
    if (!tables(part).some((t) => t.length > 3)) bad(`'후보 비교'에 후보가 둘 이상 있는 표가 없다${each.length ? `: ${part.split("\n")[0]}` : ""}`);
  const settled = d.kind === "학습" ? [] : ["결정", d.kind === "ADR" ? "후보 비교" : "규칙"];
  if (settled.some((h) => noCode(section(plain, h) ?? "").includes("(제안)"))) bad("확정한 문서에 (제안) 표시가 남았다. 결정과 후보 표시를 확정한 말로 고친다");
  if (d.kind === "학습" && !plain.replace(/^#\s.*$/m, "").split(/^##\s/m)[0].trim()) bad("첫 문단에 요약이 없다");
  if (d.kind !== "학습") {
    const { date = "" } = d.meta;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || new Date(`${date}T00:00:00Z`).toJSON()?.slice(0, 10) !== date) bad(`date는 YYYY-MM-DD로 쓴다 ("${date}")`);
  }
  return errors;
}

function inspect(docs) {
  const errors = [];
  const unused = [];
  const forms = blanks();
  const list = load(docs);
  if (!list.length) throw new Error(`${docs}에 문서가 없다.`);
  const byFile = new Map(list.map((d) => [path.resolve(d.file), d]));
  const numbers = new Map();
  for (const d of list) {
    const bad = (why) => errors.push(`${d.file}: ${why}`);
    const name = path.basename(d.file, ".md");
    const slug = d.kind === "ADR" ? name.replace(/^\d{4}-/, "") : name;
    if (!SLUG.test(slug) || (d.kind === "ADR" && slug === name)) bad(`파일 이름을 ${d.kind === "ADR" ? "0001-" : ""}english-name.md 모양으로 바꾼다`);
    if (d.kind === "ADR") {
      const n = name.slice(0, 4);
      if (numbers.has(n)) bad(`ADR 번호 ${n}을 ${numbers.get(n)}와 함께 쓴다`);
      numbers.set(n, d.file);
    }
    const plain = visible(d.body);
    form(d, forms).forEach(bad);
    const links = (text) => [...[...noCode(text).matchAll(LINK)].map((m) => m[3] ?? m[4]), ...[...text.matchAll(REF)].map((m) => m[1])].filter((url) => !/^[a-z][a-z0-9+.-]*:/i.test(url));
    const fileOf = (url) => (url.startsWith("#") ? path.resolve(d.file) : path.resolve(path.dirname(d.file), decode(url.split("#")[0])));
    for (const url of links(plain)) {
      const [file, hash] = [fileOf(url), url.split("#")[1]];
      if (!fs.existsSync(file)) bad(`열리지 않는 링크 ${url}`);
      else if (hash && file.endsWith(".md") && !anchors(frontMatter(read(file)).body).includes(decode(hash))) bad(`없는 제목을 가리키는 링크 ${url}`);
    }
    if (d.kind === "표준")
      for (const url of links(section(plain, "결정") ?? "")) {
        const adr = byFile.get(fileOf(url));
        if (adr?.kind === "ADR") adr.used = true;
      }
  }
  for (const d of list) if (d.kind === "ADR" && !d.used) unused.push(`${d.file}: 개발 표준의 '결정'에 이 ADR 링크가 없다`);
  const { now, file } = splitIndex(docs);
  if (now !== indexText(docs)) errors.push(`${file}: 목록이 실제 문서와 다르다. index로 다시 쓴다`);
  return { errors, unused, count: list.length };
}

function check(docs) {
  const { errors, unused, count } = inspect(docs);
  errors.push(...unused, ...skills(docs));
  if (errors.length) fail([`문제 ${errors.length}개`, ...errors.map((e) => `- ${e}`)]);
  console.log(`문서 ${count}개 검사 통과`);
}

// 올리기 전의 초안. 파일 이름으로 종류를 알고, 날짜는 본문 첫 줄에 있다.
function draft(dir, long) {
  const files = walk(dir).filter((f) => f.endsWith(".md"));
  if (!files.length) throw new Error(`${dir}에 초안이 없다.`);
  const errors = files.flatMap((file) => {
    const name = path.basename(file);
    const kind = kindOf(file);
    if (!kind) return [`${name}: 이름을 standard.md, adr-{영문-제목}.md, note-{영문-제목}.md 가운데 하나로 짓는다`];
    const text = read(file).trim();
    const { date } = headLine(text.replace(/^#\s.*\n+/, ""));
    const plain = visible(text);
    const compared = tables(section(plain, "후보 비교") ?? "").map((t) => cells(t[0]).join(" | "));
    const links = [...noCode(plain).matchAll(LINK)].map((m) => m[3] ?? m[4]).filter((url) => !/^([a-z][a-z0-9+.-]*:|#)/i.test(url));
    const now = tables(section(plain, "아직 정하지 않은 것") ?? "").flat().map(cells).filter((c) => /^`?지금`?($|[^가-힣])/.test(c.at(-1)));
    return [
      ...form({ kind, meta: { date }, body: text }, blanks()),
      ...(/^상태:/m.test(plain) ? ["'상태:' 줄이 있다. 상태는 노션 속성에만 넣는다"] : []),
      ...now.map(([item]) => `'지금' 정할 것이 남았다. 사용자에게 묻고, 고르지 못하면 무엇을 알면 고를 수 있는지 적는다: ${item}`),
      ...compared.filter((head) => head !== "후보 | 장점 | 단점").map((head) => `'후보 비교' 표의 칸을 '후보 | 장점 | 단점'으로 맞춘다: ${head}`),
      ...links.filter((url) => !fs.existsSync(path.resolve(path.dirname(file), decode(url.split("#")[0])))).map((url) => `열리지 않는 링크 ${url}`),
    ].map((why) => `${name}: ${why}`);
  });
  if (errors.length) fail([`문제 ${errors.length}개`, ...errors.map((e) => `- ${e}`)]);
  // 표준이 한 화면을 넘으면 계획을 보여주기 전에 한 번 줄이게 한다.
  const rows = files.filter((f) => path.basename(f) === "standard.md").flatMap((f) => tables(section(visible(read(f)), "결정"))).flatMap((t) => t.slice(2)).length;
  if (rows > 12 && !long)
    return console.log(`초안 ${files.length}개 검사 통과. 표준의 '결정'이 ${rows}줄이라 한눈에 보기 어렵다. 같은 때 하고 이유도 같은 일은 한 줄로 합치고, 사용자가 고르거나 동의하지 않았는데 없어도 일할 수 있는 줄은 뺀다. 사용자가 고른 내용은 빼지 않는다. 줄인 뒤 --long을 붙여 다시 돌리면 계획이 나온다. 있던 문서를 일부만 고칠 때는 줄이지 않고 바로 --long을 붙인다.`);
  console.log(`초안 ${files.length}개 검사 통과. 아래 계획에서 {}만 채워 보여준다.\n\n${planOf(files)}`);
}

// 이름으로 절을 뺀다. 코드 블록 안의 '## '은 제목이 아니다.
const HEAD = "\0";
const without = (body, names) =>
  outsideFence(body, (t) => t.replace(/^##(?=\s)/gm, `${HEAD}##`))
    .split(HEAD)
    .filter((part) => !names.includes(part.split("\n")[0].replace(/^##\s+/, "").trim()))
    .join("")
    .trim();

// 승인받을 계획. 사용자가 본 글과 올라가는 글이 달라지지 않게 초안에서 그대로 뽑는다.
function planOf(files) {
  const docs = files
    .map((file) => {
      const [title, ...rest] = read(file).trim().split("\n");
      const kind = { s: "개발 표준", a: "ADR", n: "Learning Note" }[path.basename(file)[0]];
      const body = outsideFence(rest.join("\n").trim(), (t) => t.replace(CODE_OR_LINK, (all, image, label, angled, plain) => (label === undefined || image || /^([a-z][a-z0-9+.-]*:|#)/i.test(angled ?? plain) ? all : label)));
      return { kind, title: title.replace(/^#\s+/, ""), body: kind === "ADR" ? without(body, ["배경", "참고"]) : body };
    })
    .sort((a, b) => (b.kind === "개발 표준") - (a.kind === "개발 표준"));
  return [
    "| 문서 | 처리 | 상태 |\n| --- | --- | --- |",
    ...docs.map((d) => `| ${d.kind} · ${d.title} | {새로 만들기 등}${d.kind === "개발 표준" ? "{카테고리}" : ""} | ${d.kind === "Learning Note" ? "-" : "`결정 중`"} |`),
    "\n**제가 채운 것:** {사용자가 고르거나 동의한 적 없는 값. 없으면 이 줄을 뺀다}",
    "**다른 곳에 쓸 것:** {표준, ADR, 용어표에 쓰지 않는 내용과 쓸 곳. 기능명세서면 기획에 전할 말. 없으면 이 줄을 뺀다}",
    "**올리는 곳:** {브랜치와 PR, 또는 바로 push할 브랜치}{. 새 표준이면 `loop-dev`의 표에 언제 읽을지 한 줄도 넣음}. 그다음 노션에 똑같이 올림",
    ...docs.map((d) => `\n# ${d.kind} · ${d.title}\n\n${d.body}`),
    ...(docs.some((d) => d.kind === "ADR") ? ["\nADR에는 논의한 배경과 참고 링크도 함께 올라갑니다."] : []),
    "\n이대로 저장소와 노션에 올릴까요?",
  ].join("\n");
}

const [command, ...args] = process.argv.slice(2);
process.on("uncaughtException", (e) => fail(e.message));
if (command === "plan" && args.length >= 2) plan(args[0], args[1], args[2] ?? "docs");
else if (command === "convert" && args.length >= 2) convert(args[0], args[1], args[2] ?? "docs");
else if (command === "draft" && (args.length === 1 || args[1] === "--long")) draft(args[0], args.length > 1);
else if (command === "add" && args.length >= 1) add(args[0], args[1] ?? "docs");
else if (command === "index") writeIndex(args[0] ?? "docs");
else if (command === "check") check(args[0] ?? "docs");
else fail("사용법: docs.mjs draft <초안 폴더> [--long] · docs.mjs add <초안 폴더> [docs] · docs.mjs plan|convert <내보낸 폴더> <계획.json> [docs] · docs.mjs index|check [docs]");
