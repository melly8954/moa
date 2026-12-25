package com.moa.api.service.guild;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildChannelDto;
import com.moa.api.entity.guild.GuildChannel;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 길드 채널 (specs/024-guild US6-AC2~AC4, FR-013). 길드장·운영진이 더하고, 이름을 바꾸고, 지운다.
 * 채널 수는 길드 락 안에서 센다.
 */
@Service
@RequiredArgsConstructor
public class GuildChannelService {

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;
	private final GuildLimits limits;

	/**
	 * 채널을 더한다. 목록 끝에 생긴다.
	 *
	 * @throws ServiceException 없는 길드 R001, 길드장·운영진이 아니면 A602, 20개 B612, 이름 겹침 B613
	 */
	public GuildChannelDto create(Long guildId, Long actorId, String name) {
		GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, actorId);
		List<GuildChannel> channels = guildReader.findChannels(guildId);
		if (channels.size() >= limits.maxChannels()) {
			throw new ServiceException(ErrorCode.GUILD_CHANNEL_LIMIT);
		}
		String key = GuildRules.key(name);
		if (guildReader.existsChannelName(guildId, key)) {
			throw new ServiceException(ErrorCode.GUILD_CHANNEL_NAME_IN_USE);
		}
		int sortOrder = channels.stream().mapToInt(GuildChannel::getSortOrder).max().orElse(0) + 1;
		try {
			return GuildChannelDto.from(guildWriter.saveChannel(new GuildChannel(guildId, GuildRules.display(name),
				key, sortOrder)));
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_CHANNEL_NAME_IN_USE);
		}
	}

	/**
	 * 채널 이름을 바꾼다.
	 *
	 * @throws ServiceException 없는 길드나 채널 R001, 길드장·운영진이 아니면 A602, 이름 겹침 B613
	 */
	public GuildChannelDto rename(Long guildId, Long channelId, Long actorId, String name) {
		GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, actorId);
		GuildChannel channel = guildReader.findChannel(guildId, channelId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		String key = GuildRules.key(name);
		if (!key.equals(channel.getNameKey()) && guildReader.existsChannelName(guildId, key)) {
			throw new ServiceException(ErrorCode.GUILD_CHANNEL_NAME_IN_USE);
		}
		channel.rename(GuildRules.display(name), key);
		try {
			guildWriter.flush();
		} catch (DataIntegrityViolationException e) {
			throw new ServiceException(ErrorCode.GUILD_CHANNEL_NAME_IN_USE);
		}
		return GuildChannelDto.from(channel);
	}

	/**
	 * 채널을 지운다. 그 채널의 메시지는 볼 수 없다.
	 *
	 * @throws ServiceException 없는 길드나 채널 R001, 길드장·운영진이 아니면 A602, 마지막 채널 B614
	 */
	public void delete(Long guildId, Long channelId, Long actorId) {
		GuildRules.requireGuildForUpdate(guildReader, guildId);
		GuildRules.requireManager(guildReader, guildId, actorId);
		GuildChannel channel = guildReader.findChannel(guildId, channelId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (guildReader.findChannels(guildId).size() <= 1) {
			throw new ServiceException(ErrorCode.GUILD_LAST_CHANNEL);
		}
		channel.delete(actorId);
	}

	/** 살아 있는 채널 (CHANNELS_CHANGED) */
	public List<GuildChannelDto> getChannels(Long guildId) {
		return guildReader.findChannels(guildId).stream().map(GuildChannelDto::from).toList();
	}
}
