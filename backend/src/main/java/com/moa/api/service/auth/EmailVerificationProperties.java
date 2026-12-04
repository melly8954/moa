package com.moa.api.service.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;

/**
 * 이메일 인증 코드 값 (specs/019-basic-signup FR-007·FR-008, 잠정). 바꾸면 스펙을 고친다. 정리 시각은 정리기가 읽는다.
 *
 * @param codeTtl 코드 만료
 * @param resendInterval 같은 이메일로 다시 보내기까지 기다릴 시간
 * @param hourlyLimit 같은 이메일로 1시간에 보낼 수 있는 수 (가입·재설정 합산)
 * @param maxAttempts 한 코드에 틀릴 수 있는 수. 이만큼 틀리면 그 코드는 버린다
 * @param verifiedTtl 코드를 맞힌 뒤 가입·재설정을 마칠 수 있는 시간
 */
@Validated
@ConfigurationProperties("app.email-verification")
public record EmailVerificationProperties(
	@DefaultValue("10m") Duration codeTtl,
	@DefaultValue("60s") Duration resendInterval,
	@DefaultValue("5") @Min(1) int hourlyLimit,
	@DefaultValue("5") @Min(1) int maxAttempts,
	@DefaultValue("30m") Duration verifiedTtl) {
}
