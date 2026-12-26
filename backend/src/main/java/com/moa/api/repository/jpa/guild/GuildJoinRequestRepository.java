package com.moa.api.repository.jpa.guild;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.dto.guild.GuildRequestStatus;
import com.moa.api.entity.guild.GuildJoinRequest;

public interface GuildJoinRequestRepository extends JpaRepository<GuildJoinRequest, Long> {

	List<GuildJoinRequest> findByGuildIdAndStatusOrderByIdAsc(Long guildId, GuildRequestStatus status);

	List<GuildJoinRequest> findByUserIdAndStatusOrderByIdAsc(Long userId, GuildRequestStatus status);

	Optional<GuildJoinRequest> findByGuildIdAndUserIdAndStatus(Long guildId, Long userId, GuildRequestStatus status);

	Optional<GuildJoinRequest> findByIdAndGuildId(Long id, Long guildId);

	long countByGuildIdAndStatus(Long guildId, GuildRequestStatus status);

	boolean existsByGuildIdAndUserIdAndStatusAndDecidedAtGreaterThanEqual(Long guildId, Long userId,
		GuildRequestStatus status, LocalDateTime from);
}
