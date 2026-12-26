-- moa: 관리자 작업 이력 종류에 탈퇴 신청(WITHDRAWAL_REQUEST)·탈퇴 취소(WITHDRAWAL_CANCEL)를 더한다.
-- 스펙 specs/018-member-withdrawal (US6, FR-032·FR-033), specs/023-admin-action-history FR-001 (2026-12-27)
-- 열 COMMENT만 고친다. 타입·NULL 여부는 V24 그대로다 (docs/db.md "COMMENT")
ALTER TABLE tb_admin_action_history
    MODIFY COLUMN action_type VARCHAR(30) NOT NULL COMMENT '작업 종류 (SUSPEND, SUSPENSION_CHANGE, SUSPENSION_RELEASE, ADMIN_DELETE, RESTORE, LOCK, UNLOCK, LOGIN_FAILURE_UNLOCK, WITHDRAWAL_REQUEST, WITHDRAWAL_CANCEL)';
