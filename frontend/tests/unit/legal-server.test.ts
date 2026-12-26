import { afterEach, describe, expect, it, vi } from "vitest"
import { loadLegalDocument, sanitizeOnServer } from "@/lib/legal-server"

// 공개 문서를 서버에서 받아 거르기 (moa: specs/020-ui-foundation FR-028)
afterEach(() => vi.unstubAllGlobals())

describe("FR-028 서버에서 그리는 공개 문서", () => {
  it("본문은 남기고 스크립트·이벤트 속성·위험한 주소는 지운다", () => {
    const safe = sanitizeOnServer(
      '<p onclick="x()">본문</p><script>alert(1)</script><img src=x onerror=y><a href="javascript:alert(1)">나쁜 링크</a>',
    )
    expect(safe).toContain("<p>본문</p>")
    expect(safe).toContain("<a>나쁜 링크</a>")
    expect(safe).not.toMatch(/script|onclick|onerror|<img/)
  })

  it("바깥 링크는 새 탭으로 열고 표는 초점을 받는다 (브라우저 거르개와 같다)", () => {
    expect(sanitizeOnServer('<a href="https://example.com">링크</a>')).toBe(
      '<a href="https://example.com" target="_blank" rel="noopener noreferrer">링크</a>',
    )
    expect(sanitizeOnServer('<a href="#retention">장</a>')).toBe('<a href="#retention">장</a>')
    expect(sanitizeOnServer("<table><tbody><tr><td>칸</td></tr></tbody></table>")).toContain('<table tabindex="0">')
  })

  it("백엔드에 닿지 못하면 undefined라 화면이 브라우저에서 다시 받는다", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {})
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new Error("down")))
    expect(await loadLegalDocument("terms")).toBeUndefined()
  })
})
