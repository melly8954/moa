package com.moa.api.service.actionhistory;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionHistoryFilter;
import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.entity.actionhistory.AdminActionHistory;
import com.moa.api.repository.reader.actionhistory.AdminActionHistoryReader;
import com.moa.api.repository.writer.actionhistory.AdminActionHistoryWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 작업 이력 (specs/023-admin-action-history). 기록은 각 작업의 Application이 같은 트랜잭션에서 부른다 (FR-002).
 * 저장이 실패하면 그 예외가 그대로 올라가 작업도 되돌아간다.
 */
@Service
@RequiredArgsConstructor
public class AdminActionHistoryService {

	private final AdminActionHistoryReader adminActionHistoryReader;
	private final AdminActionHistoryWriter adminActionHistoryWriter;

	/** 성공한 제재 작업 한 건, 대상 계정 하나를 남긴다 (FR-001·FR-005) */
	public void record(AdminActionRecord record) {
		adminActionHistoryWriter.save(new AdminActionHistory(record));
	}

	/**
	 * 조건은 모두 선택이고 함께 주면 AND다. 최신순.
	 *
	 * @throws ServiceException from이 to보다 늦으면 V001
	 */
	public Page<AdminActionHistoryDto> getPage(AdminActionHistoryFilter filter, Pageable pageable) {
		if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, "시작일(from)이 종료일(to)보다 늦습니다.");
		}
		return adminActionHistoryReader.findPage(filter, pageable).map(AdminActionHistoryDto::from);
	}

	/** 보관 기간이 지난 기록을 지운다. 지운 수 (FR-012) */
	public int deleteOlderThan(int retentionDays) {
		return adminActionHistoryWriter.deleteCreatedBefore(LocalDateTime.now().minusDays(retentionDays));
	}

	/** 파기되는 계정의 아이디·닉네임#태그·사유를 지운다. 값을 지운 행 수 (FR-013) */
	public int eraseAccount(Long userId) {
		return adminActionHistoryWriter.eraseAccount(userId, LocalDateTime.now());
	}
}
