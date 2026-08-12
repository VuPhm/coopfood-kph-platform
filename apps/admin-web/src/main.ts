import {
  CatalogApiError,
  createCatalogApiClient,
  type CatalogImportPreview,
  type CatalogImportRowPreview,
  type UserResponse
} from "@coopfood-kph/api-client";
import "./styles.css";

const api = createCatalogApiClient({
  baseUrl: import.meta.env.VITE_API_BASE_URL ?? ""
});

const loginForm = document.querySelector<HTMLFormElement>("#login-form")!;
const usernameInput = document.querySelector<HTMLInputElement>("#username")!;
const passwordInput = document.querySelector<HTMLInputElement>("#password")!;
const loginButton = document.querySelector<HTMLButtonElement>("#login-button")!;
const loginStatus = document.querySelector<HTMLElement>("#login-status")!;
const loginSection = document.querySelector<HTMLElement>("#login-section")!;
const catalogContent = document.querySelector<HTMLElement>("#catalog-content")!;
const sessionBar = document.querySelector<HTMLElement>("#session-bar")!;
const userLabel = document.querySelector<HTMLElement>("#user-label")!;
const logoutButton = document.querySelector<HTMLButtonElement>("#logout-button")!;
const form = document.querySelector<HTMLFormElement>("#import-form")!;
const fileInput = document.querySelector<HTMLInputElement>("#catalog-file")!;
const fileName = document.querySelector<HTMLElement>("#file-name")!;
const previewButton = document.querySelector<HTMLButtonElement>("#preview-button")!;
const uploadStatus = document.querySelector<HTMLElement>("#upload-status")!;
const previewSection = document.querySelector<HTMLElement>("#preview-section")!;
const batchStatus = document.querySelector<HTMLElement>("#batch-status")!;
const batchSummary = document.querySelector<HTMLElement>("#batch-summary")!;
const batchMessages = document.querySelector<HTMLElement>("#batch-messages")!;
const previewRows = document.querySelector<HTMLTableSectionElement>("#preview-rows")!;
const publishSection = document.querySelector<HTMLElement>("#publish-section")!;
const publishButton = document.querySelector<HTMLButtonElement>("#publish-button")!;
const publishStatus = document.querySelector<HTMLElement>("#publish-status")!;

let currentPreview: CatalogImportPreview | null = null;

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setBusy(loginButton, true, "Đang đăng nhập…");
  setStatus(loginStatus, "Đang xác thực phiên làm việc…");
  try {
    const response = await api.login(usernameInput.value, passwordInput.value);
    showAuthenticated(response.user);
    passwordInput.value = "";
    setStatus(loginStatus, "", "");
  } catch (error) {
    setStatus(loginStatus, formatError(error), "error");
  } finally {
    setBusy(loginButton, false, "Đăng nhập");
  }
});

logoutButton.addEventListener("click", async () => {
  setBusy(logoutButton, true, "Đang đăng xuất…");
  try {
    await api.logout();
  } finally {
    showLoggedOut();
    setBusy(logoutButton, false, "Đăng xuất");
  }
});

void restoreSession();

fileInput.addEventListener("change", () => {
  fileName.textContent = fileInput.files?.[0]?.name ?? "Tối đa 10 MiB · 10.000 dòng dữ liệu";
});

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const file = fileInput.files?.[0];
  if (!file) return;

  setBusy(previewButton, true, "Đang preview…");
  setStatus(uploadStatus, "Đang parse và validate file trong staging…");
  publishSection.classList.add("hidden");
  previewSection.classList.add("hidden");
  try {
    currentPreview = await api.previewCatalogImport(file, file.name);
    renderPreview(currentPreview);
    setStatus(uploadStatus, "Preview hoàn tất.", "success");
  } catch (error) {
    currentPreview = null;
    setStatus(uploadStatus, formatError(error), "error");
  } finally {
    setBusy(previewButton, false, "Preview staging");
  }
});

publishButton.addEventListener("click", async () => {
  if (!currentPreview || currentPreview.batchStatus !== "VALIDATED") return;

  setBusy(publishButton, true, "Đang publish…");
  setStatus(publishStatus, "Đang tạo catalog version mới trong transaction…");
  try {
    const publication = await api.publishCatalogImport(currentPreview.batchId);
    setStatus(
      publishStatus,
      `Đã publish version #${publication.versionNumber}. Catalog hiện hành đã được cập nhật.`,
      "success"
    );
  } catch (error) {
    setStatus(publishStatus, formatError(error), "error");
  } finally {
    setBusy(publishButton, false, "Publish catalog");
  }
});

function renderPreview(preview: CatalogImportPreview): void {
  previewSection.classList.remove("hidden");
  publishSection.classList.remove("hidden");
  batchStatus.textContent = preview.batchStatus;
  batchStatus.className = `pill ${preview.batchStatus === "VALIDATED" ? "pill-success" : "pill-error"}`;
  batchSummary.innerHTML = [
    summaryItem("Batch", preview.batchId),
    summaryItem("Checksum", preview.checksumSha256),
    summaryItem("Rows", String(preview.rowCount)),
    summaryItem("Errors", String(preview.errorCount)),
    summaryItem("Warnings", String(preview.warningCount))
  ].join("");

  batchMessages.innerHTML = preview.batchMessages.map((message) => `<p>${escapeHtml(message)}</p>`).join("");
  batchMessages.classList.toggle("hidden", preview.batchMessages.length === 0);
  previewRows.innerHTML = preview.rows.map(renderRow).join("");
  publishButton.disabled = preview.batchStatus !== "VALIDATED";
  publishStatus.textContent = preview.batchStatus === "VALIDATED"
    ? "Batch hợp lệ và sẵn sàng publish."
    : "Batch bị REJECTED; cần sửa file và preview lại trước khi publish.";
  publishStatus.className = `status ${preview.batchStatus === "VALIDATED" ? "success" : "error"}`;
}

async function restoreSession(): Promise<void> {
  try {
    showAuthenticated(await api.getCurrentUser());
  } catch {
    showLoggedOut();
  }
}

function showAuthenticated(user: UserResponse): void {
  loginSection.classList.add("hidden");
  catalogContent.classList.remove("hidden");
  sessionBar.classList.remove("hidden");
  userLabel.textContent = `${user.displayName} · ${user.username}`;
}

function showLoggedOut(): void {
  loginSection.classList.remove("hidden");
  catalogContent.classList.add("hidden");
  sessionBar.classList.add("hidden");
  currentPreview = null;
}

function renderRow(row: CatalogImportRowPreview): string {
  const payload = row.normalizedPayload;
  const statusClass = row.status === "ERROR" ? "row-error" : row.status === "WARNING" ? "row-warning" : "";
  return `<tr class="${statusClass}">
    <td>${row.rowNumber}</td>
    <td><span class="row-status row-status-${row.status.toLowerCase()}">${escapeHtml(row.status)}</span></td>
    <td class="identifier">${escapeHtml(payload.barcode ?? "")}</td>
    <td class="identifier">${escapeHtml(payload.skuCode ?? "")}</td>
    <td>${escapeHtml(payload.productName ?? "")}</td>
    <td>${escapeHtml(payload.supplierCode ?? "")}</td>
    <td>${row.messages.map(escapeHtml).join("<br />")}</td>
  </tr>`;
}

function summaryItem(label: string, value: string): string {
  return `<div><dt>${escapeHtml(label)}</dt><dd title="${escapeHtml(value)}">${escapeHtml(value)}</dd></div>`;
}

function setBusy(button: HTMLButtonElement, busy: boolean, label: string): void {
  button.disabled = busy || (button === publishButton && currentPreview?.batchStatus !== "VALIDATED");
  button.textContent = label;
}

function setStatus(element: HTMLElement, message: string, tone = ""): void {
  element.textContent = message;
  element.className = `status ${tone}`;
}

function formatError(error: unknown): string {
  if (error instanceof CatalogApiError) return `${error.code}: ${error.message}`;
  if (error instanceof Error) return error.message;
  return "Không thể hoàn tất request catalog.";
}

function escapeHtml(value: string): string {
  return value.replace(/[&<>'"]/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    "'": "&#39;",
    '"': "&quot;"
  })[character] ?? character);
}
