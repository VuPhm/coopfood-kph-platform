package vn.coopfood.kph.platform.kph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class KphOnlineHttpTests {

	@Container
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
		.withDatabaseName("kph_platform_kph_http_test").withUsername("kph_test").withPassword("kph_test");

	@Autowired MockMvc mockMvc;
	@Autowired JdbcTemplate jdbcTemplate;
	@Autowired PasswordEncoder passwordEncoder;
	@Autowired ObjectMapper objectMapper;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("kph.media-root", () -> ".local/kph-test-media");
	}

	@BeforeEach
	void cleanAndSeed() {
		jdbcTemplate.update("DELETE FROM kph_status_history");
		jdbcTemplate.update("DELETE FROM audit_events");
		jdbcTemplate.update("DELETE FROM kph_photos");
		jdbcTemplate.update("DELETE FROM kph_records");
		jdbcTemplate.update("DELETE FROM product_barcodes");
		jdbcTemplate.update("DELETE FROM product_suppliers");
		jdbcTemplate.update("DELETE FROM products");
		jdbcTemplate.update("DELETE FROM suppliers");
		jdbcTemplate.update("DELETE FROM catalog_versions");
		jdbcTemplate.update("DELETE FROM catalog_import_batches");
		jdbcTemplate.update("DELETE FROM store_memberships");
		jdbcTemplate.update("DELETE FROM user_roles");
		jdbcTemplate.update("DELETE FROM app_users");
		jdbcTemplate.update("DELETE FROM stores");
		Timestamp now = Timestamp.from(Instant.now());
		jdbcTemplate.update("INSERT INTO app_users (id, username, password_hash, display_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
			USER_ID, "manager", passwordEncoder.encode("manager-password"), "Người quản lý", now, now);
		jdbcTemplate.update("INSERT INTO app_users (id, username, password_hash, display_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
			EMPLOYEE_ID, "employee", passwordEncoder.encode("employee-password"), "Nhân viên", now, now);
		jdbcTemplate.update("INSERT INTO stores (id, store_code, store_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
			STORE_ID, "CF-TEST-001", "Cửa hàng test", now, now);
		jdbcTemplate.update("INSERT INTO stores (id, store_code, store_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
			OTHER_STORE_ID, "CF-TEST-002", "Cửa hàng khác", now, now);
		jdbcTemplate.update("INSERT INTO store_memberships (user_id, store_id, role, created_at, updated_at) VALUES (?, ?, 'STORE_MANAGER', ?, ?)",
			USER_ID, STORE_ID, now, now);
		jdbcTemplate.update("INSERT INTO store_memberships (user_id, store_id, role, created_at, updated_at) VALUES (?, ?, 'EMPLOYEE', ?, ?)",
			EMPLOYEE_ID, STORE_ID, now, now);
		jdbcTemplate.update("INSERT INTO catalog_import_batches (id, checksum_sha256, original_filename, content_type, file_size_bytes, status, created_at, updated_at, published_at) VALUES (?, ?, 'test.csv', 'text/csv', 1, 'PUBLISHED', ?, ?, ?)",
			BATCH_ID, "1111111111111111111111111111111111111111111111111111111111111111", now, now, now);
		jdbcTemplate.update("INSERT INTO catalog_versions (id, source_batch_id, status, is_current, created_at, published_at) VALUES (?, ?, 'PUBLISHED', TRUE, ?, ?)",
			VERSION_ID, BATCH_ID, now, now);
		jdbcTemplate.update("INSERT INTO suppliers (id, catalog_version_id, supplier_code, supplier_name) VALUES (?, ?, 'NCC-0007', 'NCC test')", SUPPLIER_ID, VERSION_ID);
		jdbcTemplate.update("INSERT INTO products (id, catalog_version_id, sku_code, product_name) VALUES (?, ?, 'SKU-000042', 'Sản phẩm test')", PRODUCT_ID, VERSION_ID);
		jdbcTemplate.update("INSERT INTO product_suppliers (product_id, supplier_id, catalog_version_id, is_primary) VALUES (?, ?, ?, TRUE)", PRODUCT_ID, SUPPLIER_ID, VERSION_ID);
		jdbcTemplate.update("INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, '0890123456789')", PRODUCT_ID, VERSION_ID);
	}

	@Test
	void managerCreatesFoundKphWithCatalogSnapshotAndPrivateStampedPhoto() throws Exception {
		LoginState login = login();
		MockMultipartFile payload = payload(new KphService.CreateKphRequest(KphRepository.KphType.TPCN,
			LocalDate.of(2026, 1, 16), java.math.BigDecimal.ONE, KphRepository.KphUnit.EA,
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition.NEAR_EXPIRY, "",
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution.CANCEL, "", "0890123456789", null, null, null, null,
			List.of(Instant.parse("2026-01-15T03:04:05Z"), Instant.parse("2026-01-15T04:05:06Z"))));
		MvcResult result = mockMvc.perform(multipart("/api/stores/{storeId}/kph", STORE_ID)
			.file(payload).file(photo("one.jpg", Color.GREEN)).file(photo("two.jpg", Color.BLUE))
			.session(login.session()).cookie(login.csrfCookie()).header("X-XSRF-TOKEN", login.csrfToken()))
			.andExpect(status().isOk()).andExpect(jsonPath("$.type").value("TPCN"))
			.andExpect(jsonPath("$.catalogLookupStatus").value("FOUND"))
			.andExpect(jsonPath("$.snapshotSkuCode").value("SKU-000042"))
			.andExpect(jsonPath("$.snapshotProductName").value("Sản phẩm test"))
			.andExpect(jsonPath("$.photoCount").value(2)).andReturn();
		UUID recordId = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
		assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kph_records WHERE store_id = ?", Integer.class, STORE_ID));
		assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kph_photos WHERE kph_record_id = ?", Integer.class, recordId));
		assertEquals(Instant.parse("2026-01-15T03:04:05Z"), jdbcTemplate.queryForObject(
			"SELECT captured_at FROM kph_photos WHERE kph_record_id = ? AND ordinal = 1", Timestamp.class, recordId).toInstant());
		mockMvc.perform(get("/api/stores/{storeId}/kph/{recordId}/photos/1", STORE_ID, recordId).session(login.session()))
			.andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
	}

	@Test
	void unknownBarcodeKeepsNotFoundAndManualSnapshotWithoutProductReference() throws Exception {
		LoginState login = login();
		MockMultipartFile payload = payload(new KphService.CreateKphRequest(KphRepository.KphType.TPTS,
			LocalDate.of(2026, 1, 16), new java.math.BigDecimal("1.25"), KphRepository.KphUnit.kg,
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition.DAMAGED, "",
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution.CANCEL, "", "0000000000000", "SKU-MANUAL", "Hàng nhập tay", "NCC tay", null, null));
		mockMvc.perform(multipart("/api/stores/{storeId}/kph", STORE_ID).file(payload).file(photo("manual.png", Color.ORANGE))
			.session(login.session()).cookie(login.csrfCookie()).header("X-XSRF-TOKEN", login.csrfToken()))
			.andExpect(status().isOk()).andExpect(jsonPath("$.catalogLookupStatus").value("NOT_FOUND"))
			.andExpect(jsonPath("$.snapshotSkuCode").value("SKU-MANUAL"))
			.andExpect(jsonPath("$.snapshotProductName").value("Hàng nhập tay"))
			.andExpect(jsonPath("$.snapshotSupplierCode").doesNotExist());
	}

	@Test
	void crossStoreAndMissingPhotoAreRejected() throws Exception {
		LoginState login = login();
		MockMultipartFile payload = payload(new KphService.CreateKphRequest(KphRepository.KphType.TPCN,
			LocalDate.of(2026, 1, 16), java.math.BigDecimal.ONE, KphRepository.KphUnit.EA,
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition.NEAR_EXPIRY, "",
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution.CANCEL, "", "0890123456789", null, null, null, null, null));
		mockMvc.perform(multipart("/api/stores/{storeId}/kph", OTHER_STORE_ID).file(payload).file(photo("one.jpg", Color.GREEN))
			.session(login.session()).cookie(login.csrfCookie()).header("X-XSRF-TOKEN", login.csrfToken()))
			.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("STORE_ACCESS_DENIED"));
		mockMvc.perform(multipart("/api/stores/{storeId}/kph", STORE_ID).file(payload)
			.session(login.session()).cookie(login.csrfCookie()).header("X-XSRF-TOKEN", login.csrfToken()))
			.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("KPH_PHOTO_COUNT"));
	}

	@Test
	void onlyStoreManagerCanInvalidateWithReasonAndLifecycleAudit() throws Exception {
		LoginState manager = login();
		MockMultipartFile payload = payload(new KphService.CreateKphRequest(KphRepository.KphType.TPCN,
			LocalDate.of(2026, 1, 16), java.math.BigDecimal.ONE, KphRepository.KphUnit.EA,
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition.NEAR_EXPIRY, "",
			vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution.CANCEL, "", "0890123456789", null, null, null, null, null));
		MvcResult created = mockMvc.perform(multipart("/api/stores/{storeId}/kph", STORE_ID).file(payload)
			.file(photo("one.jpg", Color.GREEN)).session(manager.session()).cookie(manager.csrfCookie())
			.header("X-XSRF-TOKEN", manager.csrfToken())).andExpect(status().isOk()).andReturn();
		UUID recordId = UUID.fromString(objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText());
		MvcResult createdSecond = mockMvc.perform(multipart("/api/stores/{storeId}/kph", STORE_ID).file(payload)
			.file(photo("two.jpg", Color.BLUE)).session(manager.session()).cookie(manager.csrfCookie())
			.header("X-XSRF-TOKEN", manager.csrfToken())).andExpect(status().isOk()).andReturn();
		UUID secondRecordId = UUID.fromString(objectMapper.readTree(createdSecond.getResponse().getContentAsString()).get("id").asText());
		List<UUID> recordIds = List.of(recordId, secondRecordId);

		LoginState employee = login("employee", "employee-password");
		mockMvc.perform(post("/api/stores/{storeId}/kph/invalidate", STORE_ID).contentType(APPLICATION_JSON)
			.content(objectMapper.writeValueAsBytes(new KphService.InvalidateKphRequest(recordIds, "Nhập sai")))
			.session(employee.session()).cookie(employee.csrfCookie()).header("X-XSRF-TOKEN", employee.csrfToken()))
			.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("KPH_MANAGER_REQUIRED"));

		mockMvc.perform(post("/api/stores/{storeId}/kph/invalidate", STORE_ID).contentType(APPLICATION_JSON)
			.content(objectMapper.writeValueAsBytes(new KphService.InvalidateKphRequest(recordIds, "  ")))
			.session(manager.session()).cookie(manager.csrfCookie()).header("X-XSRF-TOKEN", manager.csrfToken()))
			.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("KPH_INVALIDATION_REASON_REQUIRED"));

		mockMvc.perform(post("/api/stores/{storeId}/kph/invalidate", STORE_ID).contentType(APPLICATION_JSON)
			.content(objectMapper.writeValueAsBytes(new KphService.InvalidateKphRequest(recordIds, "Nhập sai")))
			.session(manager.session()).cookie(manager.csrfCookie()).header("X-XSRF-TOKEN", manager.csrfToken()))
			.andExpect(status().isOk()).andExpect(jsonPath("$[0].lifecycleState").value("INVALIDATED"))
			.andExpect(jsonPath("$[1].lifecycleState").value("INVALIDATED"));
		assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_events WHERE target_id IN (?, ?) AND action = 'KPH_INVALIDATED'", Integer.class, recordId, secondRecordId));
		assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kph_status_history WHERE kph_record_id IN (?, ?) AND to_state = 'INVALIDATED'", Integer.class, recordId, secondRecordId));
		assertEquals("Nhập sai", jdbcTemplate.queryForObject("SELECT metadata ->> 'reason' FROM audit_events WHERE target_id = ?", String.class, recordId));

		mockMvc.perform(post("/api/stores/{storeId}/kph/invalidate", STORE_ID).contentType(APPLICATION_JSON)
			.content(objectMapper.writeValueAsBytes(new KphService.InvalidateKphRequest(recordIds, "Lặp lại")))
			.session(manager.session()).cookie(manager.csrfCookie()).header("X-XSRF-TOKEN", manager.csrfToken()))
			.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("KPH_ALREADY_INVALIDATED"));
	}

	private LoginState login() throws Exception {
		return login("manager", "manager-password");
	}

	private LoginState login(String username, String password) throws Exception {
		MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
			.contentType(APPLICATION_JSON).content(objectMapper.writeValueAsBytes(Map.of("username", username, "password", password))))
			.andExpect(status().isOk()).andReturn();
		String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("csrfToken").asText();
		return new LoginState((MockHttpSession) result.getRequest().getSession(false), token, result.getResponse().getCookie("XSRF-TOKEN"));
	}

	private MockMultipartFile payload(KphService.CreateKphRequest request) throws Exception {
		return new MockMultipartFile("payload", "payload.json", "application/json", objectMapper.writeValueAsBytes(request));
	}

	private MockMultipartFile photo(String filename, Color color) throws Exception {
		BufferedImage image = new BufferedImage(1600, 900, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics(); graphics.setColor(color); graphics.fillRect(0, 0, image.getWidth(), image.getHeight()); graphics.dispose();
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, filename.endsWith("png") ? "png" : "jpg", output);
		return new MockMultipartFile("photos", filename, filename.endsWith("png") ? "image/png" : "image/jpeg", output.toByteArray());
	}

	private record LoginState(MockHttpSession session, String csrfToken, Cookie csrfCookie) { }

	private static final UUID USER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID EMPLOYEE_ID = UUID.fromString("10000000-0000-0000-0000-000000000008");
	private static final UUID STORE_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
	private static final UUID OTHER_STORE_ID = UUID.fromString("10000000-0000-0000-0000-000000000007");
	private static final UUID BATCH_ID = UUID.fromString("10000000-0000-0000-0000-000000000003");
	private static final UUID VERSION_ID = UUID.fromString("10000000-0000-0000-0000-000000000004");
	private static final UUID SUPPLIER_ID = UUID.fromString("10000000-0000-0000-0000-000000000005");
	private static final UUID PRODUCT_ID = UUID.fromString("10000000-0000-0000-0000-000000000006");
}
