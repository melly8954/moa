package com.moa.api.repository.jpa.guild;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.moa.api.dto.guild.GuildRole;
import com.moa.api.entity.guild.GuildMember;

public interface GuildMemberRepository extends JpaRepository<GuildMember, Long> {

	/** 들어온 순서 (길드장을 잇는 순서, FR-021) */
	List<GuildMember> findByGuildIdOrderByJoinedAtAscIdAsc(Long guildId);

	List<GuildMember> findByUserIdOrderByJoinedAtAscIdAsc(Long userId);

	Optional<GuildMember> findByGuildIdAndUserId(Long guildId, Long userId);

	boolean existsByGuildIdAndUserId(Long guildId, Long userId);

	long countByUserId(Long userId);

	List<GuildMember> findByGuildIdAndRoleIn(Long guildId, List<GuildRole> roles);

	@Modifying(flushAutomatically = true)
	@Query("delete from GuildMember m where m.guildId = :guildId")
	void deleteByGuildId(@Param("guildId") Long guildId);

	/**
	 * 회원 행을 잡는다. 한 회원의 길드 5개 상한을 서로 다른 길드에서 동시에 넘지 않게 한다 (research.md R2). 락 순서는 길드 → 회원이다.
	 */
	@Query(value = "SELECT id FROM tb_user WHERE id = :userId FOR UPDATE", nativeQuery = true)
	Optional<Long> lockUser(@Param("userId") Long userId);

	/** 탈퇴했는데 길드원 행, 대기 신청, 대기 초대가 남은 회원 (FR-021) */
	@Query(value = "select u.id from tb_user u where u.withdrawn_at is not null"
		+ " and (exists (select 1 from tb_guild_member m where m.user_id = u.id)"
		+ " or exists (select 1 from tb_guild_join_request r where r.user_id = u.id and r.status = 'PENDING')"
		+ " or exists (select 1 from tb_guild_invitation i where i.invitee_user_id = u.id and i.status = 'PENDING'))"
		+ " order by u.id", nativeQuery = true)
	List<Long> findWithdrawnUserIdsWithLeftovers();
}
