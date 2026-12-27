package com.moa.api.application.v1.forbiddenword;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordBulkResult;
import com.moa.api.dto.forbiddenword.ForbiddenWordDto;
import com.moa.api.dto.forbiddenword.ForbiddenWordFilter;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.forbiddenword.ForbiddenWordUpdate;
import com.moa.api.dto.forbiddenword.ForbiddenWordsChangedEvent;
import com.moa.api.service.actionhistory.AdminActionHistoryService;
import com.moa.api.service.forbiddenword.ForbiddenWordFilterService;
import com.moa.api.service.forbiddenword.ForbiddenWordService;
import com.moa.api.service.user.AccountSnapshotService;

import lombok.RequiredArgsConstructor;

/**
 * 금칙어 관리 (specs/025-forbidden-words US5~US7). 성공한 추가·수정·삭제·일괄 등록은 같은 트랜잭션에서 작업 이력을 남기고(FR-014),
 * 커밋 뒤 이 서버의 검사 묶음을 바로 다시 읽게 이벤트를 낸다(FR-013, research R6).
 */
@Component
@RequiredArgsConstructor
public class ForbiddenWordAdminApplication {

	private final ForbiddenWordService forbiddenWordService;
	private final ForbiddenWordFilterService forbiddenWordFilterService;
	private final AdminActionHistoryService adminActionHistoryService;
	private final AccountSnapshotService accountSnapshotService;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional(readOnly = true)
	public Page<ForbiddenWordDto> getPage(ForbiddenWordFilter filter, Pageable pageable) {
		return forbiddenWordService.getPage(filter, pageable);
	}

	@Transactional(readOnly = true)
	public List<String> getKeywords(ForbiddenWordFilter filter) {
		return forbiddenWordService.getKeywords(filter);
	}

	@Transactional
	public ForbiddenWordDto create(Long actorId, @Nullable String keyword, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		ForbiddenWordDto created = forbiddenWordService.create(keyword, type, action);
		adminActionHistoryService.record(
			AdminActionRecord.forbiddenWordCreate(accountSnapshotService.snapshotOf(actorId), created));
		eventPublisher.publishEvent(new ForbiddenWordsChangedEvent());
		return created;
	}

	@Transactional
	public ForbiddenWordDto update(Long actorId, Long id, @Nullable String keyword, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		ForbiddenWordUpdate update = forbiddenWordService.update(id, keyword, type, action);
		if (update.changed()) {
			adminActionHistoryService.record(
				AdminActionRecord.forbiddenWordUpdate(accountSnapshotService.snapshotOf(actorId), update));
			eventPublisher.publishEvent(new ForbiddenWordsChangedEvent());
		}
		return update.after();
	}

	@Transactional
	public void delete(Long actorId, Long id) {
		ForbiddenWordDto deleted = forbiddenWordService.delete(id);
		adminActionHistoryService.record(
			AdminActionRecord.forbiddenWordDelete(accountSnapshotService.snapshotOf(actorId), deleted));
		eventPublisher.publishEvent(new ForbiddenWordsChangedEvent());
	}

	@Transactional
	public ForbiddenWordBulkResult bulkCreate(Long actorId, @Nullable String text, ForbiddenWordType type,
		@Nullable ForbiddenWordAction action) {
		ForbiddenWordBulkResult result = forbiddenWordService.bulkCreate(text, type, action);
		// spec US7-AC2: 이미 있어 하나도 등록하지 않았어도 남긴다
		adminActionHistoryService.record(AdminActionRecord.forbiddenWordBulkCreate(
			accountSnapshotService.snapshotOf(actorId), type, action, result));
		if (result.createdCount() > 0) {
			eventPublisher.publishEvent(new ForbiddenWordsChangedEvent());
		}
		return result;
	}

	/** 검사 묶음을 다시 읽는다 (시작할 때, 커밋 뒤, 30초마다) */
	@Transactional(readOnly = true)
	public void reload() {
		forbiddenWordFilterService.reload();
	}
}
