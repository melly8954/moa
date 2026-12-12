package com.moa.api.repository.writer.user;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserSuspension;
import com.moa.api.entity.user.UserSuspensionHistory;
import com.moa.api.repository.jpa.user.UserSuspensionHistoryRepository;
import com.moa.api.repository.jpa.user.UserSuspensionRepository;

import lombok.RequiredArgsConstructor;

/** 회원 정지 저장 (specs/021-member-suspension research R1) */
@Component
@RequiredArgsConstructor
public class UserSuspensionWriter {

	private final UserSuspensionRepository suspensionRepository;
	private final UserSuspensionHistoryRepository historyRepository;

	/** 이력을 먼저 저장해 ID를 얻는다 (지금 정지 행이 이력 ID를 가진다) */
	public UserSuspensionHistory saveHistory(UserSuspensionHistory history) {
		return historyRepository.saveAndFlush(history);
	}

	public UserSuspension save(UserSuspension suspension) {
		return suspensionRepository.save(suspension);
	}

	/** 관리자 해제: 지금 정지 행을 지운다 (이력은 남는다) */
	public void delete(UserSuspension suspension) {
		suspensionRepository.delete(suspension);
	}
}
