package com.moa.common.logging;

import com.moa.common.guard.GuardContext;
import com.moa.common.guard.GuardRule;

/**
 * dev·prod는 서버 로그를 파일로 남긴다 (2026-12-14 팀 결정, docs/privacy.md "로그 파일"). 위치를 빈 값으로 주면 파일이 생기지 않으므로
 * 시작을 막는다. 위치는 LOG_PATH(폴더, 기본 ./logs)이고, 키트의 LOG_FILE(파일 경로)을 주면 그 파일이 우선한다.
 */
public class LogFileGuardRule implements GuardRule {

	@Override
	public void check(GuardContext context) {
		if (context.property("logging.file.name").isEmpty() && context.property("logging.file.path").isEmpty()) {
			context.fail("로그 파일 위치가 비었습니다. LOG_PATH에 폴더를 주거나 줄을 지웁니다 (기본 ./logs)");
		}
	}
}
