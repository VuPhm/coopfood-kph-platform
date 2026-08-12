package vn.coopfood.kph.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KphPlatformApplicationTests {

	@Container
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
			.withDatabaseName("kph_platform_test")
			.withUsername("kph_test")
			.withPassword("kph_test");

	@LocalServerPort
	int port;

	@Autowired
	TestRestTemplate restTemplate;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Test
	void healthAndReadinessAreAvailableAfterFlywayMigration() {
		ResponseEntity<String> health = restTemplate.getForEntity(
			"http://localhost:" + port + "/actuator/health", String.class);
		ResponseEntity<String> readiness = restTemplate.getForEntity(
			"http://localhost:" + port + "/actuator/health/readiness", String.class);

		Assertions.assertEquals(HttpStatus.OK, health.getStatusCode());
		Assertions.assertEquals(HttpStatus.OK, readiness.getStatusCode());
		Assertions.assertTrue(health.getBody().contains("UP"));
		Assertions.assertTrue(readiness.getBody().contains("UP"));
		Integer appliedMigrations = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM flyway_schema_history WHERE success", Integer.class);
		Assertions.assertEquals(1, appliedMigrations);
	}

}
