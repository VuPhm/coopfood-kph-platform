import fs from "node:fs";
import path from "node:path";

const root = process.cwd();
const requiredFiles = [
  "README.md",
  "AGENTS.md",
  "CONTRIBUTING.md",
  "CHANGELOG.md",
  "docs/INDEX.md",
  "docs/CURRENT_STATE.md",
  "docs/NEXT.md",
  "docs/PROJECT_CHARTER.md",
  "docs/LEGACY_MIGRATION.md",
  "docs/INIT_PROMPT.md",
  "docs/ROADMAP.md",
  "docs/EVOLUTION_LOOP.md",
  "docs/ENGINEERING_PRINCIPLES.md",
  "docs/ARCHITECTURE.md",
  "docs/DOMAIN_RULES.md",
  "docs/DATA_MODEL.md",
  "docs/IMPORT_CONTRACT.md",
  "docs/SECURITY.md",
  "docs/TEST_STRATEGY.md",
  "docs/OPERATIONS.md",
  "docs/RELEASE_PROCESS.md",
  "docs/HANDOVER.md",
  "docs/adr/README.md",
];

const errors = [];
for (const relativePath of requiredFiles) {
  if (!fs.existsSync(path.join(root, relativePath))) {
    errors.push(`Thiếu file bắt buộc: ${relativePath}`);
  }
}

function markdownFiles(directory) {
  return fs.readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(directory, entry.name);
    if ([".git", "node_modules", "dist", "build", "target"].includes(entry.name)) return [];
    if (entry.isDirectory()) return markdownFiles(fullPath);
    return entry.isFile() && entry.name.endsWith(".md") ? [fullPath] : [];
  });
}

const linkPattern = /\[[^\]]*\]\(([^)]+)\)/g;
for (const file of markdownFiles(root)) {
  const content = fs.readFileSync(file, "utf8");
  let match;
  while ((match = linkPattern.exec(content)) !== null) {
    const target = match[1].trim().replace(/^<|>$/g, "");
    if (!target || target.startsWith("#") || /^(https?:|mailto:)/i.test(target)) continue;
    if (/^(file:|\/Users\/|[A-Za-z]:\\)/i.test(target)) {
      errors.push(`${path.relative(root, file)} có link máy cục bộ: ${target}`);
      continue;
    }
    const withoutAnchor = decodeURIComponent(target.split("#")[0]);
    const resolved = path.resolve(path.dirname(file), withoutAnchor);
    if (!resolved.startsWith(`${root}${path.sep}`) && resolved !== root) {
      errors.push(`${path.relative(root, file)} có link vượt repository: ${target}`);
    } else if (!fs.existsSync(resolved)) {
      errors.push(`${path.relative(root, file)} có link hỏng: ${target}`);
    }
  }
}

const nextPath = path.join(root, "docs/NEXT.md");
if (fs.existsSync(nextPath)) {
  const milestones = fs.readFileSync(nextPath, "utf8").match(/^## Milestone\b/gm) ?? [];
  if (milestones.length !== 1) {
    errors.push(`docs/NEXT.md phải có đúng một milestone, hiện có ${milestones.length}`);
  }
}

const currentStatePath = path.join(root, "docs/CURRENT_STATE.md");
if (fs.existsSync(currentStatePath)) {
  const currentState = fs.readFileSync(currentStatePath, "utf8");
  if (!/^Cập nhật: \d{4}-\d{2}-\d{2}$/m.test(currentState)) {
    errors.push("docs/CURRENT_STATE.md thiếu ngày cập nhật YYYY-MM-DD");
  }
}

if (errors.length > 0) {
  console.error("Kiểm tra tài liệu thất bại:\n");
  for (const error of errors) console.error(`- ${error}`);
  process.exit(1);
}

console.log(`Tài liệu hợp lệ: ${markdownFiles(root).length} file Markdown, 1 milestone đang hoạt động.`);
