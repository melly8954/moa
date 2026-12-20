package com.moa.api.repository.reader.user;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserSocialAccount;
import com.moa.api.repository.jpa.user.UserSocialAccountRepository;
import com.moa.common.security.oauth.SocialProvider;

import lombok.RequiredArgsConstructor;

/**
 * 외부 계정 연결 조회 (specs/010-social-login).
 */
@Component
@RequiredArgsConstructor
public class UserSocialAccountReader {

	private final UserSocialAccountRepository repository;

	public Optional<UserSocialAccount> findByProviderAndSubject(SocialProvider provider, String subject) {
		return repository.findByProviderAndSubject(provider, subject);
	}

	/** 소셜 계정이 하나라도 연결된 회원인지 (FR-007) */
	public boolean existsByUserId(Long userId) {
		return repository.existsByUserId(userId);
	}

	/**
	 * moa: 회원마다 연결된 제공자 ({@link SocialProvider} 순서). 연결이 없는 회원은 빠진다. 한 번에 읽는다
	 * (specs/002-admin-users research R17)
	 */
	public Map<Long, List<SocialProvider>> providersOf(Collection<Long> userIds) {
		if (userIds.isEmpty()) {
			return Map.of();
		}
		return repository.findAllByUserIdIn(userIds).stream()
			.sorted(Comparator.comparing(UserSocialAccount::getProvider))
			.collect(Collectors.groupingBy(UserSocialAccount::getUserId,
				Collectors.mapping(UserSocialAccount::getProvider, Collectors.toList())));
	}

	/**
	 * 이 이메일(정규화한 값)을 쓰는 연결이 있는지 (FR-014). moa 022: 확인된 이메일의 연결만 센다. 계정 관리 탭으로 연결한
	 * 네이버의 확인되지 않은 이메일은 남의 가입·연결을 막지 않는다 (specs/022-naver-login FR-010)
	 */
	public boolean existsByEmail(String email) {
		return repository.existsByEmailAndEmailVerifiedTrue(email);
	}

	/**
	 * moa 018 US5: 먼저 연결한 소셜 계정의 이메일 (관리자 삭제·복구 알림 주소, specs/018-member-withdrawal research R15).
	 * moa 022: 확인된 이메일만. 확인되지 않은 네이버 연락처 이메일로는 계정 알림을 보내지 않는다 (specs/022-naver-login FR-010)
	 */
	public Optional<String> findEarliestEmail(Long userId) {
		return repository.findFirstByUserIdAndEmailIsNotNullAndEmailVerifiedTrueOrderByCreatedAtAscIdAsc(userId)
			.map(UserSocialAccount::getEmail);
	}

	/** moa 010 US5: 이 회원의 연결, 먼저 연결한 순서 (specs/010-social-login FR-006) */
	public List<UserSocialAccount> findAllByUserId(Long userId) {
		return repository.findAllByUserIdOrderByCreatedAtAscIdAsc(userId);
	}

	/** moa 010 US5: 이 회원의 이 제공자 연결 */
	public Optional<UserSocialAccount> findByUserIdAndProvider(Long userId, SocialProvider provider) {
		return repository.findByUserIdAndProvider(userId, provider);
	}
}
