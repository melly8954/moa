package com.moa.api.application.v1.actionhistory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.actionhistory.query.AdminActionHistoryQuery;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.service.actionhistory.AdminActionHistoryService;

import lombok.RequiredArgsConstructor;

/** 관리자 작업 이력 조회 (specs/023-admin-action-history US3). 보기만 한다 */
@Component
@RequiredArgsConstructor
public class AdminActionHistoryApplication {

	private final AdminActionHistoryService adminActionHistoryService;

	@Transactional(readOnly = true)
	public Page<AdminActionHistoryDto> getPage(AdminActionHistoryQuery query, Pageable pageable) {
		return adminActionHistoryService.getPage(query.toFilter(), pageable);
	}
}
