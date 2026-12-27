package com.moa.api.repository.reader.forbiddenword;

import static com.moa.api.entity.forbiddenword.QForbiddenWord.forbiddenWord;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.moa.api.dto.forbiddenword.ForbiddenWordFilter;
import com.moa.api.entity.forbiddenword.ForbiddenWord;
import com.moa.api.repository.jpa.forbiddenword.ForbiddenWordRepository;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

/** 금칙어 조회 (specs/025-forbidden-words FR-009·FR-012·FR-013) */
@Component
@RequiredArgsConstructor
public class ForbiddenWordReader {

	private final ForbiddenWordRepository forbiddenWordRepository;
	private final JPAQueryFactory queryFactory;

	public Optional<ForbiddenWord> find(Long id) {
		return forbiddenWordRepository.findById(id);
	}

	/** 검사 묶음용 전체 */
	public List<ForbiddenWord> findAll() {
		return forbiddenWordRepository.findAll();
	}

	public boolean existsCompareKey(String compareKey) {
		return forbiddenWordRepository.existsByCompareKey(compareKey);
	}

	public boolean existsCompareKeyOtherThan(String compareKey, Long id) {
		return forbiddenWordRepository.existsByCompareKeyAndIdNot(compareKey, id);
	}

	public Set<String> findAllCompareKeys() {
		return new HashSet<>(forbiddenWordRepository.findAllCompareKeys());
	}

	/** 바꾼 시각 최신 순 (updated_at desc, id desc) */
	public Page<ForbiddenWord> findPage(ForbiddenWordFilter filter, Pageable pageable) {
		BooleanBuilder where = where(filter);
		List<ForbiddenWord> content = queryFactory.selectFrom(forbiddenWord)
			.where(where)
			.orderBy(forbiddenWord.updatedAt.desc(), forbiddenWord.id.desc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();
		Long total = queryFactory.select(forbiddenWord.count()).from(forbiddenWord).where(where).fetchOne();
		return new PageImpl<>(content, pageable, total == null ? 0 : total);
	}

	/** 내려받기: 조건에 맞는 키워드 전부, 바꾼 시각 최신 순 */
	public List<String> findKeywords(ForbiddenWordFilter filter) {
		return queryFactory.select(forbiddenWord.keyword)
			.from(forbiddenWord)
			.where(where(filter))
			.orderBy(forbiddenWord.updatedAt.desc(), forbiddenWord.id.desc())
			.fetch();
	}

	private static BooleanBuilder where(ForbiddenWordFilter filter) {
		BooleanBuilder where = new BooleanBuilder();
		if (filter.keyword() != null && !filter.keyword().isBlank()) {
			where.and(forbiddenWord.keyword.containsIgnoreCase(filter.keyword().strip()));
		}
		if (filter.type() != null) {
			where.and(forbiddenWord.type.eq(filter.type()));
		}
		if (filter.action() != null) {
			where.and(forbiddenWord.action.eq(filter.action()));
		}
		return where;
	}
}
