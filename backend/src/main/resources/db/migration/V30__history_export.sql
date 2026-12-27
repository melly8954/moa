-- moa: 이력 내보내기 기록 칸. 스펙 specs/026-history-export (FR-009)
-- 내려받기는 대상 계정이 없는 작업 이력이다(025가 연 방식). 만든 파일은 저장하지 않는다
ALTER TABLE tb_admin_action_history
    MODIFY action_type VARCHAR(30) NOT NULL COMMENT '작업 종류 (SUSPEND, SUSPENSION_CHANGE, SUSPENSION_RELEASE, ADMIN_DELETE, RESTORE, LOCK, UNLOCK, LOGIN_FAILURE_UNLOCK, WITHDRAWAL_REQUEST, WITHDRAWAL_CANCEL, FORBIDDEN_WORD_CREATE, FORBIDDEN_WORD_UPDATE, FORBIDDEN_WORD_DELETE, FORBIDDEN_WORD_BULK_CREATE, HISTORY_EXPORT)',
    ADD COLUMN export_history VARCHAR(20) NULL COMMENT '내려받은 이력 (ACTION_HISTORY, LOGIN_HISTORY, PURGE_LOG; NULL: 이력 내려받기 아님)' AFTER bulk_skipped_count,
    ADD COLUMN export_format VARCHAR(10) NULL COMMENT '내려받은 형식 (XLSX, PDF; NULL: 이력 내려받기 아님)' AFTER export_history,
    ADD COLUMN export_conditions VARCHAR(1000) NULL COMMENT '내려받을 때의 검색 조건 JSON (조건 없으면 {}; 파기된 계정 아이디는 바꿔 둔다; NULL: 이력 내려받기 아님)' AFTER export_format,
    ADD COLUMN export_row_count INT NULL COMMENT '내려받은 줄 수 (0 포함; NULL: 이력 내려받기 아님)' AFTER export_conditions;
