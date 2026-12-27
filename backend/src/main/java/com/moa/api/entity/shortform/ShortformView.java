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
 * 숏폼 조회 기록 (specs/015-game-shortform FR-012). (숏폼, 보는 사람, 날짜)마다 하나라 하루 1회만 센다.
 */
@Getter
@Entity
@Table(name = "tb_shortform_view")
@HardDelete(reason = "하루 1회 세기에만 쓰고 2일 뒤 지운다 (FR-015)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShortformView extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "shortform_id", nullable = false)
	private Long shortformId;

	@Column(name = "viewer_key", nullable = false, length = 50)
	private String viewerKey;

	@Column(name = "view_date", nullable = false)
	private LocalDate viewDate;

	public ShortformView(Long shortformId, String viewerKey, LocalDate viewDate) {
		this.shortformId = shortformId;
		this.viewerKey = viewerKey;
		this.viewDate = viewDate;
	}
}
