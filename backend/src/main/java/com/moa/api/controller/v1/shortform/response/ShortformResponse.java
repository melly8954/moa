package com.moa.api.controller.v1.shortform.response;

import java.time.OffsetDateTime;

import com.moa.api.dto.shortform.ShortformDto;
import com.moa.api.dto.shortform.ShortformStatus;
import com.moa.api.dto.shortform.ShortformView;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "숏폼")
public record ShortformResponse(
	@Schema(description = "숏폼 ID") Long id,
	@Schema(description = "올린 회원") ShortformUploaderResponse uploader,
	@Schema(description = "게임 코드") String gameCode,
	@Schema(description = "포지션 코드. 없으면 null") String positionCode,
	@Schema(description = "설명") String description,
	@Schema(description = "상태 (PROCESSING, READY, FAILED). 다른 사람에게는 READY만 보인다") ShortformStatus status,
	@Schema(description = "원본 너비 (회전 반영)") int width,
	@Schema(description = "원본 높이 (회전 반영)") int height,
	@Schema(description = "길이 (ms)") int durationMs,
	@Schema(description = "소리 트랙이 있는지") boolean hasAudio,
	@Schema(description = "hd 화질이 있는지") boolean hasHd,
	@Schema(description = "좋아요 수") int likeCount,
	@Schema(description = "조회수") int viewCount,
	@Schema(description = "내가 좋아요를 눌렀는지. 로그인하지 않았으면 false") boolean liked,
	@Schema(description = "내가 올렸는지") boolean mine,
	@Schema(description = "올린 시각") OffsetDateTime createdAt) {

	public static ShortformResponse from(ShortformView view) {
		ShortformDto item = view.shortform();
		return new ShortformResponse(item.id(), ShortformUploaderResponse.from(view.uploader()), item.gameCode(),
			item.positionCode(), item.description(), item.status(), item.width(), item.height(), item.durationMs(),
			item.hasAudio(),
			item.hasHd(), item.likeCount(), item.viewCount(), view.liked(), view.mine(), ApiTimes.of(item.createdAt()));
	}
}
