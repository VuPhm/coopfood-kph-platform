package vn.coopfood.kph.platform.domain.media;

import java.time.Instant;

/** Pure fixture-level image contract; actual decoding/stamping belongs to the media module. */
public final class ImageFixturePolicy {

	public ImagePlan plan(ImageInput input) {
		if (input.width() <= 0 || input.height() <= 0) throw new IllegalArgumentException("invalid image dimensions");
		double scale = Math.min(1d, Math.min(1280d / input.width(), 720d / input.height()));
		int width = Math.max(1, (int) Math.round(input.width() * scale));
		int height = Math.max(1, (int) Math.round(input.height() * scale));
		Instant chosenTimestamp = input.exifTimestamp() != null ? input.exifTimestamp()
			: input.lastModified() != null ? input.lastModified() : input.controlledNow();
		return new ImagePlan(width, height, chosenTimestamp, "image/jpeg", false);
	}

	public record ImageInput(int width, int height, Instant exifTimestamp, Instant lastModified,
		Instant controlledNow) {
	}

	public record ImagePlan(int width, int height, Instant timestamp, String outputMime, boolean upscaled) {
	}
}
