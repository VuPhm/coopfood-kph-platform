package vn.coopfood.kph.platform.kph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class PrivatePhotoStorageTests {

	private static final Instant CONTROLLED_CLOCK = Instant.parse("2026-01-04T03:04:05Z");

	@TempDir Path mediaRoot;

	@Test
	void exifDateTimeOriginalWinsOverLastModifiedAndControlledClock() throws Exception {
		PrivatePhotoStorage storage = storage();
		PrivatePhotoStorage.StoredPhoto stored = storage.store(UUID.randomUUID(), 1,
			jpegFile(withExif(jpeg(1600, 900, Color.WHITE), "2026:01:02 10:04:05")), "CF-DEMO-001",
			"Co.op Food Demo 01", Instant.parse("2026-01-03T03:04:05Z"));

		assertEquals(Instant.parse("2026-01-02T03:04:05Z"), stored.capturedAt());
		assertStampedJpeg(storage, stored, 1280, 720);
	}

	@Test
	void exifDateTimeOriginalWinsOverGenericDateTimeAcrossIfds() throws Exception {
		PrivatePhotoStorage storage = storage();
		PrivatePhotoStorage.StoredPhoto stored = storage.store(UUID.randomUUID(), 1,
			jpegFile(withExifAndGenericDateTime(jpeg(600, 400, Color.WHITE), "2026:01:02 10:04:05", "2026:01:03 10:04:05")),
			"CF-DEMO-001", "Co.op Food Demo 01", Instant.parse("2026-01-04T03:04:05Z"));

		assertEquals(Instant.parse("2026-01-02T03:04:05Z"), stored.capturedAt());
	}

	@Test
	void lastModifiedThenControlledClockAreUsedWhenExifIsUnavailable() throws Exception {
		PrivatePhotoStorage storage = storage();
		Instant lastModified = Instant.parse("2026-01-03T03:04:05Z");
		PrivatePhotoStorage.StoredPhoto fromLastModified = storage.store(UUID.randomUUID(), 1,
			jpegFile(jpeg(600, 400, Color.WHITE)), "CF-DEMO-001", "Tên cửa hàng rất dài để kiểm tra ellipsis khi đóng dấu", lastModified);
		PrivatePhotoStorage.StoredPhoto fromClock = storage.store(UUID.randomUUID(), 1,
			jpegFile(jpeg(600, 400, Color.WHITE)), "CF-DEMO-001", "Co.op Food Demo 01", null);

		assertEquals(lastModified, fromLastModified.capturedAt());
		assertEquals(CONTROLLED_CLOCK, fromClock.capturedAt());
		assertStampedJpeg(storage, fromLastModified, 600, 400);
		assertStampedJpeg(storage, fromClock, 600, 400);
	}

	@Test
	void textualMetadataTimestampWinsOverLastModifiedWhenExifIsUnavailable() throws Exception {
		PrivatePhotoStorage storage = storage();
		PrivatePhotoStorage.StoredPhoto stored = storage.store(UUID.randomUUID(), 1,
			jpegFile(withMetadataText(jpeg(600, 400, Color.WHITE), "<exif:DateTimeOriginal>2026-01-02T03:04:05Z")),
			"CF-DEMO-001", "Co.op Food Demo 01", Instant.parse("2026-01-03T03:04:05Z"));

		assertEquals(Instant.parse("2026-01-02T03:04:05Z"), stored.capturedAt());
	}

	@Test
	void readRejectsPathTraversalOutsidePrivateMediaRoot() {
		PrivatePhotoStorage storage = storage();

		KphException exception = assertThrows(KphException.class, () -> storage.read("../outside-secret.txt"));

		assertEquals("PHOTO_NOT_FOUND", exception.code());
	}

	@Test
	void readRejectsSymlinkOutsidePrivateMediaRoot() throws Exception {
		PrivatePhotoStorage storage = storage();
		Path outside = mediaRoot.resolveSibling("outside-secret-" + UUID.randomUUID() + ".txt");
		Path link = mediaRoot.resolve("linked-secret.txt");
		Files.writeString(outside, "secret");
		try {
			Files.createSymbolicLink(link, outside);
			KphException exception = assertThrows(KphException.class, () -> storage.read("linked-secret.txt"));
			assertEquals("PHOTO_NOT_FOUND", exception.code());
		} finally {
			Files.deleteIfExists(link);
			Files.deleteIfExists(outside);
		}
	}

	@Test
	void rejectsImageFormatsOutsideJpegAndPngEvenWhenMimeIsMissing() throws Exception {
		PrivatePhotoStorage storage = storage();
		MockMultipartFile gif = new MockMultipartFile("photos", "evidence.gif", null, gif(2, 2));

		KphException exception = assertThrows(KphException.class,
			() -> storage.store(UUID.randomUUID(), 1, gif, "CF-DEMO-001", "Co.op Food Demo 01", null));

		assertEquals("PHOTO_TYPE_UNSUPPORTED", exception.code());
	}

	@Test
	void failedStampedWriteCleansUpNewOriginalWithoutDeletingExistingFile() throws Exception {
		PrivatePhotoStorage storage = storage();
		UUID recordId = UUID.randomUUID();
		Path recordDirectory = mediaRoot.resolve(recordId.toString());
		Files.createDirectories(recordDirectory);
		Path existingStamped = recordDirectory.resolve("1.jpg");
		Files.write(existingStamped, new byte[] {1, 2, 3});

		KphException exception = assertThrows(KphException.class,
			() -> storage.store(recordId, 1, jpegFile(jpeg(20, 20, Color.WHITE)), "CF-DEMO-001", "Co.op Food Demo 01", null));

		assertEquals("PHOTO_PROCESSING_FAILED", exception.code());
		assertFalse(Files.exists(recordDirectory.resolve("1.original")));
		assertTrue(Files.exists(existingStamped));
	}

	private PrivatePhotoStorage storage() {
		return new PrivatePhotoStorage(mediaRoot.toString(), Clock.fixed(CONTROLLED_CLOCK, ZoneOffset.UTC));
	}

	private void assertStampedJpeg(PrivatePhotoStorage storage, PrivatePhotoStorage.StoredPhoto stored, int width, int height)
		throws IOException {
		byte[] stamped = storage.read(stored.stampedStorageKey());
		assertTrue(stamped.length <= 550 * 1024);
		BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(stamped));
		assertEquals(width, image.getWidth());
		assertEquals(height, image.getHeight());
		Color stampBackground = new Color(image.getRGB(10, image.getHeight() - 10));
		assertTrue(stampBackground.getRed() < 220, "bottom-left stamp card must alter the source image");
	}

	private MockMultipartFile jpegFile(byte[] bytes) {
		return new MockMultipartFile("photos", "evidence.jpg", "image/jpeg", bytes);
	}

	private byte[] jpeg(int width, int height, Color color) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) image.setRGB(x, y, color.getRGB());
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", output);
		return output.toByteArray();
	}

	private byte[] gif(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "gif", output);
		return output.toByteArray();
	}

	private byte[] withExif(byte[] jpeg, String dateTimeOriginal) throws IOException {
		byte[] date = (dateTimeOriginal + "\0").getBytes(StandardCharsets.US_ASCII);
		ByteArrayOutputStream tiff = new ByteArrayOutputStream();
		tiff.write(new byte[] {'M', 'M', 0, 42, 0, 0, 0, 8});
		tiff.write(new byte[] {0, 1, (byte) 0x90, 0x03, 0, 2, 0, 0, 0, 20, 0, 0, 0, 26, 0, 0, 0, 0});
		tiff.write(date);
		byte[] exif = tiff.toByteArray();
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		output.write(jpeg, 0, 2);
		int segmentLength = 2 + 6 + exif.length;
		output.write(0xff);
		output.write(0xe1);
		output.write(segmentLength >>> 8);
		output.write(segmentLength);
		output.write("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
		output.write(exif);
		output.write(jpeg, 2, jpeg.length - 2);
		return output.toByteArray();
	}

	private byte[] withMetadataText(byte[] jpeg, String metadata) throws IOException {
		byte[] text = metadata.getBytes(StandardCharsets.US_ASCII);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		output.write(jpeg, 0, 2);
		int segmentLength = 2 + text.length;
		output.write(0xff);
		output.write(0xe1);
		output.write(segmentLength >>> 8);
		output.write(segmentLength);
		output.write(text);
		output.write(jpeg, 2, jpeg.length - 2);
		return output.toByteArray();
	}

	private byte[] withExifAndGenericDateTime(byte[] jpeg, String original, String generic) throws IOException {
		byte[] originalDate = (original + "\0").getBytes(StandardCharsets.US_ASCII);
		byte[] genericDate = (generic + "\0").getBytes(StandardCharsets.US_ASCII);
		ByteArrayOutputStream tiff = new ByteArrayOutputStream();
		tiff.write(new byte[] {'M', 'M', 0, 42, 0, 0, 0, 8});
		tiff.write(new byte[] {0, 2,
			0x01, 0x32, 0, 2, 0, 0, 0, 20, 0, 0, 0, 38,
			(byte) 0x87, 0x69, 0, 4, 0, 0, 0, 1, 0, 0, 0, 58,
			0, 0, 0, 0});
		tiff.write(genericDate);
		tiff.write(new byte[] {0, 1, (byte) 0x90, 0x03, 0, 2, 0, 0, 0, 20, 0, 0, 0, 76, 0, 0, 0, 0});
		tiff.write(originalDate);
		byte[] exif = tiff.toByteArray();
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		output.write(jpeg, 0, 2);
		int segmentLength = 2 + 6 + exif.length;
		output.write(0xff);
		output.write(0xe1);
		output.write(segmentLength >>> 8);
		output.write(segmentLength);
		output.write("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
		output.write(exif);
		output.write(jpeg, 2, jpeg.length - 2);
		return output.toByteArray();
	}
}
