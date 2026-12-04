package com.moa.common.mail;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * app.mail.sender로 인증 메일 구현 하나를 고른다 (specs/019-basic-signup research R5, FR-018).
 * smtp인데 보내는 주소·계정·앱 비밀번호 중 하나라도 비면 시작을 막지 않고 off로 동작한다. 값은 로그에 쓰지 않는다.
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class AuthMailConfig {

	@Bean
	public AuthMailSender authMailSender(AuthMailProperties properties, Environment environment,
		ObjectProvider<JavaMailSender> javaMailSender) {
		AuthMailProperties.Mode mode = properties.sender();
		if (mode == null) {
			log.warn("app.mail.sender(MAIL_SENDER)가 비어 있어 메일을 끕니다. 이메일 가입·비밀번호 재설정을 쓸 수 없습니다.");
			return new OffAuthMailSender();
		}
		return switch (mode) {
			case FAKE -> new FakeAuthMailSender();
			case OFF -> new OffAuthMailSender();
			case SMTP -> smtp(properties, environment, javaMailSender);
		};
	}

	private static AuthMailSender smtp(AuthMailProperties properties, Environment environment,
		ObjectProvider<JavaMailSender> javaMailSender) {
		JavaMailSender sender = javaMailSender.getIfAvailable();
		boolean configured = StringUtils.hasText(properties.from())
			&& StringUtils.hasText(environment.getProperty("spring.mail.username"))
			&& StringUtils.hasText(environment.getProperty("spring.mail.password"))
			&& sender != null;
		if (!configured) {
			log.warn("MAIL_SENDER=smtp인데 MAIL_FROM·MAIL_USERNAME·MAIL_PASSWORD 중 비어 있는 값이 있어 메일을 끕니다.");
			return new OffAuthMailSender();
		}
		return new SmtpAuthMailSender(sender, properties.from(), properties.fromName());
	}
}
