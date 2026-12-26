import { expect, test } from "@playwright/test"

// 검색 (moa: specs/020-ui-foundation FR-028). 받은 HTML만 본다
//   약관·방침 본문을 서버에서 거르는 것은 단위 테스트 tests/unit/legal-server.test.ts가 본다 (화면 검사에는 백엔드가 없다)
const PUBLIC = ["/", "/about", "/help", "/cookies", "/terms", "/privacy"]

test("FR-028 robots.txt와 사이트 지도는 공개 화면 여섯만 연다 @wide", async ({ request }) => {
  const robots = await (await request.get("/robots.txt")).text()
  for (const path of PUBLIC) expect(robots).toContain(`Allow: ${path}$`)
  expect(robots).toContain("Disallow: /\n")
  expect(robots).toContain("/sitemap.xml")
  const sitemap = await (await request.get("/sitemap.xml")).text()
  expect(sitemap.match(/<loc>/g)).toHaveLength(PUBLIC.length)
})

for (const path of PUBLIC) {
  test(`FR-028 ${path}: 설명, 대표 주소, 나눌 때 보이는 정보가 있고 검색에 올린다 @wide`, async ({ request }) => {
    const html = await (await request.get(path)).text()
    for (const part of ['name="description"', 'rel="canonical"', 'property="og:title"', 'property="og:description"'])
      expect(html).toContain(part)
    expect(html).toContain('name="robots" content="index, follow"')
  })
}

test("FR-028 공개 화면이 아니면 검색에 올리지 않는다 @wide", async ({ request }) => {
  for (const path of ["/sign-up", "/recruit"])
    expect(await (await request.get(path)).text()).toContain('name="robots" content="noindex, nofollow"')
})
