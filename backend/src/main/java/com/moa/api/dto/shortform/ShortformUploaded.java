package com.moa.api.dto.shortform;

/**
 * 올린 숏폼을 처리하라는 이벤트 (specs/015-game-shortform research R2). 저장이 커밋된 뒤 비동기로 압축한다.
 *
 * @param shortformId 숏폼 ID
 */
public record ShortformUploaded(Long shortformId) {
}
