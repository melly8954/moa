package com.moa.common.mail;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 인증 메일 설정 (specs/019-basic-signup research R5). 기본값은 application*.yaml에 있다: local·test fake, dev·prod off.
 *
 * @param sender 보내는 방식. 빈 값(.env의 MAIL_SENDER=)은 off로 본다
 * @param from 보내는 주소. smtp면 필수
 * @param fromName 보내는 이름
 * @param supportAddress moa 018 US5: 운영 이메일 (복구·문의를 받는 주소, FR-025). 비면 from을 쓴다
 */
@ConfigurationProperties("app.mail")
public record AuthMailProperties(@Nullable Mode sender, @Nullable String from, @DefaultValue("moa") String fromName,
	@Nullable String supportAddress) {

	/** moa 018 US5: 안내에 보일 운영 이메일. support-address → from → 없음 (FR-025) */
	public @Nullable String supportContact() {
		if (supportAddress != null && !supportAddress.isBlank()) {
			return supportAddress.strip();
		}
		return from == null || from.isBlank() ? null : from.strip();
	}

	public enum Mode {
		/** Gmail SMTP */
		SMTP,
		/** 보내지 않고 메모리 우편함에 쌓는다 (local·test) */
		FAKE,
		/** 보내지 않는다. 이메일 가입·재설정을 끈다 */
		OFF
	}
}
