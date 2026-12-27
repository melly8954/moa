package com.moa.api.dto.historyexport;

/**
 * 내려받을 수 있는 이력 (specs/026-history-export FR-001). 파일 이름 앞부분은 목록 경로 끝과 같다(research R6).
 */
public enum ExportHistory {

	/** 관리자 작업 이력 (023) */
	ACTION_HISTORY("action-histories"),
	/** 접속 이력 (005) */
	LOGIN_HISTORY("login-histories"),
	/** 파기 이력 (013) */
	PURGE_LOG("purge-logs");

	private final String fileNamePrefix;

	ExportHistory(String fileNamePrefix) {
		this.fileNamePrefix = fileNamePrefix;
	}

	public String fileNamePrefix() {
		return fileNamePrefix;
	}
}
