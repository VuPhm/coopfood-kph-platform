package vn.coopfood.kph.platform.kph;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Local private adapter used by the demo; the record stores keys, never public URLs or bytes. */
@Service
public class PrivatePhotoStorage {

	private static final int MAX_WIDTH = 1280;
	private static final int MAX_HEIGHT = 720;
	private static final int TARGET_JPEG_BYTES = 550 * 1024;
	private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter STAMP_TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(BUSINESS_ZONE);
	private static final DateTimeFormatter STAMP_DATE = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
		.withZone(BUSINESS_ZONE);
	private static final DateTimeFormatter EXIF_DATE = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss");
	private static final Pattern METADATA_DATE = Pattern.compile(
		"(?is)(?:DateTimeOriginal|DateTimeDigitized|DateTime)\\s*(?:=|>|:)\\s*[\\\"']?([0-9]{4}(?::|-)[0-9]{2}(?::|-)[0-9]{2}[ T][0-9:.+-]+Z?)");
	private final Path root;
	private final Clock clock;

	@Autowired
	public PrivatePhotoStorage(@Value("${kph.media-root:.local/kph-media}") String mediaRoot) {
		this(mediaRoot, Clock.systemUTC());
	}

	PrivatePhotoStorage(String mediaRoot, Clock clock) {
		this.root = Path.of(mediaRoot).toAbsolutePath().normalize();
		this.clock = clock;
	}

	public StoredPhoto store(UUID recordId, int ordinal, MultipartFile file, String storeCode, String storeName,
		Instant lastModified) {
		if (file == null || file.isEmpty()) throw new KphException("PHOTO_REQUIRED", "Ảnh minh chứng không được trống");
		Path originalPath = null;
		boolean originalWritten = false;
		try {
			byte[] original = file.getBytes();
			BufferedImage source = readSupportedImage(original, file.getContentType());
			Instant capturedAt = evidenceTimestamp(original, lastModified);
			BufferedImage resized = resize(source);
			byte[] stamped = jpeg(stamp(resized, storeCode, storeName, capturedAt));
			String prefix = recordId + "/" + ordinal;
			Path recordDirectory = root.resolve(recordId.toString()).normalize();
			if (!recordDirectory.startsWith(root)) throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
			Files.createDirectories(recordDirectory);
			Path realRoot = root.toRealPath();
			Path realRecordDirectory = recordDirectory.toRealPath();
			if (!realRecordDirectory.startsWith(realRoot)) {
				throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
			}
			originalPath = realRecordDirectory.resolve(ordinal + ".original");
			Path stampedPath = realRecordDirectory.resolve(ordinal + ".jpg");
			Files.write(originalPath, original, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			originalWritten = true;
			Files.write(stampedPath, stamped, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			return new StoredPhoto(prefix + ".original", prefix + ".jpg", original.length, stamped.length,
				digest(original), digest(stamped), capturedAt);
		} catch (IOException exception) {
			if (originalWritten) cleanupAfterFailedWrite(originalPath, exception);
			throw new KphException("PHOTO_PROCESSING_FAILED", "Không thể xử lý ảnh minh chứng", exception);
		}
	}

	private void cleanupAfterFailedWrite(Path original, IOException failure) {
		try {
			Files.deleteIfExists(original);
		} catch (IOException ignored) {
			failure.addSuppressed(ignored);
		}
	}

	Instant evidenceTimestamp(byte[] original, Instant lastModified) {
		Instant exif = exifTimestamp(original);
		Instant metadataText = exif == null ? metadataTextTimestamp(original) : null;
		return exif != null ? exif : metadataText != null ? metadataText : lastModified != null ? lastModified : clock.instant();
	}

	public byte[] read(String storageKey) {
		if (storageKey == null || storageKey.isBlank()) {
			throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
		}
		try {
			Path requested = root.resolve(storageKey).normalize();
			if (!requested.startsWith(root)) throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
			Path realRoot = root.toRealPath();
			Path realRequested = requested.toRealPath();
			if (!realRequested.startsWith(realRoot)) throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
			return Files.readAllBytes(realRequested);
		} catch (IOException exception) {
			throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH", exception);
		}
	}

	private BufferedImage readSupportedImage(byte[] bytes, String contentType) throws IOException {
		if (contentType != null && !contentType.equals("image/jpeg") && !contentType.equals("image/png")) {
			throw new KphException("PHOTO_TYPE_UNSUPPORTED", "Chỉ nhận ảnh JPEG hoặc PNG");
		}
		if (!isJpeg(bytes) && !isPng(bytes)) {
			throw new KphException("PHOTO_TYPE_UNSUPPORTED", "Chỉ nhận ảnh JPEG hoặc PNG");
		}
		try (InputStream input = new ByteArrayInputStream(bytes)) {
			BufferedImage image = ImageIO.read(input);
			if (image == null) throw new KphException("PHOTO_INVALID", "File không phải ảnh JPEG/PNG hợp lệ");
			return image;
		}
	}

	private boolean isJpeg(byte[] bytes) {
		return bytes.length >= 2 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8;
	}

	private boolean isPng(byte[] bytes) {
		return bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e
			&& bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a;
	}

	private BufferedImage resize(BufferedImage source) {
		double scale = Math.min(1d, Math.min((double) MAX_WIDTH / source.getWidth(), (double) MAX_HEIGHT / source.getHeight()));
		int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
		int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
		BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = target.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		graphics.drawImage(source, 0, 0, width, height, Color.WHITE, null);
		graphics.dispose();
		return target;
	}

	private BufferedImage stamp(BufferedImage image, String storeCode, String storeName, Instant capturedAt) {
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		int fontSize = Math.max(12, Math.min(22, Math.min(image.getWidth(), image.getHeight()) / 28));
		graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
		String dateLine = STAMP_TIME.format(capturedAt) + " · " + STAMP_DATE.format(capturedAt);
		String storeLine = ellipsize(graphics, storeCode + " - " + storeName, Math.max(1, image.getWidth() - 28));
		int padding = Math.max(6, fontSize / 2);
		int lineHeight = graphics.getFontMetrics().getHeight();
		int boxWidth = Math.min(image.getWidth() - 16, Math.max(graphics.getFontMetrics().stringWidth(dateLine),
			graphics.getFontMetrics().stringWidth(storeLine)) + padding * 2);
		int boxHeight = lineHeight * 2 + padding * 2;
		int boxY = Math.max(6, image.getHeight() - boxHeight - 8);
		graphics.setComposite(AlphaComposite.SrcOver.derive(.72f));
		graphics.setColor(Color.BLACK);
		graphics.fillRoundRect(8, boxY, Math.max(1, boxWidth), Math.min(image.getHeight() - boxY - 4, boxHeight), 10, 10);
		graphics.setComposite(AlphaComposite.SrcOver);
		graphics.setColor(Color.WHITE);
		graphics.drawString(dateLine, 8 + padding, boxY + padding + graphics.getFontMetrics().getAscent());
		graphics.drawString(storeLine, 8 + padding, boxY + padding + lineHeight + graphics.getFontMetrics().getAscent());
		graphics.dispose();
		return image;
	}

	private byte[] jpeg(BufferedImage image) throws IOException {
		BufferedImage candidate = image;
		byte[] encoded = new byte[0];
		for (int resizePass = 0; resizePass < 8; resizePass++) {
			for (float quality = .92f; quality >= .42f; quality -= .10f) {
				encoded = writeJpeg(candidate, quality);
				if (encoded.length <= TARGET_JPEG_BYTES) return encoded;
			}
			if (candidate.getWidth() == 1 && candidate.getHeight() == 1) break;
			candidate = shrink(candidate, .85d);
		}
		return encoded;
	}

	private byte[] writeJpeg(BufferedImage image, float quality) throws IOException {
		Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
		if (!writers.hasNext()) throw new IOException("JPEG encoder unavailable");
		ImageWriter writer = writers.next();
		try (ByteArrayOutputStream output = new ByteArrayOutputStream(); ImageOutputStream stream = ImageIO.createImageOutputStream(output)) {
			writer.setOutput(stream);
			ImageWriteParam parameters = writer.getDefaultWriteParam();
			parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			parameters.setCompressionQuality(quality);
			writer.write(null, new javax.imageio.IIOImage(image, null, null), parameters);
			return output.toByteArray();
		} finally {
			writer.dispose();
		}
	}

	private BufferedImage shrink(BufferedImage source, double factor) {
		int width = Math.max(1, (int) Math.floor(source.getWidth() * factor));
		int height = Math.max(1, (int) Math.floor(source.getHeight() * factor));
		BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = target.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		graphics.drawImage(source, 0, 0, width, height, null);
		graphics.dispose();
		return target;
	}

	private String ellipsize(Graphics2D graphics, String value, int maximumWidth) {
		if (graphics.getFontMetrics().stringWidth(value) <= maximumWidth) return value;
		String suffix = "…";
		int end = value.length();
		while (end > 0 && graphics.getFontMetrics().stringWidth(value.substring(0, end) + suffix) > maximumWidth) end--;
		return end == 0 ? suffix : value.substring(0, end) + suffix;
	}

	private Instant exifTimestamp(byte[] bytes) {
		if (bytes.length < 4 || (bytes[0] & 0xff) != 0xff || (bytes[1] & 0xff) != 0xd8) return null;
		int index = 2;
		while (index + 4 <= bytes.length && (bytes[index] & 0xff) == 0xff) {
			while (index < bytes.length && (bytes[index] & 0xff) == 0xff) index++;
			if (index >= bytes.length) return null;
			int marker = bytes[index++] & 0xff;
			if (marker == 0xd9 || marker == 0xda || index + 2 > bytes.length) return null;
			int length = unsignedShort(bytes, index, false);
			if (length < 2 || index + length > bytes.length) return null;
			if (marker == 0xe1 && length >= 8 && matches(bytes, index + 2, "Exif\0\0")) {
				return parseExif(bytes, index + 8, length - 8);
			}
			index += length;
		}
		return null;
	}

	private Instant parseExif(byte[] bytes, int tiffStart, int length) {
		if (length < 8 || tiffStart + length > bytes.length) return null;
		boolean littleEndian;
		if (bytes[tiffStart] == 'I' && bytes[tiffStart + 1] == 'I') littleEndian = true;
		else if (bytes[tiffStart] == 'M' && bytes[tiffStart + 1] == 'M') littleEndian = false;
		else return null;
		if (unsignedShort(bytes, tiffStart + 2, littleEndian) != 42) return null;
		int ifdOffset = unsignedInt(bytes, tiffStart + 4, littleEndian);
		int exifIfdOffset = offsetForTag(bytes, tiffStart, length, ifdOffset, littleEndian, 0x8769);
		for (int tag : new int[] {0x9003, 0x9004, 0x0132}) {
			Instant timestamp = timestampForTag(bytes, tiffStart, length, ifdOffset, littleEndian, tag);
			if (timestamp == null && exifIfdOffset >= 0) {
				timestamp = timestampForTag(bytes, tiffStart, length, exifIfdOffset, littleEndian, tag);
			}
			if (timestamp != null) return timestamp;
		}
		return null;
	}

	private Instant timestampForTag(byte[] bytes, int start, int length, int ifdOffset, boolean littleEndian, int tag) {
		String candidate = valueForTag(bytes, start, length, ifdOffset, littleEndian, tag);
		return candidate == null ? null : parseExifDate(candidate);
	}

	private int offsetForTag(byte[] bytes, int start, int length, int ifdOffset, boolean littleEndian, int wantedTag) {
		int entry = findTag(bytes, start, length, ifdOffset, littleEndian, wantedTag);
		return entry < 0 ? -1 : unsignedInt(bytes, entry + 8, littleEndian);
	}

	private String valueForTag(byte[] bytes, int start, int length, int ifdOffset, boolean littleEndian, int wantedTag) {
		int entry = findTag(bytes, start, length, ifdOffset, littleEndian, wantedTag);
		if (entry < 0 || unsignedShort(bytes, entry + 2, littleEndian) != 2) return null;
		int count = unsignedInt(bytes, entry + 4, littleEndian);
		int valueStart = count <= 4 ? entry + 8 : start + unsignedInt(bytes, entry + 8, littleEndian);
		if (count <= 0 || valueStart < start || valueStart + count > start + length) return null;
		String value = new String(bytes, valueStart, count, StandardCharsets.US_ASCII).replace("\0", "").trim();
		return value.isBlank() ? null : value;
	}

	private int findTag(byte[] bytes, int start, int length, int ifdOffset, boolean littleEndian, int wantedTag) {
		int ifd = start + ifdOffset;
		if (ifdOffset < 0 || ifd + 2 > start + length) return -1;
		int entries = unsignedShort(bytes, ifd, littleEndian);
		if (ifd + 2 + entries * 12L > start + length) return -1;
		for (int index = ifd + 2; index < ifd + 2 + entries * 12; index += 12) {
			if (unsignedShort(bytes, index, littleEndian) == wantedTag) return index;
		}
		return -1;
	}

	private Instant parseExifDate(String value) {
		try {
			return LocalDateTime.parse(value, EXIF_DATE).atZone(BUSINESS_ZONE).toInstant();
		} catch (DateTimeParseException exception) {
			return null;
		}
	}

	private Instant metadataTextTimestamp(byte[] bytes) {
		Matcher matcher = METADATA_DATE.matcher(new String(bytes, StandardCharsets.ISO_8859_1));
		while (matcher.find()) {
			String value = matcher.group(1);
			try {
				return Instant.parse(value);
			} catch (DateTimeParseException ignored) {
				Instant parsed = parseExifDate(value);
				if (parsed != null) return parsed;
			}
		}
		return null;
	}

	private boolean matches(byte[] bytes, int start, String expected) {
		byte[] expectedBytes = expected.getBytes(StandardCharsets.US_ASCII);
		if (start < 0 || start + expectedBytes.length > bytes.length) return false;
		for (int index = 0; index < expectedBytes.length; index++) if (bytes[start + index] != expectedBytes[index]) return false;
		return true;
	}

	private int unsignedShort(byte[] bytes, int index, boolean littleEndian) {
		if (littleEndian) return (bytes[index] & 0xff) | ((bytes[index + 1] & 0xff) << 8);
		return ((bytes[index] & 0xff) << 8) | (bytes[index + 1] & 0xff);
	}

	private int unsignedInt(byte[] bytes, int index, boolean littleEndian) {
		if (littleEndian) return (bytes[index] & 0xff) | ((bytes[index + 1] & 0xff) << 8)
			| ((bytes[index + 2] & 0xff) << 16) | ((bytes[index + 3] & 0xff) << 24);
		return ((bytes[index] & 0xff) << 24) | ((bytes[index + 1] & 0xff) << 16)
			| ((bytes[index + 2] & 0xff) << 8) | (bytes[index + 3] & 0xff);
	}

	private String digest(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required", exception);
		}
	}

	public record StoredPhoto(String originalStorageKey, String stampedStorageKey, long originalSizeBytes,
		long stampedSizeBytes, String originalSha256, String stampedSha256, Instant capturedAt) {
	}
}
