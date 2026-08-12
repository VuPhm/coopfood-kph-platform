package vn.coopfood.kph.platform.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.coopfood.kph.platform.domain.date.BusinessDateCalculator;
import vn.coopfood.kph.platform.domain.excel.ExcelExportContract;
import vn.coopfood.kph.platform.domain.kph.KphFieldPolicy;
import vn.coopfood.kph.platform.domain.media.ImageFixturePolicy;

class GoldenFixtureContractTests {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void dateFixturesLockInclusiveShelfLifeAndRounding() throws IOException {
		BusinessDateCalculator calculator = new BusinessDateCalculator();
		for (JsonNode fixture : readArray("golden/dates/return-date-cases.json")) {
			var result = calculator.calculate(date(fixture, "manufactured"), date(fixture, "expiry"));
			assertEquals(fixture.get("shelfLife").asLong(), result.shelfLife(), fixture.get("id").asText());
			assertEquals(fixture.get("round20").asLong(), result.round20(), fixture.get("id").asText());
			assertEquals(fixture.get("round40").asLong(), result.round40(), fixture.get("id").asText());
			assertEquals(date(fixture, "returnDate"), result.returnDate(), fixture.get("id").asText());
			assertEquals(fixture.get("warningWindowDays").asLong(), result.warningWindowDays(), fixture.get("id").asText());
			assertFalse(fixture.get("trace").asText().isBlank());
		}
	}

	@Test
	void dateStatusesPrioritizeExpiryAndKeepExpiryDateNonExpired() {
		var result = new BusinessDateCalculator().calculate(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 20));
		assertEquals(BusinessDateCalculator.Status.SAFE, result.statusAt(LocalDate.of(2026, 1, 10)));
		assertEquals(BusinessDateCalculator.Status.WARNING, result.statusAt(LocalDate.of(2026, 1, 12)));
		assertEquals(BusinessDateCalculator.Status.DANGER, result.statusAt(LocalDate.of(2026, 1, 16)));
		assertEquals(BusinessDateCalculator.Status.DANGER, result.statusAt(LocalDate.of(2026, 1, 20)));
		assertEquals(BusinessDateCalculator.Status.EXPIRED, result.statusAt(LocalDate.of(2026, 1, 21)));
	}

	@Test
	void invalidSameOrReversedDatesProduceNoResult() {
		var calculator = new BusinessDateCalculator();
		assertThrows(BusinessDateCalculator.InvalidBusinessDateException.class,
			() -> calculator.calculate(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1)));
		assertThrows(BusinessDateCalculator.InvalidBusinessDateException.class,
			() -> calculator.calculate(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1)));
	}

	@Test
	void kphFixturesLockTypeSpecificOptionsAndOtherNormalization() throws IOException {
		KphFieldPolicy policy = new KphFieldPolicy();
		for (JsonNode fixture : readArray("golden/kph/field-policy-cases.json")) {
			var type = KphFieldPolicy.KphType.valueOf(fixture.get("type").asText());
			assertEquals(strings(fixture.get("conditions")), policy.conditions(type).stream().map(Enum::name).toList());
			assertEquals(strings(fixture.get("resolutions")), policy.resolutions(type).stream().map(Enum::name).toList());
			assertEquals(fixture.get("defaultCondition").asText(), policy.defaultCondition(type).name());
			assertEquals(fixture.get("defaultResolution").asText(), policy.defaultResolution().name());
			assertEquals(fixture.get("emptyConditionDetail").asText(),
				policy.normalizeConditionDetail(KphFieldPolicy.Condition.OTHER, ""));
			assertEquals(fixture.get("emptyResolutionDetail").asText(),
				policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.OTHER, ""));
			assertFalse(fixture.get("trace").asText().isBlank());
		}
	}

	@Test
	void imageManifestLocksTimestampPrecedenceAndNoUpscale() throws IOException {
		ImageFixturePolicy policy = new ImageFixturePolicy();
		for (JsonNode fixture : readArray("golden/images/expected-manifest.json")) {
			var input = new ImageFixturePolicy.ImageInput(
				fixture.get("width").asInt(), fixture.get("height").asInt(), instantOrNull(fixture, "exif"),
				instantOrNull(fixture, "lastModified"), instant(fixture, "controlledNow"));
			var plan = policy.plan(input);
			assertEquals(fixture.get("expectedWidth").asInt(), plan.width(), fixture.get("id").asText());
			assertEquals(fixture.get("expectedHeight").asInt(), plan.height(), fixture.get("id").asText());
			assertEquals(instant(fixture, "expectedTimestamp"), plan.timestamp(), fixture.get("id").asText());
			assertEquals(fixture.get("outputMime").asText(), plan.outputMime(), fixture.get("id").asText());
			assertEquals(fixture.get("upscaled").asBoolean(), plan.upscaled(), fixture.get("id").asText());
			assertTrue(plan.width() <= 1280 && plan.height() <= 720, fixture.get("id").asText());
		}
	}

	@Test
	void excelFixtureLocksCanonicalColumnsImageExpansionAndFormulaGuard() throws IOException {
		JsonNode fixture = readObject("golden/excel/expected-structure.json");
		ExcelExportContract contract = new ExcelExportContract();
		assertEquals(strings(fixture.get("logicalColumns")), contract.logicalColumns());
		assertEquals(strings(fixture.get("imageColumns")), List.of(
			contract.imageColumn(1), contract.imageColumn(2), contract.imageColumn(3)));
		assertEquals(fixture.get("approverColumn").asText(), contract.approverColumn());
		assertEquals(strings(fixture.get("formulaExpected")),
			strings(fixture.get("formulaInputs")).stream().map(contract::neutralizeFormula).toList());
		assertThrows(IllegalArgumentException.class, () -> contract.imageColumn(4));
	}

	private JsonNode readObject(String resource) throws IOException {
		try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
			if (input == null) throw new IOException("Missing golden fixture: " + resource);
			return objectMapper.readTree(input);
		}
	}

	private List<JsonNode> readArray(String resource) throws IOException {
		List<JsonNode> nodes = new ArrayList<>();
		for (JsonNode node : readObject(resource)) nodes.add(node);
		return nodes;
	}

	private LocalDate date(JsonNode node, String field) {
		return LocalDate.parse(node.get(field).asText());
	}

	private Instant instant(JsonNode node, String field) {
		return Instant.parse(node.get(field).asText());
	}

	private Instant instantOrNull(JsonNode node, String field) {
		return node.get(field).isNull() ? null : instant(node, field);
	}

	private List<String> strings(JsonNode node) {
		List<String> values = new ArrayList<>();
		for (JsonNode item : node) values.add(item.asText());
		return values;
	}
}
