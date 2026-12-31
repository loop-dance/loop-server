// node --test docs.test.mjs
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const SCRIPT = path.join(path.dirname(fileURLToPath(import.meta.url)), "docs.mjs");
const id = (n) => String(n).repeat(32).slice(0, 32);
const ID = { std: id("a1"), adr: id("b2"), old: id("c3"), note: id("d4"), draft: id("e5"), other: id("f6") };
const LINK = (key) => `https://app.notion.com/p/${ID[key]}?pvs=21`;
const ADR = (next = "") => `## 배경

상황.

## 결정

**가**를 쓴다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| 가 | 빠르다 | 비싸다 |
| 나 | 싸다 | 느리다 |

## 트레이드오프

- 속도 대신 비용.

## 다시 볼 때

- 비용이 늘 때
${next}`;

// 실제 노션 내보내기 모양: `제목 ID.md`, 첫 줄 제목, `이름: 값` 속성, 본문
function source() {
  return {
    std: ["개발표준", "AWS S3", `상태: 확정\n최종 편집 일시: 2026년 12월 22일 오후 11:33\n\n# AWS S3\n\n날짜: 2026-12-20\n\n이미지 저장에 적용한다.\n\n## 결정\n\n| 항목 | 결정 | 근거 |\n| --- | --- | --- |\n| 저장소 | 가 | [ADR](${LINK("adr")}) |\n| 백업 | 나 | [ADR](${LINK("old")}) |\n\n## 구현 예시\n\n\`\`\`yaml\nurl: <https://example.com/a>\n\`\`\``],
    adr: ["문서/저장소", "가를 쓴다", `유형: ADR\n상태: 확정\n\n날짜: 2026-12-20\n\n${ADR(`\n## 참고\n\n- [표준](../../개발표준/AWS%20S3%20${ID.std}.md)\n- [회의록](${LINK("other")})\n- [AWS](https://docs.aws.amazon.com/s3/)`)}`],
    old: ["문서/저장소", "나를 쓴다", `유형: ADR\n상태: 확정\n\n날짜: 2026-12-01\n\n${ADR()}`],
    note: ["문서/저장소", "주소가 만들어지는 과정", `유형: Learning Note\n\n<aside>\n먼저 읽는다.\n</aside>\n\n## 동작 원리\n\n![그림](image.png)\n\n## 참고\n\n- [AWS](https://docs.aws.amazon.com/s3/)`],
    draft: ["개발표준", "AWS EC2", `상태: 초안\n\n날짜: 2026-12-21\n\n## 결정\n\n| 항목 | 결정 | 근거 |\n| --- | --- | --- |\n| 서버 | 한 대 | 회의 |`],
  };
}
const SLUGS = { std: "aws-s3", adr: "use-a", old: "use-b", note: "how-url-works" };

function setup(change = () => {}, slugs = SLUGS) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "docs-test-"));
  const at = (...p) => path.join(root, ...p);
  const pages = source();
  change(pages);
  for (const [key, [dir, title, text]] of Object.entries(pages)) {
    fs.mkdirSync(at("export", dir), { recursive: true });
    fs.writeFileSync(at("export", dir, `${title} ${ID[key]}.md`), `# ${title}\n\n${text}\n`);
  }
  fs.mkdirSync(at("export/문서/저장소"), { recursive: true });
  fs.writeFileSync(at("export/문서/저장소/image.png"), "png");
  fs.writeFileSync(at("outside.png"), "png");
  const run = (...args) => {
    const r = spawnSync("node", [SCRIPT, ...args], { cwd: root, encoding: "utf8" });
    return { code: r.status, out: r.stdout + r.stderr };
  };
  const plan = (file = "plan.json", names = slugs) => {
    const r = run("plan", "export", file);
    if (r.code) return r;
    const rows = JSON.parse(fs.readFileSync(at(file), "utf8"));
    for (const row of rows) if ("slug" in row) row.slug = names[Object.keys(ID).find((k) => ID[k] === row.id)];
    fs.writeFileSync(at(file), JSON.stringify(rows));
    return { ...r, rows };
  };
  const docs = {
    read: (f) => fs.readFileSync(at("docs", f), "utf8"),
    edit: (f, from, to) => {
      const text = docs.read(f);
      assert.ok(text.includes(from), `${f}에 "${from}"가 없다`);
      fs.writeFileSync(at("docs", f), text.replace(from, () => to));
    },
  };
  return { at, run, plan, docs, move: () => (plan(), run("convert", "export", "plan.json")) };
}

test("확정한 문서를 저장소 형식으로 옮긴다", () => {
  const t = setup();
  const { rows } = t.plan();
  assert.match(rows.find((r) => r.id === ID.draft).skip, /상태가 초안/);
  const r = t.run("convert", "export", "plan.json");
  assert.equal(r.code, 0, r.out);
  const std = t.docs.read("standards/aws-s3.md");
  assert.match(std, /^---\ndate: 2026-12-20\nnotion: .+\n---\n\n# AWS S3\n\n이미지 저장/);
  assert.match(std, /\[ADR\]\(\.\.\/adr\/0002-use-a\.md\)/);
  assert.match(std, /url: https:\/\/example\.com\/a\n/);
  const adr = t.docs.read("adr/0002-use-a.md");
  assert.match(adr, /^---\ndate: 2026-12-20\nnotion: .+\n---\n\n# 가를 쓴다\n\n## 배경/);
  assert.match(adr, /\[표준\]\(\.\.\/standards\/aws-s3\.md\)/);
  assert.match(adr, new RegExp(`\\[회의록\\]\\(https://app\\.notion\\.com/p/${ID.other}`));
  const note = t.docs.read("learning/how-url-works.md");
  assert.match(note, /> 먼저 읽는다\./);
  assert.match(note, /!\[그림\]\(\.\.\/assets\/learning-how-url-works-1\.png\)/);
  assert.match(t.docs.read("README.md"), /- 0002 \[가를 쓴다\]\(adr\/0002-use-a\.md\)/);
});

test("상태 줄 아래에 되풀이한 제목은 지운다", () => {
  const t = setup((p) => (p.std[2] = p.std[2].replace("# AWS S3\n\n날짜: 2026-12-20", "날짜: 2026-12-20\n\n# AWS S3")));
  const r = t.move();
  assert.equal(r.code, 0, r.out);
  assert.equal(t.docs.read("standards/aws-s3.md").match(/^# /gm).length, 1);
});

test("노션이 끊어 놓은 표와 콜아웃 아이콘을 고친다", () => {
  const t = setup((p) => {
    p.adr[2] = p.adr[2].replace("| 가 | 빠르다 | 비싸다 |", "| 가 | 빠르다  \n그리고 쉽다 | 비싸다 |\n| `a|b` | 느리다 | 싸다 |");
    p.note[2] = p.note[2].replace("먼저", '<img src="https://app.notion.com/icons/info.svg" alt="i" width="40px" />\n\n먼저');
  });
  const r = t.move();
  assert.equal(r.code, 0, r.out);
  assert.match(t.docs.read("adr/0002-use-a.md"), /\| 가 \| 빠르다<br>그리고 쉽다 \| 비싸다 \|\n\| `a\\\|b` \| 느리다/);
  assert.match(t.docs.read("learning/how-url-works.md"), /\n> 먼저 읽는다\.\n/);
});

test("나중에 확정한 문서만 이어서 옮긴다", () => {
  const t = setup();
  t.move();
  const file = t.at("export/개발표준", `AWS EC2 ${ID.draft}.md`);
  fs.writeFileSync(file, fs.readFileSync(file, "utf8").replace("상태: 초안", "상태: 확정"));
  const { rows } = t.plan("plan.json", { draft: "aws-ec2" });
  t.docs.edit("README.md", "# 서버 개발 문서", "# 우리가 고친 제목");
  assert.deepEqual(rows.filter((r) => !r.skip).map((r) => r.id), [ID.draft]);
  const r = t.run("convert", "export", "plan.json");
  assert.equal(r.code, 0, r.out);
  assert.match(t.docs.read("README.md"), /# 우리가 고친 제목[^]*\[AWS EC2\]\(standards\/aws-ec2\.md\)/);
});

test("여러 줄 속성 때문에 속성을 읽지 못하면 건너뛰고 알린다", () => {
  const t = setup((p) => (p.adr[2] = p.adr[2].replace("유형: ADR", "유형: ADR\n메모: 첫 줄\n둘째 줄")));
  assert.match(t.plan().rows.find((r) => r.id === ID.adr).skip, /속성을 읽지 못함/);
});

test("계획을 만든 뒤 초안으로 돌아간 문서는 옮기지 않는다", () => {
  const t = setup();
  t.plan();
  const file = t.at("export/개발표준", `AWS S3 ${ID.std}.md`);
  fs.writeFileSync(file, fs.readFileSync(file, "utf8").replaceAll("상태: 확정", "상태: 초안"));
  assert.match(t.run("convert", "export", "plan.json").out, /계획을 만든 뒤 문서가 바뀌었다/);
  assert.equal(fs.existsSync(t.at("docs")), false);
});

test("계획을 승인받은 뒤 결정이 바뀐 문서는 옮기지 않는다", () => {
  const t = setup();
  t.plan();
  const file = t.at("export/개발표준", `AWS S3 ${ID.std}.md`);
  fs.writeFileSync(file, fs.readFileSync(file, "utf8").replace("| 저장소 | 가 |", "| 저장소 | 나 |"));
  assert.match(t.run("convert", "export", "plan.json").out, /계획을 만든 뒤 문서가 바뀌었다/);
});

test("목록 표시가 없는 기존 README는 고칠 파일을 알려준다", () => {
  const t = setup();
  fs.mkdirSync(t.at("docs"));
  fs.writeFileSync(t.at("docs/README.md"), "# 원래 문서\n");
  assert.match(t.move().out, /아무 파일도 쓰지 않았다[^]*docs\/README\.md에 목록 표시/);
  assert.equal(t.docs.read("README.md"), "# 원래 문서\n");
});

test("겹쳐 내보낸 페이지는 하나로 보고, 내용이 다르면 멈춘다", () => {
  const t = setup();
  const name = `AWS S3 ${ID.std}.md`;
  fs.copyFileSync(t.at("export/개발표준", name), t.at("export", name));
  const r = t.move();
  assert.match(r.out, /문서 4개/);
  fs.appendFileSync(t.at("export", name), "바뀐 내용\n");
  assert.match(t.run("plan", "export", "plan2.json").out, /서로 다른 내용으로 두 번/);
  fs.writeFileSync(t.at("export", name), fs.readFileSync(t.at("export/개발표준", name), "utf8").replace("상태: 확정\n", "상태: 초안\n"));
  assert.match(t.run("plan", "export", "plan2.json").out, /서로 다른 내용으로 두 번/);
});

for (const [name, change, key, why] of [
  ["비슷한 상태 이름", (p) => (p.std[2] = p.std[2].replace("상태: 확정\n", "상태: 확정 전\n")), "std", /쓸 수 없는 상태 "확정 전"/],
  ["결정 중인 ADR", (p) => (p.adr[2] = p.adr[2].replace("상태: 확정", "상태: 결정 중")), "adr", /상태가 결정 중/],
  ["속성이 모르는 상태", (p) => (p.std[2] = p.std[2].replace("상태: 확정\n", "상태: 검토 중\n")), "std", /쓸 수 없는 상태 "검토 중"/],
  ["상태 줄에 덧붙인 조건", (p) => (p.std[2] = p.std[2].replace("2026-12-20\n\n이미지", "2026-12-20 · 적용 제외: 외부 데이터\n\n이미지")), "std", /다른 내용이 있음: "· 적용 제외/],
  ["동작 원리가 있는 초안 표준", (p) => (p.std[2] = p.std[2].replace("상태: 확정\n", "상태: 초안\n") + "\n\n## 동작 원리\n\n설명"), "std", /상태가 초안/],
  ["날짜 없는 표준", (p) => (p.std[2] = p.std[2].replace("날짜: 2026-12-20\n\n", "")), "std", /`날짜: YYYY-MM-DD`가 없음/],
  ["코드 블록 안의 상태", (p) => (p.std[2] = p.std[2].replace("상태: 확정\n", "").replace("url: ", "상태: 확정\nurl: ")), "std", /`상태` 속성이 비어 있음/],
])
  test(`확정으로 읽지 않는다: ${name}`, () => {
    assert.match(setup(change).plan().rows.find((r) => r.id === ID[key]).skip, why);
  });

test("본문을 속성이나 제목으로 잘못 읽어 지우지 않는다", () => {
  const t = setup((p) => {
    p.note[2] = p.note[2].replace("<aside>", "주의: 결제 요청은 다시 보내지 않는다.\n\n<aside>");
    p.std[2] = p.std[2].replace("# AWS S3\n\n날짜", "날짜").replace("url: <https", "## 동작 원리\n\n\n\nx: e\u0301\nurl: <https");
  });
  fs.writeFileSync(t.at("export/문서/저장소/550e8400-e29b-41d4-a716-446655440000.png"), "uuid");
  const file = t.at("export/문서/저장소", `주소가 만들어지는 과정 ${ID.note}.md`);
  fs.appendFileSync(file, "\n![도식](550e8400-e29b-41d4-a716-446655440000.png) `[글](none.md)`\n");
  const r = t.move();
  assert.equal(r.code, 0, r.out);
  const note = t.docs.read("learning/how-url-works.md");
  assert.match(note, /주의: 결제 요청은/);
  assert.match(note, /!\[도식\]\(\.\.\/assets\/learning-how-url-works-2\.png\) `\[글\]\(none\.md\)`/);
  assert.ok(t.docs.read("standards/aws-s3.md").includes("## 동작 원리\n\n\n\nx: e\u0301\n"));
});

test("첨부파일, 코드, 위치 링크를 지킨다", () => {
  const csv = "550e8400-e29b-41d4-a716-446655440000.csv";
  const t = setup((p) => {
    p.note[2] = p.note[2].replace("유형: Learning Note\n\n", "유형: Learning Note\n\n상태: 초안 → 확정 순으로 바뀐다.\n\n");
    p.note[2] += `\n- [표](${csv})\n- [설명서](manual.pdf#page=17)\n- [결정](${LINK("adr")}#${ID.other})\n- \`<aside>참고</aside>\`\n\n\`\`\`http\nLink: <https://example.com/2>; rel="next"\n\`\`\``;
  });
  for (const f of [csv, "manual.pdf"]) fs.writeFileSync(t.at("export/문서/저장소", f), f);
  fs.mkdirSync(t.at("docs/assets"), { recursive: true });
  fs.writeFileSync(t.at("docs/assets/learning-how-url-works-1.png"), "old");
  const r = t.move();
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /"결정" 링크가 문서 안의 특정 위치 대신/);
  assert.equal(t.docs.read("assets/learning-how-url-works-1.png"), "old");
  const note = t.docs.read("learning/how-url-works.md");
  for (const text of ["상태: 초안 → 확정 순으로", "works-2.png)", "[표](../assets/learning-how-url-works-1.csv)", "works-1.pdf#page=17)", "`<aside>참고</aside>`", 'Link: <https://example.com/2>; rel="next"']) assert.ok(note.includes(text), text + "\n" + note);
});

test("옮길 문서가 없으면 아무것도 만들지 않는다", () => {
  const t = setup((p) => ["std", "adr", "old", "note"].forEach((k) => delete p[k]));
  fs.rmSync(t.at("export/문서"), { recursive: true });
  t.plan();
  assert.match(t.run("convert", "export", "plan.json").out, /옮길 문서가 없다/);
  assert.equal(fs.existsSync(t.at("docs")), false);
});

test("먼저 옮긴 표준에 나중에 확정한 ADR을 더한다", () => {
  const t = setup((p) => (p.draft = ["문서/저장소", "다를 쓴다", `유형: ADR\n상태: 초안\n\n날짜: 2026-12-21\n\n${ADR()}`]));
  t.move();
  const file = t.at("export/문서/저장소", `다를 쓴다 ${ID.draft}.md`);
  fs.writeFileSync(file, fs.readFileSync(file, "utf8").replace("초안", "확정"));
  t.plan("plan.json", { draft: "use-c" });
  const r = t.run("convert", "export", "plan.json");
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /확인할 것\n- docs\/adr\/0003-use-c\.md: 개발 표준의 '결정'에 이 ADR 링크가 없다/);
  assert.equal(t.run("check").code, 1);
  t.docs.edit("standards/aws-s3.md", "| 저장소 | 가 |", "| 백업 | 다 | [ADR](../adr/0003-use-c.md) |\n| 저장소 | 가 |");
  assert.equal(t.run("check").code, 0);
});

test("macOS가 분리해 저장한 한글 파일 이름도 읽는다", () => {
  const t = setup((p) => {
    p.adr[0] = p.adr[0].normalize("NFD");
    p.adr[1] = p.adr[1].normalize("NFD");
  });
  const r = t.move();
  assert.equal(r.code, 0, r.out);
  assert.ok(t.docs.read("adr/0002-use-a.md").includes("# 가를 쓴다"));
});

const replace = (key, from, to) => (p) => {
  assert.ok(p[key][2].includes(from), `${key}에 "${from}"가 없다`);
  p[key][2] = p[key][2].replace(from, () => to);
};
for (const [name, change, slugs, why] of [
  ["빈 파일 이름", undefined, { ...SLUGS, std: "" }, /slug는 영문/],
  ["한글 파일 이름", undefined, { ...SLUGS, std: "저장소" }, /slug는 영문/],
  ["겹치는 파일 이름", (p) => (p.draft[2] = p.draft[2].replace("초안", "확정")), { ...SLUGS, draft: "aws-s3" }, /같은 파일이 이미/],
  ["사라진 이미지", replace("note", "image.png", "missing.png"), SLUGS, /링크 대상을 찾지 못함/],
  ["HTML로 넣은 이미지", replace("note", "먼저 읽는다.", '<img src="flow.png" alt="결제" />\n먼저 읽는다.'), SLUGS, /HTML로 넣은 이미지/],
  ["내보낸 폴더 밖의 파일", replace("note", "image.png", "../../../outside.png"), SLUGS, /링크 대상을 찾지 못함/],
  ["절이 빠진 ADR", replace("adr", "## 트레이드오프", "## 감수할 점"), SLUGS, /아무 파일도 쓰지 않았다[^]*docs\/adr\/0002-use-a\.md: '## 트레이드오프'가 없다/],
])
  test(`옮기지 않는다: ${name}`, () => {
    const t = setup(change, slugs);
    const r = t.move();
    assert.equal(r.code, 1, r.out);
    assert.match(r.out, why);
    assert.equal(fs.existsSync(t.at("docs")), false);
    assert.equal(fs.existsSync(t.at("docs.tmp")), false);
  });

for (const [name, file, from, to, why] of [
  ["깨진 파일 링크", "standards/aws-s3.md", "0002-use-a.md", "0009-none.md", /열리지 않는 링크/],
  ["설명이 붙은 깨진 링크", "standards/aws-s3.md", "0002-use-a.md", '0009-none.md "이유"', /열리지 않는 링크/],
  ["없는 제목 링크", "standards/aws-s3.md", "0002-use-a.md", "0002-use-a.md#없는-제목", /없는 제목을 가리키는/],
  ["빠진 절", "adr/0002-use-a.md", "## 트레이드오프", "## 그 밖에", /'## 트레이드오프'가 없다/],
  ["빈 절", "adr/0002-use-a.md", "- 속도 대신 비용.", "", /'## 트레이드오프'가 비어/],
  ["채우지 않은 빈칸", "adr/0002-use-a.md", "상황.", "{어떤 문제였고 무엇을 정해야 했는지 두세 문장}", /빈칸/],
  ["잘못된 날짜", "standards/aws-s3.md", "date: 2026-12-20", "date: 12월 20일", /date는 YYYY-MM-DD/],
  ["없는 날짜", "standards/aws-s3.md", "date: 2026-12-20", "date: 2026-02-30", /date는 YYYY-MM-DD/],
  ["결정이 없는 표준", "standards/aws-s3.md", "| 저장소 | 가 | [ADR](../adr/0002-use-a.md) |\n| 백업 | 나 | [ADR](../adr/0001-use-b.md) |\n", "", /정한 내용이 없다/],
  ["결정 표의 빈 칸", "standards/aws-s3.md", "| 저장소 | 가 |", "| 저장소 | |", /빈 칸이 있다/],
  ["깨진 참조형 링크", "standards/aws-s3.md", "## 결정", "[글][a]\n\n[a]: none.md\n\n## 결정", /열리지 않는 링크 none\.md/],
  ["제안이 섞인 표준", "standards/aws-s3.md", "| 저장소 | 가 |", "| 저장소 | 가 (제안) |", /\(제안\) 표시가 남았다/],
  ["제안 표시가 남은 ADR", "adr/0002-use-a.md", "| 가 | 빠르다", "| **가** (제안) | 빠르다", /\(제안\) 표시가 남았다/],
  ["후보가 없는 비교", "adr/0002-use-a.md", "| 나 | 싸다 | 느리다 |\n", "", /후보가 둘 이상/],
  ["한 질문에만 후보가 모자란 비교", "adr/0002-use-a.md", "| 나 | 싸다 | 느리다 |\n", "| 나 | 싸다 | 느리다 |\n\n### 둘째 질문\n\n| 후보 | 장점 | 단점 |\n| --- | --- | --- |\n| 다 | 쉽다 | 작다 |\n", /후보가 둘 이상 있는 표가 없다: 둘째 질문/],
  ["주석만 남은 절", "adr/0002-use-a.md", "- 비용이 늘 때", "<!-- 나중에 -->", /'## 다시 볼 때'가 비어/],
  ["요약이 없는 Learning Note", "learning/how-url-works.md", "> 먼저 읽는다.", "", /첫 문단에 요약/],
  ["코드 속 |로 나뉜 칸", "adr/0002-use-a.md", "| 나 | 싸다", "| `a|b` | 싸다", /칸 수가 맞지/],
  ["지우고 링크만 남은 ADR", "standards/aws-s3.md", "0001-use-b.md", "0001-removed.md", /열리지 않는 링크/],
  ["결정 표에 남은 예시", "standards/aws-s3.md", "| 저장소 | 가 |", "| 저장소 | 가, 10분 (예시) |", /\(예시\)/],
  ["칸이 모자란 표", "adr/0002-use-a.md", "| 가 | 빠르다 | 비싸다 |", "| 가 | 빠르다 |", /칸 수가 맞지/],
  ["두 개의 맨 위 제목", "standards/aws-s3.md", "## 결정", "# 또 다른 제목\n\n## 결정", /제목\(#\)은 하나만/],
  ["오래된 목록", "adr/0002-use-a.md", "# 가를 쓴다", "# 가를 계속 쓴다", /목록이 실제 문서와 다르다/],
])
  test(`검사가 잡는다: ${name}`, () => {
    const t = setup();
    assert.equal(t.move().code, 0);
    t.docs.edit(file, from, to);
    const r = t.run("check");
    assert.equal(r.code, 1, r.out);
    assert.match(r.out, why);
  });

test("검사가 잡는다: 표준이 결정 밖에서만 링크한 ADR", () => {
  const t = setup();
  t.move();
  t.docs.edit("standards/aws-s3.md", "| [ADR](../adr/0002-use-a.md) |", "| 회의 |");
  t.docs.edit("standards/aws-s3.md", "## 구현 예시", "## 참고\n\n- [ADR](../adr/0002-use-a.md)\n\n## 구현 예시");
  assert.match(t.run("check").out, /0002-use-a\.md: 개발 표준의 '결정'에 이 ADR 링크가 없다/);
});

test("정상 문서를 막지 않는다: 근거를 표 위 한 줄로 쓴 표준", () => {
  const t = setup();
  t.move();
  t.docs.edit("standards/aws-s3.md", "| 항목 | 결정 | 근거 |\n| --- | --- | --- |\n| 저장소 | 가 | [ADR](../adr/0002-use-a.md) |\n| 백업 | 나 | [ADR](../adr/0001-use-b.md) |", "근거: [가](../adr/0002-use-a.md), [나](../adr/0001-use-b.md)\n\n| 항목 | 결정 |\n| --- | --- |\n| 저장소 | 가 |\n| 백업 | 나 |");
  const r = t.run("check");
  assert.equal(r.code, 0, r.out);
});

test("정상 문서를 막지 않는다", () => {
  const t = setup();
  t.move();
  // 근거 밖에서도 링크한 ADR, 집합 표기, 코드 속 (예시)와 링크, 코드만 있는 절
  t.docs.edit("standards/aws-s3.md", "## 구현 예시", "## 규칙\n\n- {읽기, 쓰기} 가운데 하나를 쓴다. 문구는 `(예시)`, 링크는 `[글](none.md)`처럼 쓴다.\n\n## 참고\n\n- [비슷한 결정](../adr/0001-use-b.md)\n\n## 구현 예시");
  t.docs.edit("adr/0002-use-a.md", "- 비용이 늘 때", "```sh\naws s3 ls\n```");
  t.docs.edit("adr/0002-use-a.md", "# 가를 쓴다", "# 가 | 나 가운데 가를 쓴다");
  t.run("index");
  const r = t.run("check");
  assert.equal(r.code, 0, r.out);
  assert.match(t.docs.read("README.md"), /\[가 \\\| 나 가운데/);
});

test("검사가 잡는다: 같은 ADR 번호", () => {
  const t = setup();
  t.move();
  fs.copyFileSync(t.at("docs/adr/0002-use-a.md"), t.at("docs/adr/0002-use-c.md"));
  assert.match(t.run("check").out, /ADR 번호 0002/);
});

test("새 ADR로 바꾸고 이전 ADR 파일을 지워도 번호가 겹치지 않는다", () => {
  const t = setup();
  t.move();
  fs.rmSync(t.at("docs/adr/0001-use-b.md"));
  t.docs.edit("standards/aws-s3.md", "| 나 | [ADR](../adr/0001-use-b.md) |", "| 가 | [ADR](../adr/0002-use-a.md) |");
  t.run("index");
  assert.equal(t.run("check").code, 0);
  fs.rmSync(t.at("export/문서/저장소", `나를 쓴다 ${ID.old}.md`));
  fs.rmSync(t.at("export/개발표준", `AWS EC2 ${ID.draft}.md`));
  fs.writeFileSync(t.at("export/문서/저장소", `다를 쓴다 ${ID.draft}.md`), `# 다를 쓴다\n\n유형: ADR\n상태: 확정\n\n날짜: 2026-12-22\n\n${ADR()}\n`);
  const { rows } = t.plan("plan.json", { draft: "use-c" });
  assert.equal(rows.find((x) => x.id === ID.draft).number, 3);
});

const DRAFT = {
  "standard.md": "# 이미지 저장\n\n날짜: 2026-12-24\n\n이미지 저장에 적용한다.\n\n## 결정\n\n| 항목 | 결정 | 이유 |\n| --- | --- | --- |\n| 저장소 | 가 | [가를 쓴다](adr-use-a.md) |\n",
  "adr-use-a.md": `# 가를 쓴다\n\n날짜: 2026-12-24\n\n${ADR()}`,
};
function draft(change = {}, ...flags) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "docs-draft-"));
  for (const [name, text] of Object.entries({ ...DRAFT, ...change })) if (text) fs.writeFileSync(path.join(dir, name), text);
  const r = spawnSync(process.execPath, [SCRIPT, "draft", dir, ...flags], { encoding: "utf8" });
  fs.rmSync(dir, { recursive: true });
  return r;
}

test("올리기 전의 초안을 검사한다", () => {
  const ok = draft();
  assert.equal(ok.status, 0, ok.stderr);
  // 계획에는 올릴 글이 그대로 있고, 상태는 `결정 중`이다.
  for (const shown of ["| ADR · 가를 쓴다 | {새로 만들기 등} | `결정 중` |", "| 저장소 | 가 | 가를 쓴다 |", ...DRAFT["adr-use-a.md"].match(/## 후보 비교[\s\S]*?(?=\n## 참고|$)/)[0].trim().split("\n")]) assert.ok(ok.stdout.includes(shown), shown);
  assert.ok(!ok.stdout.includes("## 배경"));
  // 코드 안의 링크 모양과 '## '은 건드리지 않는다.
  const code = "````md\n## 배경\n```\n[제목](주소)\n```\n````";
  const tricky = draft({ "adr-use-a.md": DRAFT["adr-use-a.md"].replace("## 트레이드오프\n", () => `## 트레이드오프\n\n${code}\n\n\`^[a-z](-[a-z]+)*$\`\n`), "note-why.md": "# 왜 다를까\n\n요약이다.\n\n## 동작 원리\n\n글\n\n## 참고\n\n- 글\n" });
  assert.equal(tricky.status, 0, tricky.stderr);
  for (const shown of [code, "`^[a-z](-[a-z]+)*$`", "## 다시 볼 때", "| Learning Note · 왜 다를까 | {새로 만들기 등} | - |"]) assert.ok(tricky.stdout.includes(shown), shown);
  const rows = (n) => ({ "standard.md": DRAFT["standard.md"] + "| 항목 | 값 | 이유 |\n".repeat(n - 1) });
  assert.ok(draft(rows(12)).stdout.includes("이대로 저장소와 노션에 올릴까요?"));
  assert.ok(!draft(rows(13)).stdout.includes("이대로 저장소와 노션에 올릴까요?"));
  assert.ok(draft(rows(13), "--long").stdout.includes("이대로 저장소와 노션에 올릴까요?"));
  const adr = DRAFT["adr-use-a.md"];
  for (const [change, why] of [
    [{ "adr-use-a.md": adr.replace(/## 트레이드오프[\s\S]*?(?=## 다시)/, "") }, "'## 트레이드오프'가 없다"],
    [{ "adr-use-a.md": adr.replace("| 나 | 싸다 | 느리다 |\n", "") }, "후보가 둘 이상 있는 표가 없다"],
    [{ "adr-use-a.md": adr.replace("날짜: 2026-12-24", "") }, "YYYY-MM-DD"],
    [{ "adr-use-a.md": null }, "열리지 않는 링크 adr-use-a.md"],
    [{ "use-a.md": adr }, "이름을"],
    [{ "adr-use-a.md": adr.replace("2026-12-24", "2026-12-24\n상태: 결정 중") }, "'상태:' 줄이 있다"],
    [{ "adr-use-a.md": adr.replace("| 후보 | 장점 | 단점 |", "| 후보 | 장점 | 판단 |") }, "후보 | 장점 | 판단"],
    [{ "standard.md": DRAFT["standard.md"].replace("## 결정", "## 결정한 것") }, "'## 결정'가 없다"],
    [{ "standard.md": `${DRAFT["standard.md"]}\n## 아직 정하지 않은 것\n\n| 항목 | 정할 때 |\n| --- | --- |\n| 보관 기간 | 지금 |\n| 요금 | 배포할 때 |\n` }, "고를 수 있는지 적는다: 보관 기간"],
  ]) {
    const r = draft(change);
    assert.equal(r.status, 1);
    assert.ok(r.stderr.includes(why), `${why}\n${r.stderr}`);
  }
});

test("초안을 저장소 문서로 옮기고 링크를 잇는다", () => {
  const t = setup();
  t.move();
  const put = (name, text) => (fs.mkdirSync(t.at(".decisions/cache"), { recursive: true }), fs.writeFileSync(t.at(".decisions/cache", name), text));
  put("standard.md", DRAFT["standard.md"].replace("이미지 저장에 적용한다.", "[S3](../../docs/standards/aws-s3.md)에 적용한다. `[코드](adr-use-a.md)`"));
  put("adr-use-a.md", DRAFT["adr-use-a.md"]);
  fs.mkdirSync(t.at(".agents/skills/loop-dev"), { recursive: true });
  fs.writeFileSync(t.at(".agents/skills/loop-dev/SKILL.md"), "| 이미지 | `aws-s3.md` |\n");
  const r = t.run("add", ".decisions/cache");
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /cache\.md를 언제 읽을지 표에 없다/);
  assert.match(t.docs.read("standards/cache.md"), /^---\ndate: 2026-12-24\n---\n\n# 이미지 저장\n\n\[S3\]\(aws-s3\.md\)에 적용한다\. `\[코드\]\(adr-use-a\.md\)`/);
  assert.match(t.docs.read("standards/cache.md"), /\[가를 쓴다\]\(\.\.\/adr\/0003-use-a\.md\)/);
  assert.match(t.docs.read("adr/0003-use-a.md"), /^---\ndate: 2026-12-24\n---\n\n# 가를 쓴다\n\n## 배경/);
  assert.match(t.docs.read("README.md"), /0003 \[가를 쓴다\]/);
  assert.equal(t.run("check").code, 1);
  fs.writeFileSync(t.at(".agents/skills/loop-dev/SKILL.md"), "`aws-s3.md`, `cache.md`\n");
  assert.equal(t.run("check").code, 0, t.run("check").out);
  const again = t.run("add", ".decisions/cache");
  assert.equal(again.code, 1);
  assert.match(again.out, /이미 있다/);
  assert.ok(!fs.existsSync(t.at("docs/adr/0004-use-a.md")));
});

test("Claude용 스킬의 머리말이 원본과 다르거나 없는 표준을 읽으라고 하면 알린다", () => {
  const t = setup();
  t.move();
  const skill = (dir, name, text) => (fs.mkdirSync(t.at(dir, "skills", name), { recursive: true }), fs.writeFileSync(t.at(dir, "skills", name, "SKILL.md"), text));
  skill(".agents", "loop-dev", "---\nname: loop-dev\ndescription: 새 설명\n---\n`aws-s3.md`, `gone.md`\n");
  skill(".claude", "loop-dev", "---\nname: loop-dev\ndescription: 옛 설명\n---\n");
  const r = t.run("check");
  assert.equal(r.code, 1);
  assert.match(r.out, /없는 표준 gone\.md/);
  assert.match(r.out, /description을 원본과 같게/);
});
