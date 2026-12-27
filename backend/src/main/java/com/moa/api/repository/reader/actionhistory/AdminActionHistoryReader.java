package com.moa.api.repository.reader.actionhistory;

import static com.moa.api.entity.actionhistory.QAdminActionHistory.adminActionHistory;

import java.time.LocalDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.actionhistory.AdminActionHistoryFilter;
import com.moa.api.entity.actionhistory.AdminActionHistory;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/**
 * 작업 이력 조회 (specs/023-admin-action-history FR-011). 조건은 모두 선택이다.
 * 인덱스 created_at, (action_type|actor_login_id|target_login_id|target_user_id, created_at)을 탄다.
 */
@Component
@RequiredArgsConstructor
public class AdminActionHistoryReader {

	private final JPAQueryFactory queryFactory;

	/** 최신순 (created_at desc, id desc) */
	public Page<AdminActionHistory> findPage(AdminActionHistoryFilter filter, Pageable pageable) {
		BooleanBuilder where = where(filter);
		List<AdminActionHistory> content = queryFactory.selectFrom(adminActionHistory)
			.where(where)
			.orderBy(adminActionHistory.createdAt.desc(), adminActionHistory.id.desc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();
		Long total = queryFactory.select(adminActionHistory.count()).from(adminActionHistory).where(where).fetchOne();
		return new PageImpl<>(content, pageable, total == null ? 0 : total);
	}

	/**
	 * 내려받기용 덩어리 (specs/026-history-export research R2). 목록과 같은 조건·순서에 upTo 이전 것만, 앞 덩어리 마지막 줄 다음부터 limit줄.
	 *
	 * @param upTo 내려받기를 시작한 시각 (이때까지 남은 기록만)
	 * @param cursorCreatedAt 앞 덩어리 마지막 줄의 시각. 첫 덩어리면 null
	 * @param cursorId 앞 덩어리 마지막 줄의 ID. 첫 덩어리면 null
	 */
	public List<AdminActionHistory> findChunk(AdminActionHistoryFilter filter, LocalDateTime upTo,
		@Nullable LocalDateTime cursorCreatedAt, @Nullable Long cursorId, int limit) {
		BooleanBuilder where = where(filter);
		where.and(adminActionHistory.createdAt.loe(upTo));
		if (cursorCreatedAt != null && cursorId != null) {
			where.and(adminActionHistory.createdAt.lt(cursorCreatedAt)
				.or(adminActionHistory.createdAt.eq(cursorCreatedAt).and(adminActionHistory.id.lt(cursorId))));
		}
		return queryFactory.selectFrom(adminActionHistory)
			.where(where)
			.orderBy(adminActionHistory.createdAt.desc(), adminActionHistory.id.desc())
			.limit(limit)
			.fetch();
	}

	private static BooleanBuilder where(AdminActionHistoryFilter filter) {
		BooleanBuilder where = new BooleanBuilder();
		if (filter.from() != null) {
			where.and(adminActionHistory.createdAt.goe(filter.from().atStartOfDay()));
		}
		if (filter.to() != null) {
			where.and(adminActionHistory.createdAt.lt(filter.to().plusDays(1).atStartOfDay()));
		}
		if (filter.actionType() != null) {
			where.and(adminActionHistory.actionType.eq(filter.actionType()));
		}
		if (filter.actorLoginId() != null) {
			where.and(adminActionHistory.actorLoginId.eq(filter.actorLoginId()));
		}
		if (filter.targetLoginId() != null) {
			where.and(adminActionHistory.targetLoginId.eq(filter.targetLoginId()));
		}
		if (filter.targetUserId() != null) {
			where.and(adminActionHistory.targetUserId.eq(filter.targetUserId()));
		}
		return where;
	}
}
