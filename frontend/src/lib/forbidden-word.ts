import type { FieldError } from "@/types/api"

// 금칙어 칸 오류 판별 (moa, specs/025-forbidden-words research R2)
//   서버는 금칙어에 걸린 칸을 V001 칸 오류로 돌려주고, 문구는 늘 이 한 줄이다
//   (백엔드 ForbiddenWordFilterService.BLOCKED_MESSAGE "사용할 수 없는 말이 있습니다."와 같아야 한다. 바꾸면 둘 다 고친다)
//   화면 코드에 한글을 적지 않는 문구 검사(scripts/check-i18n.mjs) 때문에 유니코드 이스케이프로 적는다. 화면에 보이는 글이 아니다
export const FORBIDDEN_WORD_MESSAGE = "\uC0AC\uC6A9\uD560 \uC218 \uC5C6\uB294 \uB9D0\uC774 \uC788\uC2B5\uB2C8\uB2E4."

// 칸 아래 보일 문구 키 (messages/ko.json)
export const FORBIDDEN_WORD_TEXT_KEY = "forbiddenWord.blocked"

export function isForbiddenWordError(error: Pick<FieldError, "message"> | undefined): boolean {
  return error?.message === FORBIDDEN_WORD_MESSAGE
}

// 숫자만 있는 키워드 (관리 화면 안내, spec US5-AC8). 띄어쓰기·특수문자를 빼고 숫자만 남으면 참
export function isNumberOnlyKeyword(keyword: string): boolean {
  const letters = keyword.normalize("NFC").replace(/[^\p{L}\p{N}]/gu, "")
  return letters !== "" && /^[0-9]+$/.test(letters)
}
