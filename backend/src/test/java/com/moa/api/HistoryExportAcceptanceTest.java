package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.moa.api.application.v1.user.MemberPurgeApplication;
import com.moa.common.security.Role;
import com.moa.support.AcceptanceTest;
import com.moa.support.CodeSeed;
import com.moa.support.DatabaseCleaner;
import com.moa.support.ForbiddenWordSeed;
import com.moa.support.MenuSeed;
import com.moa.support.TestUsers;

/**
 * 이력 내보내기. 스펙 specs/026-history-export의 수용 시나리오다.
 * 이력은 시각을 정해 표에 바로 넣고, 받은 엑셀은 POI로, PDF는 OpenPDF로 열어 머리 정보·칸·줄을 본다.
 * 파일 모양의 세부(굵은 머리줄, 쪽 번호, 글꼴)는 XlsxTableWriterTest·PdfTableWriterTest, 문구는 HistoryExportLabelsTest가 본다.
 */
@SuppressWarnings("checkstyle:MultipleStringLiterals")
class HistoryExportAcceptanceTest extends AcceptanceTest {

	private static final String ACTION = "/api/v1/admin/action-histories";
	private static final String LOGIN = "/api/v1/admin/login-histories";
	private static final String PURGE = "/api/v1/admin/purge-logs";
	private static final String EXPORT = "/export";
	private static final long SUPER_ADMIN_ID = 2L;
	private static final long MEMBER_ID = 10L;
	private static final long OTHER_ID = 11L;
	private static final long OPERATOR_ID = 30L;
	private static final String OPERATOR_LOGIN_ID = "ops_lead";
	/** 엑셀: 머리 정보 다섯 줄(0~4), 빈 줄(5), 칸 이름(6), 줄은 7부터 */
	private static final int COLUMN_ROW = 6;
	private static final int FIRST_ROW = 7;
	private static final DateTimeFormatter SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final String XLSX_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

	@Autowired
	private TestUsers testUsers;

	@Autowired
	private CodeSeed codeSeed;

	@Autowired
	private DatabaseCleaner databaseCleaner;

	@Autowired
	private MenuSeed menuSeed;

	@Autowired
	private ForbiddenWordSeed forbiddenWordSeed;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MemberPurgeApplication memberPurgeApplication;

	private String admin;
	private LocalDateTime base;

	@BeforeEach
	void setUp() {
		// 앞서 돈 테스트의 계정·역할이 남으면(같은 ID 30이 최고 관리자 등) 권한 단언이 틀어진다 (025에서 겪음)
		databaseCleaner.clean();
		codeSeed.restore();
		menuSeed.restore();
		forbiddenWordSeed.restore();
		testUsers.create(1L, "system", null, Role.USER);
		admin = superAdmin();
		testUsers.create(MEMBER_ID, "moa_kim", null, Role.USER);
		testUsers.create(OTHER_ID, "moa_lee", null, Role.USER);
		// 어제 낮: 몇 초·몇 분을 더하고 빼도 같은 날이고, 내려받기 시작 시각보다 앞선다
		base = LocalDate.now().minusDays(1).atTime(12, 0);
	}

	// ---------- US1 세 이력을 지금 조건 그대로 엑셀·PDF로 받는다 ----------

	@Test
	@DisplayName("US1-AC1 작업 종류 \"정지\" 25건을 그 조건으로 엑셀로 받으면 25줄이 화면과 같은 칸·최신순으로 든다")
	void actionHistoryXlsx() {
		seedSuspensions(25);
		action("LOCK", MEMBER_ID, "moa_kim", null, base.minusHours(1));

		MvcTestResult result = export(admin, ACTION, "format=xlsx&actionType=SUSPEND");

		assertThat(result).hasStatus(200).hasHeader(HttpHeaders.CONTENT_TYPE, XLSX_TYPE);
		List<List<String>> sheet = xlsx(result);
		assertThat(sheet.get(COLUMN_ROW)).containsExactly("작업 시각", "작업 종류", "대상 계정", "작업자", "사유", "세부");
		List<List<String>> rows = sheet.subList(FIRST_ROW, sheet.size());
		assertThat(rows).hasSize(25);
		assertThat(rows.getFirst()).containsExactly(seoul(base.plusMinutes(24)), "정지", "moa_kim", "admin", "사유 24",
			"읽기 전용 · 7일");
		assertThat(rows.getLast().getFirst()).isEqualTo(seoul(base));
		assertThat(rows).extracting(row -> row.get(1)).containsOnly("정지");
	}

	@Test
	@DisplayName("US1-AC2 같은 조건을 PDF로 받으면 같은 25줄·같은 칸·같은 순서다")
	void actionHistoryPdf() {
		seedSuspensions(25);

		MvcTestResult result = export(admin, ACTION, "format=pdf&actionType=SUSPEND");

		assertThat(result).hasStatus(200).hasHeader(HttpHeaders.CONTENT_TYPE, "application/pdf");
		String text = pdf(result);
		assertThat(text).contains("작업 시각", "작업 종류", "대상 계정", "작업자", "사유", "세부");
		// 최신순이면 앞 줄을 찾은 자리 다음에 다음 줄이 있다. 처음부터 찾으면 "사유 2"가 앞의 "사유 24"에 걸린다
		int previous = -1;
		for (int i = 24; i >= 0; i--) {
			int position = text.indexOf("사유 " + i, previous + 1);
			assertThat(position).as("사유 %d가 앞 줄 뒤에 있음", i).isNotNegative();
			previous = position;
		}
	}

	@Test
	@DisplayName("US1-AC3 대상 없는 기록은 대상 칸이 비거나(이력 내려받기) 화면처럼 키워드이고, 파기된 값은 \"파기된 계정\"·빈칸, 세부는 화면 문장이다")
	void targetlessAndPurgedRows() {
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "forbidden_word, forbidden_word_type, forbidden_word_action, created_at, updated_at) "
			+ "values ('FORBIDDEN_WORD_CREATE', 2, 'admin', '새욕설', 'PROFANITY', 'BLOCK', ?, ?)", base, base);
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "export_history, export_format, export_conditions, export_row_count, created_at, updated_at) "
			+ "values ('HISTORY_EXPORT', 2, 'admin', 'LOGIN_HISTORY', 'PDF', '{\"success\":false}', 3, ?, ?)",
			base.plusMinutes(1), base.plusMinutes(1));
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "target_user_id, target_login_id, reason, created_at, updated_at) values ('ADMIN_DELETE', 99, null, 10, "
			+ "null, null, ?, ?)", base.plusMinutes(2), base.plusMinutes(2));

		List<List<String>> rows = dataRows(xlsx(export(admin, ACTION, "format=xlsx")));

		assertThat(rows).containsExactly(
			List.of(seoul(base.plusMinutes(2)), "관리자 삭제", "파기된 계정", "파기된 계정", "", ""),
			List.of(seoul(base.plusMinutes(1)), "이력 내려받기", "", "admin", "", "접속 이력 · PDF · 3줄 · 조건: 결과 실패"),
			List.of(seoul(base), "금칙어 추가", "새욕설", "admin", "", "욕설 · 막기"));
	}

	@Test
	@DisplayName("US1-AC4 결과 \"실패\"와 아이디로 거른 접속 이력 엑셀에는 그 아이디의 실패만 화면 칸으로, 아이디·IP는 그대로 든다")
	void loginHistoryXlsx() {
		login("kim", false, "A006", base);
		login("kim", false, "A007", base.plusMinutes(1));
		login("kim", true, null, base.plusMinutes(2));
		login("lee", false, "A006", base.plusMinutes(3));

		List<List<String>> sheet = xlsx(export(admin, LOGIN, "format=xlsx&success=false&loginId=kim"));

		assertThat(sheet.get(COLUMN_ROW)).containsExactly("접속 시각", "아이디", "결과", "IP", "기기");
		assertThat(sheet.subList(FIRST_ROW, sheet.size())).containsExactly(
			List.of(seoul(base.plusMinutes(1)), "kim", "잠긴 계정", "203.0.113.7", "PC · Windows · Chrome"),
			List.of(seoul(base), "kim", "비밀번호 불일치", "203.0.113.7", "PC · Windows · Chrome"));
	}

	@Test
	@DisplayName("US1-AC5 기간과 대상 종류로 거른 파기 이력 PDF에는 조건에 맞는 줄만 화면 칸으로 든다")
	void purgeLogPdf() {
		LocalDate day = base.toLocalDate();
		purgeLog("NOTIFICATION", 111, base);
		purgeLog("NOTIFICATION", 222, base.plusMinutes(1));
		purgeLog("REFRESH_TOKEN", 999, base.plusMinutes(2));
		purgeLog("NOTIFICATION", 888, base.minusDays(3));

		String text = pdf(export(admin, PURGE, "format=pdf&target=NOTIFICATION&from=" + day + "&to=" + day));

		assertThat(text).contains("파기 시각", "대상", "건수", "방법", "처리자", "111", "222", "행 삭제", "정리기")
			.doesNotContain("999", "888", "리프레시 토큰");
		assertThat(text.indexOf("222")).isLessThan(text.indexOf("111"));
	}

	@Test
	@DisplayName("US1-AC6 드로어 링크 조건(대상 계정 ID)으로 받으면 그 계정이 대상인 기록만 든다")
	void drawerLinkCondition() {
		action("LOCK", MEMBER_ID, "moa_kim", null, base);
		action("UNLOCK", MEMBER_ID, "moa_kim", null, base.plusMinutes(1));
		action("LOCK", OTHER_ID, "moa_lee", null, base.plusMinutes(2));

		List<List<String>> sheet = xlsx(export(admin, ACTION, "format=xlsx&targetUserId=" + MEMBER_ID));

		assertThat(dataRows(sheet)).extracting(row -> row.get(2)).containsExactly("moa_kim", "moa_kim");
		assertThat(sheet.get(1)).containsExactly("조건", "대상 계정 ID " + MEMBER_ID);
	}

	@Test
	@DisplayName("US1-AC7 파일 안에 이력 이름, 조건, 만든 시각(Asia/Seoul), 만든 관리자, 줄 수가 있고 이름은 {이력}-{시각}.{형식}이다")
	void headerInfo() {
		login("kim", false, "A006", base);
		LocalDate day = base.toLocalDate();

		MvcTestResult xlsxResult = export(admin, LOGIN, "format=xlsx&success=false&from=" + day + "&to=" + day);
		List<List<String>> sheet = xlsx(xlsxResult);
		assertThat(sheet.get(0)).containsExactly("이력", "접속 이력");
		assertThat(sheet.get(1)).containsExactly("조건", "기간 " + day + " ~ " + day + ", 결과 실패");
		assertThat(sheet.get(2).get(0)).isEqualTo("만든 시각");
		assertThat(sheet.get(2).get(1)).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} \\(Asia/Seoul\\)");
		assertThat(sheet.get(3)).containsExactly("만든 관리자", "admin");
		assertThat(sheet.get(4)).containsExactly("줄 수", "1");
		assertThat(xlsxResult.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
			.matches("attachment; filename=\"login-histories-\\d{8}-\\d{4}\\.xlsx\"");

		MvcTestResult pdfResult = export(admin, LOGIN, "format=pdf");
		assertThat(pdf(pdfResult)).contains("이력: 접속 이력", "조건: 전체", "만든 시각:", "(Asia/Seoul)", "만든 관리자: admin",
			"줄 수: 1");
		assertThat(pdfResult.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
			.matches("attachment; filename=\"login-histories-\\d{8}-\\d{4}\\.pdf\"");
	}

	// ---------- US2 내려받으면 작업 이력에 남는다 ----------

	@Test
	@DisplayName("US2-AC1 결과 \"실패\" 접속 이력 12줄을 엑셀로 받으면 대상 없는 \"이력 내려받기\" 기록 1건이 이력·형식·조건·줄 수와 함께 남는다")
	void recordsExport() {
		for (int i = 0; i < 12; i++) {
			login("kim", false, "A006", base.plusMinutes(i));
		}

		assertThat(export(admin, LOGIN, "format=xlsx&success=false")).hasStatus(200);

		List<Map<String, Object>> records = exportRecords();
		assertThat(records).hasSize(1);
		Map<String, Object> record = records.getFirst();
		assertThat(record.get("actor_user_id")).isEqualTo(SUPER_ADMIN_ID);
		assertThat(record.get("actor_login_id")).isEqualTo("admin");
		assertThat(record.get("target_user_id")).isNull();
		assertThat(record.get("reason")).isNull();
		assertThat(record.get("export_history")).isEqualTo("LOGIN_HISTORY");
		assertThat(record.get("export_format")).isEqualTo("XLSX");
		assertThat(record.get("export_conditions")).isEqualTo("{\"success\":false}");
		assertThat(record.get("export_row_count")).isEqualTo(12);
		assertThat(record.get("created_at")).isNotNull();
		MvcTestResult list = get(admin, ACTION + "?actionType=HISTORY_EXPORT");
		assertThat(list).bodyJson().extractingPath("$.content[0].target").isNull();
		assertThat(list).bodyJson().extractingPath("$.content[0].historyExport.history").isEqualTo("LOGIN_HISTORY");
		assertThat(list).bodyJson().extractingPath("$.content[0].historyExport.conditions.success").isEqualTo(false);
		assertThat(list).bodyJson().extractingPath("$.content[0].historyExport.rowCount").isEqualTo(12);
	}

	@Test
	@DisplayName("US2-AC2 세 이력을 다른 형식으로 한 번씩 받으면 \"이력 내려받기\"로 거른 기록 3건이 각각 맞는 이력·형식·줄 수다")
	void threeRecords() {
		login("kim", false, "A006", base);
		purgeLog("NOTIFICATION", 5, base);
		purgeLog("MEMBER", 1, base.plusMinutes(1));

		assertThat(export(admin, LOGIN, "format=xlsx")).hasStatus(200);
		assertThat(export(admin, PURGE, "format=pdf")).hasStatus(200);
		assertThat(export(admin, ACTION, "format=xlsx")).hasStatus(200);

		MvcTestResult list = get(admin, ACTION + "?actionType=HISTORY_EXPORT");
		assertThat(list).bodyJson().extractingPath("$.totalElements").isEqualTo(3);
		assertThat(list).bodyJson().extractingPath("$.content[*].historyExport.history").asArray()
			.containsExactly("ACTION_HISTORY", "PURGE_LOG", "LOGIN_HISTORY");
		assertThat(list).bodyJson().extractingPath("$.content[*].historyExport.format").asArray()
			.containsExactly("XLSX", "PDF", "XLSX");
		// 작업 이력을 받을 때는 앞의 두 기록이 있었다
		assertThat(list).bodyJson().extractingPath("$.content[*].historyExport.rowCount").asArray()
			.containsExactly(2, 2, 1);
	}

	@Test
	@DisplayName("US2-AC3 작업 이력 자체를 받으면 이번 기록은 파일에 없고 받은 뒤 작업 이력에 1건 남는다")
	void ownRecordNotInFile() {
		action("LOCK", MEMBER_ID, "moa_kim", null, base);
		action("UNLOCK", MEMBER_ID, "moa_kim", null, base.plusMinutes(1));

		List<List<String>> rows = dataRows(xlsx(export(admin, ACTION, "format=xlsx")));

		assertThat(rows).extracting(row -> row.get(1)).containsExactly("잠금 해제", "잠금");
		List<Map<String, Object>> records = exportRecords();
		assertThat(records).hasSize(1);
		assertThat(records.getFirst().get("export_history")).isEqualTo("ACTION_HISTORY");
		assertThat(records.getFirst().get("export_row_count")).isEqualTo(2);
	}

	@Test
	@DisplayName("US2-AC4 작업자 계정이 파기되면 그 \"이력 내려받기\" 기록의 작업자 아이디와 조건 속 같은 아이디만 지워지고 나머지는 남는다")
	void actorPurge() {
		String operator = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "LOGIN_HISTORY_READ");
		login(OPERATOR_LOGIN_ID, false, "A006", base);
		assertThat(export(operator, LOGIN, "format=pdf&loginId=" + OPERATOR_LOGIN_ID)).hasStatus(200);
		assertThat(
			export(admin, ACTION, "format=xlsx&actorLoginId=" + OPERATOR_LOGIN_ID + "&targetUserId=" + MEMBER_ID))
			.hasStatus(200);
		// 관리자가 지운 관리자 계정은 파기되지 않는다(023 "알려진 한계"). 회원으로 바꾼 뒤 지워 파기 경로에 태운다
		assertThat(
			mvc.put().uri("/api/v1/admin/users/" + OPERATOR_ID + "/role").header(HttpHeaders.AUTHORIZATION, admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}").exchange())
			.hasStatus(200);
		assertThat(mvc.delete().uri("/api/v1/admin/users/" + OPERATOR_ID).header(HttpHeaders.AUTHORIZATION, admin)
			.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"퇴사\"}").exchange()).hasStatus(204);
		jdbcTemplate.update("update tb_user set deleted_at = ? where id = ?", LocalDateTime.now().minusDays(31),
			OPERATOR_ID);

		memberPurgeApplication.purgeDue();

		Map<String, Object> byOperator = jdbcTemplate.queryForMap("select * from tb_admin_action_history "
			+ "where action_type = 'HISTORY_EXPORT' and actor_user_id = ?", OPERATOR_ID);
		assertThat(byOperator.get("actor_login_id")).isNull();
		assertThat(byOperator.get("export_history")).isEqualTo("LOGIN_HISTORY");
		assertThat(byOperator.get("export_format")).isEqualTo("PDF");
		assertThat(byOperator.get("export_row_count")).isEqualTo(1);
		assertThat((String)byOperator.get("export_conditions")).doesNotContain(OPERATOR_LOGIN_ID)
			.contains("(파기된 계정)");
		Map<String, Object> byAdmin = jdbcTemplate.queryForMap("select * from tb_admin_action_history "
			+ "where action_type = 'HISTORY_EXPORT' and actor_user_id = ?", SUPER_ADMIN_ID);
		assertThat(byAdmin.get("actor_login_id")).isEqualTo("admin");
		assertThat((String)byAdmin.get("export_conditions")).doesNotContain(OPERATOR_LOGIN_ID)
			.contains("(파기된 계정)").contains("\"targetUserId\": " + MEMBER_ID);
	}

	// ---------- US3 한도를 넘으면 막고, 0줄은 빈 파일 ----------

	@Test
	@DisplayName("US3-AC1 조건에 맞는 접속 이력이 PDF 최대 줄 수(2,000)보다 많으면 파일 없이 400 B801이다")
	void tooManyRows() {
		seedLogins(2_001, base);

		MvcTestResult result = export(admin, LOGIN, "format=pdf");

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("B801");
		assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON);
	}

	@Test
	@DisplayName("US3-AC2 한도로 막히면 \"이력 내려받기\" 기록이 남지 않는다")
	void tooManyRowsNoRecord() {
		seedLogins(2_001, base);

		assertThat(export(admin, LOGIN, "format=pdf")).hasStatus(400);

		assertThat(exportRecords()).isEmpty();
	}

	@Test
	@DisplayName("US3-AC3 막힌 뒤 기간을 좁혀 한도 안으로 들어오면 받고 기록이 1건 남는다")
	void narrowThenExport() {
		seedLogins(1_500, base);
		seedLogins(501, base.minusDays(2));
		assertThat(export(admin, LOGIN, "format=pdf")).hasStatus(400);
		LocalDate day = base.toLocalDate();

		MvcTestResult result = export(admin, LOGIN, "format=pdf&from=" + day + "&to=" + day);

		assertThat(result).hasStatus(200);
		assertThat(pdf(result)).contains("줄 수: 1,500");
		List<Map<String, Object>> records = exportRecords();
		assertThat(records).hasSize(1);
		assertThat(records.getFirst().get("export_row_count")).isEqualTo(1_500);
	}

	@Test
	@DisplayName("US3-AC4 조건에 맞는 파기 이력이 없으면 칸 이름 줄만 있는 엑셀을 받고 줄 수 0인 기록이 남는다")
	void emptyExport() {
		purgeLog("NOTIFICATION", 5, base);

		List<List<String>> sheet = xlsx(export(admin, PURGE, "format=xlsx&target=INQUIRY"));

		assertThat(sheet.get(COLUMN_ROW)).containsExactly("파기 시각", "대상", "건수", "방법", "처리자");
		assertThat(sheet).hasSize(COLUMN_ROW + 1);
		assertThat(sheet.get(4)).containsExactly("줄 수", "0");
		List<Map<String, Object>> records = exportRecords();
		assertThat(records).hasSize(1);
		assertThat(records.getFirst().get("export_row_count")).isEqualTo(0);
	}

	// ---------- US4 그 이력을 볼 권한이 있는 관리자만 ----------

	@Test
	@DisplayName("US4-AC1 접속 이력 조회 권한만 받은 운영자는 접속 이력을 받는다")
	void operatorWithLoginHistoryPermission() {
		String operator = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "LOGIN_HISTORY_READ");
		login("kim", false, "A006", base);

		MvcTestResult result = export(operator, LOGIN, "format=xlsx");

		assertThat(result).hasStatus(200);
		assertThat(xlsx(result).get(3)).containsExactly("만든 관리자", OPERATOR_LOGIN_ID);
	}

	@Test
	@DisplayName("US4-AC2 그 운영자가 작업 이력·파기 이력을 받으려 하면 403 A005이고 파일도 기록도 없다")
	void operatorWithoutPermission() {
		String operator = operator(OPERATOR_ID, OPERATOR_LOGIN_ID, "LOGIN_HISTORY_READ");
		action("LOCK", MEMBER_ID, "moa_kim", null, base);
		purgeLog("NOTIFICATION", 5, base);

		for (MvcTestResult result : List.of(export(operator, ACTION, "format=xlsx"),
			export(operator, PURGE, "format=pdf"))) {
			assertThat(result).hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("A005");
		}
		assertThat(exportRecords()).isEmpty();
	}

	@Test
	@DisplayName("US4-AC3 최고 관리자는 세 이력을 모두 받는다")
	void superAdminExportsAll() {
		for (String path : List.of(ACTION, LOGIN, PURGE)) {
			assertThat(export(admin, path, "format=xlsx")).hasStatus(200);
		}
		assertThat(exportRecords()).hasSize(3);
	}

	@Test
	@DisplayName("US4-AC4 로그인하지 않으면 401 A001, 회원이면 403 A005다")
	void anonymousAndMember() {
		for (String path : List.of(ACTION, LOGIN, PURGE)) {
			assertThat(mvc.get().uri(path + EXPORT + "?format=xlsx").exchange()).hasStatus(401).bodyJson()
				.extractingPath("$.code").isEqualTo("A001");
			assertThat(export(bearer(MEMBER_ID, Role.USER.name()), path, "format=xlsx")).hasStatus(403).bodyJson()
				.extractingPath("$.code").isEqualTo("A005");
		}
		assertThat(exportRecords()).isEmpty();
	}

	@Test
	@DisplayName("계약: format이 없거나 xlsx·pdf가 아니거나 시작일이 종료일보다 늦으면 400 V001이고 기록이 없다")
	void invalidInput() {
		for (String query : List.of("", "format=csv", "format=xlsx&from=2026-12-27&to=2026-12-01")) {
			assertThat(export(admin, LOGIN, query)).hasStatus(400).bodyJson().extractingPath("$.code")
				.isEqualTo("V001");
		}
		assertThat(exportRecords()).isEmpty();
	}

	// ---------- 도우미 ----------

	private MvcTestResult export(String bearer, String path, String query) {
		return mvc.get().uri(path + EXPORT + (query.isEmpty() ? "" : "?" + query))
			.header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private MvcTestResult get(String bearer, String uri) {
		return mvc.get().uri(uri).header(HttpHeaders.AUTHORIZATION, bearer).exchange();
	}

	private void seedSuspensions(int count) {
		for (int i = 0; i < count; i++) {
			jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
				+ "target_user_id, target_login_id, reason, suspension_type, suspension_period, created_at, "
				+ "updated_at) values ('SUSPEND', 2, 'admin', 10, 'moa_kim', ?, 'READ_ONLY', 'DAYS_7', ?, ?)",
				"사유 " + i,
				base.plusMinutes(i), base.plusMinutes(i));
		}
	}

	private void action(String type, long targetId, String targetLoginId, String reason, LocalDateTime createdAt) {
		jdbcTemplate.update("insert into tb_admin_action_history (action_type, actor_user_id, actor_login_id, "
			+ "target_user_id, target_login_id, reason, created_at, updated_at) values (?, 2, 'admin', ?, ?, ?, ?, ?)",
			type, targetId, targetLoginId, reason, createdAt, createdAt);
	}

	private void login(String loginId, boolean success, String failureCode, LocalDateTime createdAt) {
		jdbcTemplate.update("insert into tb_login_history (user_id, login_id, success, failure_code, ip, device_type, "
			+ "os, browser, created_at, updated_at) values (null, ?, ?, ?, '203.0.113.7', 'PC', 'Windows', 'Chrome', "
			+ "?, ?)", loginId, success, failureCode, createdAt, createdAt);
	}

	/** 같은 시각에 여러 줄: 키셋(시각, ID)이 같은 시각의 줄을 빠뜨리거나 겹치지 않아야 한다 */
	private void seedLogins(int count, LocalDateTime createdAt) {
		List<Object[]> rows = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			rows.add(new Object[] {"user" + i, createdAt.minusSeconds(i % 7), createdAt.minusSeconds(i % 7)});
		}
		jdbcTemplate.batchUpdate("insert into tb_login_history (user_id, login_id, success, failure_code, ip, "
			+ "device_type, os, browser, created_at, updated_at) values (null, ?, false, 'A006', '203.0.113.7', 'PC', "
			+ "'Windows', 'Chrome', ?, ?)", rows);
	}

	private void purgeLog(String target, int count, LocalDateTime createdAt) {
		jdbcTemplate.update("insert into tb_purge_log (target, purge_method, purged_count, actor_type, created_at, "
			+ "updated_at) values (?, 'ROW_DELETE', ?, 'SCHEDULER', ?, ?)", target, count, createdAt, createdAt);
	}

	private List<Map<String, Object>> exportRecords() {
		return jdbcTemplate.queryForList(
			"select * from tb_admin_action_history where action_type = 'HISTORY_EXPORT' order by id");
	}

	private static List<List<String>> dataRows(List<List<String>> sheet) {
		return sheet.subList(FIRST_ROW, sheet.size());
	}

	/** 엑셀 첫 시트의 모든 줄(빈 줄은 빈 목록) */
	private static List<List<String>> xlsx(MvcTestResult result) {
		assertThat(result).hasStatus(200);
		try (XSSFWorkbook workbook = new XSSFWorkbook(
			new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
			XSSFSheet sheet = workbook.getSheetAt(0);
			DataFormatter formatter = new DataFormatter();
			List<List<String>> rows = new ArrayList<>();
			for (int r = 0; r <= sheet.getLastRowNum(); r++) {
				Row row = sheet.getRow(r);
				List<String> cells = new ArrayList<>();
				if (row != null) {
					for (int c = 0; c < row.getLastCellNum(); c++) {
						cells.add(row.getCell(c) == null ? "" : formatter.formatCellValue(row.getCell(c)));
					}
				}
				rows.add(cells);
			}
			return rows;
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	/** PDF 모든 쪽의 글 */
	private static String pdf(MvcTestResult result) {
		assertThat(result).hasStatus(200);
		try {
			PdfReader reader = new PdfReader(result.getResponse().getContentAsByteArray());
			try {
				PdfTextExtractor extractor = new PdfTextExtractor(reader);
				StringBuilder text = new StringBuilder();
				for (int i = 1; i <= reader.getNumberOfPages(); i++) {
					text.append(extractor.getTextFromPage(i)).append('\n');
				}
				return text.toString();
			} finally {
				reader.close();
			}
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	/** 저장된 시각(서버 시간대)을 파일과 같은 Asia/Seoul 글로 */
	private static String seoul(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneId.of("Asia/Seoul")).format(SECONDS);
	}
}
