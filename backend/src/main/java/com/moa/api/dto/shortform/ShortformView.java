package com.moa.api.dto.shortform;

import java.util.List;

import com.moa.api.dto.user.MemberCard;

/**
 * 화면에 보내는 숏폼 (Application → Controller). 올린 사람의 표시 이름·아바타와 내가 좋아요를 눌렀는지를 붙인다.
 *
 * @param liked 로그인하지 않았으면 false
 * @param mine 내가 올린 숏폼인지
 */
public record ShortformView(ShortformDto shortform, MemberCard uploader, boolean liked, boolean mine) {

	/** 피드 목록 */
	public record Slice(List<ShortformView> items, String nextCursor) {
	}
}
