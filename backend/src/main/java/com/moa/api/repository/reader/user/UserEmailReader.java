package com.moa.api.repository.reader.user;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.jpa.user.UserEmailRepository;

import lombok.RequiredArgsConstructor;

/**
 * 회원 이메일 조회 (specs/019-basic-signup).
 */
@Component
@RequiredArgsConstructor
public class UserEmailReader {

	private final UserEmailRepository repository;

	/** @param email EmailNormalizer로 정규화한 값 */
	public Optional<UserEmail> findByEmail(String email) {
		return repository.findByEmail(email);
	}

	public Optional<UserEmail> findByUserId(Long userId) {
		return repository.findById(userId);
	}
}
