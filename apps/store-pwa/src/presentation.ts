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
