package com.moa.api.entity.shortform;

import java.time.LocalDate;

import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원이 하루에 올린 숏폼 수 (specs/015-game-shortform FR-006). 지운 숏폼도 세려고 숏폼 행과 따로 둔다.
 */
@Getter
@Entity
@Table(name = "tb_shortform_daily_upload")
@HardDelete(reason = "하루 한도를 세는 데만 쓰고 2일 뒤 지운다 (FR-006)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShortformDailyUpload extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "upload_date", nullable = false)
	private LocalDate uploadDate;

	@Column(name = "upload_count", nullable = false)
	private int uploadCount;

	public ShortformDailyUpload(Long userId, LocalDate uploadDate) {
		this.userId = userId;
		this.uploadDate = uploadDate;
	}

	public void uploaded() {
		this.uploadCount++;
	}
}
