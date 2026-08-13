import fs from "node:fs";

const html = fs.readFileSync("apps/store-pwa/index.html", "utf8");
const requiredTestIds = [
  "login-view",
  "kph-workspace",
  "store-context",
  "kph-create-actions",
  "kph-history",
  "kph-type-tabs",
  "kph-select-all",
  "kph-invalidate-action",
  "kph-create-modal-backdrop",
  "kph-create-modal",
  "kph-barcode-lookup",
  "kph-photo-upload",
  "kph-invalidate-modal-backdrop",
  "kph-invalidate-modal",
];

const actualTestIds = [...html.matchAll(/data-testid="([^"]+)"/g)].map((match) => match[1]);
const duplicateTestIds = actualTestIds.filter((testId, index) => actualTestIds.indexOf(testId) !== index);
const missingTestIds = requiredTestIds.filter((testId) => !actualTestIds.includes(testId));

if (duplicateTestIds.length || missingTestIds.length) {
  if (duplicateTestIds.length) console.error(`UI contract duplicate data-testid: ${[...new Set(duplicateTestIds)].join(", ")}`);
  if (missingTestIds.length) console.error(`UI contract missing data-testid: ${missingTestIds.join(", ")}`);
  process.exit(1);
}

console.log(`Store PWA UI contract hợp lệ: ${requiredTestIds.length} handoff selectors.`);
