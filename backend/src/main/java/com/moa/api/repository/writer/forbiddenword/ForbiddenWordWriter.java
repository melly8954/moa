package com.moa.api.repository.writer.forbiddenword;

import java.util.List;

import org.springframework.stereotype.Component;

import com.moa.api.entity.forbiddenword.ForbiddenWord;
import com.moa.api.repository.jpa.forbiddenword.ForbiddenWordRepository;

import lombok.RequiredArgsConstructor;

/** 금칙어 저장·삭제 (specs/025-forbidden-words). 겹침은 유일 키로도 막으므로 flush해서 바로 알게 한다 */
@Component
@RequiredArgsConstructor
public class ForbiddenWordWriter {

	private final ForbiddenWordRepository forbiddenWordRepository;

	public ForbiddenWord saveAndFlush(ForbiddenWord word) {
		return forbiddenWordRepository.saveAndFlush(word);
	}

	public void saveAllAndFlush(List<ForbiddenWord> words) {
		forbiddenWordRepository.saveAllAndFlush(words);
	}

	/** 바뀐 엔터티를 바로 DB에 써서 유일 키 위반을 이 자리에서 알게 한다 */
	public void flush() {
		forbiddenWordRepository.flush();
	}

	public void delete(ForbiddenWord word) {
		forbiddenWordRepository.delete(word);
	}
}
