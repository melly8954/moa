-- moa: 사용자 메뉴에서 고객센터를 뺀다. 스펙 specs/020-ui-foundation (FR-006, FR-026, 2026-12-06)
-- 고객센터는 메뉴 띠가 아니라 설정 화면(프로필 줄 톱니)에서 연다. 화면(/support)과 연결 화면(SUPPORT)은 그대로 둔다
-- 메뉴는 관리자가 화면에서 고치는 데이터라 V14가 넣은 그대로인 행(이름·대상이 같고 지워지지 않은 행)만 소프트 삭제한다 (docs/db.md "마이그레이션")
UPDATE tb_menu
SET deleted_at = NOW(6), deleted_by = 1, updated_at = NOW(6), updated_by = 1
WHERE screen_key = 'SUPPORT' AND audience = 'USER' AND name = '고객센터' AND parent_id IS NULL AND deleted_at IS NULL;
