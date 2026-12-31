#!/usr/bin/env node
// 저장소 문서(docs/)와 노션의 같은 문서를 비교하고(diff), 노션을 저장소에 맞춘다(push). 짝은 문서 머리말의 `notion:` 주소로 찾는다.
//   node sync.mjs diff [docs/파일.md ...]
//   node sync.mjs push [--overwrite] <docs/파일.md ...>
import { execFileSync, spawn } from "node:child_process";
import { randomUUID } from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { createInterface } from "node:readline";
import { fileURLToPath } from "node:url";

const SERVER = process.env.LOOP_NOTION_SERVER ?? path.join(path.dirname(fileURLToPath(import.meta.url)), "../../loop-notion/scripts/notion.mjs");
const DOCS = ["docs/standards", "docs/adr", "docs/learning"];
const [OPEN, CLOSE] = ["\0표", "\0/표"];

const hex = (url) => url.replace(/[?#].*/, "").replaceAll("-", "").match(/[0-9a-f]{32}$/)?.[0];
const LINK = /\[((?:[^\[\]]|\[[^\]]*\])*)\]\(([^)\s]+)\)/g;
const SPLIT_LINK = /\[((?:[^\[\]]|\[[^\]]*\])*)\]\(([^)\s]+)\)( ?)\[((?:[^\[\]]|\[[^\]]*\])*)\]\(\2\)/g;

function parse(text) {
  const m = text.replace(/\r\n/g, "\n").match(/^---\n([\s\S]*?)\n---\n\s*# (.+)\n([\s\S]*)$/);
  if (!m) return null;
  const meta = Object.fromEntries(m[1].split("\n").map((l) => [l.slice(0, l.indexOf(":")).trim(), l.slice(l.indexOf(":") + 1).trim()]));
  return { id: meta.notion && hex(meta.notion), title: m[2].trim(), text: (meta.date ? `날짜: ${meta.date}\n\n` : "") + m[3].trim() };
}

function load() {
  const files = DOCS.flatMap((dir) => (fs.existsSync(dir) ? fs.readdirSync(dir).filter((f) => f.endsWith(".md")).sort().map((f) => `${dir}/${f}`) : []));
  if (fs.existsSync("docs/terms.md")) files.push("docs/terms.md");
  return new Map(files.map((file) => [file, parse(fs.readFileSync(file, "utf8")) ?? fail(`${file}: 머리말이나 제목을 읽지 못했다`)]));
}

const target = (file, url) => (/^([a-z][a-z0-9+.-]*:|#)/i.test(url) ? null : path.posix.join(path.posix.dirname(file), url.split("#")[0]));
// 저장소의 상대 링크를 노션 주소로 바꾼다. idOf가 짝을 찾지 못하면 그대로 둔다.
const toNotion = (text, file, idOf) =>
  text.replace(LINK, (all, label, url) => {
    const to = target(file, url);
    const id = to && idOf(to);
    return id ? `[${label}](https://app.notion.com/p/${id})` : all;
  });

const unescapeHtml = (s) => s.replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&amp;/g, "&");

// 노션은 굵은 글씨와 링크를 코드 앞뒤에서 끊어 돌려주므로, 보이는 글자와 링크가 같으면 같은 줄로 본다.
function key(line) {
  for (let next; (next = line.replace(SPLIT_LINK, "[$1$3$4]($2)")) !== line; ) line = next;
  return unescapeHtml(line)
    .replace(LINK, (_, label, url) => `${label}<${(/notion\.(com|so|site)/.test(url) && hex(url)) || url.replace(/\/$/, "")}>`)
    .replace(/\\([\\*_~`[\]<>{}$|#+.!()-])/g, "$1")
    .replaceAll("**", "")
    .replace(/\s+/g, " ")
    .trim();
}

// 본문을 비교할 단위(문단, 표의 한 줄, 코드 블록)로 나눈다. raw는 원문에서 그 단위가 있는 자리다.
function units(text) {
  const out = [];
  const token = /^[ \t]*(`{3,})[^\n]*\n[\s\S]*?^[ \t]*\1[ \t]*$|^<table[^>]*>$|^<\/table>$|^<tr[^>]*>[\s\S]*?^<\/tr>$|^[^\n]*\S[^\n]*$/gm;
  for (const m of text.matchAll(token)) {
    const raw = m[0];
    let k;
    if (m[1]) k = "\0코드" + raw.trim().split("\n").slice(1, -1).map((l) => l.trimEnd()).join("\n");
    else if (raw.startsWith("<table")) k = OPEN;
    else if (raw === "</table>") k = CLOSE;
    else if (raw.startsWith("<tr")) k = "\0줄" + [...raw.matchAll(/<td[^>]*>([\s\S]*?)<\/td>/g)].map((c) => key(c[1].trim().replaceAll("\n", "<br>"))).join(" | ");
    else if (/^<\/?(colgroup|col)\b/.test(raw) || !(k = key(raw))) continue;
    out.push({ key: k, start: m.index, end: m.index + raw.length });
  }
  return out;
}

// 노션이 돌려주는 모양으로 바꾼다. 표는 태그로 쓰고, 문단 사이의 빈 줄은 빈 문단이 되지 않게 뺀다.
function notionText(text) {
  let fence = null;
  const out = [];
  let table = false;
  for (const line of text.split("\n")) {
    const mark = line.match(/^\s*(`{3,})/)?.[1];
    if (mark && (!fence || mark === fence)) fence = fence ? null : mark;
    const row = !fence && line.startsWith("|");
    if (row !== table) out.push(row ? '<table header-row="true">' : "</table>");
    table = row;
    if (!row) {
      if (fence || line.trim()) out.push(line);
    } else if (!/^\|[\s:|-]+\|$/.test(line))
      out.push(`<tr>\n${line.trim().replace(/^\||\|$/g, "").split(/(?<!\\)\|/).map((c) => `<td>${c.trim().replaceAll("\\|", "|")}</td>`).join("\n")}\n</tr>`);
  }
  if (table) out.push("</table>");
  return out.join("\n");
}

const same = (a, b) => a.length === b.length && a.every((u, i) => u.key === b[i].key);

// 다른 구간만 [이전 시작, 이전 끝, 새 시작, 새 끝]으로 돌려준다.
function hunks(a, b) {
  const n = Array.from({ length: a.length + 1 }, () => new Uint32Array(b.length + 1));
  for (let i = a.length - 1; i >= 0; i--) for (let j = b.length - 1; j >= 0; j--) n[i][j] = a[i].key === b[j].key ? n[i + 1][j + 1] + 1 : Math.max(n[i + 1][j], n[i][j + 1]);
  const out = [];
  let [i, j] = [0, 0];
  while (i < a.length || j < b.length) {
    if (i < a.length && j < b.length && a[i].key === b[j].key) [i, j] = [i + 1, j + 1];
    else {
      const [si, sj] = [i, j];
      while ((i < a.length || j < b.length) && !(i < a.length && j < b.length && a[i].key === b[j].key)) j >= b.length || (i < a.length && n[i + 1][j] >= n[i][j + 1]) ? i++ : j++;
      out.push([si, i, sj, j]);
    }
  }
  return out;
}

// 노션 원문에 한 번만 나오는 글을 찾아 바꾸는 편집 목록. 넣거나 지우기만 하는 곳과 같은 글이 또 있는 곳은 앞뒤 줄을 함께 잡는다.
function edits(page, a, doc, b) {
  const list = hunks(a, b);
  const slice = (text, all, from, to) => (from < to ? text.slice(all[from].start, all[to - 1].end) : "");
  const ready = ([i, x, j, y]) => {
    const old = slice(page, a, i, x);
    return old && j < y && page.indexOf(old) === page.lastIndexOf(old);
  };
  for (let k; (k = list.findIndex((h) => !ready(h))) >= 0; ) {
    const [i, x, j, y] = list[k];
    if (k > 0 && list[k - 1][1] === i) list.splice(k - 1, 2, [list[k - 1][0], x, list[k - 1][2], y]);
    else if (i > 0) list[k] = [i - 1, x, j - 1, y];
    else if (list[k + 1]?.[0] === x) list.splice(k, 2, [i, list[k + 1][1], j, list[k + 1][3]]);
    else if (x < a.length) list[k] = [i, x + 1, j, y + 1];
    else throw new Error("노션 본문이 비어 있어 고칠 자리를 찾지 못했다");
  }
  return list.map(([i, x, j, y]) => ({ old_str: slice(page, a, i, x), new_str: slice(doc, b, j, y) }));
}

async function connect() {
  if (!fs.existsSync(SERVER)) fail("loop-notion 스킬이 없다. 설치 안내: https://github.com/loop-dance/loop-docs#노션-스킬-설치");
  const child = spawn(process.execPath, [SERVER], { stdio: ["pipe", "pipe", "ignore"] });
  const waiting = new Map();
  let n = 0;
  createInterface({ input: child.stdout }).on("line", (line) => {
    let m;
    try {
      m = JSON.parse(line);
    } catch {
      return;
    }
    waiting.get(m.id)?.(m);
    waiting.delete(m.id);
  });
  child.on("exit", () => {
    if (waiting.size) fail("노션 연결이 끊겼다. node .agents/skills/loop-notion/scripts/check.mjs로 원인을 확인한다");
  });
  const send = (method, params) =>
    new Promise((done) => {
      waiting.set(++n, done);
      child.stdin.write(JSON.stringify({ jsonrpc: "2.0", id: n, method, params }) + "\n");
    });
  await send("initialize", { protocolVersion: "2025-06-18", capabilities: {}, clientInfo: { name: "loop-decision", version: "1" } });
  child.stdin.write(JSON.stringify({ jsonrpc: "2.0", method: "notifications/initialized" }) + "\n");
  const call = async (name, operation, payload) => {
    const m = await send("tools/call", { name, arguments: { operation, payload } });
    const text = (m.result?.content ?? []).map((c) => c.text ?? "").join("");
    let reply;
    try {
      reply = JSON.parse(text);
    } catch {}
    if (!reply?.ok) throw new Error(`노션 ${operation} 실패: ${(text || JSON.stringify(m.error)).slice(0, 300)}`);
    return reply.data;
  };
  return {
    page: async (id) => {
      const body = await call("notion_read", "get_page_markdown", { page_id: id });
      if (body.truncated || body.unknown_block_ids?.length) throw new Error("노션이 본문을 끝까지 주지 않았다");
      return { title: (await call("notion_read", "get_page", { page_id: id })).title, text: body.markdown };
    },
    rename: (id, title) => call("notion_write", "set_page_title", { page_id: id, title, idempotency_key: randomUUID() }),
    fill: (id, markdown) => call("notion_write", "append_blocks", { block_id: id, markdown, idempotency_key: randomUUID() }),
    edit: (id, content_updates) => call("notion_write", "update_page_markdown", { page_id: id, content_updates, idempotency_key: randomUUID() }),
    close: () => {
      child.removeAllListeners("exit");
      child.stdin.end();
      child.kill();
    },
  };
}

// 노션이 저장소의 예전 내용과 같으면 아직 맞추지 않은 것이고, 어느 때와도 다르면 누가 노션에서 고친 것이다.
function isOld(file, docs, page) {
  const git = (...args) => execFileSync("git", args, { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"], maxBuffer: 1e8 });
  const at = (commit, name) => {
    try {
      return parse(git("show", `${commit}:./${name}`));
    } catch {} // 그 커밋에 없는 파일
  };
  try {
    return git("log", "--format=%H", "--", file).split("\n").filter(Boolean).some((commit) => {
      const old = at(commit, file);
      const idOf = (to) => docs.get(to)?.id ?? at(commit, to)?.id; // 지금은 지운 ADR을 가리키던 링크
      return old && old.title === page.title && same(units(page.text), units(notionText(toNotion(old.text, file, idOf))));
    });
  } catch {
    return false;
  }
}

async function compare(notion, file, docs) {
  const doc = docs.get(file);
  const page = await notion.page(doc.id);
  const markdown = toNotion(doc.text, file, (to) => docs.get(to)?.id);
  const text = notionText(markdown);
  const [a, b] = [units(page.text), units(text)];
  if (page.title === doc.title && same(a, b)) return null;
  const show = (list, from, to, sign) => list.slice(from, to).filter((u) => u.key !== OPEN && u.key !== CLOSE).map((u) => `${sign} ${u.key.replace(/^\0(줄|코드)/, "")}`);
  const lines = hunks(a, b).flatMap(([i, x, j, y]) => [...show(a, i, x, "-"), ...show(b, j, y, "+")]);
  if (page.title !== doc.title) lines.unshift(`- 제목: ${page.title}`, `+ 제목: ${doc.title}`);
  return { page, markdown, text, a, b, lines, empty: !a.length, old: !a.length || isOld(file, docs, page) };
}

function fail(why) {
  console.error(why);
  process.exit(1);
}

const [command, ...args] = process.argv.slice(2);
const overwrite = args.includes("--overwrite");
const names = args.filter((a) => a !== "--overwrite").map((a) => path.posix.normalize(a.replaceAll("\\", "/")));
if (!(command === "diff" && !overwrite) && !(command === "push" && names.length)) fail("사용법: sync.mjs diff [docs/파일.md ...] · sync.mjs push [--overwrite] <docs/파일.md ...>");
const docs = load();
for (const f of names) if (!docs.has(f)) fail(`${f}: docs/의 표준, ADR, Learning Note, 용어표가 아니다`);
const picked = names.length ? names : [...docs.keys()];
const missing = picked.filter((f) => !docs.get(f).id);
if (command === "push" && missing.length) fail(`노션 페이지가 없다. 페이지를 만들고 머리말에 notion: 주소를 적는다\n${missing.map((f) => `- ${f}`).join("\n")}`);

if (command === "push") {
  const broken = picked.flatMap((f) => [...docs.get(f).text.matchAll(LINK)].map((m) => target(f, m[2])).filter((to) => docs.has(to) && !docs.get(to).id).map((to) => `- ${f} → ${to}`));
  if (broken.length) fail(`링크한 문서의 노션 페이지가 없다. 그 페이지를 먼저 만든다\n${broken.join("\n")}`);
}

const notion = await connect();
let failed = false;
const counts = { 같음: 0, 다름: 0 };
for (const file of picked.filter((f) => docs.get(f).id)) {
  try {
    const found = await compare(notion, file, docs);
    if (!found) {
      counts.같음++;
      continue;
    }
    if (command === "diff" || (!found.old && !overwrite)) {
      counts.다름++;
      failed ||= command === "push";
      console.log(`\n## ${file} · ${found.empty ? "노션 페이지가 비어 있다" : found.old ? "노션이 예전 내용이다" : "노션에서 직접 고친 내용이 있다. 어느 쪽이 맞는지 묻는다"}\n(-는 노션, +는 저장소)\n${found.lines.join("\n")}`);
      continue;
    }
    const { id, title } = docs.get(file);
    if (found.page.title !== title) await notion.rename(id, title);
    const updates = found.empty ? [] : edits(found.page.text, found.a, found.text, found.b);
    if (found.empty) await notion.fill(id, found.markdown);
    if (updates.length) await notion.edit(id, updates);
    const left = await compare(notion, file, docs);
    if (left) {
      failed = true;
      console.log(`\n## ${file} · 고친 뒤에도 다르다\n${left.lines.join("\n")}`);
    } else console.log(`맞춤  ${file}`);
  } catch (e) {
    failed = true;
    console.log(`실패  ${file}: ${e.message}`);
  }
}
notion.close();
if (command === "diff") console.log(`\n같음 ${counts.같음}개, 다름 ${counts.다름}개`);
if (missing.length) console.log(`노션에 없는 문서\n${missing.map((f) => `- ${f}`).join("\n")}`);
process.exitCode = failed ? 1 : 0;
