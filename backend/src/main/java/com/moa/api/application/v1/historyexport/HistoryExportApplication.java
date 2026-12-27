package com.moa.api.application.v1.historyexport;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.moa.api.application.v1.actionhistory.query.AdminActionHistoryQuery;
import com.moa.api.application.v1.loginhistory.query.LoginHistoryQuery;
import com.moa.api.application.v1.purgelog.query.PurgeLogQuery;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionHistoryFilter;
import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.actionhistory.HistoryExportDetails;
import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.dto.historyexport.ExportFile;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.historyexport.ExportTable;
import com.moa.api.dto.loginhistory.LoginHistoryDto;
import com.moa.api.dto.purgelog.PurgeLogDto;
import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.service.actionhistory.AdminActionHistoryService;
import com.moa.api.service.historyexport.HistoryExportService;
import com.moa.api.service.loginhistory.LoginHistoryService;
import com.moa.api.service.purgelog.PurgeLogService;
import com.moa.api.service.user.AccountSnapshotService;
import com.moa.common.export.TableWriter;

/**
 * 이력 내보내기 (specs/026-history-export research R2). 요청 한 번에 만들어 바로 준다(동기).
 *
 * <p>
 * 순서: 시작 시각 → 줄 수 세기(목록과 같은 조건, 기간 오류 V001) → 한도(B801, 기록 없음) → 1,000줄씩 키셋으로 읽어 쓰기(덩어리마다 짧은
 * 읽기 전용 트랜잭션이라 엔터티가 쌓이지 않는다) → 파일 바이트 → 새 트랜잭션에서 작업 이력 HISTORY_EXPORT. 파일을 만들지 못하거나 기록하지 못하면 예외가
 * 올라가 파일을 주지 않는다(FR-010). 시작 시각 뒤에 생긴 기록(이번 내려받기 기록 포함)은 파일에 들지 않는다.
 * </p>
 */
@Component
public class HistoryExportApplication {

	private final HistoryExportService historyExportService;
	private final AdminActionHistoryService adminActionHistoryService;
	private final LoginHistoryService loginHistoryService;
	private final PurgeLogService purgeLogService;
	private final AccountSnapshotService accountSnapshotService;
	private final TransactionTemplate writeTransaction;
	private final TransactionTemplate readTransaction;

	public HistoryExportApplication(HistoryExportService historyExportService,
		AdminActionHistoryService adminActionHistoryService, LoginHistoryService loginHistoryService,
		PurgeLogService purgeLogService, AccountSnapshotService accountSnapshotService,
		PlatformTransactionManager transactionManager) {
		this.historyExportService = historyExportService;
		this.adminActionHistoryService = adminActionHistoryService;
		this.loginHistoryService = loginHistoryService;
		this.purgeLogService = purgeLogService;
		this.accountSnapshotService = accountSnapshotService;
		this.writeTransaction = new TransactionTemplate(transactionManager);
		this.readTransaction = new TransactionTemplate(transactionManager);
		this.readTransaction.setReadOnly(true);
	}

	/** 작업 이력 (권한 ADMIN_ACTION_HISTORY_READ) */
	public ExportFile exportActionHistories(AdminActionHistoryQuery query, @Nullable String format, Long actorId) {
		AdminActionHistoryFilter filter = query.toFilter();
		ExportConditions conditions = ExportConditions.actionHistory(query.from(), query.to(), query.actionType(),
			query.actorLoginId(), query.targetLoginId(), query.targetUserId());
		return export(ExportHistory.ACTION_HISTORY, format, conditions, actorId,
			() -> adminActionHistoryService.getPage(filter, PageRequest.of(0, 1)).getTotalElements(),
			(upTo, cursorAt, cursorId, limit) -> adminActionHistoryService.getChunk(filter, upTo, cursorAt, cursorId,
				limit),
			historyExportService::row, AdminActionHistoryDto::createdAt, AdminActionHistoryDto::id);
	}

	/** 접속 이력 (권한 LOGIN_HISTORY_READ) */
	public ExportFile exportLoginHistories(LoginHistoryQuery query, @Nullable String format, Long actorId) {
		ExportConditions conditions = ExportConditions.loginHistory(query.from(), query.to(), query.success(),
			query.loginId(), query.userId());
		return export(ExportHistory.LOGIN_HISTORY, format, conditions, actorId,
			() -> loginHistoryService
				.getPage(query.userId(), query.loginId(), query.success(), query.from(), query.to(),
					PageRequest.of(0, 1))
				.getTotalElements(),
			(upTo, cursorAt, cursorId, limit) -> loginHistoryService.getChunk(query.userId(), query.loginId(),
				query.success(), query.from(), query.to(), upTo, cursorAt, cursorId, limit),
			historyExportService::row, LoginHistoryDto::createdAt, LoginHistoryDto::id);
	}

	/** 파기 이력 (권한 PURGE_LOG_READ) */
	public ExportFile exportPurgeLogs(PurgeLogQuery query, @Nullable String format, Long actorId) {
		ExportConditions conditions = ExportConditions.purgeLog(query.from(), query.to(), query.target());
		return export(ExportHistory.PURGE_LOG, format, conditions, actorId,
			() -> purgeLogService.getPage(query.target(), query.from(), query.to(), PageRequest.of(0, 1))
				.getTotalElements(),
			(upTo, cursorAt, cursorId, limit) -> purgeLogService.getChunk(query.target(), query.from(), query.to(),
				upTo, cursorAt, cursorId, limit),
			historyExportService::row, PurgeLogDto::createdAt, PurgeLogDto::id);
	}

	private <T> ExportFile export(ExportHistory history, @Nullable String formatValue, ExportConditions conditions,
		Long actorId, LongSupplier counter, ChunkReader<T> chunks, Function<T, List<Object>> toRow,
		Function<T, LocalDateTime> createdAtOf, Function<T, Long> idOf) {
		ExportFormat format = historyExportService.parseFormat(formatValue);
		LocalDateTime startedAt = LocalDateTime.now();
		long count = Objects.requireNonNull(readTransaction.execute(status -> counter.getAsLong()));
		historyExportService.checkLimit(format, count);
		AccountSnapshot actor = Objects
			.requireNonNull(readTransaction.execute(status -> accountSnapshotService.snapshotOf(actorId)));
		ExportTable table = historyExportService.table(history, conditions, startedAt, actor.loginId(), count);

		int written = 0;
		byte[] content;
		try (TableWriter writer = historyExportService.open(format, table)) {
			LocalDateTime cursorAt = null;
			Long cursorId = null;
			while (true) {
				LocalDateTime chunkCursorAt = cursorAt;
				Long chunkCursorId = cursorId;
				List<T> chunk = Objects.requireNonNull(readTransaction.execute(status -> chunks.read(startedAt,
					chunkCursorAt, chunkCursorId, HistoryExportService.CHUNK_SIZE)));
				for (T item : chunk) {
					writer.writeRow(toRow.apply(item));
				}
				written += chunk.size();
				if (chunk.size() < HistoryExportService.CHUNK_SIZE) {
					break;
				}
				T last = chunk.getLast();
				cursorAt = createdAtOf.apply(last);
				cursorId = idOf.apply(last);
			}
			content = writer.finish();
		}

		HistoryExportDetails details = HistoryExportDetails.of(history, format, conditions, written);
		writeTransaction.executeWithoutResult(
			status -> adminActionHistoryService.record(AdminActionRecord.historyExport(actor, details)));
		return new ExportFile(content, historyExportService.fileName(history, format, startedAt), format.contentType(),
			written);
	}

	/** 덩어리 하나 읽기: upTo까지, 앞 덩어리 마지막 줄 (시각, ID) 다음부터 limit줄 */
	@FunctionalInterface
	private interface ChunkReader<T> {

		List<T> read(LocalDateTime upTo, @Nullable LocalDateTime cursorCreatedAt, @Nullable Long cursorId, int limit);
	}
}
