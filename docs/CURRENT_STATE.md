# Trạng thái hiện tại

Cập nhật: 2026-08-12

## Giai đoạn

`Foundation — repository và hợp đồng dự án`

Repository mới đã được tách khỏi ứng dụng GitHub Pages hiện tại. Chưa scaffold
runtime, chưa có database, môi trường cloud hoặc dữ liệu production.

## Đã chốt

- Hệ thống mới phát triển ở repository độc lập.
- Hình thái triển khai đầu tiên là modular monolith.
- Backend ưu tiên Java/Spring Boot, PostgreSQL và object storage private.
- Store PWA và Admin Web là hai entry point trong cùng monorepo.
- Catalog import có staging/validation/publish.
- Một barcode active chỉ trả về một sản phẩm active; một SKU có thể có nhiều
  barcode.
- Dữ liệu giao dịch được cô lập theo cửa hàng.
- Offline dùng IndexedDB + outbox + idempotency, triển khai sau MVP online.
- Giao diện mới phải trích xuất và kế thừa có chủ đích UI DNA từ repository
  `tool-kph`; không thiết kế lại từ trang trắng và không copy bundle minified.
- Logic nghiệp vụ legacy phải được behavior-inventory và khóa bằng golden tests.
- Hệ thống mới bổ sung login, role và store membership; tenant isolation là
  trách nhiệm backend.

## Dữ liệu mẫu đã khảo sát

File mẫu ngày 12.08 có năm cột:

```text
NCC | Tên NCC | UPC | SKU | Tên sản phẩm
```

Quan sát tại thời điểm khảo sát: 91 dòng, 91 UPC duy nhất, 85 SKU; sáu SKU có
hai UPC, không có UPC nào ánh xạ tới nhiều SKU. File thật không được đưa vào Git.

## Chưa chốt

- Phiên bản Java/Spring Boot cụ thể tại lúc scaffold.
- Nhà cung cấp hosting/PostgreSQL/object storage.
- Chính sách cho barcode không tìm thấy: chặn hay cho nhập thủ công có cờ.
- Quy tắc chọn NCC chính khi một SKU có nhiều NCC trong tương lai.
- Cửa sổ chỉnh sửa/duyệt phiếu của nhân viên và cửa hàng trưởng.
- Mẫu Excel chuẩn để golden-test hệ thống mới.
- Yêu cầu SSO/MFA và retention dữ liệu chính thức.
- Policy cho store manager/employee sửa, duyệt, vô hiệu hóa phiếu.
- Mức độ thay đổi visual/interaction nào được chấp nhận so với UI legacy.

## Rủi ro hiện tại

- Source nghiệp vụ hệ thống cũ nằm trong bundle lớn; cần trích hợp đồng bằng test
  và golden fixtures, không copy nguyên bundle.
- Offline, ảnh và quyền chéo cửa hàng là các phần rủi ro cao nhất.
- Dữ liệu master ban đầu có thể chứa mã dài/leading zero; importer phải đọc mọi
  identifier dạng chuỗi.
- Nếu scaffold UI trước khi có UI/behavior inventory, dự án dễ mất các affordance
  quen thuộc hoặc vô tình thay đổi nghiệp vụ.

## Blocker

Không có blocker để bắt đầu foundation slice.
