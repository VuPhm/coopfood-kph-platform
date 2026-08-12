package vn.coopfood.kph.platform.catalog.imports;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Parses the first manual-test format while keeping the import contract independent of HTTP. */
public final class CatalogImportParser {

	private static final Map<String, String> HEADER_FIELDS = Map.of(
		"ncc", "supplierCode",
		"tên ncc", "supplierName",
		"upc", "barcode",
		"sku", "skuCode",
		"tên sản phẩm", "productName");

	public ParsedImport parse(byte[] bytes) {
		if (bytes == null || bytes.length == 0) {
			return ParsedImport.batchError("EMPTY_FILE");
		}

		List<List<String>> records = parseCsv(new String(bytes, StandardCharsets.UTF_8));
		if (records.isEmpty() || isBlankRecord(records.get(0))) {
			return ParsedImport.batchError("MISSING_HEADER");
		}

		List<String> headers = records.get(0);
		Map<String, Integer> fieldColumns = new LinkedHashMap<>();
		List<String> batchMessages = new ArrayList<>();
		for (int index = 0; index < headers.size(); index++) {
			String rawHeader = stripBom(headers.get(index));
			String field = HEADER_FIELDS.get(normalizeHeader(rawHeader));
			if (field == null) {
				batchMessages.add("UNKNOWN_HEADER:" + rawHeader.trim());
				continue;
			}
			if (fieldColumns.putIfAbsent(field, index) != null) {
				batchMessages.add("DUPLICATE_HEADER:" + field);
			}
		}

		for (String required : HEADER_FIELDS.values()) {
			if (!fieldColumns.containsKey(required)) {
				batchMessages.add("MISSING_REQUIRED_HEADER:" + required);
			}
		}
		if (batchMessages.stream().anyMatch(message -> message.startsWith("MISSING_REQUIRED_HEADER")
				|| message.startsWith("DUPLICATE_HEADER"))) {
			return new ParsedImport(List.of(), batchMessages);
		}

		List<ParsedRow> rows = new ArrayList<>();
		for (int recordIndex = 1; recordIndex < records.size(); recordIndex++) {
			List<String> record = records.get(recordIndex);
			if (isBlankRecord(record)) {
				continue;
			}
			int displayRowNumber = recordIndex + 1;
			if (record.size() != headers.size()) {
				rows.add(ParsedRow.error(displayRowNumber, Map.of(), Map.of(),
					List.of("COLUMN_COUNT_MISMATCH")));
				continue;
			}

			Map<String, String> rawPayload = new LinkedHashMap<>();
			Map<String, String> normalizedPayload = new LinkedHashMap<>();
			for (int index = 0; index < headers.size(); index++) {
				String rawHeader = stripBom(headers.get(index));
				String field = HEADER_FIELDS.get(normalizeHeader(rawHeader));
				if (field == null) {
					rawPayload.put(rawHeader.trim(), record.get(index));
					continue;
				}
				String rawValue = record.get(index);
				rawPayload.put(field, rawValue);
				normalizedPayload.put(field, normalizeValue(rawValue));
			}

			ParsedRow row = ParsedRow.valid(displayRowNumber, rawPayload, normalizedPayload);
			for (String required : HEADER_FIELDS.values()) {
				if (normalizedPayload.getOrDefault(required, "").isEmpty()) {
					row.addError("MISSING_VALUE:" + required);
				}
			}
			rows.add(row);
		}

		validateCrossRowRules(rows, batchMessages);
		return new ParsedImport(rows, batchMessages);
	}

	private void validateCrossRowRules(List<ParsedRow> rows, List<String> batchMessages) {
		Map<String, List<ParsedRow>> byBarcode = rows.stream()
			.filter(row -> !row.normalizedPayload().getOrDefault("barcode", "").isEmpty())
			.collect(Collectors.groupingBy(row -> row.normalizedPayload().get("barcode"),
				LinkedHashMap::new, Collectors.toList()));
		for (List<ParsedRow> barcodeRows : byBarcode.values()) {
			Set<String> identities = barcodeRows.stream()
				.map(ParsedRow::productIdentity)
				.collect(Collectors.toCollection(LinkedHashSet::new));
			if (identities.size() > 1) {
				batchMessages.add("BARCODE_CONFLICT");
				barcodeRows.forEach(row -> row.addError("BARCODE_CONFLICT"));
			}
		}

		Map<String, List<ParsedRow>> bySku = rows.stream()
			.filter(row -> !row.normalizedPayload().getOrDefault("skuCode", "").isEmpty())
			.collect(Collectors.groupingBy(row -> row.normalizedPayload().get("skuCode"),
				LinkedHashMap::new, Collectors.toList()));
		for (List<ParsedRow> skuRows : bySku.values()) {
			Set<String> productNames = skuRows.stream()
				.map(row -> row.normalizedPayload().getOrDefault("productName", ""))
				.collect(Collectors.toCollection(LinkedHashSet::new));
			if (productNames.size() > 1) {
				batchMessages.add("SKU_PRODUCT_NAME_CONFLICT");
				skuRows.forEach(row -> row.addError("SKU_PRODUCT_NAME_CONFLICT"));
			}
			Set<String> supplierCodes = skuRows.stream()
				.map(row -> row.normalizedPayload().getOrDefault("supplierCode", ""))
				.collect(Collectors.toCollection(LinkedHashSet::new));
			if (supplierCodes.size() > 1) {
				batchMessages.add("MULTIPLE_SUPPLIERS_FOR_SKU");
				skuRows.forEach(row -> row.addError("MULTIPLE_SUPPLIERS_FOR_SKU"));
			}
		}

		Set<String> seenRows = new LinkedHashSet<>();
		for (ParsedRow row : rows) {
			String signature = row.normalizedPayload().entrySet().stream()
				.map(entry -> entry.getKey() + "=" + entry.getValue())
				.collect(Collectors.joining("\u001f"));
			if (!seenRows.add(signature)) {
				batchMessages.add("DUPLICATE_ROW");
				row.addWarning("DUPLICATE_ROW");
			}
		}
	}

	private static List<List<String>> parseCsv(String content) {
		List<List<String>> records = new ArrayList<>();
		List<String> record = new ArrayList<>();
		StringBuilder cell = new StringBuilder();
		boolean quoted = false;
		for (int index = 0; index < content.length(); index++) {
			char current = content.charAt(index);
			if (quoted) {
				if (current == '"') {
					if (index + 1 < content.length() && content.charAt(index + 1) == '"') {
						cell.append('"');
						index++;
					} else {
						quoted = false;
					}
				} else {
					cell.append(current);
				}
				continue;
			}
			if (current == '"') {
				quoted = true;
			} else if (current == ',') {
				record.add(cell.toString());
				cell.setLength(0);
			} else if (current == '\n' || current == '\r') {
				record.add(cell.toString());
				cell.setLength(0);
				if (!record.isEmpty() && !isBlankRecord(record)) {
					records.add(record);
				}
				record = new ArrayList<>();
				if (current == '\r' && index + 1 < content.length() && content.charAt(index + 1) == '\n') {
					index++;
				}
			} else {
				cell.append(current);
			}
		}
		if (quoted) {
			record.add(cell.toString());
		} else if (cell.length() > 0 || !record.isEmpty()) {
			record.add(cell.toString());
			if (!isBlankRecord(record)) {
				records.add(record);
			}
		}
		return records;
	}

	private static boolean isBlankRecord(List<String> record) {
		return record.isEmpty() || record.stream().allMatch(value -> value == null || value.trim().isEmpty());
	}

	private static String stripBom(String value) {
		return value.startsWith("\uFEFF") ? value.substring(1) : value;
	}

	private static String normalizeHeader(String value) {
		return normalizeValue(stripBom(value)).toLowerCase(Locale.ROOT);
	}

	private static String normalizeValue(String value) {
		return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFC).trim();
	}

	public record ParsedImport(List<ParsedRow> rows, List<String> batchMessages) {
		public ParsedImport {
			rows = List.copyOf(rows);
			batchMessages = List.copyOf(batchMessages);
		}

		static ParsedImport batchError(String message) {
			return new ParsedImport(List.of(), List.of(message));
		}

		public boolean hasErrors() {
			return batchMessages.stream().anyMatch(message -> !message.startsWith("UNKNOWN_HEADER")
				&& !message.equals("DUPLICATE_ROW")) || rows.stream().anyMatch(ParsedRow::hasErrors);
		}
	}

	public static final class ParsedRow {
		private final int rowNumber;
		private final Map<String, String> rawPayload;
		private final Map<String, String> normalizedPayload;
		private final List<String> messages;
		private String status;

		private ParsedRow(int rowNumber, Map<String, String> rawPayload,
				Map<String, String> normalizedPayload, String status, List<String> messages) {
			this.rowNumber = rowNumber;
			this.rawPayload = new LinkedHashMap<>(rawPayload);
			this.normalizedPayload = new LinkedHashMap<>(normalizedPayload);
			this.status = status;
			this.messages = new ArrayList<>(messages);
		}

		static ParsedRow valid(int rowNumber, Map<String, String> rawPayload, Map<String, String> normalizedPayload) {
			return new ParsedRow(rowNumber, rawPayload, normalizedPayload, "VALID", List.of());
		}

		static ParsedRow error(int rowNumber, Map<String, String> rawPayload,
				Map<String, String> normalizedPayload, List<String> messages) {
			return new ParsedRow(rowNumber, rawPayload, normalizedPayload, "ERROR", messages);
		}

		void addError(String message) {
			if (!messages.contains(message)) {
				messages.add(message);
			}
			status = "ERROR";
		}

		void addWarning(String message) {
			if (!messages.contains(message)) {
				messages.add(message);
			}
			if (!"ERROR".equals(status)) {
				status = "WARNING";
			}
		}

		String productIdentity() {
			return String.join("\u001f", normalizedPayload.getOrDefault("skuCode", ""),
				normalizedPayload.getOrDefault("productName", ""),
				normalizedPayload.getOrDefault("supplierCode", ""),
				normalizedPayload.getOrDefault("supplierName", ""));
		}

		public int rowNumber() {
			return rowNumber;
		}

		public Map<String, String> rawPayload() {
			return Collections.unmodifiableMap(rawPayload);
		}

		public Map<String, String> normalizedPayload() {
			return Collections.unmodifiableMap(normalizedPayload);
		}

		public List<String> messages() {
			return Collections.unmodifiableList(messages);
		}

		public String status() {
			return status;
		}

		public boolean hasErrors() {
			return "ERROR".equals(status);
		}
	}
}
