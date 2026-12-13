package com.moa.api.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.test.util.ReflectionTestUtils;

import com.moa.api.application.v1.actionhistory.AdminActionHistoryApplication;

/** 관리자 작업 이력 정리기의 설정 (specs/023-admin-action-history FR-012, research R6). US5-AC1 보조 */
class AdminActionHistoryCleanerTest {

	@Test
	@DisplayName("US5-AC1 정리기는 기본 365일 보관, 서버 시간대와 상관없이 Asia/Seoul 04:55에 돈다")
	void defaults() throws NoSuchMethodException, NoSuchFieldException {
		Method method = AdminActionHistoryCleaner.class.getMethod("deleteExpired");
		Scheduled scheduled = method.getAnnotation(Scheduled.class);
		Field field = AdminActionHistoryCleaner.class.getDeclaredField("retentionDays");

		assertThat(scheduled.cron()).isEqualTo("${app.admin-action-history.cleanup-cron:0 55 4 * * *}");
		assertThat(scheduled.zone()).isEqualTo("${app.admin-action-history.cleanup-zone:Asia/Seoul}");
		assertThat(field.getAnnotation(Value.class).value())
			.isEqualTo("${app.admin-action-history.retention-days:365}");
	}

	@Test
	@DisplayName("US5-AC1 정리기는 설정한 보관 일수를 Application에 넘긴다")
	void passesRetentionDays() {
		AdminActionHistoryApplication application = mock(AdminActionHistoryApplication.class);
		when(application.deleteExpired(365)).thenReturn(2);
		AdminActionHistoryCleaner cleaner = new AdminActionHistoryCleaner(application);
		ReflectionTestUtils.setField(cleaner, "retentionDays", 365);

		cleaner.deleteExpired();

		verify(application).deleteExpired(365);
	}
}
