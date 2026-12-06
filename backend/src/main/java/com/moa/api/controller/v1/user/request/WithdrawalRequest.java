package com.moa.api.controller.v1.user.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 비밀번호와 확인 문구가 맞는지는 서비스가 칸 오류(V001, 칸 password·confirmation)로 확인한다.
 * moa 020(2026-12-06 사용자 결정): 닉네임 입력 대신 현재 비밀번호와 확인 문구 "탈퇴하겠습니다"를 받는다
 */
@Schema(description = "회원 탈퇴 요청")
public record WithdrawalRequest(
	@Schema(description = "지금 비밀번호. 비밀번호가 있는 계정은 필수, 소셜로만 가입한 계정은 보내지 않는다",
		example = "member1234!") @Size(max = 100) String password,
	@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "확인 문구. \"탈퇴하겠습니다\"와 같아야 한다(앞뒤 공백 무시)",
		example = "탈퇴하겠습니다") @NotNull @Size(max = 50) String confirmation) {
}
