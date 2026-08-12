package vn.coopfood.kph.platform.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Timestamp;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest
class CatalogPersistenceContractTests {

	@Container
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
			.withDatabaseName("kph_platform_catalog_test")
			.withUsername("kph_test")
			.withPassword("kph_test");

	@Autowired
	JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Test
	void migrationCreatesCatalogContractAndKeepsIdentifiersExact() {
		UUID batchId = UUID.randomUUID();
		UUID versionId = UUID.randomUUID();
		UUID supplierId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		Timestamp now = Timestamp.valueOf("2026-08-12 08:00:00");

		insertBatch(batchId, now);
		jdbcTemplate.update(
			"INSERT INTO catalog_import_rows (batch_id, row_number, raw_payload, normalized_payload, status) "
					+ "VALUES (?, ?, ?::jsonb, ?::jsonb, ?)",
			batchId, 1,
			"{\"NCC\":\"0007\",\"UPC\":\"0890123456789\"}",
			"{\"supplierCode\":\"0007\",\"barcode\":\"0890123456789\"}",
			"VALID");
		jdbcTemplate.update(
			"INSERT INTO catalog_versions (id, source_batch_id, status, is_current, created_at, published_at) "
					+ "VALUES (?, ?, 'PUBLISHED', TRUE, ?, ?)",
			versionId, batchId, now, now);
		jdbcTemplate.update(
			"INSERT INTO suppliers (id, catalog_version_id, supplier_code, supplier_name) VALUES (?, ?, ?, ?)",
			supplierId, versionId, "0007", "NCC Demo");
		jdbcTemplate.update(
			"INSERT INTO products (id, catalog_version_id, sku_code, product_name) VALUES (?, ?, ?, ?)",
			productId, versionId, "SKU-000042", "Sản phẩm thử nghiệm 01");
		jdbcTemplate.update(
			"INSERT INTO product_suppliers (product_id, supplier_id, catalog_version_id, is_primary) "
					+ "VALUES (?, ?, ?, TRUE)",
			productId, supplierId, versionId);
		jdbcTemplate.update(
			"INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, ?), (?, ?, ?)",
			productId, versionId, "0890123456789", productId, versionId, "12345678901234");

		assertEquals("0007", jdbcTemplate.queryForObject(
			"SELECT supplier_code FROM suppliers WHERE id = ?", String.class, supplierId));
		assertEquals("0890123456789", jdbcTemplate.queryForObject(
			"SELECT barcode FROM product_barcodes WHERE product_id = ? ORDER BY barcode LIMIT 1",
			String.class, productId));
		assertEquals(1, jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM product_barcodes pb "
					+ "JOIN products p ON p.id = pb.product_id "
					+ "JOIN catalog_versions cv ON cv.id = p.catalog_version_id "
					+ "WHERE pb.barcode = ? AND pb.active AND p.active AND cv.is_current",
				Integer.class, "0890123456789"));
	}

	@Test
	void activeBarcodeCannotResolveToTwoProducts() {
		UUID batchId = UUID.randomUUID();
		UUID versionId = UUID.randomUUID();
		UUID firstProductId = UUID.randomUUID();
		UUID secondProductId = UUID.randomUUID();
		Timestamp now = Timestamp.valueOf("2026-08-12 08:00:00");

		insertBatch(batchId, now);
		jdbcTemplate.update(
			"INSERT INTO catalog_versions (id, source_batch_id, status, is_current, created_at, published_at) "
					+ "VALUES (?, ?, 'PUBLISHED', FALSE, ?, ?)",
			versionId, batchId, now, now);
		insertProduct(firstProductId, versionId, "SKU-000042");
		insertProduct(secondProductId, versionId, "SKU-000099");
		jdbcTemplate.update("INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, ?)",
			firstProductId, versionId, "0890123456789");

		assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
			"INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, ?)",
			secondProductId, versionId, "0890123456789"));
	}

	@Test
	void stagingRowsAreNotPublishedCatalogEntries() {
		UUID batchId = UUID.randomUUID();
		Timestamp now = Timestamp.valueOf("2026-08-12 08:00:00");

		insertBatch(batchId, now);
		jdbcTemplate.update(
			"INSERT INTO catalog_import_rows (batch_id, row_number, raw_payload, status) "
					+ "VALUES (?, 1, ?::jsonb, 'VALID')",
			batchId, "{\"UPC\":\"000123456789012\",\"SKU\":\"SKU-000099\"}");

		assertEquals(0, jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM product_barcodes pb "
					+ "JOIN products p ON p.id = pb.product_id "
					+ "JOIN catalog_versions cv ON cv.id = p.catalog_version_id "
					+ "WHERE pb.barcode = ? AND cv.is_current",
			Integer.class, "000123456789012"));
	}

	private void insertBatch(UUID batchId, Timestamp now) {
		jdbcTemplate.update(
			"INSERT INTO catalog_import_batches "
					+ "(id, checksum_sha256, original_filename, file_size_bytes, status, created_at, updated_at) "
					+ "VALUES (?, ?, ?, ?, 'VALIDATED', ?, ?)",
			batchId,
			checksumFor(batchId),
			"synthetic-catalog.csv", 256L, now, now);
	}

	private String checksumFor(UUID batchId) {
		String half = batchId.toString().replace("-", "");
		return half + half;
	}

	private void insertProduct(UUID productId, UUID versionId, String skuCode) {
		jdbcTemplate.update(
			"INSERT INTO products (id, catalog_version_id, sku_code, product_name) VALUES (?, ?, ?, ?)",
			productId, versionId, skuCode, "Sản phẩm tổng hợp");
	}
}
