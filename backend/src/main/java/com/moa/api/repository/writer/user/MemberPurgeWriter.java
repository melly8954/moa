package com.moa.api.repository.writer.user;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import com.moa.api.repository.jpa.user.MemberPurgeRepository;

import lombok.RequiredArgsConstructor;

/** 회원 도메인의 개인정보 파기 (specs/018-member-withdrawal data-model "파기할 때") */
@Component
@RequiredArgsConstructor
public class MemberPurgeWriter {

	private final MemberPurgeRepository memberPurgeRepository;

	/** 회원만 쓰는 행: 프로필 시간대·게임 정보·프로필·소셜 연결·약관 동의·정지(moa 021) (자식부터) */
	public void deleteOwnedRows(Long userId) {
		memberPurgeRepository.deletePlayTimes(userId);
		memberPurgeRepository.deleteGameProfiles(userId);
		memberPurgeRepository.deleteProfile(userId);
		memberPurgeRepository.deleteSocialAccounts(userId);
		memberPurgeRepository.deleteTermsAgreements(userId);
		// moa 021: 정지와 정지 이력 (specs/021-member-suspension data-model "파기할 때")
		memberPurgeRepository.deleteSuspension(userId);
		memberPurgeRepository.deleteSuspensionHistory(userId);
	}

	/**
	 * moa 019 FR-022: 회원 이메일·이메일 점유·인증 코드 행 (019 tasks T042). 점유를 지우면 그 이메일로 다시 가입·연결할 수 있다
	 *
	 * @param emailHashes 그 회원 이메일들의 인증 코드 해시 (EmailHasher). 비어도 된다
	 */
	public void deleteEmailRows(Long userId, List<String> emailHashes) {
		memberPurgeRepository.deleteEmailVerificationsOf(userId);
		if (!emailHashes.isEmpty()) {
			memberPurgeRepository.deleteEmailVerificationsByHash(emailHashes);
		}
		memberPurgeRepository.deleteEmailClaims(userId);
		memberPurgeRepository.deleteUserEmail(userId);
	}

	/** 회원 행의 개인정보 열을 덮는다 */
	public void erase(Long userId, String name, LocalDateTime now, Long systemId) {
		memberPurgeRepository.erase(userId, name, now, systemId);
	}
}
