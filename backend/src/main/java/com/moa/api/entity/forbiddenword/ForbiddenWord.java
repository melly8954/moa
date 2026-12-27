package com.moa.api.entity.forbiddenword;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 금칙어 (specs/025-forbidden-words data-model). 욕설·예약어·예외 단어 한 줄.
 * 맞춘 비교 값(compareKey)은 종류와 상관없이 하나에 한 줄이다 (uk_forbidden_word_compare_key).
 */
@Getter
@Entity
@Table(name = "tb_forbidden_word")
@HardDelete(reason = "지운 키워드는 작업 이력(023)에 키워드·종류·처리 방식이 남는다 (specs/025-forbidden-words research R5)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ForbiddenWord extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 30)
	private String keyword;

	@Column(name = "compare_key", nullable = false, length = 30)
	private String compareKey;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ForbiddenWordType type;

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private @Nullable ForbiddenWordAction action;

	public ForbiddenWord(String keyword, String compareKey, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		this.keyword = keyword;
		this.compareKey = compareKey;
		this.type = type;
		this.action = action;
	}

	public void change(String keyword, String compareKey, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		this.keyword = keyword;
		this.compareKey = compareKey;
		this.type = type;
		this.action = action;
	}
}
