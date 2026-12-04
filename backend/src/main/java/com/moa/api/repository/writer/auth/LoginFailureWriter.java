package com.moa.api.repository.writer.auth;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.entity.auth.LoginFailure;
import com.moa.api.repository.jpa.auth.LoginFailureRepository;

import lombok.RequiredArgsConstructor;

/**
 * 로그인 실패 기록 쓰기 (specs/019-basic-signup research R6). 트랜잭션 안에서 부른다.
 */
@Component
@RequiredArgsConstructor
public class LoginFailureWriter {

	private final LoginFailureRepository repository;

	/** 행이 없으면 만들고 잠근다. 같은 아이디의 동시 시도는 여기서 차례를 기다린다 */
	public LoginFailure lock(String loginKey, LocalDateTime now) {
		repository.ensure(loginKey, now);
		return repository.findForUpdate(loginKey).orElseThrow();
	}

	public void write(String loginKey, int count, LocalDateTime now, LocalDateTime lockedUntil) {
		repository.write(loginKey, count, now, lockedUntil);
	}

	public void delete(String loginKey) {
		repository.deleteByLoginKey(loginKey);
	}

	public int deleteLastFailedBefore(LocalDateTime before) {
		return repository.deleteLastFailedBefore(before);
	}
}
