package com.moa.api.repository.jpa.guild;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.entity.guild.GuildBan;

public interface GuildBanRepository extends JpaRepository<GuildBan, Long> {

	boolean existsByGuildIdAndUserId(Long guildId, Long userId);

	Optional<GuildBan> findByGuildIdAndUserId(Long guildId, Long userId);
}
