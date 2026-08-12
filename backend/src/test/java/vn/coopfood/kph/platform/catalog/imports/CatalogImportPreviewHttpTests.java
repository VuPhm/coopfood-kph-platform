package vn.coopfood.kph.platform.catalog.imports;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CatalogImportPreviewHttpTests {

	@Container
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
			.withDatabaseName("kph_platform_import_http_test")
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

	@Test
	void previewStagesValidRowsWithoutPublishingCatalog() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "valid-identifiers.csv", "text/csv",
			resource("catalog/valid-identifiers.csv"));

		MvcResult result = mockMvc.perform(multipart("/api/admin/catalog/imports/preview").file(file))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.batchStatus").value("VALIDATED"))
			.andExpect(jsonPath("$.rowCount").value(3))
			.andExpect(jsonPath("$.errorCount").value(0))
			.andExpect(jsonPath("$.rows[0].normalizedPayload.supplierCode").value("0007"))
			.andExpect(jsonPath("$.rows[0].normalizedPayload.barcode").value("0890123456789"))
			.andReturn();
		CatalogImportPreview response = objectMapper.readValue(result.getResponse().getContentAsString(), CatalogImportPreview.class);

		Integer stagedRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_import_rows WHERE batch_id = ?",
			Integer.class, response.batchId());
		Integer publishedVersions = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(3, stagedRows);
		org.junit.jupiter.api.Assertions.assertEquals(0, publishedVersions);
	}

	@Test
	void previewReturnsVisibleErrorsAndDoesNotPublishConflict() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "conflicting-barcode.csv", "text/csv",
			resource("catalog/conflicting-barcode.csv"));

		mockMvc.perform(multipart("/api/admin/catalog/imports/preview").file(file))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.batchStatus").value("REJECTED"))
			.andExpect(jsonPath("$.errorCount").value(2))
			.andExpect(jsonPath("$.batchMessages").value(hasItem("BARCODE_CONFLICT")));

		Integer publishedVersions = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalog_versions", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(0, publishedVersions);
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
