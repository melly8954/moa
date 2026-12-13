package com.moa.api.service.actionhistory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;

import com.moa.api.dto.actionhistory.AdminActionHistoryFilter;
import com.moa.api.dto.actionhistory.AdminActionRecord;
import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.entity.actionhistory.AdminActionHistory;
import com.moa.api.repository.reader.actionhistory.AdminActionHistoryReader;
import com.moa.api.repository.writer.actionhistory.AdminActionHistoryWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

/** 작업 종류별로 채우는 칸 (specs/023-admin-action-history data-model "작업 종류별로 채우는 칸"). US1 보조 */
class AdminActionHistoryServiceTest {

	private static final AccountSnapshot ACTOR = new AccountSnapshot(2L, "admin", null, null);
	private static final AccountSnapshot MEMBER = new AccountSnapshot(10L, "kim_user", "킴", "0001");
	private static final LocalDateTime ENDS_AT = LocalDateTime.of(2026, 12, 21, 10, 15);
	private static final SuspensionDto READ_ONLY_7 = new SuspensionDto(1L, SuspensionType.READ_ONLY,
		SuspensionPeriod.DAYS_7, ENDS_AT.minusDays(7), ENDS_AT, "욕설 반복");
	private static final SuspensionDto BLOCKED_PERMANENT = new SuspensionDto(2L, SuspensionType.ACCESS_BLOCKED,
		SuspensionPeriod.PERMANENT, ENDS_AT, null, "운영 정책 위반");

	private final AdminActionHistoryReader reader = mock(AdminActionHistoryReader.class);
	private final AdminActionHistoryWriter writer = mock(AdminActionHistoryWriter.class);
	private final AdminActionHistoryService service = new AdminActionHistoryService(reader, writer);

	@Test
	@DisplayName("US1-AC1 정지는 사유와 정지 종류·기간·끝 시각을 채우고 바뀌기 전 정지와 잠금 처리는 비운다")
	void suspend() {
		AdminActionHistory saved = record(AdminActionRecord.suspend(ACTOR, MEMBER, READ_ONLY_7));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.SUSPEND);
		assertThat(saved.getActorUserId()).isEqualTo(2L);
		assertThat(saved.getActorLoginId()).isEqualTo("admin");
		assertThat(saved.getTargetUserId()).isEqualTo(10L);
		assertThat(saved.getTargetLoginId()).isEqualTo("kim_user");
		assertThat(saved.getTargetNickname()).isEqualTo("킴");
		assertThat(saved.getTargetNicknameTag()).isEqualTo("0001");
		assertThat(saved.getReason()).isEqualTo("욕설 반복");
		assertThat(saved.getSuspensionType()).isEqualTo(SuspensionType.READ_ONLY);
		assertThat(saved.getSuspensionPeriod()).isEqualTo(SuspensionPeriod.DAYS_7);
		assertThat(saved.getSuspensionEndsAt()).isEqualTo(ENDS_AT);
		assertThat(saved.getPreviousSuspensionType()).isNull();
		assertThat(saved.getPreviousSuspensionPeriod()).isNull();
		assertThat(saved.getRestoreLock()).isNull();
	}

	@Test
	@DisplayName("US1-AC2 정지 변경은 새 정지와 바뀌기 전 정지의 종류·기간을 채운다")
	void changeSuspension() {
		AdminActionHistory saved = record(
			AdminActionRecord.changeSuspension(ACTOR, MEMBER, BLOCKED_PERMANENT, READ_ONLY_7));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.SUSPENSION_CHANGE);
		assertThat(saved.getReason()).isEqualTo("운영 정책 위반");
		assertThat(saved.getSuspensionType()).isEqualTo(SuspensionType.ACCESS_BLOCKED);
		assertThat(saved.getSuspensionPeriod()).isEqualTo(SuspensionPeriod.PERMANENT);
		assertThat(saved.getSuspensionEndsAt()).isNull();
		assertThat(saved.getPreviousSuspensionType()).isEqualTo(SuspensionType.READ_ONLY);
		assertThat(saved.getPreviousSuspensionPeriod()).isEqualTo(SuspensionPeriod.DAYS_7);
		assertThat(saved.getRestoreLock()).isNull();
	}

	@Test
	@DisplayName("US1-AC3 정지 해제는 푼 정지의 종류·기간만 채우고 사유와 끝 시각은 비운다")
	void releaseSuspension() {
		AdminActionHistory saved = record(AdminActionRecord.releaseSuspension(ACTOR, MEMBER, READ_ONLY_7));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.SUSPENSION_RELEASE);
		assertThat(saved.getReason()).isNull();
		assertThat(saved.getSuspensionType()).isEqualTo(SuspensionType.READ_ONLY);
		assertThat(saved.getSuspensionPeriod()).isEqualTo(SuspensionPeriod.DAYS_7);
		assertThat(saved.getSuspensionEndsAt()).isNull();
		assertThat(saved.getPreviousSuspensionType()).isNull();
	}

	@Test
	@DisplayName("US1-AC4 관리자 삭제는 사유만 채우고 세부는 모두 비운다")
	void adminDelete() {
		AdminActionHistory saved = record(AdminActionRecord.adminDelete(ACTOR, MEMBER, "스팸 계정"));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.ADMIN_DELETE);
		assertThat(saved.getReason()).isEqualTo("스팸 계정");
		assertNoDetails(saved);
	}

	@Test
	@DisplayName("US1-AC6 복구는 잠금 처리만 채우고 사유와 정지 세부는 비운다")
	void restore() {
		AdminActionHistory saved = record(AdminActionRecord.restore(ACTOR, MEMBER, RestoreLock.UNLOCKED));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.RESTORE);
		assertThat(saved.getReason()).isNull();
		assertThat(saved.getRestoreLock()).isEqualTo(RestoreLock.UNLOCKED);
		assertThat(saved.getSuspensionType()).isNull();
		assertThat(saved.getPreviousSuspensionType()).isNull();
	}

	@Test
	@DisplayName("US1-AC8 잠금은 사유·세부가 없고 프로필 없는 계정은 닉네임#태그가 빈다")
	void lockWithoutProfile() {
		AccountSnapshot operator = new AccountSnapshot(20L, "ops_admin", null, null);

		AdminActionHistory saved = record(AdminActionRecord.lock(ACTOR, operator));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.LOCK);
		assertThat(saved.getTargetLoginId()).isEqualTo("ops_admin");
		assertThat(saved.getTargetNickname()).isNull();
		assertThat(saved.getTargetNicknameTag()).isNull();
		assertThat(saved.getReason()).isNull();
		assertNoDetails(saved);
	}

	@Test
	@DisplayName("US1-AC9 잠금 해제는 사유·세부가 없다")
	void unlock() {
		AdminActionHistory saved = record(AdminActionRecord.unlock(ACTOR, MEMBER));

		assertThat(saved.getActionType()).isEqualTo(AdminActionType.UNLOCK);
		assertThat(saved.getReason()).isNull();
		assertNoDetails(saved);
	}

	@Test
	@DisplayName("US3-AC2 시작일이 종료일보다 늦으면 V001로 막고 조회하지 않는다")
	void fromAfterTo() {
		AdminActionHistoryFilter filter = new AdminActionHistoryFilter(LocalDate.of(2026, 12, 12),
			LocalDate.of(2026, 12, 5), null, null, null, null);

		assertThatThrownBy(() -> service.getPage(filter, PageRequest.of(0, 20)))
			.isInstanceOfSatisfying(ServiceException.class,
				ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
		verifyNoInteractions(reader);
	}

	@Test
	@DisplayName("작업 이력의 toString에는 아이디·닉네임·사유가 없다")
	void toStringHidesPersonalData() {
		AdminActionRecord record = AdminActionRecord.suspend(ACTOR, MEMBER, READ_ONLY_7);

		assertThat(record.toString()).doesNotContain("kim_user", "킴", "욕설", "admin");
		assertThat(MEMBER.toString()).doesNotContain("kim_user", "킴", "0001");
	}

	private AdminActionHistory record(AdminActionRecord record) {
		service.record(record);
		ArgumentCaptor<AdminActionHistory> captor = ArgumentCaptor.forClass(AdminActionHistory.class);
		verify(writer).save(captor.capture());
		return captor.getValue();
	}

	private static void assertNoDetails(AdminActionHistory saved) {
		assertThat(saved.getSuspensionType()).isNull();
		assertThat(saved.getSuspensionPeriod()).isNull();
		assertThat(saved.getSuspensionEndsAt()).isNull();
		assertThat(saved.getPreviousSuspensionType()).isNull();
		assertThat(saved.getPreviousSuspensionPeriod()).isNull();
		assertThat(saved.getRestoreLock()).isNull();
	}
}
