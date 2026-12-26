package com.moa.api.repository.reader.user;

import static com.moa.api.entity.user.QUser.user;
import static com.moa.api.entity.user.QUserSuspension.userSuspension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.user.PurgePendingFilter;
import com.moa.api.entity.user.User;
import com.moa.api.repository.jpa.user.UserRepository;
import com.moa.common.security.Role;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/**
 * 사용자 관리 조회 (선택 헬퍼 user-admin). 지운 사용자와 시스템 계정은 빠진다.
 */
@Component
@RequiredArgsConstructor
public class UserAdminReader {

	private final JPAQueryFactory queryFactory;
	private final UserRepository userRepository;

	/**
	 * 최신순 (created_at desc, id desc). 조건은 모두 선택이다.
	 *
	 * @param keyword 아이디나 이름에 들어 있는 글자
	 */
	/** moa 021: suspended면 지금 정지 중인 계정만 (정지 행이 있고 영구이거나 끝 시각이 지금보다 뒤, specs/021-member-suspension R8) */
	public Page<User> findPage(Long systemActorId, String keyword, Role role, Boolean locked, boolean suspended,
		LocalDateTime now, Pageable pageable) {
		BooleanBuilder where = new BooleanBuilder(user.id.ne(systemActorId));
		if (keyword != null && !keyword.isBlank()) {
			String trimmed = keyword.trim();
			where.and(user.loginId.contains(trimmed).or(user.name.contains(trimmed)));
		}
		if (role != null) {
			where.and(user.role.eq(role));
		}
		if (locked != null) {
			where.and(locked ? user.lockedAt.isNotNull() : user.lockedAt.isNull());
		}
		if (suspended) {
			where.and(JPAExpressions.selectOne().from(userSuspension)
				.where(userSuspension.userId.eq(user.id)
					.and(userSuspension.endsAt.isNull().or(userSuspension.endsAt.gt(now))))
				.exists());
		}
		List<User> content = queryFactory.selectFrom(user)
			.where(where)
			.orderBy(user.createdAt.desc(), user.id.desc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();
		Long total = queryFactory.select(user.count()).from(user).where(where).fetchOne();
		return new PageImpl<>(content, pageable, total == null ? 0 : total);
	}

	/** moa 018 US6: 파기 예정 계정(탈퇴 예정, 관리자가 지움, 파기 전). 요청 시각 최신 순 (FR-031, 2026-12-27) */
	public Page<User> findPurgePendingPage(Long systemActorId, String keyword, Role role,
		@Nullable PurgePendingFilter pending, Pageable pageable) {
		String trimmed = keyword == null || keyword.isBlank() ? null : keyword.trim();
		return userRepository.findPurgePending(systemActorId, trimmed, role == null ? null : role.name(),
			pending == null ? null : pending.name(), pageable);
	}

	/** moa 018 US5: 복구 전에 지운 행을 잠근다 */
	public Optional<User> findDeletedForUpdate(Long id) {
		return userRepository.findAdminDeletedForUpdate(id);
	}

	public boolean existsLoginId(String loginId) {
		return userRepository.findByLoginId(loginId).isPresent();
	}
}
