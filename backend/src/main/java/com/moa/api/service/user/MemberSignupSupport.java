package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.moa.api.dto.user.TermsAgreementDto;
import com.moa.api.entity.user.UserProfile;
import com.moa.api.entity.user.UserTermsAgreement;
import com.moa.api.repository.writer.user.UserProfileWriter;
import com.moa.api.repository.writer.user.UserTermsAgreementWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.terms.TermsProperties;
import com.moa.common.terms.TermsType;

import lombok.RequiredArgsConstructor;

/**
 * 두 가입(소셜 010, 아이디·비밀번호 019)이 함께 쓰는 약관·프로필 처리 (specs/019-basic-signup research R9).
 * 010 SocialAccountService에서 옮겼다. 동작은 010 그대로다.
 */
@Component
@RequiredArgsConstructor
public class MemberSignupSupport {

	private final UserProfileWriter userProfileWriter;
	private final UserTermsAgreementWriter userTermsAgreementWriter;
	private final NicknameTags nicknameTags;
	private final TermsProperties termsProperties;

	/**
	 * 필수 약관 두 종류가 모두 있고 현재 버전과 같아야 한다 (010 FR-013, research R11).
	 *
	 * @throws ServiceException 아니면 A017
	 */
	public Map<TermsType, String> requireCurrentTerms(List<TermsAgreementDto> agreements) {
		Map<TermsType, String> agreed = new EnumMap<>(TermsType.class);
		if (agreements != null) {
			for (TermsAgreementDto agreement : agreements) {
				parseType(agreement.type()).ifPresent(type -> agreed.put(type, agreement.version()));
			}
		}
		for (TermsType type : TermsType.values()) {
			if (!termsProperties.versionOf(type).equals(agreed.get(type))) {
				throw new ServiceException(ErrorCode.TERMS_NOT_AGREED);
			}
		}
		return agreed;
	}

	/**
	 * 프로필(닉네임 키·태그)을 만든다. 태그 유일 제약 위반은 그대로 던져 부르는 쪽이 새 트랜잭션으로 다시 하게 한다.
	 *
	 * @param lastAttempt 태그 충돌 때 다시 하지 않을 마지막 시도인지. 그때도 걸리면 B201
	 */
	public void saveProfile(Long userId, String nickname, boolean lastAttempt) {
		String key = NicknamePolicy.key(nickname);
		try {
			userProfileWriter.save(new UserProfile(userId, key, nicknameTags.assign(key)));
		} catch (DataIntegrityViolationException ex) {
			if (lastAttempt && NicknameTags.isTagConflict(ex)) {
				throw new ServiceException(ErrorCode.NICKNAME_TAGS_EXHAUSTED);
			}
			throw ex;
		}
	}

	/** 동의 기록 (동의 시각, 버전) */
	public void saveAgreements(Long userId, Map<TermsType, String> agreed, LocalDateTime now) {
		userTermsAgreementWriter.saveAll(agreed.entrySet().stream()
			.map(entry -> new UserTermsAgreement(userId, entry.getKey(), entry.getValue(), now))
			.toList());
	}

	private static Optional<TermsType> parseType(String value) {
		for (TermsType type : TermsType.values()) {
			if (type.name().equals(value)) {
				return Optional.of(type);
			}
		}
		return Optional.empty();
	}
}
