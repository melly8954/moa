package com.moa.api.repository.jpa.forbiddenword;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.moa.api.entity.forbiddenword.ForbiddenWord;

/** 금칙어 (specs/025-forbidden-words). 목록 조회는 Reader가 QueryDSL로 한다 */
public interface ForbiddenWordRepository extends JpaRepository<ForbiddenWord, Long> {

	boolean existsByCompareKey(String compareKey);

	boolean existsByCompareKeyAndIdNot(String compareKey, Long id);

	@Query("select w.compareKey from ForbiddenWord w")
	List<String> findAllCompareKeys();
}
