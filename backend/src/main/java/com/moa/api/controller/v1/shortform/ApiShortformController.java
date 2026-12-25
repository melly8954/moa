package com.moa.api.controller.v1.shortform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.moa.api.application.v1.shortform.ShortformApplication;
import com.moa.api.controller.v1.shortform.request.ShortformRequest;
import com.moa.api.controller.v1.shortform.response.ShortformLikeResponse;
import com.moa.api.controller.v1.shortform.response.ShortformResponse;
import com.moa.api.controller.v1.shortform.response.ShortformSliceResponse;
import com.moa.api.dto.shortform.ShortformForm;
import com.moa.api.dto.shortform.ShortformTab;
import com.moa.common.helper.video.VideoProcessor;
import com.moa.common.security.AuthPrincipal;
import com.moa.common.security.CurrentUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 게임 플레이 숏폼 (specs/015-game-shortform contracts/shortform-api.md). 목록·상세·재생·조회 남기기는 로그인 없이 연다.
 */
@Tag(name = "숏폼 API")
@RestController
@RequestMapping("/api/v1/shortforms")
@RequiredArgsConstructor
public class ApiShortformController {

	/** 재생 파일은 바뀌지 않는다 (지우면 주소가 없어진다) */
	private static final Duration CACHE = Duration.ofDays(30);
	private static final String VIEWER_KEY = "X-Viewer-Key";

	private final ShortformApplication shortformApplication;

	@Operation(summary = "숏폼 올리기",
		description = "MP4·MOV·WebM, 3~60초, 200MB. 처리 중으로 생기고 끝나면 알림이 간다. 칸 V001, 형식 B701, 길이 B702, "
			+ "크기 B703, 하루 10개 B704, 관리자 계정 A701")
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ShortformResponse> upload(@CurrentUser AuthPrincipal user,
		@RequestPart("file") MultipartFile file,
		@RequestParam(required = false) String gameCode,
		@RequestParam(required = false) String positionCode,
		@RequestParam(required = false) String description) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ShortformResponse.from(shortformApplication.upload(
			user.userId(), file.getOriginalFilename(), file.getSize(), file,
			new ShortformForm(gameCode, positionCode, description))));
	}

	@Operation(summary = "숏폼 목록",
		description = "공개된 숏폼. LATEST는 최근 순(홈 세로 피드), POPULAR는 지난 7일 좋아요 많은 순. 다음 묶음은 nextCursor로")
	@PermitAll
	@SecurityRequirements
	@GetMapping
	public ResponseEntity<ShortformSliceResponse> list(@CurrentUser AuthPrincipal user,
		@RequestParam(defaultValue = "LATEST") ShortformTab tab,
		@RequestParam(required = false) String gameCode,
		@RequestParam(required = false) String positionCode,
		@RequestParam(required = false) String cursor,
		@RequestParam(defaultValue = "12") @Min(1) @Max(30) int size) {
		return ResponseEntity.ok(ShortformSliceResponse.from(
			shortformApplication.list(userId(user), tab, gameCode, positionCode, cursor, size)));
	}

	@Operation(summary = "내 숏폼", description = "처리 중·실패를 포함한 모든 내 숏폼, 최근 순")
	@GetMapping("/me")
	public ResponseEntity<ShortformSliceResponse> mine(@CurrentUser AuthPrincipal user,
		@RequestParam(required = false) String cursor,
		@RequestParam(defaultValue = "12") @Min(1) @Max(30) int size) {
		return ResponseEntity.ok(ShortformSliceResponse.from(shortformApplication.mine(user.userId(), cursor, size)));
	}

	@Operation(summary = "숏폼 상세", description = "처리 중·실패는 올린 사람만. 없거나 볼 수 없으면 R001")
	@PermitAll
	@SecurityRequirements
	@GetMapping("/{id}")
	public ResponseEntity<ShortformResponse> get(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return ResponseEntity.ok(ShortformResponse.from(shortformApplication.get(id, userId(user))));
	}

	@Operation(summary = "숏폼 고치기", description = "설명·게임·포지션만. 내 숏폼이 아니면 A702")
	@PutMapping("/{id}")
	public ResponseEntity<ShortformResponse> modify(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@Valid @RequestBody ShortformRequest request) {
		return ResponseEntity.ok(ShortformResponse.from(shortformApplication.modify(id, user.userId(),
			request.toForm())));
	}

	@Operation(summary = "숏폼 지우기", description = "영상 파일·좋아요·조회 기록을 함께 지운다. 내 숏폼이 아니면 A702")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		shortformApplication.delete(id, user.userId());
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "좋아요 누르기", description = "이미 눌렀으면 그대로. 관리자 계정 A701")
	@PutMapping("/{id}/like")
	public ResponseEntity<ShortformLikeResponse> like(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return ResponseEntity.ok(ShortformLikeResponse.from(shortformApplication.setLiked(id, user.userId(), true)));
	}

	@Operation(summary = "좋아요 취소", description = "누르지 않았으면 그대로")
	@DeleteMapping("/{id}/like")
	public ResponseEntity<ShortformLikeResponse> unlike(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return ResponseEntity.ok(ShortformLikeResponse.from(shortformApplication.setLiked(id, user.userId(), false)));
	}

	@Operation(summary = "조회 남기기",
		description = "화면이 2초 넘게 재생한 뒤 한 번 보낸다. 같은 사람은 하루 1회, 올린 사람 본인은 세지 않는다. "
			+ "로그인하지 않았으면 브라우저가 만든 값을 X-Viewer-Key에 싣는다")
	@PermitAll
	@SecurityRequirements
	@PostMapping("/{id}/views")
	public ResponseEntity<Void> view(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@RequestHeader(name = VIEWER_KEY, required = false) String viewerKey) {
		shortformApplication.view(id, userId(user), viewerKey);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "숏폼 영상", description = "H.264 MP4. Range 요청을 받는다. hd가 없으면 sd를 준다. 공개되지 않았으면 R001")
	@PermitAll
	@SecurityRequirements
	@GetMapping("/{id}/video")
	public ResponseEntity<Resource> video(@CurrentUser AuthPrincipal user, @PathVariable Long id,
		@RequestParam(defaultValue = "sd") String quality) {
		Long viewerId = userId(user);
		boolean hd = "hd".equalsIgnoreCase(quality) && shortformApplication.hasHd(id, viewerId);
		return file(shortformApplication.file(id, viewerId, hd ? VideoProcessor.HD : VideoProcessor.SD),
			MediaType.parseMediaType("video/mp4"));
	}

	@Operation(summary = "숏폼 썸네일", description = "JPEG. 공개되지 않았으면 R001")
	@PermitAll
	@SecurityRequirements
	@GetMapping("/{id}/thumbnail")
	public ResponseEntity<Resource> thumbnail(@CurrentUser AuthPrincipal user, @PathVariable Long id) {
		return file(shortformApplication.file(id, userId(user), VideoProcessor.THUMBNAIL), MediaType.IMAGE_JPEG);
	}

	private static ResponseEntity<Resource> file(Path path, MediaType type) {
		if (!Files.isRegularFile(path)) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok()
			.contentType(type)
			.cacheControl(CacheControl.maxAge(CACHE).cachePublic())
			.header("X-Content-Type-Options", "nosniff")
			.header(HttpHeaders.CONTENT_DISPOSITION, "inline")
			.body(new FileSystemResource(path));
	}

	private static Long userId(AuthPrincipal user) {
		return user == null ? null : user.userId();
	}
}
