import {
  CatalogApiError,
  createCatalogApiClient,
  type KphCondition,
  type KphCreateRequest,
  type KphRecordResponse,
  type KphResolution,
  type KphType,
  type StoreMembership,
  type UserResponse
} from "@coopfood-kph/api-client";
import { businessDateDisplayForDemo, formatApiDate, kphTypeLabel, kphTypeShortLabel, parseDisplayDate } from "./presentation";
import "./styles.css";

const api = createCatalogApiClient({ baseUrl: import.meta.env.VITE_API_BASE_URL ?? "" });
type ElementWithValue = HTMLElement & { value: string };
const $ = <T extends HTMLElement = ElementWithValue>(selector: string) => document.querySelector<T>(selector)!;
const loginSection = $("#login-section");
const workspace = $("#workspace");
const loginForm = $("#login-form") as HTMLFormElement;
const loginStatus = $("#login-status");
const loginButton = $("#login-button") as HTMLButtonElement;
const userLabel = $("#user-label");
const storeLabel = $("#store-label");
const storeRole = $("#store-role");
const workspaceStatus = $("#workspace-status");
const recordCount = $("#record-count");
const countTpcn = $("#count-tpcn");
const countTpts = $("#count-tpts");
const typeTabs = $(".type-tabs");
const selectedCount = $("#selected-count");
const selectAll = $("#select-all") as HTMLInputElement;
const invalidateButton = $("#invalidate-kph") as HTMLButtonElement;
const invalidateBackdrop = $("#invalidate-backdrop");
const invalidateForm = $("#invalidate-form") as HTMLFormElement;
const invalidateReason = $("#invalidate-reason") as HTMLTextAreaElement;
const invalidateSummary = $("#invalidate-summary");
const invalidateStatus = $("#invalidate-status");
const invalidateSubmit = $("#invalidate-submit") as HTMLButtonElement;
const emptyState = $("#empty-state");
const recordTableBody = $("#record-table-body");
const recordList = $("#record-list");
const modalBackdrop = $("#modal-backdrop");
const modal = $("#kph-modal");
const modalTitle = $("#modal-title");
const modalSubtitle = $("#modal-subtitle");
const kphForm = $("#kph-form") as HTMLFormElement;
const lookupStatus = $("#lookup-status");
const catalogCard = $("#catalog-card");
const manualFields = $("#manual-fields");
const conditionOptions = $("#condition-options");
const resolutionOptions = $("#resolution-options");
const conditionDetail = $("#condition-detail") as HTMLInputElement;
const resolutionDetail = $("#resolution-detail") as HTMLInputElement;
const photoInput = $("#photos") as HTMLInputElement;
const photoPreview = $("#photo-preview");
const formStatus = $("#form-status");
const saveButton = $("#save-button") as HTMLButtonElement;
const datePickerButton = $("#date-picker-button") as HTMLButtonElement;
const datePickerPopover = $("#date-picker-popover");
const datePickerNative = $("#date-picker-native") as HTMLInputElement;
const imageBackdrop = $("#image-backdrop");
const imageViewer = $("#image-viewer") as HTMLImageElement;

let currentUser: UserResponse | null = null;
let currentStore: StoreMembership | null = null;
let currentType: KphType = "TPCN";
let selectedProduct: { skuCode: string; productName: string; supplierCode: string; supplierName: string } | null = null;
let records: KphRecordResponse[] = [];
let selectedRecordIds = new Set<string>();
let activeTrigger: HTMLElement | null = null;
let previewUrls: string[] = [];

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  busy(loginButton, true, "Đang đăng nhập…");
  setStatus(loginStatus, "Đang xác thực phiên…");
  try {
    const response = await api.login($("#username").value, $("#password").value);
    await showAuthenticated(response.user);
  } catch (error) {
    setStatus(loginStatus, formatError(error), "error");
  } finally {
    busy(loginButton, false, "Đăng nhập");
  }
});

$("#logout-button").addEventListener("click", async () => {
  await api.logout().catch(() => undefined);
  currentUser = null;
  currentStore = null;
  records = [];
  selectedRecordIds.clear();
  workspace.classList.add("hidden");
  loginSection.classList.remove("hidden");
});
$("#create-tpcn").addEventListener("click", () => openModal("TPCN"));
$("#create-tpts").addEventListener("click", () => openModal("TPTS"));
$("#type-tpcn").addEventListener("click", () => setCurrentType("TPCN"));
$("#type-tpts").addEventListener("click", () => setCurrentType("TPTS"));
$("#close-modal").addEventListener("click", closeModal);
$("#cancel-modal").addEventListener("click", closeModal);
modalBackdrop.addEventListener("click", (event) => { if (event.target === modalBackdrop) closeModal(); });
$("#lookup-button").addEventListener("click", lookupBarcode);
conditionOptions.addEventListener("change", updateConditionalFields);
resolutionOptions.addEventListener("change", updateConditionalFields);
photoInput.addEventListener("change", renderPhotoPreview);
kphForm.addEventListener("submit", saveRecord);
selectAll.addEventListener("change", toggleAllCurrentRecords);
recordTableBody.addEventListener("change", toggleRecordSelection);
recordList.addEventListener("change", toggleRecordSelection);
recordList.addEventListener("click", handleRecordClick);
recordTableBody.addEventListener("click", handleRecordClick);
invalidateButton.addEventListener("click", openInvalidationModal);
$("#close-invalidate").addEventListener("click", closeInvalidationModal);
$("#cancel-invalidate").addEventListener("click", closeInvalidationModal);
invalidateBackdrop.addEventListener("click", (event) => { if (event.target === invalidateBackdrop) closeInvalidationModal(); });
invalidateForm.addEventListener("submit", submitInvalidation);
datePickerButton.addEventListener("click", openDatePicker);
datePickerNative.addEventListener("change", applyPickedDate);
$("#close-image").addEventListener("click", closeImage);
imageBackdrop.addEventListener("click", (event) => { if (event.target === imageBackdrop) closeImage(); });
document.addEventListener("keydown", handleGlobalKeys);
document.addEventListener("pointerdown", closeDatePickerOnOutsidePointer);
void restoreSession();

async function restoreSession(): Promise<void> {
  try { await showAuthenticated(await api.getCurrentUser()); } catch { /* login is the initial state */ }
}

async function showAuthenticated(user: UserResponse): Promise<void> {
  currentUser = user;
  currentStore = user.memberships[0] ?? null;
  if (!currentStore) throw new Error("Tài khoản chưa có membership cửa hàng đang hoạt động.");
  loginSection.classList.add("hidden");
  workspace.classList.remove("hidden");
  $("#business-date").textContent = businessDateDisplayForDemo(import.meta.env.VITE_DEMO_BUSINESS_DATE);
  userLabel.textContent = `${user.displayName} · ${user.username}`;
  storeLabel.textContent = `${currentStore.storeName} · ${currentStore.storeCode}`;
  storeRole.textContent = currentStore.role === "STORE_MANAGER" ? "Cửa hàng trưởng · có quyền quản lý phiếu" : "Nhân viên cửa hàng";
  await loadRecords();
}

async function loadRecords(): Promise<void> {
  if (!currentStore) return;
  try {
    records = await api.listKphRecords(currentStore.storeId);
    selectedRecordIds = new Set([...selectedRecordIds].filter((id) => records.some((record) => record.id === id)));
    renderRecords();
    setStatus(workspaceStatus, "Dữ liệu đã tải từ PostgreSQL.", "success");
  } catch (error) { setStatus(workspaceStatus, formatError(error), "error"); }
}

function setCurrentType(type: KphType): void {
  currentType = type;
  selectedRecordIds.clear();
  renderRecords();
}

function renderRecords(): void {
  const visibleRecords = records.filter((record) => record.type === currentType);
  const selectedVisible = visibleRecords.filter((record) => selectedRecordIds.has(record.id));
  recordCount.textContent = String(records.length);
  countTpcn.textContent = String(records.filter((record) => record.type === "TPCN").length);
  countTpts.textContent = String(records.filter((record) => record.type === "TPTS").length);
  selectedCount.textContent = `${selectedVisible.length} phiếu được chọn`;
  const canInvalidate = currentStore?.role === "STORE_MANAGER" && selectedVisible.length > 0
    && selectedVisible.every((record) => record.lifecycleState === "SUBMITTED");
  invalidateButton.disabled = !canInvalidate;
  selectAll.checked = visibleRecords.length > 0 && selectedVisible.length === visibleRecords.length;
  emptyState.classList.toggle("hidden", visibleRecords.length > 0);
  $("#type-tpcn").classList.toggle("active", currentType === "TPCN");
  $("#type-tpts").classList.toggle("active", currentType === "TPTS");
  $("#type-tpcn").setAttribute("aria-selected", String(currentType === "TPCN"));
  $("#type-tpts").setAttribute("aria-selected", String(currentType === "TPTS"));
  revealActiveTypeTab();
  window.requestAnimationFrame(revealActiveTypeTab);
  recordTableBody.innerHTML = visibleRecords.map(renderTableRecord).join("");
  recordList.innerHTML = visibleRecords.map(renderMobileRecord).join("");
}

function revealActiveTypeTab(): void {
  const activeTab = typeTabs.querySelector<HTMLElement>(".type-tab.active");
  if (!activeTab) return;
  const inset = 6;
  const visibleLeft = typeTabs.scrollLeft + inset;
  const visibleRight = typeTabs.scrollLeft + typeTabs.clientWidth - inset;
  if (activeTab.offsetLeft < visibleLeft) typeTabs.scrollLeft = activeTab.offsetLeft - inset;
  else if (activeTab.offsetLeft + activeTab.offsetWidth > visibleRight) {
    typeTabs.scrollLeft = activeTab.offsetLeft + activeTab.offsetWidth - typeTabs.clientWidth + inset;
  }
}

function renderTableRecord(record: KphRecordResponse): string {
  const image = photoImage(record, "record-thumb");
  return `<tr class="${selectedRecordIds.has(record.id) ? "is-selected" : ""}">
    <td><input type="checkbox" data-select-id="${escapeHtml(record.id)}" ${selectedRecordIds.has(record.id) ? "checked" : ""} aria-label="Chọn phiếu ${escapeHtml(formatApiDate(record.detectedDate))}" /></td>
    <td><strong>${escapeHtml(formatApiDate(record.detectedDate))}</strong><small>${escapeHtml(record.actorName)}</small></td>
    <td><strong>${escapeHtml(record.snapshotSkuCode ?? record.barcode ?? "—")}</strong><small>${escapeHtml(record.snapshotProductName ?? "Hàng hóa nhập tay")}</small></td>
    <td>${escapeHtml(record.snapshotSupplierName ?? "—")}</td><td><strong>${record.quantity} ${escapeHtml(record.unit)}</strong></td>
    <td><span class="status-chip condition-chip">${escapeHtml(record.conditionDetail || record.condition)}</span></td>
    <td><span class="status-chip resolution-chip">${escapeHtml(record.resolutionDetail || record.resolution)}</span>${lifecycleLabel(record)}</td>
    <td>${image}</td></tr>`;
}

function renderMobileRecord(record: KphRecordResponse): string {
  const image = photoImage(record, "record-thumb");
  const lookup = record.catalogLookupStatus === "FOUND" ? "Catalog snapshot" : "NOT_FOUND · nhập tay";
  return `<article class="record-card ${selectedRecordIds.has(record.id) ? "is-selected" : ""}">
    <div class="record-card__header"><label><input type="checkbox" data-select-id="${escapeHtml(record.id)}" ${selectedRecordIds.has(record.id) ? "checked" : ""} /><span class="sr-only">Chọn phiếu</span></label><span class="type-pill ${record.type.toLowerCase()}">${escapeHtml(kphTypeShortLabel(record.type))}</span><time>${escapeHtml(formatApiDate(record.detectedDate))}</time></div>
    <div class="record-card__body"><div class="record-image">${image}</div><div><h3>${escapeHtml(record.snapshotProductName ?? "Hàng hóa nhập tay")}</h3><p class="muted">${escapeHtml(record.snapshotSkuCode ?? record.barcode ?? "Chưa có mã")} · ${escapeHtml(lookup)}</p><div class="record-meta"><span>${escapeHtml(record.conditionDetail || record.condition)}</span><span>${escapeHtml(record.resolutionDetail || record.resolution)}</span><strong>${record.quantity} ${escapeHtml(record.unit)}</strong></div></div></div>
    <p class="muted small">${escapeHtml(record.actorName)} · ${record.photoCount} ảnh · ${escapeHtml(record.storeCode)} ${lifecycleLabel(record)}</p></article>`;
}

function lifecycleLabel(record: KphRecordResponse): string {
  return record.lifecycleState === "INVALIDATED" ? `<span class="lifecycle-label">Đã vô hiệu hóa</span>` : "";
}

function photoImage(record: KphRecordResponse, className: string): string {
  if (!currentStore || record.photoCount === 0) return `<span class="no-photo">Không có ảnh</span>`;
  const url = api.kphPhotoUrl(currentStore.storeId, record.id, 1);
  return `<button class="${className}" type="button" data-image-url="${escapeHtml(url)}" aria-label="Xem ảnh minh chứng"><img src="${escapeHtml(url)}" alt="Ảnh minh chứng" loading="lazy" /></button>`;
}

function toggleAllCurrentRecords(): void {
  const visibleRecords = records.filter((record) => record.type === currentType);
  visibleRecords.forEach((record) => selectAll.checked ? selectedRecordIds.add(record.id) : selectedRecordIds.delete(record.id));
  renderRecords();
}

function toggleRecordSelection(event: Event): void {
  const input = event.target instanceof HTMLInputElement ? event.target : null;
  const id = input?.dataset.selectId;
  if (!input || !id) return;
  input.checked ? selectedRecordIds.add(id) : selectedRecordIds.delete(id);
  renderRecords();
}

function handleRecordClick(event: Event): void {
  const button = (event.target as HTMLElement).closest<HTMLButtonElement>("[data-image-url]");
  if (button?.dataset.imageUrl) openImage(button.dataset.imageUrl, button);
}

function openInvalidationModal(): void {
  if (!currentStore) return;
  const ids = records.filter((record) => record.type === currentType && selectedRecordIds.has(record.id))
    .filter((record) => record.lifecycleState === "SUBMITTED").map((record) => record.id);
  if (ids.length === 0) return;
  activeTrigger = document.activeElement instanceof HTMLElement ? document.activeElement : invalidateButton;
  invalidateSummary.textContent = `${ids.length} phiếu ${kphTypeLabel(currentType)} tại ${currentStore.storeName} sẽ được chuyển sang trạng thái vô hiệu hóa.`;
  invalidateReason.value = "";
  setStatus(invalidateStatus, "Lý do sẽ được ghi vào audit của từng phiếu.");
  invalidateBackdrop.classList.remove("hidden");
  document.body.classList.add("modal-open");
  window.setTimeout(() => invalidateReason.focus(), 0);
}

async function submitInvalidation(event: SubmitEvent): Promise<void> {
  event.preventDefault();
  if (!currentStore) return;
  const recordIds = records.filter((record) => record.type === currentType && selectedRecordIds.has(record.id))
    .filter((record) => record.lifecycleState === "SUBMITTED").map((record) => record.id);
  const reason = invalidateReason.value.trim();
  if (recordIds.length === 0 || !reason) { setStatus(invalidateStatus, "Chọn phiếu còn hiệu lực và nhập lý do.", "error"); return; }
  busy(invalidateSubmit, true, "Đang cập nhật…");
  setStatus(invalidateStatus, "Đang ghi trạng thái và audit…");
  try {
    await api.invalidateKphRecords(currentStore.storeId, { recordIds, reason });
    selectedRecordIds.clear();
    closeInvalidationModal();
    await loadRecords();
  } catch (error) { setStatus(invalidateStatus, formatError(error), "error"); }
  finally { busy(invalidateSubmit, false, "Vô hiệu hóa"); }
}

function openModal(type: KphType): void {
  activeTrigger = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  currentType = type;
  selectedProduct = null;
  modalTitle.textContent = `Tạo phiếu ${kphTypeLabel(type)}`;
  modalSubtitle.textContent = "Cửa hàng và người phát hiện được xác định từ phiên đăng nhập.";
  $("#detected-date").value = businessDateDisplayForDemo(import.meta.env.VITE_DEMO_BUSINESS_DATE);
  $("#barcode").value = "";
  $("#manual-product-name").value = "";
  $("#manual-sku").value = "";
  $("#manual-supplier").value = "";
  $("#quantity").value = "1";
  $("#unit").value = "EA";
  $("#note").value = "";
  photoInput.value = "";
  clearPreviewUrls();
  photoPreview.innerHTML = "";
  setStatus(lookupStatus, "Quét hoặc nhập barcode để lấy snapshot catalog; nếu không tìm thấy, có thể nhập tay.");
  catalogCard.classList.add("hidden");
  manualFields.classList.add("hidden");
  conditionOptions.innerHTML = choices(type === "TPCN" ? [["NEAR_EXPIRY", "Cận date"], ["EXPIRED", "Hết HSD"], ["OTHER", "Khác"]] : [["DAMAGED", "Hư hỏng"], ["NEAR_EXPIRY", "Cận date"], ["EXPIRED", "Hết HSD"], ["OTHER", "Khác"]], type === "TPCN" ? "NEAR_EXPIRY" : "DAMAGED", "condition");
  resolutionOptions.innerHTML = choices(type === "TPCN" ? [["CANCEL", "HỦY"], ["EXCHANGE", "ĐỔI"], ["RETURN", "XUẤT TRẢ"], ["OTHER", "KHÁC"]] : [["CANCEL", "HỦY"], ["OTHER", "KHÁC"]], "CANCEL", "resolution");
  updateConditionalFields();
  datePickerPopover.classList.add("hidden");
  formStatus.textContent = "";
  modalBackdrop.classList.remove("hidden");
  document.body.classList.add("modal-open");
  window.setTimeout(() => $("#barcode").focus(), 0);
}

function choices(values: string[][], selected: string, name: string): string {
  return values.map(([value, label]) => `<label class="choice-card choice-card--${value.toLowerCase()}"><input type="radio" name="${name}" value="${value}" ${value === selected ? "checked" : ""} /><span>${label}</span></label>`).join("");
}

function updateConditionalFields(): void {
  conditionDetail.classList.toggle("hidden", getRadio("condition") !== "OTHER");
  resolutionDetail.classList.toggle("hidden", getRadio("resolution") !== "OTHER");
}

async function lookupBarcode(): Promise<void> {
  const barcode = $("#barcode").value.trim();
  if (!barcode) { setStatus(lookupStatus, "Nhập barcode trước khi tra.", "error"); return; }
  setStatus(lookupStatus, "Đang tra catalog…");
  try {
    const result = await api.lookupCatalogBarcode(barcode);
    selectedProduct = result.product;
    if (result.product) {
      catalogCard.innerHTML = `<strong>${escapeHtml(result.product.productName)}</strong><span>${escapeHtml(result.product.skuCode)} · ${escapeHtml(result.product.supplierCode)} ${escapeHtml(result.product.supplierName)}</span>`;
      catalogCard.classList.remove("hidden");
      manualFields.classList.add("hidden");
      setStatus(lookupStatus, "Đã tìm thấy đúng 1 sản phẩm; snapshot sẽ được lưu cùng phiếu.", "success");
    } else {
      catalogCard.classList.add("hidden");
      manualFields.classList.remove("hidden");
      setStatus(lookupStatus, "Không tìm thấy. Có thể tra lại hoặc nhập tay; phiếu giữ trạng thái NOT_FOUND.", "error");
    }
  } catch (error) { setStatus(lookupStatus, formatError(error), "error"); }
}

function renderPhotoPreview(): void {
  const files = Array.from(photoInput.files ?? []);
  clearPreviewUrls();
  if (files.length > 3) { photoInput.value = ""; photoPreview.innerHTML = ""; setStatus(formStatus, "Chỉ được chọn tối đa 3 ảnh.", "error"); return; }
  previewUrls = files.map((file) => URL.createObjectURL(file));
  photoPreview.innerHTML = previewUrls.map((url, index) => `<button class="photo-preview__item" type="button" data-preview-url="${escapeHtml(url)}" aria-label="Xem trước ảnh ${index + 1}"><img src="${escapeHtml(url)}" alt="Ảnh xem trước ${index + 1}" /><span>${index + 1}</span></button>`).join("");
  photoPreview.querySelectorAll<HTMLButtonElement>("[data-preview-url]").forEach((button) => button.addEventListener("click", () => button.dataset.previewUrl && openImage(button.dataset.previewUrl, button)));
}

async function saveRecord(event: SubmitEvent): Promise<void> {
  event.preventDefault();
  if (!currentStore) return;
  const files = Array.from(photoInput.files ?? []);
  const detectedDate = parseDisplayDate($("#detected-date").value);
  const productName = $("#manual-product-name").value.trim();
  if (!detectedDate || files.length < 1 || files.length > 3 || (!$("#barcode").value.trim() && !productName)) {
    setStatus(formStatus, "Kiểm tra ngày dd/mm/yyyy hợp lệ, barcode/tên hàng và 1–3 ảnh.", "error"); return;
  }
  const request: KphCreateRequest = {
    type: currentType, detectedDate, quantity: Number($("#quantity").value), unit: $("#unit").value as "EA" | "kg",
    condition: getRadio("condition") as KphCondition, conditionDetail: conditionDetail.value,
    resolution: getRadio("resolution") as KphResolution, resolutionDetail: resolutionDetail.value,
    barcode: $("#barcode").value.trim() || undefined, manualProductName: productName || undefined,
    manualSkuCode: $("#manual-sku").value.trim() || undefined, manualSupplierName: $("#manual-supplier").value.trim() || undefined,
    note: $("#note").value.trim() || undefined,
    photoLastModified: files.map((file) => new Date(file.lastModified).toISOString())
  };
  busy(saveButton, true, "Đang lưu…");
  setStatus(formStatus, "Đang xử lý ảnh và lưu phiếu…");
  try {
    await api.createKphRecord(currentStore.storeId, request, files);
    closeModal();
    await loadRecords();
  } catch (error) { setStatus(formStatus, formatError(error), "error"); }
  finally { busy(saveButton, false, "Lưu phiếu"); }
}

function openDatePicker(): void {
  const isoDate = parseDisplayDate($("#detected-date").value);
  datePickerNative.value = isoDate ?? "";
  datePickerPopover.classList.toggle("hidden");
  if (!datePickerPopover.classList.contains("hidden")) datePickerNative.focus();
}

function applyPickedDate(): void {
  if (!datePickerNative.value) return;
  $("#detected-date").value = formatApiDate(datePickerNative.value);
  datePickerPopover.classList.add("hidden");
  datePickerButton.focus();
}

function closeDatePickerOnOutsidePointer(event: PointerEvent): void {
  if (datePickerPopover.classList.contains("hidden")) return;
  const target = event.target instanceof Node ? event.target : null;
  if (target && (datePickerPopover.contains(target) || datePickerButton.contains(target))) return;
  datePickerPopover.classList.add("hidden");
}

function openImage(url: string, trigger: HTMLElement): void {
  activeTrigger = trigger;
  imageViewer.src = url;
  imageBackdrop.classList.remove("hidden");
  document.body.classList.add("modal-open");
  $("#close-image").focus();
}

function closeImage(): void {
  imageBackdrop.classList.add("hidden");
  imageViewer.removeAttribute("src");
  if (modalBackdrop.classList.contains("hidden")) document.body.classList.remove("modal-open");
  activeTrigger?.focus();
}

function closeModal(): void {
  if (modalBackdrop.classList.contains("hidden")) return;
  modalBackdrop.classList.add("hidden");
  datePickerPopover.classList.add("hidden");
  clearPreviewUrls();
  document.body.classList.remove("modal-open");
  activeTrigger?.focus();
}

function closeInvalidationModal(): void {
  if (invalidateBackdrop.classList.contains("hidden")) return;
  invalidateBackdrop.classList.add("hidden");
  if (modalBackdrop.classList.contains("hidden") && imageBackdrop.classList.contains("hidden")) document.body.classList.remove("modal-open");
  activeTrigger?.focus();
}

function handleGlobalKeys(event: KeyboardEvent): void {
  if (event.key === "Escape") {
    if (!imageBackdrop.classList.contains("hidden")) closeImage();
    else if (!datePickerPopover.classList.contains("hidden")) { datePickerPopover.classList.add("hidden"); datePickerButton.focus(); }
    else if (!invalidateBackdrop.classList.contains("hidden")) closeInvalidationModal();
    else closeModal();
  }
  if (event.key === "Tab" && !modalBackdrop.classList.contains("hidden")) trapFocus(event, modal);
  if (event.key === "Tab" && !invalidateBackdrop.classList.contains("hidden")) trapFocus(event, $("#invalidate-modal"));
}

function trapFocus(event: KeyboardEvent, container: HTMLElement): void {
  const focusable = [...container.querySelectorAll<HTMLElement>("button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex='-1'])")].filter((element) => !element.closest(".hidden"));
  if (!focusable.length) return;
  const first = focusable[0];
  const last = focusable.at(-1)!;
  if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
  else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
}

function getRadio(name: string): string { return document.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value ?? ""; }
function busy(button: HTMLButtonElement, state: boolean, label: string): void { button.disabled = state; button.textContent = label; }
function setStatus(element: HTMLElement, text: string, tone = ""): void { element.textContent = text; element.className = `status ${tone}`; }
function formatError(error: unknown): string { if (error instanceof CatalogApiError) return `${error.code}: ${error.message}`; return error instanceof Error ? error.message : "Không thể hoàn tất thao tác."; }
function escapeHtml(value: string): string { return value.replace(/[&<>'"]/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "'": "&#39;", '"': "&quot;" })[character] ?? character); }
function clearPreviewUrls(): void { previewUrls.forEach((url) => URL.revokeObjectURL(url)); previewUrls = []; }
