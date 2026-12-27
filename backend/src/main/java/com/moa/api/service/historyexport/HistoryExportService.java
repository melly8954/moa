package com.moa.api.service.historyexport;

import static com.moa.api.service.historyexport.HistoryExportLabels.text;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.actionhistory.AdminActionDetails;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.ForbiddenWordDetails;
import com.moa.api.dto.actionhistory.HistoryExportDetails;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.historyexport.ExportTable;
import com.moa.api.dto.loginhistory.LoginHistoryDto;
import com.moa.api.dto.purgelog.PurgeLogDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.export.HeaderLine;
import com.moa.common.export.PdfTableWriter;
import com.moa.common.export.TableColumn;
import com.moa.common.export.TableWriter;
import com.moa.common.export.XlsxTableWriter;

/**
 * 이력 내보내기의 규칙 (specs/026-history-export research R1·R6·R8): 형식과 최대 줄 수, 파일 머리 정보, 이력마다 칸과 줄 문구, 파일 이름.
 * 읽기·기록·트랜잭션은 HistoryExportApplication이 한다. 파일 안의 시각은 모두 Asia/Seoul이다.
 */
@Service
public class HistoryExportService {

	/** 파일 안 시각과 파일 이름의 시간대 */
	public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
	/** 한 번에 읽는 줄 수 (research R2) */
	public static final int CHUNK_SIZE = 1_000;
	/** 엑셀 최대 줄 수. 프론트 src/lib/download.ts의 EXPORT_MAX_ROWS와 함께 바꾼다 (research R1) */
	static final int MAX_XLSX_ROWS = 10_000;
	/** PDF 최대 줄 수. 프론트 EXPORT_MAX_ROWS와 함께 바꾼다 */
	static final int MAX_PDF_ROWS = 2_000;

	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final DateTimeFormatter DATE_MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");
	private static final String CONDITION_SEPARATOR = ", ";
	private static final String NONE = "";

	/**
	 * @throws ServiceException 없거나 xlsx·pdf가 아니면 V001(format)
	 */
	public ExportFormat parseFormat(@Nullable String value) {
		return ExportFormat.parse(value)
			.orElseThrow(() -> new ServiceException(ErrorCode.INVALID_INPUT, "format은 xlsx나 pdf여야 합니다."));
	}

	public int maxRows(ExportFormat format) {
		return switch (format) {
			case XLSX -> MAX_XLSX_ROWS;
			case PDF -> MAX_PDF_ROWS;
		};
	}

	/**
	 * @throws ServiceException 줄 수가 그 형식의 최대를 넘으면 B801
	 */
	public void checkLimit(ExportFormat format, long rowCount) {
		if (rowCount > maxRows(format)) {
			throw new ServiceException(ErrorCode.HISTORY_EXPORT_TOO_MANY_ROWS);
		}
	}

	/** 파일 모양: 이력 이름, 머리 정보 다섯 줄(이력, 조건, 만든 시각, 만든 관리자, 줄 수), 칸 */
	public ExportTable table(ExportHistory history, ExportConditions conditions, LocalDateTime createdAt,
		@Nullable String createdBy, long rowCount) {
		String title = historyName(history);
		List<HeaderLine> header = List.of(new HeaderLine(text("historyExport.header.history"), title),
			new HeaderLine(text("historyExport.header.conditions"), conditionsText(history, conditions)),
			new HeaderLine(text("historyExport.header.createdAt"), dateTime(createdAt) + " (" + ZONE.getId() + ")"),
			new HeaderLine(text("historyExport.header.createdBy"), createdBy == null ? NONE : createdBy),
			new HeaderLine(text("historyExport.header.rowCount"), HistoryExportLabels.number(rowCount)));
		return new ExportTable(title, header, columns(history));
	}

	/** 표 쓰기를 연다. 다 쓰면 닫는다 */
	public TableWriter open(ExportFormat format, ExportTable table) {
		return switch (format) {
			case XLSX -> new XlsxTableWriter(table.title(), table.header(), table.columns());
			case PDF -> new PdfTableWriter(table.title(), table.header(), table.columns());
		};
	}

	/** {history}-{yyyyMMdd-HHmm}.{xlsx|pdf} (Asia/Seoul) */
	public String fileName(ExportHistory history, ExportFormat format, LocalDateTime createdAt) {
		return history.fileNamePrefix() + "-" + seoul(createdAt).format(FILE_TIME) + "." + format.extension();
	}

	/** 사람이 읽는 조건 글. 조건이 없으면 "전체" (머리 정보, 작업 이력 세부) */
	public String conditionsText(ExportHistory history, ExportConditions conditions) {
		List<String> parts = new ArrayList<>();
		if (conditions.from() != null || conditions.to() != null) {
			parts.add(condition("period", text("historyExport.period", Map.of("from", date(conditions.from()), "to",
				date(conditions.to()))).strip()));
		}
		switch (history) {
			case ACTION_HISTORY -> {
				if (conditions.actionType() != null) {
					parts.add(
						condition("actionType", text("adminActionHistory.actionTypes." + conditions.actionType())));
				}
				addIfPresent(parts, "actorLoginId", conditions.actorLoginId());
				addIfPresent(parts, "targetLoginId", conditions.targetLoginId());
				addIfPresent(parts, "targetUserId",
					conditions.targetUserId() == null ? null : conditions.targetUserId().toString());
			}
			case LOGIN_HISTORY -> {
				if (conditions.success() != null) {
					parts.add(condition("success",
						text(conditions.success() ? "loginHistory.succeeded" : "loginHistory.failed")));
				}
				addIfPresent(parts, "loginId", conditions.loginId());
				addIfPresent(parts, "userId", conditions.userId() == null ? null : conditions.userId().toString());
			}
			case PURGE_LOG -> {
				if (conditions.target() != null) {
					parts.add(condition("target", text("purgeLog.targets." + conditions.target())));
				}
			}
		}
		return parts.isEmpty() ? text("historyExport.all") : String.join(CONDITION_SEPARATOR, parts);
	}

	public List<TableColumn> columns(ExportHistory history) {
		return switch (history) {
			case ACTION_HISTORY -> List.of(TableColumn.text(text("adminActionHistory.createdAt"), 14),
				TableColumn.text(text("adminActionHistory.actionType"), 12),
				TableColumn.text(text("adminActionHistory.target"), 18),
				TableColumn.text(text("adminActionHistory.actor"), 12),
				TableColumn.text(text("adminActionHistory.reason"), 20),
				TableColumn.text(text("adminActionHistory.details"), 24));
			case LOGIN_HISTORY -> List.of(TableColumn.text(text("loginHistory.createdAt"), 16),
				TableColumn.text(text("loginHistory.loginId"), 16), TableColumn.text(text("loginHistory.result"), 18),
				TableColumn.text(text("loginHistory.ip"), 14), TableColumn.text(text("loginHistory.device"), 36));
			case PURGE_LOG -> List.of(TableColumn.text(text("purgeLog.createdAt"), 20),
				TableColumn.text(text("purgeLog.target"), 30), TableColumn.number(text("purgeLog.count"), 10),
				TableColumn.text(text("purgeLog.method"), 20), TableColumn.text(text("purgeLog.actor"), 20));
		};
	}

	/** 작업 이력 한 줄. 화면 action-histories/page.tsx와 같은 문구 (023 FR-011) */
	public List<Object> row(AdminActionHistoryDto history) {
		boolean self = history.targetUserId() != null && history.targetUserId().equals(history.actorUserId());
		return List.of(dateTime(history.createdAt()), text("adminActionHistory.actionTypes." + history.actionType()),
			target(history),
			self ? text("adminActionHistory.self") : account(history.actorLoginId(), null, null),
			history.reason() == null ? NONE : history.reason(), details(history));
	}

	/** 접속 이력 한 줄. 화면 login-histories/page.tsx와 같은 문구 (005) */
	public List<Object> row(LoginHistoryDto history) {
		String device = Arrays.asList(history.deviceType(), history.os(), history.browser())
			.stream()
			.map(value -> value == null ? "" : value)
			.collect(Collectors.joining(" · "));
		return List.of(dateTime(history.createdAt()), history.loginId() == null ? NONE : history.loginId(),
			loginResult(history),
			history.ip() == null ? NONE : history.ip(), device);
	}

	/** 파기 이력 한 줄. 건수는 숫자 칸 (013) */
	public List<Object> row(PurgeLogDto log) {
		return List.of(dateTime(log.createdAt()), text("purgeLog.targets." + log.target()), log.count(),
			text("purgeLog.methods." + log.method()), text("purgeLog.actors." + log.actor()));
	}

	private String loginResult(LoginHistoryDto history) {
		if (history.success()) {
			return text("loginHistory.succeeded");
		}
		String code = history.failureCode();
		if (code == null || code.isBlank()) {
			return text("loginHistory.failed");
		}
		String key = "loginHistory.failure." + code;
		return HistoryExportLabels.has(key) ? text(key) : text("loginHistory.failedWithCode", Map.of("code", code));
	}

	/** 대상 칸. 대상 계정이 없는 기록은 금칙어 키워드·일괄 등록 수, 이력 내려받기는 빈칸 (025·026) */
	private String target(AdminActionHistoryDto history) {
		if (history.targetUserId() != null) {
			return account(history.targetLoginId(), history.targetNickname(), history.targetNicknameTag());
		}
		ForbiddenWordDetails word = history.forbiddenWord();
		if (word.type() == null) {
			return NONE;
		}
		if (word.bulkCreatedCount() != null) {
			return text("adminActionHistory.detail.bulkTarget",
				Map.of("created", word.bulkCreatedCount(), "skipped",
					Objects.requireNonNullElse(word.bulkSkippedCount(), 0)));
		}
		return word.keyword() == null ? NONE : word.keyword();
	}

	private static String account(@Nullable String loginId, @Nullable String nickname, @Nullable String tag) {
		if (loginId == null) {
			return text("adminActionHistory.purgedAccount");
		}
		return nickname != null && tag != null ? loginId + " · " + nickname + "#" + tag : loginId;
	}

	private String details(AdminActionHistoryDto history) {
		AdminActionDetails actionDetails = history.details();
		ForbiddenWordDetails word = history.forbiddenWord();
		return switch (history.actionType()) {
			case SUSPEND -> actionDetails.suspensionEndsAt() == null
				? suspension(actionDetails.suspensionType(), actionDetails.suspensionPeriod())
				: text("adminActionHistory.detail.suspendUntil",
					Map.of("suspension", suspension(actionDetails.suspensionType(), actionDetails.suspensionPeriod()),
						"endsAt",
						seoul(actionDetails.suspensionEndsAt()).format(DATE_MINUTE)));
			case SUSPENSION_CHANGE -> text("adminActionHistory.detail.change",
				Map.of("previous",
					suspension(actionDetails.previousSuspensionType(), actionDetails.previousSuspensionPeriod()),
					"next",
					suspension(actionDetails.suspensionType(), actionDetails.suspensionPeriod())));
			case SUSPENSION_RELEASE -> text("adminActionHistory.detail.release",
				Map.of("suspension", suspension(actionDetails.suspensionType(), actionDetails.suspensionPeriod())));
			case RESTORE, WITHDRAWAL_CANCEL -> actionDetails.restoreLock() == null ? NONE
				: text("adminActionHistory.restoreLocks." + actionDetails.restoreLock());
			case FORBIDDEN_WORD_CREATE, FORBIDDEN_WORD_DELETE, FORBIDDEN_WORD_BULK_CREATE ->
				forbiddenWordKind(word.type(), word.action());
			case FORBIDDEN_WORD_UPDATE -> word.type() == null ? NONE
				: text("adminActionHistory.detail.forbiddenWordChange",
					Map.of("previous",
						Objects.requireNonNullElse(word.previousKeyword(), "") + " · "
							+ forbiddenWordKind(word.previousType(), word.previousAction()),
						"next", Objects.requireNonNullElse(word.keyword(), "") + " · "
							+ forbiddenWordKind(word.type(), word.action())));
			case HISTORY_EXPORT -> historyExportDetail(history.historyExport());
			case ADMIN_DELETE, LOCK, UNLOCK, LOGIN_FAILURE_UNLOCK, WITHDRAWAL_REQUEST -> NONE;
		};
	}

	/** "접속 이력 · 엑셀 · 12줄 · 조건: …" (화면은 조건을 둘째 줄에 보인다) */
	private String historyExportDetail(HistoryExportDetails export) {
		if (export.history() == null || export.format() == null) {
			return NONE;
		}
		String detail = text("adminActionHistory.detail.historyExport",
			Map.of("history", historyName(export.history()), "format",
				text("historyExport.formats." + export.format()), "rowCount",
				Objects.requireNonNullElse(export.rowCount(), 0)));
		String conditions = export.conditions() == null ? text("historyExport.all")
			: conditionsText(export.history(), ExportConditions.fromJson(export.conditions()));
		return detail + " · " + text("historyExport.conditionsLine", Map.of("conditions", conditions));
	}

	private static String forbiddenWordKind(@Nullable ForbiddenWordType type, @Nullable ForbiddenWordAction action) {
		if (type == null) {
			return NONE;
		}
		String typeText = text("forbiddenWord.types." + type);
		return action == null ? typeText
			: text("adminActionHistory.detail.forbiddenWord",
				Map.of("type", typeText, "action", text("forbiddenWord.actions." + action)));
	}

	private static String suspension(@Nullable SuspensionType type, @Nullable SuspensionPeriod period) {
		return type != null && period != null ? text("adminActionHistory.suspensionTypes." + type) + " · "
			+ text("adminActionHistory.suspensionPeriods." + period) : NONE;
	}

	private static String historyName(ExportHistory history) {
		return text("historyExport.histories." + history);
	}

	private static String condition(String key, String value) {
		return text("historyExport.condition",
			Map.of("label", text("historyExport.conditions." + key), "value", value));
	}

	private static void addIfPresent(List<String> parts, String key, @Nullable String value) {
		if (value != null && !value.isBlank()) {
			parts.add(condition(key, value));
		}
	}

	private static String date(@Nullable LocalDate date) {
		return date == null ? "" : date.toString();
	}

	private static String dateTime(LocalDateTime time) {
		return seoul(time).format(DATE_TIME);
	}

	/** 저장된 시각은 서버 시간대 값이다 (ApiTimes와 같다) */
	private static LocalDateTime seoul(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZONE).toLocalDateTime();
	}
}
