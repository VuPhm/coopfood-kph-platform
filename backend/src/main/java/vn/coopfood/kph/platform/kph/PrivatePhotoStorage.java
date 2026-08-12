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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Local private adapter used by the demo; the record stores keys, never public URLs or bytes. */
@Service
public class PrivatePhotoStorage {

	private static final int MAX_WIDTH = 1280;
	private static final int MAX_HEIGHT = 720;
	private static final DateTimeFormatter STAMP_FORMAT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")
		.withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
	private final Path root;

	public PrivatePhotoStorage(@Value("${kph.media-root:.local/kph-media}") String mediaRoot) {
		this.root = Path.of(mediaRoot).toAbsolutePath().normalize();
	}

	public StoredPhoto store(UUID recordId, int ordinal, MultipartFile file, String storeCode, String storeName) {
		if (file == null || file.isEmpty()) throw new KphException("PHOTO_REQUIRED", "Ảnh minh chứng không được trống");
		try {
			byte[] original = file.getBytes();
			BufferedImage source = readSupportedImage(original, file.getContentType());
			Instant capturedAt = Instant.now();
			BufferedImage resized = resize(source);
			byte[] stamped = jpeg(stamp(resized, storeCode, storeName, capturedAt));
			String prefix = recordId + "/" + ordinal;
			Path originalPath = root.resolve(prefix + ".original");
			Path stampedPath = root.resolve(prefix + ".jpg");
			Files.createDirectories(originalPath.getParent());
			Files.write(originalPath, original, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			Files.write(stampedPath, stamped, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
			return new StoredPhoto(prefix + ".original", prefix + ".jpg", original.length, stamped.length,
				digest(original), digest(stamped), capturedAt);
		} catch (IOException exception) {
			throw new KphException("PHOTO_PROCESSING_FAILED", "Không thể xử lý ảnh minh chứng", exception);
		}
	}

	public byte[] read(String storageKey) {
		try {
			Path requested = root.resolve(storageKey).normalize();
			if (!requested.startsWith(root)) throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH");
			return Files.readAllBytes(requested);
		} catch (IOException exception) {
			throw new KphException("PHOTO_NOT_FOUND", "Không tìm thấy ảnh KPH", exception);
		}
	}

	private BufferedImage readSupportedImage(byte[] bytes, String contentType) throws IOException {
		if (contentType != null && !contentType.equals("image/jpeg") && !contentType.equals("image/png")) {
			throw new KphException("PHOTO_TYPE_UNSUPPORTED", "Chỉ nhận ảnh JPEG hoặc PNG");
		}
		try (InputStream input = new ByteArrayInputStream(bytes)) {
			BufferedImage image = ImageIO.read(input);
			if (image == null) throw new KphException("PHOTO_INVALID", "File không phải ảnh JPEG/PNG hợp lệ");
			return image;
		}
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
		String label = storeCode + " · " + storeName + " · " + STAMP_FORMAT.format(capturedAt);
		int fontSize = Math.max(12, Math.min(22, image.getWidth() / 42));
		graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
		int baseline = image.getHeight() - 14;
		int boxWidth = graphics.getFontMetrics().stringWidth(label) + 18;
		graphics.setComposite(AlphaComposite.SrcOver.derive(.72f));
		graphics.setColor(Color.BLACK);
		graphics.fillRect(8, baseline - fontSize - 8, Math.min(image.getWidth() - 16, boxWidth), fontSize + 14);
		graphics.setComposite(AlphaComposite.SrcOver);
		graphics.setColor(Color.WHITE);
		graphics.drawString(label, 16, baseline);
		graphics.dispose();
		return image;
	}

	private byte[] jpeg(BufferedImage image) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		if (!ImageIO.write(image, "jpg", output)) throw new IOException("JPEG encoder unavailable");
		return output.toByteArray();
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
