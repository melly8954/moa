package com.moa.api.dto.forbiddenword;

/**
 * 금칙어가 바뀌었다. 커밋 뒤 이 서버의 검사 묶음을 바로 다시 읽는다 (specs/025-forbidden-words research R6).
 * 다른 서버는 30초 주기로 다시 읽는다
 */
public record ForbiddenWordsChangedEvent() {
}
