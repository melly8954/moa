package com.moa.api.repository.reader.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.moa.api.entity.user.UserProfile;
import com.moa.api.repository.jpa.user.UserProfileRepository;

import lombok.RequiredArgsConstructor;

/**
 * 프로필 조회 (specs/009-mypage research R4, specs/010-social-login research R14).
 */
@Component
@RequiredArgsConstructor
public class UserProfileReader {

	private final UserProfileRepository repository;

	public Optional<UserProfile> find(Long userId) {
		return repository.findById(userId);
	}

	/** moa 015: 여러 회원의 프로필 (숏폼 피드의 올린 사람 아바타) */
	public List<UserProfile> findAll(Collection<Long> userIds) {
		return userIds.isEmpty() ? List.of() : repository.findAllById(userIds);
	}

	/** moa 009: 고치기 전에 행을 잠가 읽는다 (SELECT … FOR UPDATE). 트랜잭션 안에서 부른다 */
	public Optional<UserProfile> findForUpdate(Long userId) {
		return repository.findForUpdate(userId);
	}

	/** 이 닉네임 키에서 쓰이는 태그 */
	public Set<String> findUsedTags(String nicknameKey) {
		return Set.copyOf(repository.findTagsByNicknameKey(nicknameKey));
	}
}
