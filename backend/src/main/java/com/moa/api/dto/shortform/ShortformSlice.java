package com.moa.api.dto.shortform;

import java.util.List;

/**
 * 피드 목록의 한 묶음 (specs/015-game-shortform FR-011). 끝에서 다음 묶음을 nextCursor로 부른다.
 *
 * @param nextCursor 더 없으면 null
 */
public record ShortformSlice(List<ShortformDto> items, String nextCursor) {
}
