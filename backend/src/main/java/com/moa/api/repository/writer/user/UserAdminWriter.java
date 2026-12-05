package com.moa.api.repository.writer.user;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.User;
import com.moa.api.repository.jpa.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserAdminWriter {

	private final UserRepository userRepository;

	public User save(User user) {
		return userRepository.save(user);
	}

	/** moa 018 US5: 지운 칸(시각·한 사람·사유)을 비운다. 같은 아이디의 계정이 있으면 유일 위반이다 */
	public void restoreDeleted(Long id, LocalDateTime now, Long actorId) {
		userRepository.restoreDeleted(id, now, actorId);
	}
}
