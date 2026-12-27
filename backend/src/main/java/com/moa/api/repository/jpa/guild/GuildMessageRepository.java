package com.moa.api.repository.jpa.guild;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.entity.guild.GuildMessage;

/**
 * 길드 메시지. 이전 대화는 id 커서로 나눠 읽는다 (파티 메시지와 같다). 부르는 쪽이 한 개 더 가져와 다음이 있는지 본다.
 */
public interface GuildMessageRepository extends JpaRepository<GuildMessage, Long> {

	/** 마지막 메시지들. 큰 id부터라 부르는 쪽이 뒤집는다 */
	List<GuildMessage> findByChannelIdOrderByIdDesc(Long channelId, Pageable pageable);

	/** before보다 앞의 메시지들. 큰 id부터라 부르는 쪽이 뒤집는다 */
	List<GuildMessage> findByChannelIdAndIdLessThanOrderByIdDesc(Long channelId, Long before, Pageable pageable);

	/** after보다 뒤의 메시지들 (다시 연결된 뒤). 작은 id부터다 */
	List<GuildMessage> findByChannelIdAndIdGreaterThanOrderByIdAsc(Long channelId, Long after, Pageable pageable);

	/** 이 회원이 그 시각 뒤에 이 길드(모든 채널)에 보낸 메시지 수 (도배 막기, US3-AC8) */
	long countByGuildIdAndSenderUserIdAndCreatedAtAfter(Long guildId, Long senderUserId, LocalDateTime since);
}
