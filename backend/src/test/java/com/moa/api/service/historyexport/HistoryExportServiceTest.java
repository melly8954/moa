package com.moa.api.service.historyexport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.moa.api.dto.actionhistory.AdminActionDetails;
import com.moa.api.dto.actionhistory.AdminActionHistoryDto;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.ForbiddenWordDetails;
import com.moa.api.dto.actionhistory.HistoryExportDetails;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.historyexport.ExportConditions;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.loginhistory.LoginHistoryDto;
import com.moa.api.dto.purgelog.PurgeLogDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.purgelog.PurgeActor;
import com.moa.common.purgelog.PurgeMethod;
import com.moa.common.purgelog.PurgeTarget;

/**
 * 이력 내보내기 문구 규칙 (specs/026-history-export contracts "칸"). 화면 action-histories·login-histories·purge-logs와 같은 글인지,
 * 형식·한도·조건 글·파일 이름을 본다. 파일 전체 흐름은 HistoryExportAcceptanceTest가 본다.
 */
class HistoryExportServiceTest {

	private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 27, 18, 30, 5);
	private final HistoryExportService service = new HistoryExportService();

	@Test
	@DisplayName("형식은 xlsx·pdf(대소문자 무시)이고 아니면 V001, 한도는 엑셀 10,000·PDF 2,000줄을 넘으면 B801")
	void formatAndLimit() {
		assertThat(service.parseFormat("XLSX")).isEqualTo(ExportFormat.XLSX);
		assertThat(service.parseFormat(" pdf ")).isEqualTo(ExportFormat.PDF);
		assertThatThrownBy(() -> service.parseFormat("csv")).isInstanceOf(ServiceException.class)
			.extracting(ex -> ((ServiceException)ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT);
		assertThatThrownBy(() -> service.parseFormat(null)).isInstanceOf(ServiceException.class);

		service.checkLimit(ExportFormat.XLSX, 10_000);
		service.checkLimit(ExportFormat.PDF, 2_000);
		assertThatThrownBy(() -> service.checkLimit(ExportFormat.PDF, 2_001)).isInstanceOf(ServiceException.class)
			.extracting(ex -> ((ServiceException)ex).getErrorCode()).isEqualTo(ErrorCode.HISTORY_EXPORT_TOO_MANY_ROWS);
		assertThatThrownBy(() -> service.checkLimit(ExportFormat.XLSX, 10_001)).isInstanceOf(ServiceException.class);
	}

	@Test
	@DisplayName("파일 이름은 {이력}-{yyyyMMdd-HHmm}.{확장자}이고 시각은 Asia/Seoul이다")
	void fileName() {
		LocalDateTime seoulNoon = LocalDateTime.of(2026, 12, 27, 12, 0).atZone(ZoneId.of("Asia/Seoul"))
			.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();

		assertThat(service.fileName(ExportHistory.LOGIN_HISTORY, ExportFormat.PDF, seoulNoon))
			.isEqualTo("login-histories-20261227-1200.pdf");
		assertThat(service.fileName(ExportHistory.ACTION_HISTORY, ExportFormat.XLSX, seoulNoon))
			.isEqualTo("action-histories-20261227-1200.xlsx");
	}

	@Test
	@DisplayName("조건 글은 기간·조건 이름과 값을 쉼표로 잇고, 조건이 없으면 \"전체\"다")
	void conditionsText() {
		assertThat(service.conditionsText(ExportHistory.LOGIN_HISTORY, ExportConditions
			.loginHistory(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 27), false, "kim", null)))
			.isEqualTo("기간 2026-12-01 ~ 2026-12-27, 결과 실패, 아이디 kim");
		assertThat(service.conditionsText(ExportHistory.ACTION_HISTORY,
			ExportConditions.actionHistory(null, LocalDate.of(2026, 12, 27), AdminActionType.SUSPEND, null, null,
				1234L)))
			.isEqualTo("기간 ~ 2026-12-27, 작업 종류 정지, 대상 계정 ID 1234");
		assertThat(service.conditionsText(ExportHistory.PURGE_LOG, ExportConditions.purgeLog(null, null, null)))
			.isEqualTo("전체");
	}

	@Test
	@DisplayName("작업 이력 줄: 대상·작업자·사유·세부가 화면과 같은 글이고 파기된 값은 \"파기된 계정\"·빈칸이다")
	void actionHistoryRows() {
		AdminActionHistoryDto suspend = action(AdminActionType.SUSPEND, 2L, "admin", 10L, "kim", "김모아", "0421",
			"욕설", new AdminActionDetails(SuspensionType.READ_ONLY, SuspensionPeriod.DAYS_7, null, null, null, null),
			ForbiddenWordDetails.NONE, HistoryExportDetails.NONE);
		assertThat(service.row(suspend)).containsExactly(seoul(AT), "정지", "kim · 김모아#0421", "admin", "욕설",
			"읽기 전용 · 7일");

		AdminActionHistoryDto purged = action(AdminActionType.LOCK, 2L, null, 10L, null, null, null, null,
			AdminActionDetails.NONE, ForbiddenWordDetails.NONE, HistoryExportDetails.NONE);
		assertThat(service.row(purged)).containsExactly(seoul(AT), "잠금", "파기된 계정", "파기된 계정", "", "");

		AdminActionHistoryDto word = action(AdminActionType.FORBIDDEN_WORD_CREATE, 2L, "admin", null, null, null, null,
			null, AdminActionDetails.NONE,
			new ForbiddenWordDetails("새욕설", ForbiddenWordType.PROFANITY, ForbiddenWordAction.BLOCK, null, null, null,
				null, null),
			HistoryExportDetails.NONE);
		assertThat(service.row(word)).containsExactly(seoul(AT), "금칙어 추가", "새욕설", "admin", "", "욕설 · 막기");

		AdminActionHistoryDto self = action(AdminActionType.WITHDRAWAL_REQUEST, 10L, "kim", 10L, "kim", null, null,
			null, AdminActionDetails.NONE, ForbiddenWordDetails.NONE, HistoryExportDetails.NONE);
		assertThat(service.row(self).get(3)).isEqualTo("본인");

		AdminActionHistoryDto export = action(AdminActionType.HISTORY_EXPORT, 2L, "admin", null, null, null, null,
			null, AdminActionDetails.NONE, ForbiddenWordDetails.NONE,
			HistoryExportDetails.of(ExportHistory.LOGIN_HISTORY, ExportFormat.XLSX,
				ExportConditions.loginHistory(null, null, false, null, null), 1_200));
		assertThat(service.row(export)).containsExactly(seoul(AT), "이력 내려받기", "", "admin", "",
			"접속 이력 · 엑셀 · 1,200줄 · 조건: 결과 실패");
	}

	@Test
	@DisplayName("접속 이력 결과는 성공, 아는 실패 코드의 이름, 모르는 코드면 \"실패 (코드)\", 코드 없으면 \"실패\"다")
	void loginRows() {
		assertThat(service.row(login(true, null))).containsExactly(seoul(AT), "kim", "성공", "203.0.113.7",
			"PC · Windows · Chrome");
		assertThat(service.row(login(false, "A006")).get(2)).isEqualTo("비밀번호 불일치");
		assertThat(service.row(login(false, "A999")).get(2)).isEqualTo("실패 (A999)");
		assertThat(service.row(login(false, null)).get(2)).isEqualTo("실패");
	}

	@Test
	@DisplayName("파기 이력 줄의 건수는 숫자 그대로다")
	void purgeRows() {
		assertThat(service.row(new PurgeLogDto(1L, PurgeTarget.NOTIFICATION, PurgeMethod.ROW_DELETE, 12,
			PurgeActor.SCHEDULER, AT))).containsExactly(seoul(AT), "알림", 12, "행 삭제", "정리기");
	}

	@Test
	@DisplayName("머리 정보는 이력, 조건, 만든 시각(Asia/Seoul), 만든 관리자, 줄 수 다섯 줄이다")
	void header() {
		var table = service.table(ExportHistory.PURGE_LOG, ExportConditions.purgeLog(null, null, PurgeTarget.MEMBER),
			AT, "admin", 12_345);

		assertThat(table.title()).isEqualTo("파기 이력");
		assertThat(table.header()).extracting(line -> line.label() + "=" + line.value()).containsExactly("이력=파기 이력",
			"조건=대상 회원", "만든 시각=" + seoul(AT) + " (Asia/Seoul)", "만든 관리자=admin", "줄 수=12,345");
		assertThat(table.columns()).extracting(column -> column.name()).containsExactly("파기 시각", "대상", "건수", "방법",
			"처리자");
	}

	private static AdminActionHistoryDto action(AdminActionType type, Long actorId, String actorLoginId,
		Long targetId, String targetLoginId, String nickname, String tag, String reason, AdminActionDetails details,
		ForbiddenWordDetails word, HistoryExportDetails export) {
		return new AdminActionHistoryDto(1L, AT, type, actorId, actorLoginId, targetId, targetLoginId, nickname, tag,
			reason, details, word, export);
	}

	private static LoginHistoryDto login(boolean success, String failureCode) {
		return new LoginHistoryDto(1L, success ? 10L : null, "kim", success, failureCode, "203.0.113.7", "PC",
			"Windows", "Chrome", AT);
	}

	private static String seoul(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneId.of("Asia/Seoul"))
			.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
	}
}
