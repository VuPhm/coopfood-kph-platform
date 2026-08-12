package vn.coopfood.kph.platform.catalog.imports;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CatalogImportPreviewService {

	private final JdbcTemplate jdbcTemplate;
	private final ObjectMapper objectMapper;
	private final CatalogImportParser parser;
	private final CatalogImportXlsxParser xlsxParser;
	private final long maxFileSizeBytes;
	private final int maxRows;

	public CatalogImportPreviewService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper,
			CatalogImportXlsxParser xlsxParser,
			@Value("${kph.catalog.import.max-file-size-bytes:10485760}") long maxFileSizeBytes,
			@Value("${kph.catalog.import.max-rows:10000}") int maxRows) {
		this.jdbcTemplate = jdbcTemplate;
		this.objectMapper = objectMapper;
		this.parser = new CatalogImportParser();
		this.xlsxParser = xlsxParser;
		this.maxFileSizeBytes = maxFileSizeBytes;
		this.maxRows = maxRows;
	}

	@Transactional
	public CatalogImportPreview preview(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new CatalogImportPreviewException("File import rỗng");
		}
		if (file.getSize() > maxFileSizeBytes) {
			throw new CatalogImportPreviewException("FILE_SIZE_LIMIT_EXCEEDED:" + maxFileSizeBytes);
		}
		byte[] content;
		try {
			content = file.getBytes();
		} catch (Exception exception) {
			throw new CatalogImportPreviewException("Không đọc được file import", exception);
		}

		String checksum = checksum(content);
		try {
			UUID existingBatchId = jdbcTemplate.queryForObject(
				"SELECT id FROM catalog_import_batches WHERE checksum_sha256 = ?",
				UUID.class, checksum);
			return readPreview(existingBatchId);
		} catch (EmptyResultDataAccessException ignored) {
			// First upload for this checksum; parse and stage it below.
		}

		CatalogImportParser.ParsedImport parsed = isXlsx(file)
			? xlsxParser.parse(content, maxRows)
			: parser.parse(content, maxRows);
		UUID batchId = UUID.randomUUID();
		Timestamp now = Timestamp.from(Instant.now());
		int errorCount = (int) parsed.rows().stream().filter(CatalogImportParser.ParsedRow::hasErrors).count()
				+ (parsed.hasErrors() && parsed.rows().isEmpty() ? parsed.batchMessages().size() : 0);
		String status = parsed.hasErrors() ? "REJECTED" : "VALIDATED";
		jdbcTemplate.update(
			"INSERT INTO catalog_import_batches "
					+ "(id, checksum_sha256, original_filename, content_type, file_size_bytes, status, "
					+ "validation_error_count, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
			batchId, checksum, file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename(),
			file.getContentType(), content.length, status, errorCount, now, now);

		for (CatalogImportParser.ParsedRow row : parsed.rows()) {
			jdbcTemplate.update(
				"INSERT INTO catalog_import_rows "
						+ "(batch_id, row_number, raw_payload, normalized_payload, validation_messages, status) "
						+ "VALUES (?, ?, ?::jsonb, ?::jsonb, ?::jsonb, ?)",
				batchId, row.rowNumber(), json(row.rawPayload()), json(row.normalizedPayload()),
				json(row.messages()), row.status());
		}
		return toPreview(batchId, checksum, file.getOriginalFilename(), status,
			parsed.batchMessages(), parsed.rows());
	}

	private CatalogImportPreview readPreview(UUID batchId) {
		BatchRow batch = jdbcTemplate.queryForObject(
			"SELECT checksum_sha256, original_filename, status FROM catalog_import_batches WHERE id = ?",
			(resultSet, rowNumber) -> new BatchRow(resultSet.getString("checksum_sha256"),
				resultSet.getString("original_filename"), resultSet.getString("status")), batchId);
		List<CatalogImportPreview.RowPreview> rows = jdbcTemplate.query(
			"SELECT row_number, status, raw_payload::text, normalized_payload::text, validation_messages::text "
					+ "FROM catalog_import_rows WHERE batch_id = ? ORDER BY row_number",
			(resultSet, rowNumber) -> new CatalogImportPreview.RowPreview(
				resultSet.getInt("row_number"), resultSet.getString("status"),
				readMap(resultSet.getString("raw_payload")),
				readMap(resultSet.getString("normalized_payload")),
				readList(resultSet.getString("validation_messages"))), batchId);
		return summarize(batchId, batch.checksum(), batch.filename(), batch.status(), List.of(), rows);
	}

	private CatalogImportPreview toPreview(UUID batchId, String checksum, String filename, String status,
			List<String> batchMessages, List<CatalogImportParser.ParsedRow> rows) {
		List<CatalogImportPreview.RowPreview> previews = rows.stream()
			.map(row -> new CatalogImportPreview.RowPreview(row.rowNumber(), row.status(), row.rawPayload(),
				row.normalizedPayload(), row.messages()))
			.toList();
		return summarize(batchId, checksum, filename, status, batchMessages, previews);
	}

	private CatalogImportPreview summarize(UUID batchId, String checksum, String filename, String status,
			List<String> batchMessages, List<CatalogImportPreview.RowPreview> rows) {
		int errorCount = (int) rows.stream().filter(row -> "ERROR".equals(row.status())).count();
		int warningCount = (int) rows.stream().filter(row -> "WARNING".equals(row.status())).count();
		if (rows.isEmpty() && !batchMessages.isEmpty() && "REJECTED".equals(status)) {
			errorCount = batchMessages.size();
		}
		return new CatalogImportPreview(batchId, filename, checksum, status, rows.size(), errorCount,
			warningCount, batchMessages, rows);
	}

	private String json(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JacksonException exception) {
			throw new CatalogImportPreviewException("Không serialize được kết quả import", exception);
		}
	}

	private java.util.Map<String, String> readMap(String json) {
		try {
			return objectMapper.readValue(json, objectMapper.getTypeFactory()
				.constructMapType(java.util.LinkedHashMap.class, String.class, String.class));
		} catch (JacksonException exception) {
			throw new CatalogImportPreviewException("Dữ liệu staging không hợp lệ", exception);
		}
	}

	private List<String> readList(String json) {
		try {
			return objectMapper.readValue(json, objectMapper.getTypeFactory()
				.constructCollectionType(List.class, String.class));
		} catch (JacksonException exception) {
			throw new CatalogImportPreviewException("Validation messages không hợp lệ", exception);
		}
	}

	private String checksum(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 không có trong runtime", exception);
		}
	}

	private boolean isXlsx(MultipartFile file) {
		String filename = file.getOriginalFilename();
		return (filename != null && filename.toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx"))
			|| "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet".equalsIgnoreCase(file.getContentType());
	}

	private record BatchRow(String checksum, String filename, String status) {
	}

	public static class CatalogImportPreviewException extends RuntimeException {
		public CatalogImportPreviewException(String message) {
			super(message);
		}

		public CatalogImportPreviewException(String message, Throwable cause) {
			super(message, cause);
		}
	}
}
