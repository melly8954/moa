package com.moa.api.repository.jpa.guild;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.dto.guild.GuildInvitationStatus;
import com.moa.api.entity.guild.GuildInvitation;

public interface GuildInvitationRepository extends JpaRepository<GuildInvitation, Long> {

	List<GuildInvitation> findByInviteeUserIdAndStatusAndExpiresAtAfterOrderByIdAsc(Long inviteeUserId,
		GuildInvitationStatus status, LocalDateTime now);

	List<GuildInvitation> findByInviteeUserIdAndStatus(Long inviteeUserId, GuildInvitationStatus status);

	/** 이 회원이 그 시각 뒤에 이 길드의 초대를 그 상태로 끝냈는지 (거절 뒤 재초대 막기, US4-AC9) */
	boolean existsByGuildIdAndInviteeUserIdAndStatusAndDecidedAtAfter(Long guildId, Long inviteeUserId,
		GuildInvitationStatus status, LocalDateTime since);

	Optional<GuildInvitation> findByGuildIdAndInviteeUserIdAndStatus(Long guildId, Long inviteeUserId,
		GuildInvitationStatus status);

	/** 해산하면 대기 초대를 끝낸다. 길드 엔터티를 이어서 고치므로 영속성 컨텍스트는 비우지 않는다 */
	@Modifying(flushAutomatically = true)
	@Query("update GuildInvitation i set i.status = :to, i.decidedAt = :now "
		+ "where i.guildId = :guildId and i.status = :from")
	void updateStatusByGuildId(@Param("guildId") Long guildId, @Param("from") GuildInvitationStatus from,
		@Param("to") GuildInvitationStatus to, @Param("now") LocalDateTime now);
}
