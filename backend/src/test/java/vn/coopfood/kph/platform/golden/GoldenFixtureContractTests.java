package vn.coopfood.kph.platform.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.coopfood.kph.platform.domain.date.BusinessDateCalculator;
import vn.coopfood.kph.platform.domain.excel.ExcelExportContract;
import vn.coopfood.kph.platform.domain.kph.KphFieldPolicy;
import vn.coopfood.kph.platform.domain.media.ImageFixturePolicy;

class GoldenFixtureContractTests {

	private final ObjectMapper objectMapper = new ObjectMapper();
	private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@Test
	void fixtureManifestLocksSyntheticProvenanceAndBehaviorTraceability() throws IOException {
		JsonNode manifest = readObject("golden/fixture-manifest.json");
		assertEquals("synthetic", manifest.get("provenance").asText());
		assertEquals("pending-product-review", manifest.get("approvalStatus").asText());
		assertFalse(manifest.get("approved").asBoolean());
		assertEquals("F4-GATE-01", manifest.get("generatedBy").asText());
		assertFalse(manifest.get("syntheticIdentifiers").isEmpty());
		for (JsonNode entry : manifest.get("fixtures")) {
			String resource = entry.get("resource").asText();
			String tracePrefix = entry.get("tracePrefix").asText();
			JsonNode fixture = readObject(resource);
			if (fixture.isArray()) {
				for (JsonNode record : fixture) assertTraceable(record, tracePrefix, resource);
			} else {
				assertTraceable(fixture, tracePrefix, resource);
			}
		}
	}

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
			assertEquals(fixture.get("manufacturedDisplay").asText(), date(fixture, "manufactured").format(DISPLAY_DATE));
			assertEquals(fixture.get("expiryDisplay").asText(), date(fixture, "expiry").format(DISPLAY_DATE));
			assertEquals(fixture.get("returnDateDisplay").asText(), date(fixture, "returnDate").format(DISPLAY_DATE));
			for (JsonNode statusCheck : fixture.path("statusChecks")) {
				assertEquals(BusinessDateCalculator.Status.valueOf(statusCheck.get("expected").asText()),
					result.statusAt(LocalDate.parse(statusCheck.get("today").asText())), fixture.get("id").asText());
			}
			assertFalse(fixture.get("trace").asText().isBlank());
		}
	}

	@Test
	void dateFixturesRejectSameOrReversedDatesWithoutCreatingAResult() throws IOException {
		var calculator = new BusinessDateCalculator();
		for (JsonNode fixture : readArray("golden/dates/invalid-date-cases.json")) {
			var error = assertThrows(BusinessDateCalculator.InvalidBusinessDateException.class,
				() -> calculator.calculate(date(fixture, "manufactured"), date(fixture, "expiry")), fixture.get("id").asText());
			assertEquals(fixture.get("expectedError").asText(), error.getMessage(), fixture.get("id").asText());
			assertFalse(fixture.get("trace").asText().isBlank());
		}
	}

	@Test
	void dateStatusesPrioritizeExpiryAndKeepExpiryDateNonExpired() {
		var result = new BusinessDateCalculator().calculate(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 20));
		assertEquals(BusinessDateCalculator.Status.SAFE, result.statusAt(LocalDate.of(2026, 1, 10)));
		assertEquals(BusinessDateCalculator.Status.SAFE, result.statusAt(LocalDate.of(2026, 1, 11)));
		assertEquals(BusinessDateCalculator.Status.WARNING, result.statusAt(LocalDate.of(2026, 1, 12)));
		assertEquals(BusinessDateCalculator.Status.DANGER, result.statusAt(LocalDate.of(2026, 1, 16)));
		assertEquals(BusinessDateCalculator.Status.DANGER, result.statusAt(LocalDate.of(2026, 1, 20)));
		assertEquals(BusinessDateCalculator.Status.EXPIRED, result.statusAt(LocalDate.of(2026, 1, 21)));
		assertThrows(IllegalArgumentException.class, () -> result.statusAt(null));
	}

	@Test
	void localDateResultIsStableAcrossDefaultTimeZones() {
		var calculator = new BusinessDateCalculator();
		var expected = calculator.calculate(LocalDate.of(2024, 2, 28), LocalDate.of(2024, 3, 8));
		TimeZone original = TimeZone.getDefault();
		try {
			TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
			assertEquals(expected, calculator.calculate(LocalDate.of(2024, 2, 28), LocalDate.of(2024, 3, 8)));
			TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
			assertEquals(expected, calculator.calculate(LocalDate.of(2024, 2, 28), LocalDate.of(2024, 3, 8)));
		} finally {
			TimeZone.setDefault(original);
		}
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
			assertEquals(fixture.get("blankConditionDetail").asText(),
				policy.normalizeConditionDetail(KphFieldPolicy.Condition.OTHER, "  "));
			assertEquals(fixture.get("nullConditionDetail").asText(),
				policy.normalizeConditionDetail(KphFieldPolicy.Condition.OTHER, null));
			assertEquals(fixture.get("providedConditionDetail").asText(),
				policy.normalizeConditionDetail(KphFieldPolicy.Condition.OTHER, fixture.get("providedConditionDetail").asText()));
			assertEquals(fixture.get("emptyResolutionDetail").asText(),
				policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.OTHER, ""));
			assertEquals(fixture.get("blankResolutionDetail").asText(),
				policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.OTHER, "\t"));
			assertEquals(fixture.get("nullResolutionDetail").asText(),
				policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.OTHER, null));
			assertEquals(fixture.get("providedResolutionDetail").asText(),
				policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.OTHER, fixture.get("providedResolutionDetail").asText()));
			assertEquals("ghi chú", policy.normalizeConditionDetail(KphFieldPolicy.Condition.NEAR_EXPIRY, "ghi chú"));
			assertEquals("ghi chú", policy.normalizeResolutionDetail(KphFieldPolicy.Resolution.CANCEL, "ghi chú"));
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
			assertTrue(plan.width() <= input.width() && plan.height() <= input.height(), fixture.get("id").asText());
			assertTrue(Math.abs(((double) input.width() / input.height()) - ((double) plan.width() / plan.height())) < 0.01,
				fixture.get("id").asText());
			assertFalse(fixture.get("trace").asText().isBlank());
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
		assertEquals(strings(fixture.get("safeExpected")),
			strings(fixture.get("safeInputs")).stream().map(contract::neutralizeFormula).toList());
		assertThrows(IllegalArgumentException.class, () -> contract.imageColumn(4));
		assertFalse(fixture.get("trace").asText().isBlank());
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

	private void assertTraceable(JsonNode fixture, String tracePrefix, String resource) {
		assertFalse(fixture.get("id").asText().isBlank(), resource);
		String[] traces = fixture.get("trace").asText().split("/");
		assertTrue(traces.length > 0 && List.of(traces).stream().allMatch(trace -> trace.startsWith(tracePrefix)), resource);
	}
}
