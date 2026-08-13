export type KphPresentationType = "TPCN" | "TPTS";

export const KPH_TYPE_PRESENTATION: Record<KphPresentationType, { label: string; shortLabel: string }> = {
  TPCN: { label: "Thực phẩm khô & khác", shortLabel: "Khô & khác" },
  TPTS: { label: "Thực phẩm tươi sống", shortLabel: "Tươi sống" }
};

/** UI-only label. The wire/database enum remains TPCN for compatibility. */
export function kphTypeLabel(type: KphPresentationType): string {
  return KPH_TYPE_PRESENTATION[type].label;
}

export function kphTypeShortLabel(type: KphPresentationType): string {
  return KPH_TYPE_PRESENTATION[type].shortLabel;
}

/** Formats the business day without relying on the device timezone. */
export function businessDateDisplay(now: Date = new Date()): string {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Ho_Chi_Minh",
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  }).formatToParts(now);
  const value = (kind: Intl.DateTimeFormatPartTypes) => parts.find((part) => part.type === kind)?.value ?? "";
  return `${value("day")}/${value("month")}/${value("year")}`;
}

/**
 * Uses a fixed Vietnam business day only for synthetic screenshot/demo evidence.
 * Invalid values intentionally fall back to the live business clock.
 */
export function businessDateDisplayForDemo(configuredDate: string | undefined, now: Date = new Date()): string {
  if (!configuredDate || !/^\d{4}-\d{2}-\d{2}$/.test(configuredDate)) return businessDateDisplay(now);
  const [year, month, day] = configuredDate.split("-").map(Number);
  // 05:00 UTC is noon in Asia/Ho_Chi_Minh and keeps the intended local date
  // away from a day boundary while still allowing strict UTC component checks.
  const fixedClock = new Date(Date.UTC(year, month - 1, day, 5));
  if (fixedClock.getTime() !== fixedClock.getTime()
    || fixedClock.getUTCFullYear() !== year
    || fixedClock.getUTCMonth() !== month - 1
    || fixedClock.getUTCDate() !== day) return businessDateDisplay(now);
  return businessDateDisplay(fixedClock);
}

export function parseDisplayDate(value: string): string | null {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value.trim());
  if (!match) return null;
  const [day, month, year] = match.slice(1).map(Number);
  const date = new Date(Date.UTC(year, month - 1, day));
  return date.getUTCFullYear() === year && date.getUTCMonth() === month - 1 && date.getUTCDate() === day
    ? `${match[3]}-${match[2]}-${match[1]}`
    : null;
}

export function formatApiDate(value: string): string {
  const [year, month, day] = value.split("-");
  return `${day}/${month}/${year}`;
}
