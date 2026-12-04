package com.moa.api.repository.jpa.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.entity.user.EmailClaim;

public interface EmailClaimRepository extends JpaRepository<EmailClaim, Long> {

	Optional<EmailClaim> findByEmailHash(String emailHash);

	@Modifying
	@Query("delete from EmailClaim c where c.userId = :userId and c.emailHash = :emailHash")
	int deleteByUserIdAndEmailHash(@Param("userId") Long userId, @Param("emailHash") String emailHash);
}
