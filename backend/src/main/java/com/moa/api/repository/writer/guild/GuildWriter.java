package com.moa.api.repository.writer.guild;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.moa.api.dto.guild.GuildInvitationStatus;
import com.moa.api.entity.guild.Guild;
import com.moa.api.entity.guild.GuildBan;
import com.moa.api.entity.guild.GuildChannel;
import com.moa.api.entity.guild.GuildInvitation;
import com.moa.api.entity.guild.GuildJoinRequest;
import com.moa.api.entity.guild.GuildMember;
import com.moa.api.entity.guild.GuildMessage;
import com.moa.api.repository.jpa.guild.GuildBanRepository;
import com.moa.api.repository.jpa.guild.GuildChannelRepository;
import com.moa.api.repository.jpa.guild.GuildInvitationRepository;
import com.moa.api.repository.jpa.guild.GuildJoinRequestRepository;
import com.moa.api.repository.jpa.guild.GuildMemberRepository;
import com.moa.api.repository.jpa.guild.GuildMessageRepository;
import com.moa.api.repository.jpa.guild.GuildRepository;

import lombok.RequiredArgsConstructor;

/**
 * 길드 쓰기 (specs/024-guild). 유니크 제약을 쓰는 저장은 바로 flush해 위반을 Service가 오류 코드로 바꾸게 한다.
 */
@Component
@RequiredArgsConstructor
public class GuildWriter {

	private final GuildRepository guildRepository;
	private final GuildMemberRepository memberRepository;
	private final GuildJoinRequestRepository joinRequestRepository;
	private final GuildInvitationRepository invitationRepository;
	private final GuildBanRepository banRepository;
	private final GuildChannelRepository channelRepository;
	private final GuildMessageRepository messageRepository;

	/** 이름 겹침(uk_guild_name_key_active_key)을 바로 드러내려고 flush한다 */
	public Guild save(Guild guild) {
		Guild saved = guildRepository.save(guild);
		memberRepository.flush();
		return saved;
	}

	/** 고친 이름이 겹치는지 바로 드러낸다 */
	public void flush() {
		memberRepository.flush();
	}

	public GuildMember saveMember(GuildMember member) {
		return memberRepository.saveAndFlush(member);
	}

	public void deleteMember(GuildMember member) {
		memberRepository.delete(member);
	}

	/** 회원 행 락 (research.md R2) */
	public void lockUser(Long userId) {
		memberRepository.lockUser(userId);
	}

	public GuildJoinRequest saveRequest(GuildJoinRequest request) {
		return joinRequestRepository.saveAndFlush(request);
	}

	public GuildInvitation saveInvitation(GuildInvitation invitation) {
		return invitationRepository.saveAndFlush(invitation);
	}

	/** 이미 있으면 두지 않는다 */
	public void saveBan(Long guildId, Long userId) {
		if (!banRepository.existsByGuildIdAndUserId(guildId, userId)) {
			banRepository.save(new GuildBan(guildId, userId));
		}
	}

	/** 운영진 초대를 수락하면 참가 제한을 지운다 (FR-007) */
	public void deleteBan(Long guildId, Long userId) {
		banRepository.findByGuildIdAndUserId(guildId, userId).ifPresent(banRepository::delete);
	}

	public GuildChannel saveChannel(GuildChannel channel) {
		GuildChannel saved = channelRepository.save(channel);
		memberRepository.flush();
		return saved;
	}

	public GuildMessage saveMessage(GuildMessage message) {
		return messageRepository.save(message);
	}

	/**
	 * 해산한다 (FR-010). 길드원 행을 지워 회원의 길드 수가 줄게 하고, 대기 초대를 끝낸 뒤 길드를 소프트 삭제한다.
	 * 대기 신청은 Service가 상태를 바꾼다.
	 */
	public void disband(Guild guild, Long actorId, LocalDateTime now) {
		memberRepository.deleteByGuildId(guild.getId());
		invitationRepository.updateStatusByGuildId(guild.getId(), GuildInvitationStatus.PENDING,
			GuildInvitationStatus.CANCELLED, now);
		guild.delete(actorId);
	}
}
