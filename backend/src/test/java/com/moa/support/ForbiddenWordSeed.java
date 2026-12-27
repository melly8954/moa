package com.moa.support;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationInitializer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.moa.api.application.v1.forbiddenword.ForbiddenWordAdminApplication;

/**
 * 금칙어를 처음 배포할 때의 목록(V29 처음 목록)으로 되돌리고 검사 묶음을 다시 읽는다 (specs/025-forbidden-words research R6).
 * DatabaseCleaner가 마이그레이션 시드까지 지우므로, 예약어·욕설에 기대는 테스트는 @BeforeEach에서 부른다.
 * MenuSeed처럼 마이그레이션이 끝난 직후의 표를 한 번 찍어 두고 그대로 되돌린다.
 */
@Component
public class ForbiddenWordSeed {

	private final JdbcTemplate jdbcTemplate;
	private final ForbiddenWordAdminApplication forbiddenWordAdminApplication;
	private final List<Map<String, Object>> initialRows;

	public ForbiddenWordSeed(JdbcTemplate jdbcTemplate, ForbiddenWordAdminApplication forbiddenWordAdminApplication,
		FlywayMigrationInitializer migrated) {
		this.jdbcTemplate = jdbcTemplate;
		this.forbiddenWordAdminApplication = forbiddenWordAdminApplication;
		this.initialRows = jdbcTemplate.queryForList("select * from tb_forbidden_word order by id");
	}

	public void restore() {
		jdbcTemplate.update("delete from tb_forbidden_word");
		for (Map<String, Object> row : initialRows) {
			List<String> columns = List.copyOf(row.keySet());
			String sql = "insert into tb_forbidden_word (" + String.join(", ", columns) + ") values ("
				+ columns.stream().map(column -> "?").collect(Collectors.joining(", ")) + ")";
			jdbcTemplate.update(sql, columns.stream().map(row::get).toArray());
		}
		reload();
	}

	/** 표를 직접 바꾼 뒤 검사 묶음을 다시 읽는다 */
	public void reload() {
		forbiddenWordAdminApplication.reload();
	}
}
