package com.moa.common.export;

/** 파일 맨 위 머리 정보 한 줄 (specs/026-history-export research R6). 이름과 값 */
public record HeaderLine(String label, String value) {
}
