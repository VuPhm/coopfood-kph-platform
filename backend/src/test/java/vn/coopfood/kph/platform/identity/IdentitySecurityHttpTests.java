package vn.coopfood.kph.platform.identity;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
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
class IdentitySecurityHttpTests {

	@Container
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
			.withDatabaseName("kph_platform_identity_http_test")
			.withUsername("kph_test")
			.withPassword("kph_test");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Autowired
	PasswordEncoder passwordEncoder;

	@Autowired
	ObjectMapper objectMapper;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@BeforeEach
	void cleanIdentity() {
		jdbcTemplate.update("DELETE FROM audit_events");
		jdbcTemplate.update("DELETE FROM store_memberships");
		jdbcTemplate.update("DELETE FROM user_roles");
		jdbcTemplate.update("DELETE FROM app_users");
		jdbcTemplate.update("DELETE FROM stores");
	}

	@Test
	void unauthenticatedRequestsAreDeniedAndHealthRemainsPublic() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/catalog/lookup").param("barcode", "0890123456789"))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/actuator/health"))
			.andExpect(status().isOk());
	}

	@Test
	void loginReturnsSessionAndOnlyOwnMemberships() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID storeA = insertStore("A-001", "Cửa hàng A");
		UUID storeB = insertStore("B-001", "Cửa hàng B");
		insertUser(userId, "employee-a", "mat-khau-dung", "Nhân viên A");
		insertMembership(userId, storeA, "EMPLOYEE");

		LoginState login = login("employee-a", "mat-khau-dung");
		assertNotNull(login.session());
		mockMvc.perform(get("/api/auth/me").session(login.session()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.username").value("employee-a"))
			.andExpect(jsonPath("$.memberships.length()").value(1))
			.andExpect(jsonPath("$.memberships[0].storeId").value(storeA.toString()));
		mockMvc.perform(get("/api/stores").session(login.session()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].storeCode").value("A-001"));
		mockMvc.perform(get("/api/stores/{storeId}", storeA).session(login.session()))
			.andExpect(status().isOk());
		mockMvc.perform(get("/api/stores/{storeId}", storeB).session(login.session()))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("STORE_ACCESS_DENIED"));

		assertNotNull(login.csrfToken());
	}

	@Test
	void employeeAndChainAdminCannotCallCatalogAdminEndpoint() throws Exception {
		UUID employeeId = UUID.randomUUID();
		insertUser(employeeId, "employee", "mat-khau", "Nhân viên");
		LoginState employee = login("employee", "mat-khau");
		mockMvc.perform(post("/api/admin/catalog/imports/preview").session(employee.session()))
			.andExpect(status().isForbidden());

		UUID chainAdminId = UUID.randomUUID();
		insertUser(chainAdminId, "chain-admin", "mat-khau", "Quản trị chuỗi");
		insertGlobalRole(chainAdminId, "CHAIN_ADMIN");
		LoginState chainAdmin = login("chain-admin", "mat-khau");
		mockMvc.perform(post("/api/admin/catalog/imports/preview").session(chainAdmin.session()))
			.andExpect(status().isForbidden());
	}

	@Test
	void chainAdminCanProvisionIdentityAndWritesSafeAudit() throws Exception {
		UUID chainAdminId = UUID.randomUUID();
		insertUser(chainAdminId, "chain-admin", "mat-khau-dai-cho-test", "Quản trị chuỗi");
		insertGlobalRole(chainAdminId, "CHAIN_ADMIN");
		LoginState admin = login("chain-admin", "mat-khau-dai-cho-test");

		MvcResult storeResult = mockMvc.perform(post("/api/admin/stores")
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON).content("{\"storeCode\":\"A-001\",\"storeName\":\"Cửa hàng A\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.active").value(true)).andReturn();
		UUID storeId = UUID.fromString(objectMapper.readTree(storeResult.getResponse().getContentAsString()).get("id").asText());

		MvcResult userResult = mockMvc.perform(post("/api/admin/identity/users")
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON)
				.content("{\"username\":\"employee-a\",\"password\":\"mat-khau-dai-cho-user\","
						+ "\"displayName\":\"Nhân viên A\",\"roles\":[\"CATALOG_ADMIN\"]}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.roles[0]").value("CATALOG_ADMIN"))
			.andExpect(jsonPath("$.password").doesNotExist()).andReturn();
		UUID userId = UUID.fromString(objectMapper.readTree(userResult.getResponse().getContentAsString()).get("id").asText());

		mockMvc.perform(put("/api/admin/stores/{storeId}/memberships/{userId}", storeId, userId)
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON).content("{\"role\":\"STORE_MANAGER\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("STORE_MANAGER"))
			.andExpect(jsonPath("$.active").value(true));

		mockMvc.perform(get("/api/admin/stores/{storeId}/memberships", storeId).session(admin.session()))
			.andExpect(status().isOk()).andExpect(jsonPath("$[0].username").value("employee-a"));
		assertEquals(3, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_events", Integer.class));
		assertEquals(0, jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM audit_events WHERE metadata::text ILIKE '%password%' OR metadata::text ILIKE '%session%'",
			Integer.class));
	}

	@Test
	void catalogAdminCannotUseProvisioningBoundary() throws Exception {
		UUID catalogAdminId = UUID.randomUUID();
		insertUser(catalogAdminId, "catalog-admin", "mat-khau-dai-cho-admin", "Catalog admin");
		insertGlobalRole(catalogAdminId, "CATALOG_ADMIN");
		LoginState admin = login("catalog-admin", "mat-khau-dai-cho-admin");

		mockMvc.perform(get("/api/admin/identity/users").session(admin.session()))
			.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/admin/stores").session(admin.session()).cookie(admin.csrfCookie())
				.header("X-XSRF-TOKEN", admin.csrfToken()).contentType(APPLICATION_JSON)
				.content("{\"storeCode\":\"A-001\",\"storeName\":\"Cửa hàng A\"}"))
			.andExpect(status().isForbidden());
	}

	@Test
	void activeMembershipCannotTargetInactiveUser() throws Exception {
		UUID chainAdminId = UUID.randomUUID();
		insertUser(chainAdminId, "chain-admin", "mat-khau-dai-cho-test", "Quản trị chuỗi");
		insertGlobalRole(chainAdminId, "CHAIN_ADMIN");
		UUID storeId = insertStore("A-001", "Cửa hàng A");
		UUID userId = UUID.randomUUID();
		insertUser(userId, "employee", "mat-khau-dai-cho-user", "Nhân viên");
		LoginState admin = login("chain-admin", "mat-khau-dai-cho-test");

		mockMvc.perform(patch("/api/admin/identity/users/{userId}", userId)
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON).content("{\"active\":false}"))
			.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

		mockMvc.perform(put("/api/admin/stores/{storeId}/memberships/{userId}", storeId, userId)
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON).content("{\"role\":\"EMPLOYEE\",\"active\":true}"))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.code").value("MEMBERSHIP_TARGET_INACTIVE"));
	}

	@Test
	void deactivatingUserInvalidatesExistingSessionOnNextRequest() throws Exception {
		UUID chainAdminId = UUID.randomUUID();
		insertUser(chainAdminId, "chain-admin", "mat-khau-dai-cho-test", "Quản trị chuỗi");
		insertGlobalRole(chainAdminId, "CHAIN_ADMIN");
		UUID userId = UUID.randomUUID();
		insertUser(userId, "employee", "mat-khau-dai-cho-user", "Nhân viên");
		LoginState admin = login("chain-admin", "mat-khau-dai-cho-test");
		LoginState employee = login("employee", "mat-khau-dai-cho-user");

		mockMvc.perform(patch("/api/admin/identity/users/{userId}", userId)
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken())
				.contentType(APPLICATION_JSON).content("{\"active\":false}"))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/auth/me").session(employee.session()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void stateChangingAuthRequestsRequireCsrfAndLogoutInvalidatesSession() throws Exception {
		UUID adminId = UUID.randomUUID();
		insertUser(adminId, "catalog-admin", "mat-khau", "Catalog admin");
		insertGlobalRole(adminId, "CATALOG_ADMIN");
		LoginState admin = login("catalog-admin", "mat-khau");

		mockMvc.perform(post("/api/admin/catalog/imports/preview").session(admin.session()))
			.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/auth/logout").session(admin.session()))
			.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/auth/me").session(admin.session()))
			.andExpect(status().isOk());
		mockMvc.perform(post("/api/auth/logout").session(admin.session()).cookie(admin.csrfCookie())
				.header("X-XSRF-TOKEN", admin.csrfToken()))
			.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/auth/me").session(admin.session()))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void loginCsrfTokenAuthorizesCatalogMutation() throws Exception {
		UUID adminId = UUID.randomUUID();
		insertUser(adminId, "catalog-admin", "mat-khau", "Catalog admin");
		insertGlobalRole(adminId, "CATALOG_ADMIN");
		LoginState admin = login("catalog-admin", "mat-khau");
		MockMultipartFile file = new MockMultipartFile("file", "valid.csv", "text/csv",
			("NCC,Tên NCC,UPC,SKU,Tên sản phẩm\n"
					+ "0007,NCC Demo,0890123456789,SKU-000042,Sản phẩm 01\n")
				.getBytes(java.nio.charset.StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/api/admin/catalog/imports/preview").file(file)
				.session(admin.session()).cookie(admin.csrfCookie()).header("X-XSRF-TOKEN", admin.csrfToken()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.batchStatus").value("VALIDATED"));
	}

	@Test
	void invalidCredentialsDoNotCreateSession() throws Exception {
		UUID userId = UUID.randomUUID();
		insertUser(userId, "employee", "mat-khau-dung", "Nhân viên");

		mockMvc.perform(post("/api/auth/login")
				.contentType(APPLICATION_JSON)
				.content("{\"username\":\"employee\",\"password\":\"sai\"}"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
	}

	@Test
	void oneUserCannotHaveDuplicateMembershipAtTheSameStore() {
		UUID userId = UUID.randomUUID();
		UUID storeId = insertStore("A-001", "Cửa hàng A");
		insertUser(userId, "employee", "mat-khau", "Nhân viên");
		insertMembership(userId, storeId, "EMPLOYEE");

		assertThrows(DataIntegrityViolationException.class,
			() -> insertMembership(userId, storeId, "EMPLOYEE"));
	}

	@Test
	void revokedMembershipIsNotKeptAliveByAnExistingSession() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID storeId = insertStore("A-001", "Cửa hàng A");
		insertUser(userId, "employee", "mat-khau", "Nhân viên");
		insertMembership(userId, storeId, "EMPLOYEE");
		LoginState login = login("employee", "mat-khau");

		jdbcTemplate.update("UPDATE store_memberships SET active = FALSE WHERE user_id = ? AND store_id = ?",
			userId, storeId);

		mockMvc.perform(get("/api/stores").session(login.session()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get("/api/stores/{storeId}", storeId).session(login.session()))
			.andExpect(status().isForbidden());
	}

	private LoginState login(String username, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/login")
				.contentType(APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(new AuthController.LoginRequest(username, password))))
			.andExpect(status().isOk())
			.andReturn();
		String body = result.getResponse().getContentAsString();
		String csrfToken = objectMapper.readTree(body).get("csrfToken").asText();
		return new LoginState((MockHttpSession) result.getRequest().getSession(false), csrfToken,
			result.getResponse().getCookie("XSRF-TOKEN"));
	}

	private UUID insertStore(String code, String name) {
		UUID storeId = UUID.randomUUID();
		Timestamp now = Timestamp.from(Instant.now());
		jdbcTemplate.update(
			"INSERT INTO stores (id, store_code, store_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
			storeId, code, name, now, now);
		return storeId;
	}

	private void insertUser(UUID userId, String username, String password, String displayName) {
		Timestamp now = Timestamp.from(Instant.now());
		jdbcTemplate.update(
			"INSERT INTO app_users (id, username, password_hash, display_name, created_at, updated_at) "
					+ "VALUES (?, ?, ?, ?, ?, ?)",
			userId, username, passwordEncoder.encode(password), displayName, now, now);
	}

	private void insertGlobalRole(UUID userId, String role) {
		jdbcTemplate.update("INSERT INTO user_roles (user_id, role) VALUES (?, ?)", userId, role);
	}

	private void insertMembership(UUID userId, UUID storeId, String role) {
		jdbcTemplate.update(
			"INSERT INTO store_memberships (user_id, store_id, role, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
			userId, storeId, role, Timestamp.from(Instant.now()), Timestamp.from(Instant.now()));
	}

	private record LoginState(MockHttpSession session, String csrfToken, Cookie csrfCookie) {
	}
}
