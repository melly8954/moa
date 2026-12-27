package com.moa.api.repository.reader.shortform;

import static com.moa.api.entity.shortform.QShortform.shortform;
import static com.moa.api.entity.shortform.QShortformLike.shortformLike;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.moa.api.dto.shortform.ShortformStatus;
import com.moa.api.entity.shortform.Shortform;
import com.moa.api.entity.shortform.ShortformDailyUpload;
import com.moa.api.entity.shortform.ShortformLike;
import com.moa.api.repository.jpa.shortform.ShortformDailyUploadRepository;
import com.moa.api.repository.jpa.shortform.ShortformLikeRepository;
import com.moa.api.repository.jpa.shortform.ShortformRepository;
import com.moa.api.repository.jpa.shortform.ShortformViewRepository;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/**
 * 숏폼 조회 (specs/015-game-shortform). 공개 목록에서는 탈퇴한 회원(tb_user.withdrawn_at)의 숏폼을 뺀다 (FR-015).
 */
@Component
@RequiredArgsConstructor
public class ShortformReader {

	private final JPAQueryFactory queryFactory;
	private final ShortformRepository shortformRepository;
	private final ShortformLikeRepository likeRepository;
	private final ShortformViewRepository viewRepository;
	private final ShortformDailyUploadRepository dailyUploadRepository;

	public Optional<Shortform> find(Long id) {
		return shortformRepository.findById(id);
	}

	public Optional<Shortform> findForUpdate(Long id) {
		return shortformRepository.findForUpdateById(id);
	}

	/** 올린 회원이 탈퇴했는지 (탈퇴하면 숏폼을 숨긴다, FR-015) */
	public boolean isUploaderWithdrawn(Long userId) {
		return shortformRepository.countWithdrawnUser(userId) > 0;
	}

	/**
	 * 최신 목록 (FR-011, FR-017). 공개 숏폼을 ID 내림차순으로, before보다 작은 ID만.
	 *
	 * @param before 이 ID보다 앞(오래된) 것만. 없으면 맨 처음부터
	 * @param limit 가져올 수 (다음 묶음이 있는지 보려고 부르는 쪽이 하나 더 달라고 한다)
	 */
	public List<Shortform> findLatest(String gameCode, String positionCode, Long before, int limit) {
		BooleanBuilder where = publicWhere(gameCode, positionCode);
		if (before != null) {
			where.and(shortform.id.lt(before));
		}
		return queryFactory.selectFrom(shortform).where(where).orderBy(shortform.id.desc()).limit(limit).fetch();
	}

	/**
	 * 인기 목록 (FR-011). 지난 7일에 받은 좋아요가 많은 순, 같으면 최근 순.
	 *
	 * @param since 좋아요를 세기 시작할 시각 (지금 - 7일)
	 */
	public List<Shortform> findPopular(String gameCode, String positionCode, LocalDateTime since, int offset,
		int limit) {
		NumberExpression<Long> recentLikes = Expressions.numberTemplate(Long.class, "({0})",
			JPAExpressions.select(shortformLike.count()).from(shortformLike)
				.where(shortformLike.shortformId.eq(shortform.id), shortformLike.createdAt.goe(since)));
		return queryFactory.selectFrom(shortform).where(publicWhere(gameCode, positionCode))
			.orderBy(recentLikes.desc(), shortform.id.desc()).offset(offset).limit(limit).fetch();
	}

	/** 내 숏폼 (US5-AC1). 모든 상태, 최근 순 */
	public List<Shortform> findMine(Long userId, Long before, int limit) {
		BooleanBuilder where = new BooleanBuilder(shortform.userId.eq(userId));
		if (before != null) {
			where.and(shortform.id.lt(before));
		}
		return queryFactory.selectFrom(shortform).where(where).orderBy(shortform.id.desc()).limit(limit).fetch();
	}

	/** 받은 숏폼 중 이 회원이 좋아요를 누른 것 */
	public Set<Long> findLikedIds(Long userId, Collection<Long> ids) {
		return ids.isEmpty() ? Set.of() : Set.copyOf(likeRepository.findLikedIds(userId, ids));
	}

	public Optional<ShortformLike> findLike(Long shortformId, Long userId) {
		return likeRepository.findByShortformIdAndUserId(shortformId, userId);
	}

	public boolean wasViewed(Long shortformId, String viewerKey, LocalDate date) {
		return viewRepository.existsByShortformIdAndViewerKeyAndViewDate(shortformId, viewerKey, date);
	}

	public Optional<ShortformDailyUpload> findDailyUploadForUpdate(Long userId, LocalDate date) {
		return dailyUploadRepository.findForUpdate(userId, date);
	}

	/** 처리가 너무 오래 걸린 숏폼 (FR-003) */
	public List<Shortform> findProcessingBefore(LocalDateTime before) {
		return shortformRepository.findByStatusAndCreatedAtBefore(ShortformStatus.PROCESSING, before);
	}

	public List<Long> findIdsOfPurgedUsers() {
		return shortformRepository.findIdsOfPurgedUsers();
	}

	private static BooleanBuilder publicWhere(String gameCode, String positionCode) {
		BooleanBuilder where = new BooleanBuilder(shortform.status.eq(ShortformStatus.READY));
		where.and(Expressions.booleanTemplate(
			"not exists (select 1 from User u where u.id = {0} and u.withdrawnAt is not null)", shortform.userId));
		if (gameCode != null) {
			where.and(shortform.gameCode.eq(gameCode));
		}
		if (positionCode != null) {
			where.and(shortform.positionCode.eq(positionCode));
		}
		return where;
	}
}
