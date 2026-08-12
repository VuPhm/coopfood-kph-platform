package vn.coopfood.kph.platform.catalog.imports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.test.context.support.WithMockUser;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "catalog-admin", roles = "CATALOG_ADMIN")
class CatalogPublishLookupHttpTests {

	@Container
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
			.withDatabaseName("kph_platform_publish_lookup_test")
			.withUsername("kph_test")
			.withPassword("kph_test");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	ObjectMapper objectMapper;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@BeforeEach
	void cleanCatalog() {
		jdbcTemplate.update("DELETE FROM product_barcodes");
		jdbcTemplate.update("DELETE FROM product_suppliers");
		jdbcTemplate.update("DELETE FROM products");
		jdbcTemplate.update("DELETE FROM suppliers");
		jdbcTemplate.update("DELETE FROM catalog_versions");
		jdbcTemplate.update("DELETE FROM catalog_import_rows");
		jdbcTemplate.update("DELETE FROM catalog_import_batches");
	}

	@Test
	void publishCreatesOneCurrentVersionAndRetryIsIdempotent() throws Exception {
		UUID batchId = upload("valid-identifiers.csv", "text/csv", resource("catalog/valid-identifiers.csv"));

		MvcResult firstResult = mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", batchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("PUBLISHED"))
			.andReturn();
		CatalogPublishResponse first = objectMapper.readValue(firstResult.getResponse().getContentAsString(),
			CatalogPublishResponse.class);

		MvcResult retryResult = mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", batchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk())
			.andReturn();
		CatalogPublishResponse retry = objectMapper.readValue(retryResult.getResponse().getContentAsString(),
			CatalogPublishResponse.class);

		assertEquals(first.catalogVersionId(), retry.catalogVersionId());
		assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class));
		assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions WHERE is_current", Integer.class));
		assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class));
		assertEquals(3, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product_barcodes", Integer.class));
	}

	@Test
	void lookupReadsOnlyCurrentPublishedCatalogAndHasExplicitNotFoundState() throws Exception {
		UUID batchId = upload("valid-identifiers.csv", "text/csv", resource("catalog/valid-identifiers.csv"));

		mockMvc.perform(get("/api/catalog/lookup").param("barcode", "0890123456789")
			.with(user("catalog-admin").roles("CATALOG_ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("not-found"))
			.andExpect(jsonPath("$.product").doesNotExist());

		mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", batchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/catalog/lookup").param("barcode", "0890123456789")
			.with(user("catalog-admin").roles("CATALOG_ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("found"))
			.andExpect(jsonPath("$.product.barcode").value("0890123456789"))
			.andExpect(jsonPath("$.product.skuCode").value("SKU-000042"))
			.andExpect(jsonPath("$.product.productName").value("Sản phẩm thử nghiệm 01"))
			.andExpect(jsonPath("$.product.supplierCode").value("0007"))
			.andExpect(jsonPath("$.product.supplierName").value("NCC Demo"));

		mockMvc.perform(get("/api/catalog/lookup").param("barcode", "9999999999999")
			.with(user("catalog-admin").roles("CATALOG_ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("not-found"))
			.andExpect(jsonPath("$.barcode").value("9999999999999"))
			.andExpect(jsonPath("$.product").doesNotExist());
	}

	@Test
	void publishingNextBatchRetiresPreviousVersionAndLookupUsesNewSnapshot() throws Exception {
		UUID firstBatchId = upload("valid-identifiers.csv", "text/csv", resource("catalog/valid-identifiers.csv"));
		mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", firstBatchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk());

		byte[] replacement = ("NCC,Tên NCC,UPC,SKU,Tên sản phẩm\n"
				+ "0007,NCC Demo,0890123456789,SKU-000042,Sản phẩm phiên bản 02\n")
			.getBytes(java.nio.charset.StandardCharsets.UTF_8);
		UUID secondBatchId = upload("replacement.csv", "text/csv", replacement);
		mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", secondBatchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk());

		assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class));
		assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions WHERE is_current", Integer.class));
		assertEquals(1, jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM catalog_versions WHERE source_batch_id = ? AND status = 'RETIRED'", Integer.class,
			firstBatchId));
		mockMvc.perform(get("/api/catalog/lookup").param("barcode", "0890123456789")
			.with(user("catalog-admin").roles("CATALOG_ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("found"))
			.andExpect(jsonPath("$.product.productName").value("Sản phẩm phiên bản 02"));
	}

	@Test
	void rejectedBatchCannotBePublished() throws Exception {
		UUID batchId = upload("conflicting-barcode.csv", "text/csv", resource("catalog/conflicting-barcode.csv"));

		mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", batchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("BATCH_NOT_PUBLISHABLE"));
		assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class));
	}

	@Test
	void publishRollsBackVersionAndRowsWhenStagingBecomesInconsistent() throws Exception {
		UUID batchId = upload("valid-identifiers.csv", "text/csv", resource("catalog/valid-identifiers.csv"));
		jdbcTemplate.update(
			"UPDATE catalog_import_rows SET normalized_payload = "
					+ "jsonb_set(normalized_payload, '{productName}', to_jsonb(?::text)) "
					+ "WHERE batch_id = ? AND row_number = 2",
			"Sản phẩm bị đổi ngoài contract", batchId);

		mockMvc.perform(post("/api/admin/catalog/imports/{batchId}/publish", batchId)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("PRODUCT_IDENTITY_CONFLICT"));
		assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class));
		assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class));
		assertEquals("VALIDATED", jdbcTemplate.queryForObject(
			"SELECT status FROM catalog_import_batches WHERE id = ?", String.class, batchId));
	}

	private UUID upload(String filename, String contentType, byte[] content) throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", filename, contentType, content);
		MvcResult result = mockMvc.perform(multipart("/api/admin/catalog/imports/preview").file(file)
			.with(user("catalog-admin").roles("CATALOG_ADMIN")).with(csrf()))
			.andExpect(status().isOk())
			.andReturn();
		return objectMapper.readValue(result.getResponse().getContentAsString(), CatalogImportPreview.class).batchId();
	}

	private byte[] resource(String path) throws IOException {
		try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
			if (stream == null) {
				throw new IOException("Fixture not found: " + path);
			}
			return stream.readAllBytes();
		}
	}
}
