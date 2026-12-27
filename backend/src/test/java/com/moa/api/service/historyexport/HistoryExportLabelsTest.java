package com.moa.api.service.historyexport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.moa.api.dto.actionhistory.AdminActionType;
import com.moa.api.dto.actionhistory.RestoreLock;
import com.moa.api.dto.forbiddenword.ForbiddenWordAction;
import com.moa.api.dto.forbiddenword.ForbiddenWordType;
import com.moa.api.dto.historyexport.ExportFormat;
import com.moa.api.dto.historyexport.ExportHistory;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.purgelog.PurgeActor;
import com.moa.common.purgelog.PurgeMethod;
import com.moa.common.purgelog.PurgeTarget;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 파일 문구가 화면 문구와 같은지 본다 (specs/026-history-export research R8, tasks T031). 서버 HistoryExportLabels의 모든 키가
 * frontend/messages/ko.json에 같은 값으로 있어야 하고, 파일에 나올 수 있는 모든 enum 값의 문구가 있어야 한다.
 */
class HistoryExportLabelsTest {

	private static final Path KO_JSON = Path.of("..", "frontend", "messages", "ko.json");

	@Test
	@DisplayName("서버 문구는 모두 ko.json의 같은 키 값과 같다")
	void matchesKoJson() throws IOException {
		Map<String, String> ko = flatten(JsonMapper.builder().build().readTree(Files.readString(KO_JSON)));

		Map<String, String> mismatched = new HashMap<>();
		HistoryExportLabels.all().forEach((key, value) -> {
			if (!value.equals(ko.get(key))) {
				mismatched.put(key, value + " ≠ ko.json " + ko.get(key));
			}
		});
		assertThat(mismatched).as("ko.json과 다른 문구").isEmpty();
	}

	@Test
	@DisplayName("파일에 나올 수 있는 모든 enum 값의 문구가 있다")
	void coversEveryEnumValue() {
		List<String> keys = Stream.of(keys("adminActionHistory.actionTypes.", AdminActionType.values()),
			keys("adminActionHistory.suspensionTypes.", SuspensionType.values()),
			keys("adminActionHistory.suspensionPeriods.", SuspensionPeriod.values()),
			keys("adminActionHistory.restoreLocks.", RestoreLock.values()),
			keys("forbiddenWord.types.", ForbiddenWordType.values()),
			keys("forbiddenWord.actions.", ForbiddenWordAction.values()),
			keys("purgeLog.targets.", PurgeTarget.values()), keys("purgeLog.methods.", PurgeMethod.values()),
			keys("purgeLog.actors.", PurgeActor.values()), keys("historyExport.histories.", ExportHistory.values()),
			keys("historyExport.formats.", ExportFormat.values())).flatMap(List::stream).toList();

		assertThat(keys).allMatch(HistoryExportLabels::has, "HistoryExportLabels에 있음");
	}

	private static List<String> keys(String prefix, Enum<?>[] values) {
		return Arrays.stream(values).map(value -> prefix + value.name()).toList();
	}

	private static Map<String, String> flatten(JsonNode node) {
		Map<String, String> flat = new HashMap<>();
		flatten("", node, flat);
		return flat;
	}

	private static void flatten(String prefix, JsonNode node, Map<String, String> flat) {
		if (node.isObject()) {
			for (Map.Entry<String, JsonNode> entry : node.properties()) {
				flatten(prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey(), entry.getValue(), flat);
			}
		} else if (node.isString()) {
			flat.put(prefix, node.asString());
		}
	}
}
