package vn.coopfood.kph.platform.catalog.imports;

import java.util.UUID;

public record CatalogPublishResponse(
	UUID batchId,
	UUID catalogVersionId,
	long versionNumber,
	String status) {
}
