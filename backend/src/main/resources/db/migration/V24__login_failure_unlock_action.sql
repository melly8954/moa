-- moa: 관리자 작업 이력 종류에 로그인 실패 잠금 풀기(LOGIN_FAILURE_UNLOCK)를 더한다.
-- 스펙 specs/019-basic-signup FR-026, specs/023-admin-action-history FR-001 (2026-12-27)
-- 열 COMMENT만 고친다. 타입·NULL 여부는 V23 그대로다 (docs/db.md "COMMENT")
ALTER TABLE tb_admin_action_history
    MODIFY COLUMN action_type VARCHAR(30) NOT NULL COMMENT '작업 종류 (SUSPEND, SUSPENSION_CHANGE, SUSPENSION_RELEASE, ADMIN_DELETE, RESTORE, LOCK, UNLOCK, LOGIN_FAILURE_UNLOCK)';
