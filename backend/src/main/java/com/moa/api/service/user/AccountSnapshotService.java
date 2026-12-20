package com.moa.api.service.user;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.moa.api.dto.user.AccountSnapshot;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserProfile;
import com.moa.api.repository.reader.user.UserProfileReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;

import lombok.RequiredArgsConstructor;

/**
 * 작업 이력에 남길 계정 값 (specs/023-admin-action-history FR-005, research R5). 지운 계정·탈퇴 계정도 읽는다.
 * 프로필이 있는 계정만 닉네임(tb_user.name)과 태그를 채운다. 관리자 계정의 이름은 사람 이름이라 넣지 않는다.
 */
@Service
@RequiredArgsConstructor
public class AccountSnapshotService {

	private final UserReader userReader;
	private final UserProfileReader userProfileReader;

	/**
	 * @throws ServiceException 없는 계정이면 R001
	 */
	public AccountSnapshot snapshotOf(Long id) {
		User user = userReader.findInAnyState(id).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		return userProfileReader.find(id)
			.map(profile -> snapshot(user, profile))
			.orElseGet(() -> new AccountSnapshot(user.getId(), user.getLoginId(), null, null));
	}

	/** 준 순서대로. 같은 ID는 한 번 */
	public Map<Long, AccountSnapshot> snapshotsOf(Collection<Long> ids) {
		Map<Long, AccountSnapshot> snapshots = new LinkedHashMap<>();
		for (Long id : ids) {
			snapshots.computeIfAbsent(id, this::snapshotOf);
		}
		return snapshots;
	}

	private static AccountSnapshot snapshot(User user, UserProfile profile) {
		return new AccountSnapshot(user.getId(), user.getLoginId(), user.getName(), profile.getNicknameTag());
	}
}
