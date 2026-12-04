package com.moa.api.repository.writer.user;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.jpa.user.UserEmailRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserEmailWriter {

	private final UserEmailRepository repository;

	/** 유일 제약(uk_user_email_email) 위반을 바로 알도록 flush한다 */
	public UserEmail save(UserEmail email) {
		return repository.saveAndFlush(email);
	}
}
