package vn.coopfood.kph.platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KphPlatformApplicationTests {

	@Container
	// Testcontainers 2.0.5 still documents this specialized module while marking its type deprecated.
	@SuppressWarnings("deprecation")
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
			.withDatabaseName("kph_platform_test")
			.withUsername("kph_test")
			.withPassword("kph_test");

	@LocalServerPort
	int port;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void configureDatasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Test
	void healthAndReadinessAreAvailableAfterFlywayMigration() throws Exception {
		HttpClient httpClient = HttpClient.newHttpClient();
		HttpResponse<String> health = get(httpClient, "/actuator/health");
		HttpResponse<String> readiness = get(httpClient, "/actuator/health/readiness");

		Assertions.assertEquals(200, health.statusCode());
		Assertions.assertEquals(200, readiness.statusCode());
		Assertions.assertTrue(health.body().contains("UP"));
		Assertions.assertTrue(readiness.body().contains("UP"));
		Integer appliedMigrations = jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM flyway_schema_history WHERE success",
			(resultSet, rowNumber) -> resultSet.getInt(1));
		Assertions.assertEquals(1, appliedMigrations);
	}

	private HttpResponse<String> get(HttpClient httpClient, String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
			.GET()
			.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}

}
