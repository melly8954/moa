package com.moa.api.dto.forbiddenword;

/**
 * 일괄 등록 결과 (specs/025-forbidden-words FR-011)
 *
 * @param createdCount 등록한 수
 * @param skippedCount 건너뛴 수 (이미 있음, 요청 안에서 겹침, 맞춘 뒤 빈 줄, 30자 넘는 줄)
 */
public record ForbiddenWordBulkResult(int createdCount, int skippedCount) {
}
