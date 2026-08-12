package vn.coopfood.kph.platform.domain.date;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Pure business-date calculation; no timezone or timestamp conversion is allowed here. */
public final class BusinessDateCalculator {

	public DateResult calculate(LocalDate manufacturedDate, LocalDate expiryDate) {
		if (manufacturedDate == null || expiryDate == null || !expiryDate.isAfter(manufacturedDate)) {
			throw new InvalidBusinessDateException("HSD phải sau NSX");
		}
		long shelfLife = ChronoUnit.DAYS.between(manufacturedDate, expiryDate) + 1;
		long round20 = Math.round(shelfLife * 0.20d);
		long round40 = Math.round(shelfLife * 0.40d);
		LocalDate returnDate = shelfLife < 10 ? expiryDate : expiryDate.minusDays(round20);
		long warningWindowDays = shelfLife < 10 ? 0 : round40 - round20;
		return new DateResult(manufacturedDate, expiryDate, shelfLife, round20, round40, returnDate,
			warningWindowDays);
	}

	public enum Status {
		SAFE,
		WARNING,
		DANGER,
		EXPIRED
	}

	public record DateResult(LocalDate manufacturedDate, LocalDate expiryDate, long shelfLife, long round20,
		long round40, LocalDate returnDate, long warningWindowDays) {

		public Status statusAt(LocalDate today) {
			if (today == null) throw new IllegalArgumentException("today is required");
			if (today.isAfter(expiryDate)) return Status.EXPIRED;
			if (!today.isBefore(returnDate)) return Status.DANGER;
			if (warningWindowDays > 0 && ChronoUnit.DAYS.between(today, returnDate) <= warningWindowDays) {
				return Status.WARNING;
			}
			return Status.SAFE;
		}
	}

	public static final class InvalidBusinessDateException extends IllegalArgumentException {
		public InvalidBusinessDateException(String message) {
			super(message);
		}
	}
}
