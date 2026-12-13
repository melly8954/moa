package com.moa.common.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.logging.LogFile;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.DefaultResourceLoader;

import com.moa.common.guard.StartupGuard;

/**
 * 서버 로그 파일 보관 (2026-12-14 팀 결정, docs/privacy.md "로그 파일"). 스프링을 띄우지 않고 application*.yaml을 프로필대로 읽어
 * 로그 설정만 확인한다. 파일을 실제로 만들지는 않는다.
 */
class LogFileProfileTest {

	@ParameterizedTest(name = "{0}")
	@CsvSource({"dev, 3GB", "prod, 10GB"})
	@DisplayName("dev·prod는 ./logs에 파일을 쓰고 날짜별·100MB로 나누며 90일·전체 상한이 지나면 지운다")
	void serverProfilesWriteRollingFiles(String profile, String totalSizeCap) {
		StandardEnvironment environment = load(profile, Map.of());

		assertThat(LogFile.get(environment)).isNotNull();
		assertThat(environment.getProperty(LogFile.FILE_PATH_PROPERTY)).isEqualTo("./logs");
		assertThat(environment.getProperty(LogFile.FILE_NAME_PROPERTY)).isEmpty();
		assertThat(environment.getProperty("logging.logback.rollingpolicy.max-history")).isEqualTo("90");
		assertThat(environment.getProperty("logging.logback.rollingpolicy.max-file-size")).isEqualTo("100MB");
		assertThat(environment.getProperty("logging.logback.rollingpolicy.total-size-cap")).isEqualTo(totalSizeCap);
		assertThat(environment.getProperty("logging.logback.rollingpolicy.clean-history-on-start")).isEqualTo("true");
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"dev", "prod"})
	@DisplayName("LOG_PATH로 폴더를 정하고, 키트의 LOG_FILE을 주면 그 파일이 우선한다")
	void logPathAndLogFile(String profile) {
		StandardEnvironment byPath = load(profile, Map.of("LOG_PATH", "/srv/moa/logs"));
		StandardEnvironment byFile = load(profile, Map.of("LOG_PATH", "/srv/moa/logs", "LOG_FILE", "/srv/app.log"));

		assertThat(byPath.getProperty(LogFile.FILE_PATH_PROPERTY)).isEqualTo("/srv/moa/logs");
		assertThat(LogFile.get(byFile)).hasToString("/srv/app.log");
		assertThat(byFile.getProperty("logging.logback.rollingpolicy.max-history")).isEqualTo("90");
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"dev", "prod"})
	@DisplayName("파일에도 콘솔과 같은 로그 레벨이 그대로다: DB 오류 문구(이메일·점유 해시가 들어갈 수 있는)는 ERROR만")
	void levelsStayForFiles(String profile) {
		StandardEnvironment environment = load(profile, Map.of());

		assertThat(environment.getProperty("logging.level.org.hibernate.orm.jdbc.error")).isEqualTo("ERROR");
		assertThat(environment.getProperty("logging.level.org.mariadb.jdbc.message.server.ErrorPacket"))
			.isEqualTo("ERROR");
		assertThat(environment.getProperty("logging.threshold.console")).isNull();
	}

	@Test
	@DisplayName("prod 콘솔은 키트대로 JSON(ECS)이다 (docker logs·수집 도구)")
	void prodConsoleStaysJson() {
		assertThat(load("prod", Map.of()).getProperty("logging.structured.format.console")).isEqualTo("ecs");
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"local", "test"})
	@DisplayName("local·test는 지금처럼 콘솔만 쓴다")
	void localAndTestUseConsoleOnly(String profile) {
		assertThat(LogFile.get(load(profile, Map.of()))).isNull();
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"dev", "prod"})
	@DisplayName("시작 가드: LOG_PATH를 빈 값으로 주면 파일이 생기지 않으므로 시작을 막는다")
	void blankLogPathFailsStart(String profile) {
		StandardEnvironment blank = load(profile, guardOk(Map.of("LOG_PATH", "")));

		assertThat(LogFile.get(blank)).isNull();
		assertThatThrownBy(() -> guard().postProcessEnvironment(blank, new SpringApplication()))
			.hasMessageContaining("LOG_PATH");
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"dev", "prod"})
	@DisplayName("시작 가드: 기본 위치나 LOG_FILE만 준 설정은 로그 규칙을 통과한다")
	void logLocationPassesGuard(String profile) {
		StandardEnvironment defaults = load(profile, guardOk(Map.of()));
		StandardEnvironment fileOnly = load(profile, guardOk(Map.of("LOG_PATH", "", "LOG_FILE", "/srv/app.log")));

		assertThatCode(() -> guard().postProcessEnvironment(defaults, new SpringApplication()))
			.doesNotThrowAnyException();
		assertThatCode(() -> guard().postProcessEnvironment(fileOnly, new SpringApplication()))
			.doesNotThrowAnyException();
	}

	/** 실제 환경 변수·시스템 속성은 빼고, 주어진 값(환경 변수 자리)과 설정 파일만으로 읽는다 */
	private static StandardEnvironment load(String profile, Map<String, Object> variables) {
		StandardEnvironment environment = new StandardEnvironment();
		environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
		environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
		environment.getPropertySources().addFirst(new MapPropertySource("variables", new HashMap<>(variables)));
		ConfigDataEnvironmentPostProcessor.applyTo(environment, new DefaultResourceLoader(),
			new DefaultBootstrapContext(), profile);
		return environment;
	}

	/** 로그 말고 다른 가드 규칙(비밀키, Swagger, 쿠키, CORS)은 통과하는 값 */
	private static Map<String, Object> guardOk(Map<String, Object> variables) {
		Map<String, Object> all = new HashMap<>(variables);
		all.put("JWT_SECRET", "a-real-secret-0123456789abcdef0123456789");
		all.put("SWAGGER_ENABLED", "false");
		all.put("CORS_ALLOWED_ORIGINS", "https://moa.example.com");
		return all;
	}

	private static StartupGuard guard() {
		return new StartupGuard(destination -> destination.get());
	}
}
