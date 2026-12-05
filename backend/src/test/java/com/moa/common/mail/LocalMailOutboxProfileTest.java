package com.moa.common.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import com.moa.api.controller.local.LocalMailOutboxController;

/**
 * 로컬 메일 우편함은 local 프로필에서만 열린다 (specs/019-basic-signup research R5, tasks T055).
 * 프로필마다 실제 application.yaml과 application-{프로필}.yaml 값으로 메일 발송기와 우편함 빈을 만든다.
 * yaml만 읽는다: 프로필 yaml의 spring.config.import(.env.*)는 처리하지 않아 비밀 값 파일을 읽지 않는다.
 * MAIL_SENDER 환경 변수가 없는 환경(CI)을 기준으로 한다.
 */
class LocalMailOutboxProfileTest {

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(AuthMailProperties.class)
	static class MailProperties {
	}

	@Test
	@DisplayName("R5 dev·prod는 MAIL_SENDER가 없으면 메일이 꺼지고(off) 로컬 우편함 빈이 없다")
	void devAndProdHaveNoOutbox() {
		for (String profile : List.of("dev", "prod")) {
			runner(profile).run(context -> {
				assertThat(context).as(profile).doesNotHaveBean(LocalMailOutboxController.class);
				assertThat(context.getBean(AuthMailSender.class)).as(profile).isInstanceOf(OffAuthMailSender.class);
			});
		}
	}

	@Test
	@DisplayName("R5 local은 설정 없이 가짜 발송기(fake)와 로컬 우편함 빈이 있다")
	void localHasOutbox() {
		runner("local").run(context -> {
			assertThat(context).hasSingleBean(LocalMailOutboxController.class);
			assertThat(context.getBean(AuthMailSender.class)).isInstanceOf(FakeAuthMailSender.class);
		});
	}

	@Test
	@DisplayName("R5 test는 설정 없이 가짜 발송기(fake)지만 로컬 우편함 빈은 없다")
	void testProfileHasNoOutbox() {
		runner("test").run(context -> {
			assertThat(context).doesNotHaveBean(LocalMailOutboxController.class);
			assertThat(context.getBean(AuthMailSender.class)).isInstanceOf(FakeAuthMailSender.class);
		});
	}

	private static ApplicationContextRunner runner(String profile) {
		return new ApplicationContextRunner()
			.withInitializer(context -> {
				ConfigurableEnvironment environment = context.getEnvironment();
				environment.setActiveProfiles(profile);
				addYaml(environment, "application.yaml");
				addYaml(environment, "application-" + profile + ".yaml");
			})
			.withUserConfiguration(MailProperties.class, AuthMailConfig.class, LocalMailOutboxController.class);
	}

	/** 뒤 문서가 앞 문서를, 프로필 파일이 기본 파일을 덮도록 앞에 넣는다 (Spring Boot 순서와 같다) */
	private static void addYaml(ConfigurableEnvironment environment, String name) {
		try {
			List<PropertySource<?>> documents = new YamlPropertySourceLoader().load(name, new ClassPathResource(name));
			for (PropertySource<?> document : documents) {
				environment.getPropertySources().addFirst(document);
			}
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}
}
