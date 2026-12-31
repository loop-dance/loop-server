// node --test .agents/skills/loop-decision/scripts/sync.test.mjs
import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";

const SCRIPT = path.join(path.dirname(fileURLToPath(import.meta.url)), "sync.mjs");
const [STD, ADR] = ["a".repeat(32), "b".repeat(32)];

// 페이지를 pages.json에 두고 loop-notion처럼 답하는 서버. 바꿀 글이 정확히 한 번 나오지 않으면 거절한다.
const FAKE = `
import fs from "node:fs";
import { createInterface } from "node:readline";
const FILE = process.env.PAGES;
createInterface({ input: process.stdin }).on("line", (line) => {
  const { id, method, params } = JSON.parse(line);
  if (!id) return;
  const pages = JSON.parse(fs.readFileSync(FILE, "utf8"));
  const { operation, payload } = params.arguments ?? {};
  const page = pages[payload?.page_id ?? payload?.block_id];
  let reply = { ok: true, data: {} };
  if (method === "tools/call" && !page) reply = { ok: false, error: "없는 페이지" };
  else if (operation === "get_page_markdown") reply.data = { markdown: page.text, truncated: Boolean(page.truncated), unknown_block_ids: [] };
  else if (operation === "get_page") reply.data = { title: page.title };
  else if (operation === "set_page_title") page.title = payload.title;
  else if (operation === "append_blocks") page.text += payload.markdown;
  else if (operation === "update_page_markdown")
    for (const { old_str, new_str } of payload.content_updates) {
      if (page.text.split(old_str).length !== 2) reply = { ok: false, error: "한 번만 나오는 글이 아님: " + old_str };
      else page.text = page.text.replace(old_str, () => new_str);
    }
  if (reply.ok) fs.writeFileSync(FILE, JSON.stringify(pages));
  console.log(JSON.stringify({ jsonrpc: "2.0", id, result: { content: [{ type: "text", text: JSON.stringify(reply) }] } }));
});`;

const standard = (rows, { title = "캐시", tail = "" } = {}) =>
  `---\ndate: 2026-12-31\nnotion: https://app.notion.com/p/${STD}\n---\n\n# ${title}\n\n서버에 적용한다.\n\n## 결정\n\n| 항목 | 결정 | 이유 |\n| --- | --- | --- |\n${rows.map((r) => `| ${r} |`).join("\n")}\n${tail}`;
const page = (rows, tail = "") =>
  `날짜: 2026-12-31\n서버에 적용한다.\n## 결정\n<table header-row="true">\n${["항목 | 결정 | 이유", ...rows].map((r) => `<tr>\n${r.split(" | ").map((c) => `<td>${c}</td>`).join("\n")}\n</tr>`).join("\n")}\n</table>${tail}`;
const LINKED = "저장할 때 | `a|b`로 **`key`를** 쓴다 | 빠르다. [ADR](../adr/0001-cache.md)";
const ROW = { doc: LINKED.replace("a|b", "a\\|b"), page: LINKED.replace("**`key`를**", "**`key`****를**").replace("../adr/0001-cache.md", `https://app.notion.com/p/ADR-${ADR}`) };

function repo(first, pageText, title = "캐시") {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "sync-"));
  const git = (...a) => execFileSync("git", ["-c", "user.name=t", "-c", "user.email=t@example.invalid", ...a], { cwd: dir });
  fs.mkdirSync(path.join(dir, "docs/standards"), { recursive: true });
  fs.mkdirSync(path.join(dir, "docs/adr"));
  fs.writeFileSync(path.join(dir, "docs/adr/0001-cache.md"), `---\ndate: 2026-12-31\nnotion: https://app.notion.com/p/${ADR}\n---\n\n# 캐시를 쓴다\n\n본문\n`);
  fs.writeFileSync(path.join(dir, "fake.mjs"), FAKE);
  const pages = path.join(dir, "pages.json");
  fs.writeFileSync(pages, JSON.stringify({ [STD]: { title, text: pageText }, [ADR]: { title: "캐시를 쓴다", text: "날짜: 2026-12-31\n본문" } }));
  const save = (text) => {
    fs.writeFileSync(path.join(dir, "docs/standards/cache.md"), text);
    git("add", "docs");
    git("commit", "-qm", "docs");
  };
  git("init", "-q");
  save(first);
  return {
    dir,
    remove: (file) => git("rm", "-q", file),
    save,
    page: () => JSON.parse(fs.readFileSync(pages, "utf8"))[STD],
    set: (change) => {
      const all = JSON.parse(fs.readFileSync(pages, "utf8"));
      Object.assign(all[STD], change);
      fs.writeFileSync(pages, JSON.stringify(all));
    },
    run: (...args) => {
      const r = spawnSync(process.execPath, [SCRIPT, ...args], { cwd: dir, encoding: "utf8", env: { ...process.env, PAGES: pages, LOOP_NOTION_SERVER: path.join(dir, "fake.mjs") } });
      return { code: r.status, out: r.stdout + r.stderr };
    },
  };
}
const FILE = "docs/standards/cache.md";

test("링크, 굵은 글씨, 표의 모양만 다르면 같다고 본다", () => {
  const r = repo(standard([ROW.doc]), page([ROW.page]));
  assert.match(r.run("diff").out, /같음 2개, 다름 0개/);
});

const A = "가 | 하나 | 이유";
const B = "나 | 둘 | 이유";
const C = "다 | 셋 | 이유";
for (const [name, before, after] of [
  ["줄을 고친다", [A, B], [A, "나 | 둘둘 | 이유"]],
  ["가운데에 줄을 넣는다", [A, C], [A, B, C]],
  ["맨 앞과 맨 뒤에 줄을 넣는다", [B], [A, B, C]],
  ["줄을 지운다", [A, B, C], [A, C]],
  ["순서를 바꾼다", [A, B, C], [A, C, B]],
  ["떨어진 두 곳을 함께 고친다", [A, B, C], ["가 | 1 | 이유", B, "다 | 3 | 이유"]],
])
  test(`노션이 예전 내용이면 맞춘다: ${name}`, () => {
    const r = repo(standard(before), page(before));
    r.save(standard(after));
    assert.match(r.run("diff", FILE).out, /노션이 예전 내용이다/);
    const { code, out } = r.run("push", FILE);
    assert.equal(code, 0, out);
    assert.equal(r.page().text, page(after));
  });

test("표, 목록, 코드 블록을 새로 넣고 제목을 바꾼다", () => {
  const r = repo(standard([A]), page([A]));
  r.save(standard([A], { title: "캐시 규칙", tail: "\n## 예시\n\n```sh\n| 표가 아니다 |\n\n# 제목도 아니다\n```\n\n- 하나\n\n| 이름 | 값 |\n| --- | --- |\n| ㄱ | ㄴ |\n" }));
  const { code, out } = r.run("push", FILE);
  assert.equal(code, 0, out);
  assert.equal(r.page().title, "캐시 규칙");
  assert.match(r.page().text, /```sh\n\| 표가 아니다 \|\n\n# 제목도 아니다\n```/);
  assert.match(r.page().text, /<table header-row="true">\n<tr>\n<td>이름<\/td>/);
});

test("같은 글이 여러 번 나와도 맞는 자리를 고친다", () => {
  const r = repo(standard([A], { tail: "\n같은 글\n\n둘째\n\n같은 글\n" }), page([A], "\n같은 글\n둘째\n같은 글"));
  r.save(standard([A], { tail: "\n같은 글\n\n둘째\n\n다른 글\n" }));
  assert.equal(r.run("push", FILE).code, 0);
  assert.equal(r.page().text, page([A], "\n같은 글\n둘째\n다른 글"));
});

test("노션에서 직접 고친 문서는 덮어쓰지 않고, 고른 뒤에만 맞춘다", () => {
  const r = repo(standard([A]), page([A]));
  r.save(standard([A, B]));
  r.set({ text: page([A, C]) });
  const before = r.page().text;
  const { code, out } = r.run("push", FILE);
  assert.equal(code, 1);
  assert.match(out, /직접 고친 내용이 있다/);
  assert.match(out, /- 다 \| 셋/);
  assert.equal(r.page().text, before);
  assert.equal(r.run("push", "--overwrite", FILE).code, 0);
  assert.equal(r.page().text, page([A, B]));
});

test("새로 만든 빈 페이지는 본문을 채운다", () => {
  const r = repo(`---\ndate: 2026-12-31\nnotion: https://app.notion.com/p/${STD}\n---\n\n# 캐시\n\n[이유](../adr/0001-cache.md)를 본다.\n`, "");
  assert.match(r.run("diff", FILE).out, /비어 있다/);
  const { code, out } = r.run("push", FILE);
  assert.equal(code, 0, out);
  assert.equal(r.page().text, `날짜: 2026-12-31\n\n[이유](https://app.notion.com/p/${ADR})를 본다.`);
});

test("ADR을 지우고 새 ADR로 바꾼 표준도 예전 내용으로 알아본다", () => {
  const r = repo(standard([ROW.doc]), page([ROW.page]));
  const next = "c".repeat(32);
  r.remove("docs/adr/0001-cache.md");
  const write = (notion) => fs.writeFileSync(path.join(r.dir, "docs/adr/0002-redis.md"), `---\ndate: 2026-12-31\n${notion}---\n\n# 레디스를 쓴다\n\n본문\n`);
  fs.mkdirSync(path.join(r.dir, "docs/adr"), { recursive: true });
  write("");
  r.save(standard([ROW.doc.replace("0001-cache", "0002-redis")]));
  const refused = r.run("push", FILE);
  assert.equal(refused.code, 1);
  assert.match(refused.out, /먼저 만든다\n- docs\/standards\/cache.md → docs\/adr\/0002-redis.md/);
  write(`notion: https://app.notion.com/p/${next}\n`);
  const { code, out } = r.run("push", FILE);
  assert.equal(code, 0, out);
  assert.match(r.page().text, new RegExp(next));
});

test("본문이 잘려서 오면 고치지 않는다", () => {
  const r = repo(standard([A]), page([A]));
  r.save(standard([A, B]));
  r.set({ truncated: true });
  const { code, out } = r.run("push", FILE);
  assert.equal(code, 1);
  assert.match(out, /끝까지 주지 않았다/);
  assert.equal(r.page().text, page([A]));
});

test("노션 주소가 없는 문서는 알리고, 올리지 않는다", () => {
  const r = repo(standard([A]).replace(/notion:.*\n/, ""), page([A]));
  assert.match(r.run("diff").out, /노션에 없는 문서\n- docs\/standards\/cache.md/);
  assert.equal(r.run("push", FILE).code, 1);
});
