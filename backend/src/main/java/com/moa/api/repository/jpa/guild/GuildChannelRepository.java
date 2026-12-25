package com.moa.api.repository.jpa.guild;

import java.util.List;
import java.util.Optional;

import com.moa.api.entity.guild.GuildChannel;
import com.moa.common.repository.SoftDeleteRepository;

public interface GuildChannelRepository extends SoftDeleteRepository<GuildChannel, Long> {

	/** 순서대로. 맨 앞 채널이 안내를 받는다 (research.md R3) */
	List<GuildChannel> findByGuildIdOrderBySortOrderAscIdAsc(Long guildId);

	Optional<GuildChannel> findByIdAndGuildId(Long id, Long guildId);

	boolean existsByGuildIdAndNameKey(Long guildId, String nameKey);
}
