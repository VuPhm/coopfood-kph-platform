import assert from "node:assert/strict";
import { businessDateDisplay, kphTypeLabel, parseDisplayDate } from "./presentation.ts";

assert.equal(kphTypeLabel("TPCN"), "Thực phẩm khô & khác");
assert.equal(kphTypeLabel("TPTS"), "Thực phẩm tươi sống");
assert.equal(parseDisplayDate("29/02/2024"), "2024-02-29");
assert.equal(parseDisplayDate("29/02/2025"), null);
assert.equal(parseDisplayDate("3/2/2026"), null);
assert.equal(businessDateDisplay(new Date("2026-01-15T18:00:00.000Z")), "16/01/2026");
