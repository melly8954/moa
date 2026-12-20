import sanitizeHtml from "sanitize-html"
import { isAllowedHref, LEGAL_ATTRIBUTES, LEGAL_TAGS } from "@/lib/legal"
import type { LegalDocumentKey, LegalDocumentResponse } from "@/types/legal"

// 서버에서 공개 문서를 받는다 (moa: specs/020-ui-foundation FR-028, specs/012-terms-privacy). 서버 컴포넌트에서만 부른다
//   브라우저의 거르개(DOMPurify)는 DOM이 있어야 해서 서버에서는 sanitize-html로 같은 허용 목록을 적용한다
//   시행일에 버전이 바뀌므로 응답을 저장해 두지 않는다
//   백엔드가 꺼져 있거나 늦으면 undefined다. 그러면 화면이 브라우저에서 다시 받고, 그래도 안 되면 오류와 "다시 시도"를 보인다
const TIMEOUT_MS = 3_000

export async function loadLegalDocument(document: LegalDocumentKey): Promise<LegalDocumentResponse | undefined> {
  const url = new URL(`/api/v1/legal/${document}`, process.env.API_BASE_URL ?? "http://localhost:8080")
  try {
    const response = await fetch(url, { cache: "no-store", signal: AbortSignal.timeout(TIMEOUT_MS) })
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const data = (await response.json()) as LegalDocumentResponse
    const sections = data.current.sections.map((section) => ({ ...section, html: sanitizeOnServer(section.html) }))
    return { ...data, current: { ...data.current, sections } }
  } catch (error) {
    console.error(`legal document load failed: ${document}`, error)
    return undefined
  }
}

// lib/legal.ts sanitizeLegalHtml과 같은 규칙이다. 한쪽을 고치면 다른 쪽도 고친다
export function sanitizeOnServer(html: string): string {
  return sanitizeHtml(html, {
    allowedTags: LEGAL_TAGS,
    allowedAttributes: { "*": [...LEGAL_ATTRIBUTES], a: ["href", "target", "rel"], table: ["tabindex"] },
    allowedSchemes: ["http", "https", "mailto"],
    transformTags: {
      a: (tagName, { href }) => {
        const attribs: Record<string, string> = isAllowedHref(href) ? { href } : {}
        if (attribs.href && /^(https?|mailto):/i.test(href)) {
          attribs.target = "_blank"
          attribs.rel = "noopener noreferrer"
        }
        return { tagName, attribs }
      },
      table: (tagName, attribs) => ({ tagName, attribs: { ...attribs, tabindex: "0" } }),
    },
  })
}
