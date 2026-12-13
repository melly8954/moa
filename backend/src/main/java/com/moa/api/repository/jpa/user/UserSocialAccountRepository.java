package com.moa.api.repository.jpa.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.entity.user.UserSocialAccount;
import com.moa.common.security.oauth.SocialProvider;

public interface UserSocialAccountRepository extends JpaRepository<UserSocialAccount, Long> {

	Optional<UserSocialAccount> findByProviderAndSubject(SocialProvider provider, String subject);

	boolean existsByUserId(Long userId);

	List<UserSocialAccount> findAllByUserIdIn(Collection<Long> userIds);

	/** moa 022: 확인된 이메일의 연결만 본다 (specs/022-naver-login FR-010) */
	boolean existsByEmailAndEmailVerifiedTrue(String email);

	/** moa 010 US5: 이 회원의 연결 (먼저 연결한 순서, 계정 관리 탭) */
	List<UserSocialAccount> findAllByUserIdOrderByCreatedAtAscIdAsc(Long userId);

	/** moa 010 US5: 이 회원의 이 제공자 연결 (제공자마다 하나) */
	Optional<UserSocialAccount> findByUserIdAndProvider(Long userId, SocialProvider provider);

	/** moa 018 US5: 이 회원이 먼저 연결한 소셜 계정 (알림 메일 주소, research R15) */
	Optional<UserSocialAccount> findFirstByUserIdAndEmailIsNotNullAndEmailVerifiedTrueOrderByCreatedAtAscIdAsc(
		Long userId);
}
