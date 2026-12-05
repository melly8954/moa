package com.moa.api.repository.writer.user;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserSocialAccount;
import com.moa.api.repository.jpa.user.UserSocialAccountRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserSocialAccountWriter {

	private final UserSocialAccountRepository repository;

	/** 유일 제약((provider, subject), (user_id, provider)) 위반을 바로 알도록 flush한다 */
	public UserSocialAccount save(UserSocialAccount account) {
		return repository.saveAndFlush(account);
	}

	/** moa 010 US5: 회원이 연결을 해제한다. 행을 바로 지운다 (파기 이력 없음, specs/010-social-login 결정 D5) */
	public void delete(UserSocialAccount account) {
		repository.delete(account);
		repository.flush();
	}
}
