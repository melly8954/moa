package com.moa.api.repository.jpa.shortform;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.shortform.ShortformView;

public interface ShortformViewRepository extends JpaRepository<ShortformView, Long> {

	boolean existsByShortformIdAndViewerKeyAndViewDate(Long shortformId, String viewerKey, LocalDate viewDate);

	@Modifying
	@Query("delete from ShortformView v where v.viewDate < :before")
	int deleteByViewDateBefore(@Param("before") LocalDate before);

	@Modifying
	@Query("delete from ShortformView v where v.shortformId = :shortformId")
	void deleteByShortformId(@Param("shortformId") Long shortformId);
}
