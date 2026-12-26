package com.moa.api.repository.jpa.shortform;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.shortform.ShortformLike;

public interface ShortformLikeRepository extends JpaRepository<ShortformLike, Long> {

	Optional<ShortformLike> findByShortformIdAndUserId(Long shortformId, Long userId);

	@Query("select l.shortformId from ShortformLike l where l.userId = :userId and l.shortformId in :ids")
	List<Long> findLikedIds(@Param("userId") Long userId, @Param("ids") Collection<Long> ids);

	@Modifying
	@Query("delete from ShortformLike l where l.shortformId = :shortformId")
	void deleteByShortformId(@Param("shortformId") Long shortformId);
}
