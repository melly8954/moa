package com.moa.api.repository.writer.actionhistory;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.entity.actionhistory.AdminActionHistory;
import com.moa.api.repository.jpa.actionhistory.AdminActionHistoryRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AdminActionHistoryWriter {

	private final AdminActionHistoryRepository adminActionHistoryRepository;

	public AdminActionHistory save(AdminActionHistory history) {
		return adminActionHistoryRepository.save(history);
	}

	/** 이 시각보다 먼저 남긴 기록을 지운다. 지운 수 */
	public int deleteCreatedBefore(LocalDateTime cutoff) {
		return adminActionHistoryRepository.deleteCreatedBefore(cutoff);
	}

	/**
	 * 이 계정이 대상·작업자인 기록에서 그 사람의 값을 지운다 (specs/023-admin-action-history FR-013).
	 *
	 * @return 값을 지운 행 수 (대상 행 + 작업자 행. 자기 자신에게 한 작업은 없으므로 겹치지 않는다)
	 */
	public int eraseAccount(Long userId, LocalDateTime now) {
		return adminActionHistoryRepository.eraseTarget(userId, now)
			+ adminActionHistoryRepository.eraseActor(userId, now);
	}

	/**
	 * moa 026: 위에 더해, 이력 내려받기 기록의 검색 조건에 든 그 계정의 아이디를 "(파기된 계정)"으로 바꾼다
	 * (023 FR-013, specs/026-history-export research R10). 계정 번호 조건은 남긴다.
	 *
	 * @return 값을 지우거나 바꾼 행 수 (한 행의 여러 칸이 바뀌면 칸마다 센다)
	 */
	public int eraseAccount(Long userId, String loginId, LocalDateTime now) {
		String replacement = ExportConditions.PURGED_LOGIN_ID;
		return eraseAccount(userId, now)
			+ adminActionHistoryRepository.eraseExportActorLoginId(loginId, replacement, now)
			+ adminActionHistoryRepository.eraseExportTargetLoginId(loginId, replacement, now)
			+ adminActionHistoryRepository.eraseExportLoginId(loginId, replacement, now);
	}
}
