-- moa: 가입 코드 대신 보내는 관리자 삭제 안내 메일 종류. 스펙 specs/018-member-withdrawal (US5-AC14), specs/019-basic-signup (FR-005)
-- 021 V20(회원 정지) 다음이다. 값만 늘어 열 COMMENT를 고친다. 타입·NULL 여부는 V16 그대로 옮겨 적는다 (docs/db.md "COMMENT")
ALTER TABLE tb_email_verification
    MODIFY COLUMN mail_kind VARCHAR(20) NOT NULL COMMENT '보낸 메일 (CODE, ALREADY_REGISTERED, DELETED_BY_ADMIN, NONE)';
