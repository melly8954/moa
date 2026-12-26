package com.moa.api.repository.jpa.guild;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.guild.Guild;
import com.moa.common.repository.SoftDeleteRepository;

import jakarta.persistence.LockModeType;

public interface GuildRepository extends SoftDeleteRepository<Guild, Long> {

	/** 길드 행을 비관적 락으로 잡는다. 길드원이 되거나 빠지는 모든 쓰기가 이 락 안에서 센다 (specs/024-guild research R2) */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select g from Guild g where g.id = :id")
	Optional<Guild> findForUpdateById(@Param("id") Long id);

	boolean existsByNameKey(String nameKey);

	List<Guild> findByIdIn(Collection<Long> ids);
}
