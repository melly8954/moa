package com.moa.api.dto.guild;

/** 가입 신청 상태 (specs/024-guild data-model.md) */
public enum GuildRequestStatus {
	PENDING,
	APPROVED,
	REJECTED,
	CANCELLED
}
