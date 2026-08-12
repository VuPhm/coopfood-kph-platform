# Công việc kế tiếp

Chỉ duy trì một milestone đang hoạt động. Khi milestone hoàn tất, chuyển kết quả
sang `CURRENT_STATE.md`, cập nhật roadmap rồi thay nội dung file này.

## Milestone F2 — Catalog vertical slice

### Mục tiêu

Xây catalog dùng được từ import XLSX preview → validate → publish nguyên tử →
lookup barcode, với identifier được giữ exact dạng chuỗi và lookup trả `0 hoặc 1`
sản phẩm.

### Đã hoàn tất trong milestone

- F2-CAT-01: catalog/import persistence contract, version-current invariant và
  fixture/contract tests nền.
- F2-CAT-02: CSV/XLSX parser adapter, normalize/row validation, barcode/SKU
  conflict detection, cell-type/precision guards, giới hạn file/dòng và HTTP
  preview staging đã có contract test.
- F2-CAT-03: publish transaction idempotent theo batch và lookup current catalog
  với trạng thái `found`/`not-found` đã có integration contract test.

### Task cộng tác kế tiếp

**F2-CAT-04 — generated client và admin preview/publish handoff.** Đồng bộ
 OpenAPI với client dùng chung cho Admin Web/Store PWA và dựng UI tối thiểu cho
 upload → preview → publish; không dựng màn hình KPH chính.

Không để preview/staging xuất hiện trong lookup; không publish batch `REJECTED`,
batch có nhiều NCC cho cùng SKU, hoặc batch chưa qua contract validation.

### Phạm vi

- Migration và module `catalog` theo package-by-feature.
- Import batch có upload metadata/checksum, parse, normalize, validation theo dòng
  và validation toàn batch.
- Preview không làm thay đổi catalog published.
- Publish tạo catalog version mới trong transaction nguyên tử; retry cùng checksum
  không tạo phiên bản trùng.
- Lookup chỉ đọc catalog published và trả tối đa một product active.
- Fixture tổng hợp cho barcode 13/14 chữ số, leading zero, numeric cell, header
  whitespace, nhiều barcode cùng SKU và xung đột một barcode → nhiều product.
- Contract state scanner `found/not-found/error`; `not-found` cho quét lại hoặc
  fallback manual giữ barcode đã quét và cờ `NOT_FOUND`, không suy diễn product.
- Admin UI tối thiểu cho upload/preview/publish nếu cần để nghiệm thu vertical
  slice; không dựng màn hình KPH chính.

### Ngoài phạm vi

- Auth, role và store membership.
- KPH UI, ngày/hạn lùi, ảnh và Excel output nghiệp vụ.
- Offline sync và production infrastructure.
- Tự chọn NCC chính khi một SKU có nhiều NCC. Dữ liệu mơ hồ phải giữ ở staging
  và không được publish khi chưa có policy nghiệp vụ.

### Acceptance criteria

- Migration áp dụng được từ database trống và catalog published không lộ dữ liệu
  staging.
- Identifier `NCC`, `UPC`, `SKU` được đọc/normalize như chuỗi exact, không qua
  floating point và không mất leading zero.
- Thiếu header/trường bắt buộc, cell formula/error/precision không bảo toàn,
  barcode conflict hoặc batch vượt giới hạn tạo lỗi có thể hiển thị theo dòng/
  batch và chặn publish.
- Preview không làm thay đổi version published; publish hợp lệ tạo đúng một
  version mới và rollback toàn bộ khi transaction lỗi.
- Một SKU có nhiều barcode là hợp lệ; một barcode active không thể ánh xạ nhiều
  product active; lookup không trả collection.
- Lookup `found` trả đúng một product với SKU/tên sản phẩm/NCC; `not-found` trả
  trạng thái để retry/manual và không có product reference; lỗi hạ tầng trả
  `error` rõ ràng.
- Unit/integration/contract tests khóa các fixture catalog và các invariant trên;
  docs check cùng backend verify pass trong CI.

### Quyết định cần giữ nguyên

- Barcode, SKU và mã NCC là identifier dạng chuỗi.
- Một NCC có thể cung cấp nhiều sản phẩm.
- Quy tắc chọn NCC chính chưa được suy diễn; cần ADR/acceptance criteria riêng
  trước khi publish dữ liệu SKU nhiều NCC.
