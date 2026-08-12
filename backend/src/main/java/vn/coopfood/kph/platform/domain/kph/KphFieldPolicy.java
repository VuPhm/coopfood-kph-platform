package vn.coopfood.kph.platform.domain.kph;

import java.util.List;

/** Shared pure policy for the two KPH form types; it does not persist a record. */
public final class KphFieldPolicy {

	public enum KphType { TPCN, TPTS }

	public enum Condition {
		NEAR_EXPIRY("Cận date"),
		EXPIRED("Hết HSD"),
		DAMAGED("Hư hỏng"),
		OTHER("Khác");

		private final String label;

		Condition(String label) { this.label = label; }

		public String label() { return label; }
	}

	public enum Resolution {
		CANCEL("HỦY"),
		EXCHANGE("ĐỔI"),
		RETURN("XUẤT TRẢ"),
		OTHER("KHÁC");

		private final String label;

		Resolution(String label) { this.label = label; }

		public String label() { return label; }
	}

	public List<Condition> conditions(KphType type) {
		return type == KphType.TPCN
			? List.of(Condition.NEAR_EXPIRY, Condition.EXPIRED, Condition.OTHER)
			: List.of(Condition.DAMAGED, Condition.NEAR_EXPIRY, Condition.EXPIRED, Condition.OTHER);
	}

	public List<Resolution> resolutions(KphType type) {
		return type == KphType.TPCN
			? List.of(Resolution.CANCEL, Resolution.EXCHANGE, Resolution.RETURN, Resolution.OTHER)
			: List.of(Resolution.CANCEL, Resolution.OTHER);
	}

	public Condition defaultCondition(KphType type) {
		return type == KphType.TPCN ? Condition.NEAR_EXPIRY : Condition.DAMAGED;
	}

	public Resolution defaultResolution() {
		return Resolution.CANCEL;
	}

	public String normalizeConditionDetail(Condition condition, String detail) {
		return condition == Condition.OTHER && (detail == null || detail.isBlank()) ? Condition.OTHER.label() : detail;
	}

	public String normalizeResolutionDetail(Resolution resolution, String detail) {
		return resolution == Resolution.OTHER && (detail == null || detail.isBlank()) ? Resolution.OTHER.label() : detail;
	}
}
