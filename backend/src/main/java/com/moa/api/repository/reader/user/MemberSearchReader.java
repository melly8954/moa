package com.moa.api.repository.reader.user;

import static com.moa.api.entity.user.QUser.user;
import static com.moa.api.entity.user.QUserProfile.userProfile;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.user.DefaultAvatar;
import com.moa.api.dto.user.MemberSearchItem;
import com.moa.common.security.Role;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/**
 * 회원 찾기 (specs/008-party FR-033, research.md R16). 닉네임 앞부분으로 찾는다. 탈퇴한 회원은 User의 기본 조회 조건으로 빠진다.
 */
@Component
@RequiredArgsConstructor
public class MemberSearchReader {

	private final JPAQueryFactory queryFactory;

	/**
	 * @param nicknameKey 정규화해 소문자로 바꾼 닉네임 앞부분 (NicknamePolicy.key)
	 * @param excludeIds 빼는 회원 (나, 시스템 계정)
	 */
	public Page<MemberSearchItem> search(String nicknameKey, List<Long> excludeIds, Pageable pageable) {
		BooleanExpression where = user.role.eq(Role.USER)
			.and(user.id.notIn(excludeIds))
			.and(user.name.lower().startsWith(nicknameKey));
		List<Tuple> rows = queryFactory.select(user.id, user.name, userProfile.nicknameTag, userProfile.avatarKey)
			.from(user)
			.leftJoin(userProfile).on(userProfile.userId.eq(user.id))
			.where(where)
			.orderBy(user.name.asc(), userProfile.nicknameTag.asc(), user.id.asc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();
		Long total = queryFactory.select(user.count()).from(user).where(where).fetchOne();
		List<MemberSearchItem> items = rows.stream()
			.map(row -> new MemberSearchItem(row.get(user.id), row.get(user.name), row.get(userProfile.nicknameTag),
				row.get(userProfile.avatarKey) == null ? DefaultAvatar.DEFAULT.key() : row.get(userProfile.avatarKey)))
			.toList();
		return new PageImpl<>(items, pageable, total == null ? 0 : total);
	}
}
