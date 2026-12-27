package com.moa.api.service.loginhistory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.loginhistory.LoginHistoryDto;
import com.moa.api.repository.reader.loginhistory.LoginHistoryReader;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginHistoryService {

	private final LoginHistoryReader loginHistoryReader;

	/**
	 * 조건은 모두 선택이고 함께 주면 AND다.
	 *
	 * @throws ServiceException from이 to보다 늦으면 V001
	 */
	public Page<LoginHistoryDto> getPage(Long userId, String loginId, Boolean success, LocalDate from, LocalDate to,
		Pageable pageable) {
		if (from != null && to != null && from.isAfter(to)) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, "시작일(from)이 종료일(to)보다 늦습니다.");
		}
		return loginHistoryReader.findPage(userId, loginId, success, from, to, pageable).map(LoginHistoryDto::from);
	}

	/**
	 * moa 026: 내려받기용 덩어리 (specs/026-history-export research R2). 조건은 getPage와 같다. 기간 확인은 먼저 부르는 getPage가 한다.
	 */
	public List<LoginHistoryDto> getChunk(Long userId, String loginId, Boolean success, LocalDate from, LocalDate to,
		LocalDateTime upTo, LocalDateTime cursorCreatedAt, Long cursorId, int limit) {
		return loginHistoryReader.findChunk(userId, loginId, success, from, to, upTo, cursorCreatedAt, cursorId, limit)
			.stream()
			.map(LoginHistoryDto::from)
			.toList();
	}
}
