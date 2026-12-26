package com.moa.api.controller.v1.shortform.request;

import com.moa.api.dto.shortform.ShortformForm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "숏폼 설명·게임·포지션 고치기")
public record ShortformRequest(
	@Schema(description = "게임 코드 (GAME 그룹)") @NotBlank String gameCode,
	@Schema(description = "포지션 코드 (<게임>_POSITION 그룹). 없으면 비운다") String positionCode,
	@Schema(description = "설명 (0~150자)") @Size(max = 150) String description) {

	public ShortformForm toForm() {
		return new ShortformForm(gameCode, positionCode, description);
	}
}
