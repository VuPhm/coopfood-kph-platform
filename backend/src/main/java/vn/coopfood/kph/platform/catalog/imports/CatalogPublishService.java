package vn.coopfood.kph.platform.catalog.imports;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class CatalogPublishService {

	private final JdbcTemplate jdbcTemplate;
	private final ObjectMapper objectMapper;

	public CatalogPublishService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
		this.jdbcTemplate = jdbcTemplate;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public CatalogPublishResponse publish(UUID batchId) {
		BatchRow batch = lockBatch(batchId);
		if ("PUBLISHED".equals(batch.status())) {
			return existingPublication(batchId);
		}
		if (!"VALIDATED".equals(batch.status())) {
			throw new CatalogPublishException("BATCH_NOT_PUBLISHABLE", "Batch chưa ở trạng thái VALIDATED");
		}

		List<StagedRow> rows = readRows(batchId);
		if (rows.isEmpty()) {
			throw new CatalogPublishException("EMPTY_BATCH", "Batch không có dòng dữ liệu để publish");
		}
		List<StagedRow> distinctRows = deduplicateRows(rows);
		UUID versionId = UUID.randomUUID();
		Timestamp now = Timestamp.from(Instant.now());

		// Flip current first. The unique partial index and the surrounding transaction
		// guarantee that a failed insert or row write restores the previous version.
		jdbcTemplate.update("UPDATE catalog_versions SET status = 'RETIRED', is_current = FALSE WHERE is_current");
		Long versionNumber = jdbcTemplate.queryForObject(
			"INSERT INTO catalog_versions "
					+ "(id, source_batch_id, status, is_current, created_at, published_at) "
					+ "VALUES (?, ?, 'PUBLISHED', TRUE, ?, ?) RETURNING version_number",
			Long.class, versionId, batchId, now, now);

		Map<String, SupplierRef> suppliers = new LinkedHashMap<>();
		Map<String, ProductRef> products = new LinkedHashMap<>();
		Map<UUID, Set<String>> productBarcodes = new HashMap<>();
		for (StagedRow row : distinctRows) {
			validatePublishRow(row);
			Map<String, String> payload = row.payload();
			String supplierCode = payload.get("supplierCode");
			String supplierName = payload.get("supplierName");
			SupplierRef supplier = suppliers.get(supplierCode);
			if (supplier == null) {
				UUID supplierId = UUID.randomUUID();
				jdbcTemplate.update(
					"INSERT INTO suppliers (id, catalog_version_id, supplier_code, supplier_name) VALUES (?, ?, ?, ?)",
					supplierId, versionId, supplierCode, supplierName);
				supplier = new SupplierRef(supplierId, supplierCode, supplierName);
				suppliers.put(supplierCode, supplier);
			} else if (!supplier.name().equals(supplierName)) {
				throw new CatalogPublishException("SUPPLIER_NAME_CONFLICT",
					"Một mã NCC có nhiều tên khác nhau trong batch");
			}

			String skuCode = payload.get("skuCode");
			String productName = payload.get("productName");
			ProductRef product = products.get(skuCode);
			if (product == null) {
				UUID productId = UUID.randomUUID();
				jdbcTemplate.update(
					"INSERT INTO products (id, catalog_version_id, sku_code, product_name) VALUES (?, ?, ?, ?)",
					productId, versionId, skuCode, productName);
				jdbcTemplate.update(
					"INSERT INTO product_suppliers "
							+ "(product_id, supplier_id, catalog_version_id, is_primary) VALUES (?, ?, ?, TRUE)",
					productId, supplier.id(), versionId);
				product = new ProductRef(productId, skuCode, productName, supplier.code());
				products.put(skuCode, product);
			} else if (!product.name().equals(productName) || !product.supplierCode().equals(supplierCode)) {
				throw new CatalogPublishException("PRODUCT_IDENTITY_CONFLICT",
					"Một SKU có thông tin sản phẩm hoặc NCC không nhất quán");
			}

			Set<String> barcodes = productBarcodes.computeIfAbsent(product.id(), ignored -> new HashSet<>());
			if (barcodes.add(payload.get("barcode"))) {
				jdbcTemplate.update(
					"INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, ?)",
					product.id(), versionId, payload.get("barcode"));
			}
		}

		jdbcTemplate.update(
			"UPDATE catalog_import_batches SET status = 'PUBLISHED', published_at = ?, updated_at = ? WHERE id = ?",
			now, now, batchId);
		return new CatalogPublishResponse(batchId, versionId, versionNumber == null ? 0L : versionNumber, "PUBLISHED");
	}

	private BatchRow lockBatch(UUID batchId) {
		try {
			return jdbcTemplate.queryForObject(
				"SELECT status FROM catalog_import_batches WHERE id = ? FOR UPDATE",
				(resultSet, rowNumber) -> new BatchRow(batchId, resultSet.getString("status")), batchId);
		} catch (EmptyResultDataAccessException exception) {
			throw new CatalogPublishException("BATCH_NOT_FOUND", "Không tìm thấy batch import");
		}
	}

	private CatalogPublishResponse existingPublication(UUID batchId) {
		try {
			return jdbcTemplate.queryForObject(
				"SELECT id, version_number FROM catalog_versions WHERE source_batch_id = ?",
				(resultSet, rowNumber) -> new CatalogPublishResponse(batchId,
					resultSet.getObject("id", UUID.class), resultSet.getLong("version_number"), "PUBLISHED"), batchId);
		} catch (EmptyResultDataAccessException exception) {
			throw new CatalogPublishException("PUBLICATION_INCONSISTENT", "Batch PUBLISHED nhưng thiếu catalog version");
		}
	}

	private List<StagedRow> readRows(UUID batchId) {
		return jdbcTemplate.query(
			"SELECT row_number, status, normalized_payload::text FROM catalog_import_rows "
					+ "WHERE batch_id = ? ORDER BY row_number",
			(resultSet, rowNumber) -> new StagedRow(resultSet.getInt("row_number"), resultSet.getString("status"),
				readPayload(resultSet.getString("normalized_payload"))), batchId);
	}

	private Map<String, String> readPayload(String json) {
		if (json == null) {
			throw new CatalogPublishException("INVALID_STAGING", "Dòng staging thiếu normalized payload");
		}
		try {
			return objectMapper.readValue(json, objectMapper.getTypeFactory()
				.constructMapType(LinkedHashMap.class, String.class, String.class));
		} catch (JacksonException exception) {
			throw new CatalogPublishException("INVALID_STAGING", "Normalized payload staging không hợp lệ", exception);
		}
	}

	private List<StagedRow> deduplicateRows(List<StagedRow> rows) {
		List<StagedRow> distinct = new ArrayList<>();
		Set<String> seen = new LinkedHashSet<>();
		for (StagedRow row : rows) {
			String signature = row.payload().entrySet().stream()
				.map(entry -> entry.getKey() + "=" + entry.getValue())
				.reduce((left, right) -> left + "\u001f" + right).orElse("");
			if (seen.add(signature)) {
				distinct.add(row);
			}
		}
		return distinct;
	}

	private void validatePublishRow(StagedRow row) {
		if ("ERROR".equals(row.status())) {
			throw new CatalogPublishException("ROW_NOT_PUBLISHABLE", "Dòng " + row.rowNumber() + " đang có lỗi validation");
		}
		Map<String, String> payload = row.payload();
		for (String field : List.of("supplierCode", "supplierName", "barcode", "skuCode", "productName")) {
			if (payload.getOrDefault(field, "").isBlank()) {
				throw new CatalogPublishException("ROW_NOT_PUBLISHABLE",
					"Dòng " + row.rowNumber() + " thiếu " + field);
			}
		}
	}

	private record BatchRow(UUID id, String status) {
	}

	private record StagedRow(int rowNumber, String status, Map<String, String> payload) {
	}

	private record SupplierRef(UUID id, String code, String name) {
	}

	private record ProductRef(UUID id, String sku, String name, String supplierCode) {
	}

	public static class CatalogPublishException extends RuntimeException {
		private final String code;

		public CatalogPublishException(String code, String message) {
			super(message);
			this.code = code;
		}

		public CatalogPublishException(String code, String message, Throwable cause) {
			super(message, cause);
			this.code = code;
		}

		public String code() {
			return code;
		}
	}
}
