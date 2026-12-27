package com.moa.api.service.shortform;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.shortform.ShortformLikeResult;
import com.moa.api.entity.shortform.Shortform;
import com.moa.api.entity.shortform.ShortformLike;
import com.moa.api.entity.shortform.ShortformView;
import com.moa.api.repository.reader.shortform.ShortformReader;
import com.moa.api.repository.writer.shortform.ShortformWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 숏폼 좋아요와 조회수 (specs/015-game-shortform FR-012, FR-013). 숏폼 행을 잡고 바꿔 빠르게 여러 번 눌러도
 * 수가 한 번만 바뀐다 (spec.md Edge Cases).
 */
@Service
@RequiredArgsConstructor
public class ShortformReactionService {

	/** 보는 사람 키 길이 상한 (tb_shortform_view.viewer_key) */
	private static final int MAX_VIEWER_KEY = 50;

	private final ShortformReader shortformReader;
	private final ShortformWriter shortformWriter;
	private final ShortformProperties properties;

	/**
	 * 좋아요를 누르거나 취소한다 (US4-AC1). 이미 그 상태면 아무것도 바꾸지 않는다.
	 *
	 * @throws ServiceException 공개된 숏폼이 아니면 R001
	 */
	public ShortformLikeResult setLiked(Long shortformId, Long userId, boolean liked) {
		Shortform shortform = requirePublic(shortformId);
		Optional<ShortformLike> found = shortformReader.findLike(shortformId, userId);
		if (liked && found.isEmpty()) {
			shortformWriter.saveLike(new ShortformLike(shortformId, userId));
			shortform.liked();
		} else if (!liked && found.isPresent()) {
			shortformWriter.deleteLike(found.get());
			shortform.unliked();
		}
		return new ShortformLikeResult(liked, shortform.getLikeCount());
	}

	/**
	 * 조회를 남긴다 (US4-AC3~AC5). 올린 사람 본인은 세지 않고, 같은 사람은 하루 1회만 센다.
	 *
	 * @param viewerId 로그인하지 않았으면 null
	 * @param browserKey 로그인하지 않았을 때 브라우저가 만든 값. 없으면 세지 않는다
	 * @return 셌는지
	 * @throws ServiceException 공개된 숏폼이 아니면 R001
	 */
	public boolean view(Long shortformId, Long viewerId, String browserKey) {
		Shortform shortform = requirePublic(shortformId);
		if (viewerId != null && shortform.isOwner(viewerId)) {
			return false;
		}
		String viewerKey = viewerKey(viewerId, browserKey);
		if (viewerKey == null) {
			return false;
		}
		LocalDate today = LocalDate.now(properties.zoneId());
		if (shortformReader.wasViewed(shortformId, viewerKey, today)) {
			return false;
		}
		try {
			shortformWriter.saveView(new ShortformView(shortformId, viewerKey, today));
		} catch (DataIntegrityViolationException ex) {
			// 같은 사람이 동시에 두 번 보낸 경우: 행을 잡은 뒤라 생기지 않지만, 생겨도 한 번만 센다
			return false;
		}
		shortform.viewed();
		return true;
	}

	/** 받은 숏폼 중 내가 좋아요를 누른 것 */
	public Set<Long> likedIds(Long userId, Collection<Long> ids) {
		return userId == null ? Set.of() : shortformReader.findLikedIds(userId, ids);
	}

	/** 지난 조회 기록을 지운다 (2일 보관, FR-015) */
	public int purgeViews() {
		return shortformWriter.deleteViewsBefore(LocalDate.now(properties.zoneId()).minusDays(1));
	}

	private Shortform requirePublic(Long id) {
		Shortform shortform = shortformReader.findForUpdate(id)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!shortform.isReady() || shortformReader.isUploaderWithdrawn(shortform.getUserId())) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		return shortform;
	}

	private static String viewerKey(Long viewerId, String browserKey) {
		if (viewerId != null) {
			return "u:" + viewerId;
		}
		if (browserKey == null || browserKey.isBlank()) {
			return null;
		}
		String key = "b:" + browserKey.strip();
		return key.length() > MAX_VIEWER_KEY ? key.substring(0, MAX_VIEWER_KEY) : key;
	}
}
