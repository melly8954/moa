package com.moa.api.service.historyexport;

import java.text.NumberFormat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 파일에 쓰는 문구 (specs/026-history-export research R8). 키는 frontend/messages/ko.json의 경로이고 값은 그 문구와 같다.
 * 화면과 사본이 다르게 읽히지 않게 HistoryExportLabelsTest가 ko.json과 맞춰 본다. 문구를 바꾸면 둘을 함께 바꾼다.
 * 자리표시({name})는 ko.json과 같고, 숫자는 화면(next-intl)처럼 천 단위 쉼표를 붙인다.
 */
public final class HistoryExportLabels {

	private static final Map<String, String> TEXTS;

	static {
		Map<String, String> texts = new LinkedHashMap<>();
		// 내려받기 (026)
		texts.put("historyExport.histories.ACTION_HISTORY", "작업 이력");
		texts.put("historyExport.histories.LOGIN_HISTORY", "접속 이력");
		texts.put("historyExport.histories.PURGE_LOG", "파기 이력");
		texts.put("historyExport.formats.XLSX", "엑셀");
		texts.put("historyExport.formats.PDF", "PDF");
		texts.put("historyExport.all", "전체");
		texts.put("historyExport.header.history", "이력");
		texts.put("historyExport.header.conditions", "조건");
		texts.put("historyExport.header.createdAt", "만든 시각");
		texts.put("historyExport.header.createdBy", "만든 관리자");
		texts.put("historyExport.header.rowCount", "줄 수");
		texts.put("historyExport.condition", "{label} {value}");
		texts.put("historyExport.period", "{from} ~ {to}");
		texts.put("historyExport.conditionsLine", "조건: {conditions}");
		texts.put("historyExport.conditions.period", "기간");
		texts.put("historyExport.conditions.actionType", "작업 종류");
		texts.put("historyExport.conditions.actorLoginId", "작업자 아이디");
		texts.put("historyExport.conditions.targetLoginId", "대상 아이디");
		texts.put("historyExport.conditions.targetUserId", "대상 계정 ID");
		texts.put("historyExport.conditions.success", "결과");
		texts.put("historyExport.conditions.loginId", "아이디");
		texts.put("historyExport.conditions.userId", "사용자 ID");
		texts.put("historyExport.conditions.target", "대상");

		// 작업 이력 (023 화면)
		texts.put("adminActionHistory.createdAt", "작업 시각");
		texts.put("adminActionHistory.actionType", "작업 종류");
		texts.put("adminActionHistory.target", "대상 계정");
		texts.put("adminActionHistory.actor", "작업자");
		texts.put("adminActionHistory.reason", "사유");
		texts.put("adminActionHistory.details", "세부");
		texts.put("adminActionHistory.purgedAccount", "파기된 계정");
		texts.put("adminActionHistory.self", "본인");
		texts.put("adminActionHistory.actionTypes.SUSPEND", "정지");
		texts.put("adminActionHistory.actionTypes.SUSPENSION_CHANGE", "정지 변경");
		texts.put("adminActionHistory.actionTypes.SUSPENSION_RELEASE", "정지 해제");
		texts.put("adminActionHistory.actionTypes.ADMIN_DELETE", "관리자 삭제");
		texts.put("adminActionHistory.actionTypes.RESTORE", "복구");
		texts.put("adminActionHistory.actionTypes.LOCK", "잠금");
		texts.put("adminActionHistory.actionTypes.UNLOCK", "잠금 해제");
		texts.put("adminActionHistory.actionTypes.LOGIN_FAILURE_UNLOCK", "로그인 실패 잠금 풀기");
		texts.put("adminActionHistory.actionTypes.WITHDRAWAL_REQUEST", "탈퇴 신청");
		texts.put("adminActionHistory.actionTypes.WITHDRAWAL_CANCEL", "탈퇴 취소");
		texts.put("adminActionHistory.actionTypes.FORBIDDEN_WORD_CREATE", "금칙어 추가");
		texts.put("adminActionHistory.actionTypes.FORBIDDEN_WORD_UPDATE", "금칙어 수정");
		texts.put("adminActionHistory.actionTypes.FORBIDDEN_WORD_DELETE", "금칙어 삭제");
		texts.put("adminActionHistory.actionTypes.FORBIDDEN_WORD_BULK_CREATE", "금칙어 일괄 등록");
		texts.put("adminActionHistory.actionTypes.HISTORY_EXPORT", "이력 내려받기");
		texts.put("adminActionHistory.suspensionTypes.READ_ONLY", "읽기 전용");
		texts.put("adminActionHistory.suspensionTypes.ACCESS_BLOCKED", "접속 차단");
		texts.put("adminActionHistory.suspensionPeriods.DAYS_1", "1일");
		texts.put("adminActionHistory.suspensionPeriods.DAYS_3", "3일");
		texts.put("adminActionHistory.suspensionPeriods.DAYS_7", "7일");
		texts.put("adminActionHistory.suspensionPeriods.DAYS_30", "30일");
		texts.put("adminActionHistory.suspensionPeriods.PERMANENT", "영구");
		texts.put("adminActionHistory.restoreLocks.NONE", "잠금 없음");
		texts.put("adminActionHistory.restoreLocks.UNLOCKED", "잠금도 함께 풂");
		texts.put("adminActionHistory.restoreLocks.KEPT", "잠금은 그대로 둠");
		texts.put("adminActionHistory.detail.suspendUntil", "{suspension} · {endsAt}까지");
		texts.put("adminActionHistory.detail.change", "{previous} → {next}");
		texts.put("adminActionHistory.detail.release", "푼 정지: {suspension}");
		texts.put("adminActionHistory.detail.forbiddenWord", "{type} · {action}");
		texts.put("adminActionHistory.detail.forbiddenWordChange", "{previous} → {next}");
		texts.put("adminActionHistory.detail.bulkTarget", "{created}개 등록, {skipped}개 건너뜀");
		texts.put("adminActionHistory.detail.historyExport", "{history} · {format} · {rowCount, number}줄");
		// 금칙어 (025 화면)
		texts.put("forbiddenWord.types.PROFANITY", "욕설");
		texts.put("forbiddenWord.types.RESERVED", "예약어");
		texts.put("forbiddenWord.types.EXCEPTION", "예외 단어");
		texts.put("forbiddenWord.actions.BLOCK", "막기");
		texts.put("forbiddenWord.actions.MASK", "가리기");

		// 접속 이력 (005 화면)
		texts.put("loginHistory.title", "접속 이력");
		texts.put("loginHistory.createdAt", "접속 시각");
		texts.put("loginHistory.loginId", "아이디");
		texts.put("loginHistory.result", "결과");
		texts.put("loginHistory.ip", "IP");
		texts.put("loginHistory.device", "기기");
		texts.put("loginHistory.succeeded", "성공");
		texts.put("loginHistory.failed", "실패");
		texts.put("loginHistory.failedWithCode", "실패 ({code})");
		texts.put("loginHistory.failure.A006", "비밀번호 불일치");
		texts.put("loginHistory.failure.A007", "잠긴 계정");
		texts.put("loginHistory.failure.A009", "소셜 로그인 오류");
		texts.put("loginHistory.failure.A014", "이메일 미인증(소셜)");
		texts.put("loginHistory.failure.A015", "이메일 중복(소셜)");
		texts.put("loginHistory.failure.A401", "탈퇴 유예 중");
		texts.put("loginHistory.failure.A402", "복구 기간 만료");
		texts.put("loginHistory.failure.A404", "관리자가 삭제한 계정");
		texts.put("loginHistory.failure.A405", "이용 정지");
		texts.put("loginHistory.failure.A501", "임시 잠금");

		// 파기 이력 (013 화면)
		texts.put("purgeLog.createdAt", "파기 시각");
		texts.put("purgeLog.target", "대상");
		texts.put("purgeLog.count", "건수");
		texts.put("purgeLog.method", "방법");
		texts.put("purgeLog.actor", "처리자");
		texts.put("purgeLog.targets.LOGIN_HISTORY", "접속 이력");
		texts.put("purgeLog.targets.NOTIFICATION", "알림");
		texts.put("purgeLog.targets.REFRESH_TOKEN", "리프레시 토큰");
		texts.put("purgeLog.targets.RICH_TEXT_IMAGE", "본문 이미지");
		texts.put("purgeLog.targets.MEMBER", "회원");
		texts.put("purgeLog.targets.INQUIRY", "1:1 문의");
		texts.put("purgeLog.targets.EMAIL_VERIFICATION", "이메일 인증 코드");
		texts.put("purgeLog.targets.LOGIN_FAILURE", "로그인 실패 기록");
		texts.put("purgeLog.targets.ADMIN_ACTION_HISTORY", "관리자 작업 이력");
		texts.put("purgeLog.methods.ROW_DELETE", "행 삭제");
		texts.put("purgeLog.methods.COLUMN_ERASE", "개인정보 열 삭제");
		texts.put("purgeLog.actors.SCHEDULER", "정리기");
		texts.put("purgeLog.actors.PERSON", "사람");
		TEXTS = Collections.unmodifiableMap(texts);
	}

	private HistoryExportLabels() {
		// 정적 메서드만 쓴다
	}

	/** 모든 문구 (ko.json 경로 → 값). 맞춤 테스트가 쓴다 */
	public static Map<String, String> all() {
		return TEXTS;
	}

	public static boolean has(String key) {
		return TEXTS.containsKey(key);
	}

	/**
	 * @throws IllegalArgumentException 없는 키면 (새 enum 값의 문구를 빠뜨린 것이다)
	 */
	public static String text(String key) {
		String text = TEXTS.get(key);
		if (text == null) {
			throw new IllegalArgumentException("내려받기 문구가 없다: " + key);
		}
		return text;
	}

	/** 천 단위 쉼표 (화면 next-intl의 숫자와 같다) */
	public static String number(Number value) {
		return NumberFormat.getIntegerInstance(Locale.KOREA).format(value);
	}

	/** 자리표시를 값으로 바꾼다. 숫자는 천 단위 쉼표를 붙인다 */
	public static String text(String key, Map<String, ?> values) {
		String text = text(key);
		for (Map.Entry<String, ?> entry : values.entrySet()) {
			Object value = entry.getValue();
			String shown = value instanceof Number number ? number(number) : String.valueOf(value);
			// 화면 ko.json과 같은 ICU 꼴: {이름}과 {이름, number}(천 단위 쉼표)를 모두 바꾼다
			text = text.replace("{" + entry.getKey() + ", number}", shown).replace("{" + entry.getKey() + "}", shown);
		}
		return text;
	}
}
