package com.moa.api.application.v1.shortform;

import java.util.concurrent.Executor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 숏폼 압축 실행기 (specs/015-game-shortform research R2). 압축은 CPU를 많이 써서 스레드를 2개로 묶는다.
 * 대기열이 차면 그 숏폼은 처리 중으로 남고, 정리기가 시간이 지나면 실패로 바꾼다.
 */
@Configuration
public class ShortformExecutorConfig {

	public static final String EXECUTOR = "shortformExecutor";

	@Bean(EXECUTOR)
	public Executor shortformExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setThreadNamePrefix("shortform-");
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(2);
		executor.setQueueCapacity(20);
		executor.setWaitForTasksToCompleteOnShutdown(false);
		executor.initialize();
		return executor;
	}
}
