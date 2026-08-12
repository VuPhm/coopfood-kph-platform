# Trạng thái hiện tại

Cập nhật: 2026-08-12

## Giai đoạn

`Foundation — repository và hợp đồng dự án`

Repository mới đã được tách khỏi ứng dụng GitHub Pages hiện tại. Runtime F1 đã
được scaffold với Java 21/Spring Boot/Maven Wrapper, PostgreSQL Compose, Flyway
baseline và Testcontainers smoke test; chưa có environment cloud hoặc dữ liệu
production.

Baseline legacy extraction F1 đã hoàn tất ở mức tài liệu từ nhánh
`codex/deploy-single-pages`, commit
`c4592977409ab6cff001b754d7fed86fd8d1e4e3`. Chưa tạo screenshot/golden file
được phê duyệt và chưa implement test executable.

## Đã chốt

- Hệ thống mới phát triển ở repository độc lập.
- Hình thái triển khai đầu tiên là modular monolith.
- Backend ưu tiên Java/Spring Boot, PostgreSQL và object storage private.
- Backend runtime là Java 21, Spring Boot 4.1.0 và Maven Wrapper 3.9.16 theo
  ADR-0005; F1 sẽ dùng Spring MVC executable JAR.
- F1 đã có local PostgreSQL-only Compose, Flyway `V1` không chứa domain schema,
  Actuator health/readiness và CI backend check dùng JDK 21 + Testcontainers.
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
- UI DNA, behavior inventory, screen map và kế hoạch golden fixture hiện có tại
  `docs/legacy/`; chúng phân biệt rõ behavior cần giữ, cải tiến có chủ đích và nợ
  kỹ thuật không được copy.
- Legacy scanner hiện chỉ điền raw SKU/UPC, chưa lookup catalog; lookup tự điền
  SKU/tên sản phẩm/NCC là capability mới phải giữ cardinality `0 hoặc 1`.
- Legacy chỉ cache app shell; record/ảnh KPH sống trong memory, còn store profile
  và tối đa năm detected-by sống trong localStorage. Đây không phải offline sync
  hoặc tenant isolation của hệ thống mới.
- Baseline Excel source đã inventory được 16 cột logic, layout ảnh mở rộng O:Q,
  sheet protection và formula-injection guard; mẫu nghiệp vụ approved vẫn cần
  được tạo bằng dữ liệu tổng hợp.

## Dữ liệu mẫu đã khảo sát

File mẫu ngày 12.08 có năm cột:

```text
NCC | Tên NCC | UPC | SKU | Tên sản phẩm
```

Quan sát tại thời điểm khảo sát: 91 dòng, 91 UPC duy nhất, 85 SKU; sáu SKU có
hai UPC, không có UPC nào ánh xạ tới nhiều SKU. File thật không được đưa vào Git.

## Chưa chốt

- Nhà cung cấp hosting/PostgreSQL/object storage.
- Chính sách cho barcode không tìm thấy: chặn hay cho nhập thủ công có cờ.
- Quy tắc chọn NCC chính khi một SKU có nhiều NCC trong tương lai.
- Cửa sổ chỉnh sửa/duyệt phiếu của nhân viên và cửa hàng trưởng.
- Mẫu Excel chuẩn để golden-test hệ thống mới.
- Yêu cầu SSO/MFA và retention dữ liệu chính thức.
- Policy cho store manager/employee sửa, duyệt, vô hiệu hóa phiếu.
- Mức độ thay đổi visual/interaction nào được chấp nhận so với UI legacy.
- `HSD == NSX` cho sản phẩm shelf life một ngày: công thức domain biểu diễn được
  nhưng validator lookup legacy hiện chặn.
- Có bắt buộc nhập nội dung cụ thể khi tình trạng/biện pháp là “Khác” hay không.
- Yêu cầu logo chính xác trong Excel approved; source legacy hiện ghi thông tin
  công ty/store nhưng không add logo vào workbook.
- Chính sách lưu bản gốc/bản stamped và retention ảnh.

## Rủi ro hiện tại

- Source nghiệp vụ hệ thống cũ nằm trong bundle lớn; cần trích hợp đồng bằng test
  và golden fixtures, không copy nguyên bundle.
- Offline, ảnh và quyền chéo cửa hàng là các phần rủi ro cao nhất.
- Dữ liệu master ban đầu có thể chứa mã dài/leading zero; importer phải đọc mọi
  identifier dạng chuỗi.
- Nếu scaffold UI trước khi có UI/behavior inventory, dự án dễ mất các affordance
  quen thuộc hoặc vô tình thay đổi nghiệp vụ.
- Nếu so XLSX theo raw bytes, password/hash và package metadata không xác định sẽ
  tạo golden test giả; cần canonical structural assertions + render review.
- Focus trap/restore focus và Escape chưa nhất quán trong legacy; không được coi
  nợ accessibility này là parity requirement.

## Gate và blocker

- Không có blocker để tiếp tục foundation/catalog slice không chạm KPH UI.
- Môi trường agent hiện có JDK 17 và Docker daemon chưa chạy; build/test backend
  phải xác nhận lại trên JDK 21 + Docker hoặc CI trước khi đánh dấu F1 hoàn tất.
- KPH UI chính bị gate cho tới khi screenshot tổng hợp được duyệt, date/KPH/
  image/Excel golden fixtures thành test chạy được và các policy barcode not-found,
  quyền sửa/duyệt/vô hiệu hóa được chốt.
