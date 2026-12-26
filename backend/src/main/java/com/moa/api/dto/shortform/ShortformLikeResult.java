package com.moa.api.dto.shortform;

/** 좋아요를 누르거나 취소한 뒤의 상태 (US4-AC1) */
public record ShortformLikeResult(boolean liked, int likeCount) {
}
