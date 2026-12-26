package com.moa.api.repository.reader.auth;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.moa.api.entity.auth.LoginFailure;
import com.moa.api.repository.jpa.auth.LoginFailureRepository;

import lombok.RequiredArgsConstructor;

/**
 * 로그인 실패 기록 조회 (specs/019-basic-signup FR-026). 관리자 화면의 잠금 상태를 읽는다. 행을 잠그지 않는다.
 */
@Component
@RequiredArgsConstructor
public class LoginFailureReader {

	private final LoginFailureRepository repository;

	/** @param loginKey LoginFailureService.keyOf로 만든 값 */
	public Optional<LoginFailure> findByLoginKey(String loginKey) {
		return repository.findByLoginKey(loginKey);
	}
}
