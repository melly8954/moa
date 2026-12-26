package com.moa.api.repository.jpa.shortform;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.shortform.ShortformDailyUpload;

import jakarta.persistence.LockModeType;

public interface ShortformDailyUploadRepository extends JpaRepository<ShortformDailyUpload, Long> {

	/** 하루 한도를 동시에 넘지 않게 그날 행을 잡는다 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select d from ShortformDailyUpload d where d.userId = :userId and d.uploadDate = :uploadDate")
	Optional<ShortformDailyUpload> findForUpdate(@Param("userId") Long userId,
		@Param("uploadDate") LocalDate uploadDate);

	@Modifying
	@Query("delete from ShortformDailyUpload d where d.uploadDate < :before")
	int deleteByUploadDateBefore(@Param("before") LocalDate before);
}
