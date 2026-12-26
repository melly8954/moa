package com.moa.api.dto.shortform;

import java.util.List;

/** 숏폼 행을 지웠으니 커밋 뒤 그 파일 폴더를 지우라는 이벤트 (specs/015-game-shortform FR-015) */
public record ShortformFilesDeleted(List<String> storageKeys) {
}
