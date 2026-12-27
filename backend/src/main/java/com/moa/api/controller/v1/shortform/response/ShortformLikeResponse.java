package com.moa.api.controller.v1.shortform.response;

import com.moa.api.dto.shortform.ShortformLikeResult;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "좋아요 상태")
public record ShortformLikeResponse(
	@Schema(description = "내가 눌렀는지") boolean liked,
	@Schema(description = "좋아요 수") int likeCount) {

	public static ShortformLikeResponse from(ShortformLikeResult result) {
		return new ShortformLikeResponse(result.liked(), result.likeCount());
	}
}
