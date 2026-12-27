package com.moa.api.service.guild;

import java.util.List;

import org.springframework.stereotype.Service;

import com.moa.api.dto.guild.GuildMessageDto;
import com.moa.api.dto.guild.GuildMessagePage;
import com.moa.api.entity.guild.GuildMessage;
import com.moa.api.repository.reader.guild.GuildReader;
import com.moa.api.repository.writer.guild.GuildWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;

/**
 * 길드 채널 채팅 (specs/024-guild US3). 길드원만 읽고 보낸다 (FR-014). 이전 대화는 id 커서로 나눠 읽는다.
 */
@Service
@RequiredArgsConstructor
public class GuildMessageService {

	private final GuildReader guildReader;
	private final GuildWriter guildWriter;

	/**
	 * 메시지 한 묶음. 오래된 것부터다. before도 after도 없으면 마지막 size개다 (US3-AC2, AC7).
	 *
	 * @throws ServiceException 없는 길드나 지운 채널 R001, 길드원이 아니면 A603, before와 after를 함께 주면 V001
	 */
	public GuildMessagePage getPage(Long guildId, Long channelId, Long userId, Long before, Long after, int size) {
		requireChannelOfMember(guildId, channelId, userId);
		if (before != null && after != null) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
				List.of(new FieldError("after", "before와 after는 함께 쓸 수 없습니다.")));
		}
		if (after != null) {
			List<GuildMessage> found = guildReader.findMessagesAfter(channelId, after, size + 1);
			boolean hasMore = found.size() > size;
			return new GuildMessagePage(dtos(hasMore ? found.subList(0, size) : found), hasMore);
		}
		List<GuildMessage> found = guildReader.findMessagesBefore(channelId, before, size + 1);
		boolean hasMore = found.size() > size;
		// 오래된 것부터라 하나 더 가져온 것은 맨 앞에 있다
		return new GuildMessagePage(dtos(hasMore ? found.subList(1, found.size()) : found), hasMore);
	}

	/**
	 * 메시지를 보낸다 (US3-AC1). 글자 수는 요청 검증이 본다 (US3-AC5).
	 *
	 * @throws ServiceException 없는 길드나 지운 채널 R001, 길드원이 아니면 A603
	 */
	public GuildMessageDto send(Long guildId, Long channelId, Long userId, String content) {
		requireChannelOfMember(guildId, channelId, userId);
		return GuildMessageDto.from(guildWriter.saveMessage(GuildMessage.chat(guildId, channelId, userId,
			content.strip())));
	}

	private void requireChannelOfMember(Long guildId, Long channelId, Long userId) {
		GuildRules.requireGuild(guildReader, guildId);
		GuildRules.requireMember(guildReader, guildId, userId);
		guildReader.findChannel(guildId, channelId).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	private static List<GuildMessageDto> dtos(List<GuildMessage> messages) {
		return messages.stream().map(GuildMessageDto::from).toList();
	}
}
