package vn.coopfood.kph.platform.catalog.imports;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CatalogImportPreview(
	UUID batchId,
	String filename,
	String checksumSha256,
	String batchStatus,
	int rowCount,
	int errorCount,
	int warningCount,
	List<String> batchMessages,
	List<RowPreview> rows) {

	public record RowPreview(
		int rowNumber,
		String status,
		Map<String, String> rawPayload,
		Map<String, String> normalizedPayload,
		List<String> messages) {
	}
}
