package com.moa.api.controller.v1.shortform.response;

import java.util.List;

import com.moa.api.dto.shortform.ShortformView;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "숏폼 목록의 한 묶음")
public record ShortformSliceResponse(
	@Schema(description = "숏폼") List<ShortformResponse> items,
	@Schema(description = "다음 묶음 커서. 더 없으면 null") String nextCursor) {

	public static ShortformSliceResponse from(ShortformView.Slice slice) {
		return new ShortformSliceResponse(slice.items().stream().map(ShortformResponse::from).toList(),
			slice.nextCursor());
	}
}
