package com.moa.api.repository.writer.shortform;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.moa.api.entity.shortform.Shortform;
import com.moa.api.entity.shortform.ShortformDailyUpload;
import com.moa.api.entity.shortform.ShortformLike;
import com.moa.api.entity.shortform.ShortformView;
import com.moa.api.repository.jpa.shortform.ShortformDailyUploadRepository;
import com.moa.api.repository.jpa.shortform.ShortformLikeRepository;
import com.moa.api.repository.jpa.shortform.ShortformRepository;
import com.moa.api.repository.jpa.shortform.ShortformViewRepository;

import lombok.RequiredArgsConstructor;

/**
 * 숏폼 쓰기 (specs/015-game-shortform). 숏폼을 지우면 좋아요와 조회 기록도 함께 지운다 (FR-015).
 */
@Component
@RequiredArgsConstructor
public class ShortformWriter {

	private final ShortformRepository shortformRepository;
	private final ShortformLikeRepository likeRepository;
	private final ShortformViewRepository viewRepository;
	private final ShortformDailyUploadRepository dailyUploadRepository;

	public Shortform save(Shortform shortform) {
		return shortformRepository.saveAndFlush(shortform);
	}

	public void delete(Shortform shortform) {
		likeRepository.deleteByShortformId(shortform.getId());
		viewRepository.deleteByShortformId(shortform.getId());
		shortformRepository.delete(shortform);
	}

	public void saveLike(ShortformLike like) {
		likeRepository.saveAndFlush(like);
	}

	public void deleteLike(ShortformLike like) {
		likeRepository.delete(like);
	}

	public void saveView(ShortformView view) {
		viewRepository.saveAndFlush(view);
	}

	public ShortformDailyUpload saveDailyUpload(ShortformDailyUpload dailyUpload) {
		return dailyUploadRepository.saveAndFlush(dailyUpload);
	}

	public int deleteViewsBefore(LocalDate before) {
		return viewRepository.deleteByViewDateBefore(before);
	}

	public int deleteDailyUploadsBefore(LocalDate before) {
		return dailyUploadRepository.deleteByUploadDateBefore(before);
	}
}
