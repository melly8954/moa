package com.moa.common.security.access;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import lombok.RequiredArgsConstructor;

/**
 * 읽기 전용 정지 회원의 쓰기 막기를 API 요청에 건다 (moa 021, specs/021-member-suspension research R2).
 * 인터셉터는 빈으로 두지 않는다. 막힌 계정 확인(018 {@link AccountAccessConfig})처럼 구현(회원 도메인)만 받는다.
 */
@Configuration
@RequiredArgsConstructor
public class ReadOnlyAccessConfig implements WebMvcConfigurer {

	private final WriteAccessChecker writeAccessChecker;

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new ReadOnlyWriteInterceptor(writeAccessChecker)).addPathPatterns("/api/**");
	}
}
