package vn.coopfood.kph.platform.demo;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds only synthetic local-demo data when explicitly enabled. */
@Component
@ConditionalOnProperty(name = "kph.demo.seed", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

	private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID STORE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
	private static final UUID BATCH_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
	private static final UUID VERSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000004");
	private static final UUID SUPPLIER_ID = UUID.fromString("00000000-0000-0000-0000-000000000005");
	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000006");

	private final JdbcTemplate jdbcTemplate;
	private final PasswordEncoder passwordEncoder;

	public DemoDataInitializer(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
		this.jdbcTemplate = jdbcTemplate;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		Timestamp now = Timestamp.from(Instant.now());
		if (!exists("SELECT COUNT(*) FROM app_users WHERE id = ?", USER_ID)) {
			jdbcTemplate.update("INSERT INTO app_users (id, username, password_hash, display_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
				USER_ID, "demo-manager", passwordEncoder.encode("demo-password-123"), "Nguyễn An Demo", now, now);
		}
		if (!exists("SELECT COUNT(*) FROM stores WHERE id = ?", STORE_ID)) {
			jdbcTemplate.update("INSERT INTO stores (id, store_code, store_name, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
				STORE_ID, "CF-DEMO-001", "Co.op Food Demo 01", now, now);
		}
		if (!exists("SELECT COUNT(*) FROM store_memberships WHERE user_id = ? AND store_id = ?", USER_ID, STORE_ID)) {
			jdbcTemplate.update("INSERT INTO store_memberships (user_id, store_id, role, created_at, updated_at) VALUES (?, ?, 'STORE_MANAGER', ?, ?)",
				USER_ID, STORE_ID, now, now);
		}
		if (!exists("SELECT COUNT(*) FROM catalog_import_batches WHERE id = ?", BATCH_ID)) {
			jdbcTemplate.update("INSERT INTO catalog_import_batches (id, checksum_sha256, original_filename, content_type, file_size_bytes, status, created_at, updated_at, published_at) "
					+ "VALUES (?, ?, 'demo-catalog.csv', 'text/csv', 0, 'PUBLISHED', ?, ?, ?)",
				BATCH_ID, "0000000000000000000000000000000000000000000000000000000000000000", now, now, now);
		}
		if (!exists("SELECT COUNT(*) FROM catalog_versions WHERE id = ?", VERSION_ID)) {
			jdbcTemplate.update("UPDATE catalog_versions SET status = 'RETIRED', is_current = FALSE WHERE is_current");
			jdbcTemplate.update("INSERT INTO catalog_versions (id, source_batch_id, status, is_current, created_at, published_at) VALUES (?, ?, 'PUBLISHED', TRUE, ?, ?)",
				VERSION_ID, BATCH_ID, now, now);
		}
		if (!exists("SELECT COUNT(*) FROM suppliers WHERE id = ?", SUPPLIER_ID)) {
			jdbcTemplate.update("INSERT INTO suppliers (id, catalog_version_id, supplier_code, supplier_name) VALUES (?, ?, 'NCC-0007', 'NCC Demo')",
				SUPPLIER_ID, VERSION_ID);
		}
		if (!exists("SELECT COUNT(*) FROM products WHERE id = ?", PRODUCT_ID)) {
			jdbcTemplate.update("INSERT INTO products (id, catalog_version_id, sku_code, product_name) VALUES (?, ?, 'SKU-000042', 'Sản phẩm thử nghiệm 01')",
				PRODUCT_ID, VERSION_ID);
		}
		if (!exists("SELECT COUNT(*) FROM product_suppliers WHERE product_id = ? AND supplier_id = ?", PRODUCT_ID, SUPPLIER_ID)) {
			jdbcTemplate.update("INSERT INTO product_suppliers (product_id, supplier_id, catalog_version_id, is_primary) VALUES (?, ?, ?, TRUE)",
				PRODUCT_ID, SUPPLIER_ID, VERSION_ID);
		}
		if (!exists("SELECT COUNT(*) FROM product_barcodes WHERE product_id = ? AND barcode = ?", PRODUCT_ID, "0890123456789")) {
			jdbcTemplate.update("INSERT INTO product_barcodes (product_id, catalog_version_id, barcode) VALUES (?, ?, '0890123456789')",
				PRODUCT_ID, VERSION_ID);
		}
	}

	private boolean exists(String sql, Object... args) {
		return jdbcTemplate.queryForObject(sql, Integer.class, args) > 0;
	}
}
