package vn.coopfood.kph.platform.kph;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;
import vn.coopfood.kph.platform.catalog.lookup.CatalogLookupResponse;
import vn.coopfood.kph.platform.catalog.lookup.CatalogLookupService;
import vn.coopfood.kph.platform.identity.AuthenticatedUser;
import vn.coopfood.kph.platform.identity.Role;

@Service
public class KphService {

	private final JdbcTemplate jdbcTemplate;
	private final KphRepository repository;
	private final CatalogLookupService catalogLookupService;
	private final PrivatePhotoStorage photoStorage;
	private final ObjectMapper objectMapper;
	private final vn.coopfood.kph.platform.domain.kph.KphFieldPolicy fieldPolicy =
		new vn.coopfood.kph.platform.domain.kph.KphFieldPolicy();

	public KphService(JdbcTemplate jdbcTemplate, KphRepository repository, CatalogLookupService catalogLookupService,
		PrivatePhotoStorage photoStorage, ObjectMapper objectMapper) {
		this.jdbcTemplate = jdbcTemplate;
		this.repository = repository;
		this.catalogLookupService = catalogLookupService;
		this.photoStorage = photoStorage;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public KphResponse create(UUID storeId, AuthenticatedUser actor, CreateKphRequest request,
		List<MultipartFile> photos) {
		if (!actor.hasMembership(storeId)) throw new KphException("STORE_ACCESS_DENIED", "User không thuộc cửa hàng được yêu cầu");
		validate(request, photos);
		CatalogSnapshot snapshot = resolveCatalog(request.barcode(), request);
		UUID id = UUID.randomUUID();
		Instant now = Instant.now();
		String storeCode = storeCode(storeId);
		String storeName = storeName(storeId);
		KphRepository.KphRecord record = new KphRepository.KphRecord(id, storeId, actor.id(), request.type(),
			request.detectedDate(), request.quantity(), request.unit(), request.condition().name(),
			fieldPolicy.normalizeConditionDetail(condition(request), request.conditionDetail()), request.resolution().name(),
			fieldPolicy.normalizeResolutionDetail(resolution(request), request.resolutionDetail()), request.barcode(),
			snapshot.status(), snapshot.productId(), snapshot.catalogVersionId(), snapshot.skuCode(), snapshot.productName(),
			snapshot.supplierCode(), snapshot.supplierName(), blankToNull(request.note()), KphRepository.LifecycleState.SUBMITTED,
			now, now);
		repository.insert(record);
		jdbcTemplate.update(
			"INSERT INTO kph_status_history (id, kph_record_id, from_state, to_state, changed_by, changed_at) "
					+ "VALUES (?, ?, NULL, 'SUBMITTED', ?, ?)",
			UUID.randomUUID(), id, actor.id(), java.sql.Timestamp.from(now));
		for (int index = 0; index < photos.size(); index++) {
			PrivatePhotoStorage.StoredPhoto stored = photoStorage.store(id, index + 1, photos.get(index), storeCode, storeName,
				photoLastModified(request, index));
			jdbcTemplate.update(
				"INSERT INTO kph_photos (id, kph_record_id, ordinal, original_storage_key, stamped_storage_key, content_type, "
						+ "original_size_bytes, stamped_size_bytes, original_sha256, stamped_sha256, captured_at, created_at) "
						+ "VALUES (?, ?, ?, ?, ?, 'image/jpeg', ?, ?, ?, ?, ?, ?)",
				UUID.randomUUID(), id, index + 1, stored.originalStorageKey(), stored.stampedStorageKey(),
				stored.originalSizeBytes(), stored.stampedSizeBytes(), stored.originalSha256(), stored.stampedSha256(),
				java.sql.Timestamp.from(stored.capturedAt()), java.sql.Timestamp.from(now));
		}
		return toResponse(record, photos.size(), storeCode, storeName, actor.displayName());
	}

	public List<KphResponse> list(UUID storeId, AuthenticatedUser actor) {
		if (!actor.hasMembership(storeId)) throw new KphException("STORE_ACCESS_DENIED", "User không thuộc cửa hàng được yêu cầu");
		String storeCode = storeCode(storeId);
		String storeName = storeName(storeId);
		return repository.listForStore(storeId).stream().map(record -> toResponse(record, photoCount(record.id()), storeCode,
			storeName, displayName(record.createdBy()))).toList();
	}

	@Transactional
	public List<KphResponse> invalidate(UUID storeId, AuthenticatedUser actor, InvalidateKphRequest request) {
		if (!canManage(storeId, actor)) {
			throw new KphException("KPH_MANAGER_REQUIRED", org.springframework.http.HttpStatus.FORBIDDEN,
				"Chỉ cửa hàng trưởng đúng membership mới được vô hiệu hóa phiếu");
		}
		if (request == null || request.recordIds() == null || request.recordIds().isEmpty()) {
			throw new KphException("KPH_RECORDS_REQUIRED", "Cần chọn ít nhất một phiếu KPH");
		}
		String reason = request.reason() == null ? "" : request.reason().trim();
		if (reason.isEmpty()) throw new KphException("KPH_INVALIDATION_REASON_REQUIRED", "Cần nhập lý do vô hiệu hóa phiếu KPH");
		List<UUID> recordIds = new LinkedHashSet<>(request.recordIds()).stream().toList();
		List<KphRepository.KphRecord> current = repository.listForStore(storeId).stream()
			.filter(record -> recordIds.contains(record.id())).toList();
		if (current.size() != recordIds.size()) {
			throw new KphException("KPH_NOT_FOUND", org.springframework.http.HttpStatus.NOT_FOUND,
				"Không tìm thấy một hoặc nhiều phiếu KPH trong cửa hàng");
		}
		if (current.stream().anyMatch(record -> record.lifecycleState() != KphRepository.LifecycleState.SUBMITTED)) {
			throw new KphException("KPH_ALREADY_INVALIDATED", org.springframework.http.HttpStatus.CONFLICT,
				"Một hoặc nhiều phiếu KPH đã được vô hiệu hóa");
		}
		Instant now = Instant.now();
		String metadata = auditMetadata(reason);
		for (KphRepository.KphRecord record : current) {
			if (repository.invalidate(storeId, record.id(), now) != 1) {
				throw new KphException("KPH_INVALIDATION_CONFLICT", org.springframework.http.HttpStatus.CONFLICT,
					"Phiếu KPH vừa thay đổi, vui lòng tải lại danh sách");
			}
			jdbcTemplate.update(
				"INSERT INTO audit_events (id, actor_user_id, action, target_type, target_id, store_id, metadata, occurred_at) "
						+ "VALUES (?, ?, 'KPH_INVALIDATED', 'KPH_RECORD', ?, ?, ?::jsonb, ?)",
				UUID.randomUUID(), actor.id(), record.id(), storeId, metadata, java.sql.Timestamp.from(now));
			jdbcTemplate.update(
				"INSERT INTO kph_status_history (id, kph_record_id, from_state, to_state, changed_by, reason, changed_at) "
						+ "VALUES (?, ?, 'SUBMITTED', 'INVALIDATED', ?, ?, ?)",
				UUID.randomUUID(), record.id(), actor.id(), reason, java.sql.Timestamp.from(now));
		}
		Map<UUID, KphRepository.KphRecord> updated = new HashMap<>();
		repository.listForStore(storeId).stream().filter(record -> recordIds.contains(record.id()))
			.forEach(record -> updated.put(record.id(), record));
		return recordIds.stream().map(updated::get)
			.map(record -> toResponse(record, photoCount(record.id()), storeCode(storeId), storeName(storeId),
				displayName(record.createdBy())))
			.toList();
	}

	public PhotoResource photo(UUID storeId, UUID recordId, int ordinal, AuthenticatedUser actor) {
		if (!actor.hasMembership(storeId)) throw new KphException("STORE_ACCESS_DENIED", "User không thuộc cửa hàng được yêu cầu");
		try {
			String key = jdbcTemplate.queryForObject(
				"SELECT stamped_storage_key FROM kph_photos WHERE kph_record_id = ? AND ordinal = ? AND EXISTS "
						+ "(SELECT 1 FROM kph_records WHERE id = kph_record_id AND store_id = ?)",
				String.class, recordId, ordinal, storeId);
			return new PhotoResource(photoStorage.read(key), "image/jpeg");
		} catch (org.springframework.dao.EmptyResultDataAccessException exception) {
			throw new KphException("PHOTO_NOT_FOUND", org.springframework.http.HttpStatus.NOT_FOUND, "Không tìm thấy ảnh KPH");
		}
	}

	private CatalogSnapshot resolveCatalog(String barcode, CreateKphRequest request) {
		if (barcode == null || barcode.isBlank()) return new CatalogSnapshot(KphRepository.CatalogLookupStatus.MANUAL,
			null, null, request.manualSkuCode(), request.manualProductName(), null, request.manualSupplierName());
		CatalogLookupResponse response = catalogLookupService.lookup(barcode.trim());
		if (!"found".equals(response.status())) return new CatalogSnapshot(KphRepository.CatalogLookupStatus.NOT_FOUND,
			null, null, request.manualSkuCode(), request.manualProductName(), null, request.manualSupplierName());
		try {
			return jdbcTemplate.queryForObject(
				"SELECT p.id, p.catalog_version_id, p.sku_code, p.product_name, s.supplier_code, s.supplier_name "
						+ "FROM product_barcodes pb JOIN products p ON p.id = pb.product_id "
						+ "AND p.catalog_version_id = pb.catalog_version_id JOIN product_suppliers ps ON ps.product_id = p.id "
						+ "AND ps.catalog_version_id = p.catalog_version_id AND ps.is_primary "
						+ "JOIN suppliers s ON s.id = ps.supplier_id AND s.catalog_version_id = p.catalog_version_id "
						+ "JOIN catalog_versions cv ON cv.id = p.catalog_version_id "
						+ "WHERE cv.is_current AND pb.active AND pb.barcode = ?",
				(resultSet, rowNumber) -> new CatalogSnapshot(KphRepository.CatalogLookupStatus.FOUND,
					resultSet.getObject("id", UUID.class), resultSet.getObject("catalog_version_id", UUID.class),
					resultSet.getString("sku_code"), resultSet.getString("product_name"), resultSet.getString("supplier_code"),
					resultSet.getString("supplier_name")), barcode);
		} catch (org.springframework.dao.EmptyResultDataAccessException exception) {
			return new CatalogSnapshot(KphRepository.CatalogLookupStatus.NOT_FOUND, null, null, null, null, null, null);
		}
	}

	private void validate(CreateKphRequest request, List<MultipartFile> photos) {
		if (request == null || request.type() == null || request.detectedDate() == null || request.quantity() == null
			|| request.unit() == null || request.condition() == null || request.resolution() == null) {
			throw new KphException("KPH_REQUIRED_FIELDS", "Thiếu trường bắt buộc của phiếu KPH");
		}
		if (request.quantity().signum() <= 0 || (request.unit() == KphRepository.KphUnit.EA
			&& request.quantity().stripTrailingZeros().scale() > 0)) {
			throw new KphException("KPH_INVALID_QUANTITY", "Số lượng phải lớn hơn 0; EA phải là số nguyên");
		}
		var type = vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.KphType.valueOf(request.type().name());
		if (!fieldPolicy.conditions(type).contains(request.condition())) {
			throw new KphException("KPH_INVALID_CONDITION", "Tình trạng không hợp lệ với loại phiếu");
		}
		if (!fieldPolicy.resolutions(type).contains(request.resolution())) {
			throw new KphException("KPH_INVALID_RESOLUTION", "Biện pháp không hợp lệ với loại phiếu");
		}
		if (photos == null || photos.isEmpty() || photos.size() > 3) {
			throw new KphException("KPH_PHOTO_COUNT", "Phiếu KPH cần từ 1 đến 3 ảnh");
		}
		if (request.photoLastModified() != null && !request.photoLastModified().isEmpty()
			&& request.photoLastModified().size() != photos.size()) {
			throw new KphException("KPH_PHOTO_METADATA_INVALID", "Metadata thời gian ảnh không khớp số lượng ảnh");
		}
		if ((request.barcode() == null || request.barcode().isBlank())
			&& (request.manualProductName() == null || request.manualProductName().isBlank())) {
			throw new KphException("KPH_PRODUCT_REQUIRED", "Cần barcode hoặc tên hàng hóa");
		}
	}

	private boolean canManage(UUID storeId, AuthenticatedUser actor) {
		return actor != null && actor.memberships().stream()
			.anyMatch(membership -> membership.storeId().equals(storeId) && membership.role() == Role.STORE_MANAGER);
	}

	private String auditMetadata(String reason) {
		try {
			return objectMapper.writeValueAsString(Map.of("reason", reason, "from", "SUBMITTED", "to", "INVALIDATED"));
		} catch (tools.jackson.core.JacksonException exception) {
			throw new KphException("KPH_AUDIT_FAILED", org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
				"Không thể ghi audit phiếu KPH", exception);
		}
	}

	private vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition condition(CreateKphRequest request) {
		return request.condition();
	}

	private vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution resolution(CreateKphRequest request) {
		return request.resolution();
	}

	private String storeCode(UUID storeId) { return jdbcTemplate.queryForObject("SELECT store_code FROM stores WHERE id = ?", String.class, storeId); }

	private String storeName(UUID storeId) { return jdbcTemplate.queryForObject("SELECT store_name FROM stores WHERE id = ?", String.class, storeId); }

	private String displayName(UUID userId) { return jdbcTemplate.queryForObject("SELECT display_name FROM app_users WHERE id = ?", String.class, userId); }

	private int photoCount(UUID recordId) { return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kph_photos WHERE kph_record_id = ?", Integer.class, recordId); }

	private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

	private Instant photoLastModified(CreateKphRequest request, int index) {
		return request.photoLastModified() == null || request.photoLastModified().isEmpty() ? null : request.photoLastModified().get(index);
	}

	private KphResponse toResponse(KphRepository.KphRecord record, int photoCount, String storeCode, String storeName,
		String actorName) {
		return new KphResponse(record.id(), record.type(), record.detectedDate(), record.quantity(), record.unit(),
			record.conditionCode(), record.conditionDetail(), record.resolutionCode(), record.resolutionDetail(),
			record.scannedBarcode(), record.catalogLookupStatus(), record.snapshotSkuCode(), record.snapshotProductName(),
			record.snapshotSupplierCode(), record.snapshotSupplierName(), record.note(), record.lifecycleState(), storeCode,
			storeName, actorName, photoCount, record.createdAt());
	}

	public record CreateKphRequest(KphRepository.KphType type, LocalDate detectedDate, BigDecimal quantity,
		KphRepository.KphUnit unit, vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Condition condition,
		String conditionDetail, vn.coopfood.kph.platform.domain.kph.KphFieldPolicy.Resolution resolution,
		String resolutionDetail, String barcode, String manualSkuCode, String manualProductName, String manualSupplierName,
		String note, List<Instant> photoLastModified) {
	}

	public record InvalidateKphRequest(List<UUID> recordIds, String reason) {
	}

	public record KphResponse(UUID id, KphRepository.KphType type, LocalDate detectedDate, BigDecimal quantity,
		KphRepository.KphUnit unit, String condition, String conditionDetail, String resolution, String resolutionDetail,
		String barcode, KphRepository.CatalogLookupStatus catalogLookupStatus, String snapshotSkuCode,
		String snapshotProductName, String snapshotSupplierCode, String snapshotSupplierName, String note,
		KphRepository.LifecycleState lifecycleState, String storeCode, String storeName, String actorName, int photoCount,
		Instant createdAt) {
	}

	public record PhotoResource(byte[] bytes, String contentType) {
	}

	private record CatalogSnapshot(KphRepository.CatalogLookupStatus status, UUID productId, UUID catalogVersionId,
		String skuCode, String productName, String supplierCode, String supplierName) {
	}
}
