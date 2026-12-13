package com.moa.api.application.v1.actionhistory;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.actionhistory.query.AdminActionHistoryQuery;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.service.actionhistory.AdminActionHistoryService;
import com.moa.common.purgelog.PersonalDataPurgedEvent;
import com.moa.common.purgelog.PurgeTarget;

import lombok.RequiredArgsConstructor;

/** 관리자 작업 이력 조회(US3)와 보관 기간 정리(US5) (specs/023-admin-action-history). 화면은 보기만 한다 */
@Component
@RequiredArgsConstructor
public class AdminActionHistoryApplication {

	private final AdminActionHistoryService adminActionHistoryService;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional(readOnly = true)
	public Page<AdminActionHistoryDto> getPage(AdminActionHistoryQuery query, Pageable pageable) {
		return adminActionHistoryService.getPage(query.toFilter(), pageable);
	}

	/** 보관 기간이 지난 작업 이력을 지운다 (정리기가 부른다). 같은 트랜잭션에서 파기 이력을 남긴다 (FR-012, specs/013-purge-log) */
	@Transactional
	public int deleteExpired(int retentionDays) {
		int deleted = adminActionHistoryService.deleteOlderThan(retentionDays);
		eventPublisher.publishEvent(PersonalDataPurgedEvent.byScheduler(PurgeTarget.ADMIN_ACTION_HISTORY, deleted));
		return deleted;
	}
}
