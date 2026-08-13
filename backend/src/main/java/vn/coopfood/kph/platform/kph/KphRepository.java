package vn.coopfood.kph.platform.kph;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KphRepository {

	private final JdbcTemplate jdbcTemplate;

	public KphRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public void insert(KphRecord record) {
		jdbcTemplate.update(
			"INSERT INTO kph_records "
					+ "(id, store_id, created_by, type, detected_date, quantity, unit, condition_code, condition_detail, "
					+ "resolution_code, resolution_detail, scanned_barcode, catalog_lookup_status, catalog_product_id, "
					+ "catalog_version_id, snapshot_sku_code, snapshot_product_name, snapshot_supplier_code, "
					+ "snapshot_supplier_name, note, lifecycle_state, created_at, updated_at) "
					+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
			record.id(), record.storeId(), record.createdBy(), record.type().name(), record.detectedDate(), record.quantity(),
			record.unit().name(), record.conditionCode(), record.conditionDetail(), record.resolutionCode(),
			record.resolutionDetail(), record.scannedBarcode(), record.catalogLookupStatus().name(), record.catalogProductId(),
			record.catalogVersionId(), record.snapshotSkuCode(), record.snapshotProductName(), record.snapshotSupplierCode(),
			record.snapshotSupplierName(), record.note(), record.lifecycleState().name(), Timestamp.from(record.createdAt()),
			Timestamp.from(record.updatedAt()));
	}

	public List<KphRecord> listForStore(UUID storeId) {
		return jdbcTemplate.query(
			"SELECT id, store_id, created_by, type, detected_date, quantity, unit, condition_code, condition_detail, "
					+ "resolution_code, resolution_detail, scanned_barcode, catalog_lookup_status, catalog_product_id, "
					+ "catalog_version_id, snapshot_sku_code, snapshot_product_name, snapshot_supplier_code, "
					+ "snapshot_supplier_name, note, lifecycle_state, created_at, updated_at "
					+ "FROM kph_records WHERE store_id = ? ORDER BY created_at DESC",
			(resultSet, rowNumber) -> new KphRecord(
				resultSet.getObject("id", UUID.class), resultSet.getObject("store_id", UUID.class),
				resultSet.getObject("created_by", UUID.class), KphType.valueOf(resultSet.getString("type")),
				resultSet.getObject("detected_date", LocalDate.class), resultSet.getBigDecimal("quantity"),
				KphUnit.valueOf(resultSet.getString("unit")), resultSet.getString("condition_code"),
				resultSet.getString("condition_detail"), resultSet.getString("resolution_code"),
				resultSet.getString("resolution_detail"), resultSet.getString("scanned_barcode"),
				CatalogLookupStatus.valueOf(resultSet.getString("catalog_lookup_status")),
				resultSet.getObject("catalog_product_id", UUID.class), resultSet.getObject("catalog_version_id", UUID.class),
				resultSet.getString("snapshot_sku_code"), resultSet.getString("snapshot_product_name"),
				resultSet.getString("snapshot_supplier_code"), resultSet.getString("snapshot_supplier_name"),
				resultSet.getString("note"), LifecycleState.valueOf(resultSet.getString("lifecycle_state")),
				resultSet.getTimestamp("created_at").toInstant(), resultSet.getTimestamp("updated_at").toInstant()),
			storeId);
	}

	public int invalidate(UUID storeId, UUID recordId, Instant updatedAt) {
		return jdbcTemplate.update(
			"UPDATE kph_records SET lifecycle_state = 'INVALIDATED', updated_at = ? "
					+ "WHERE id = ? AND store_id = ? AND lifecycle_state = 'SUBMITTED'",
			Timestamp.from(updatedAt), recordId, storeId);
	}

	public record KphRecord(UUID id, UUID storeId, UUID createdBy, KphType type, LocalDate detectedDate,
		BigDecimal quantity, KphUnit unit, String conditionCode, String conditionDetail, String resolutionCode,
		String resolutionDetail, String scannedBarcode, CatalogLookupStatus catalogLookupStatus, UUID catalogProductId,
		UUID catalogVersionId, String snapshotSkuCode, String snapshotProductName, String snapshotSupplierCode,
		String snapshotSupplierName, String note, LifecycleState lifecycleState, Instant createdAt, Instant updatedAt) {
	}

	public enum KphType { TPCN, TPTS }

	public enum KphUnit { EA, kg }

	public enum CatalogLookupStatus { FOUND, NOT_FOUND, MANUAL }

	public enum LifecycleState { SUBMITTED, INVALIDATED }
}
