# Công việc kế tiếp

Chỉ duy trì một milestone đang hoạt động. Khi milestone hoàn tất, chuyển kết quả
sang `CURRENT_STATE.md`, cập nhật roadmap rồi thay nội dung file này.

## Milestone F1 — Executable foundation

### Mục tiêu

Từ một checkout sạch, chạy được backend + PostgreSQL cục bộ, áp dụng migration,
kiểm tra health endpoint và chạy test tự động trong CI.

### Phạm vi

- Chốt ADR runtime Java/Spring Boot và build tool.
- Scaffold backend theo package-by-feature.
- Docker Compose chỉ cho PostgreSQL và object storage local nếu thật sự cần ở
  slice đầu.
- Flyway baseline.
- Health/readiness endpoint.
- Testcontainers smoke test.
- CI build/test.
- `.env.example`, không có secret thật.
- Khởi tạo workstream legacy extraction: UI DNA, behavior inventory, screen map
  và kế hoạch golden fixtures từ repo `tool-kph` ở chế độ read-only.
- Duyệt baseline extraction hiện có, giữ trace ID vào test/acceptance criteria và
  không bắt đầu KPH UI khi golden gate còn mở.

### Ngoài phạm vi

- UI hoàn chỉnh.
- Auth người dùng.
- Import XLSX.
- Offline sync.
- Production infrastructure.

### Acceptance criteria

- Một lệnh documented dựng dependency local.
- Một lệnh documented chạy backend.
- Migration chạy được từ database trống.
- Test kết nối PostgreSQL thật qua Testcontainers thành công.
- CI chạy trên pull request.
- Tài liệu setup có thể được một người khác thực hiện mà không hỏi tác giả.
- Có inventory UI/behavior đủ để làm gate trước khi xây lại màn hình KPH.
- Có source provenance, screen map và fixture matrix tổng hợp; không chứa dữ liệu
  thật, ảnh cá nhân hoặc bundle legacy.
- Các khác biệt giữa login/store membership mới và local profile legacy được mô
  tả rõ, chưa tự chọn policy sửa/duyệt/xóa.

### Trạng thái workstream legacy

- Hoàn tất baseline tài liệu: `UI_DNA`, `BEHAVIOR_INVENTORY`, `SCREEN_MAP` và
  `GOLDEN_FIXTURES_PLAN`.
- Còn lại trong F1: review/approval inventory, chọn test runner chỉ sau ADR
  runtime, và lên evidence screenshot tổng hợp; chưa tạo KPH UI.

### Vertical slice nhỏ kế tiếp được phép

Viết ADR chốt Java/Spring Boot version và build tool dựa trên yêu cầu F1, rồi mới
scaffold backend tối thiểu theo ADR trong một thay đổi kế tiếp. Slice đó chỉ gồm
runtime skeleton, PostgreSQL/Flyway baseline, health và smoke test; không chọn UI
framework, auth dependency, object storage hay catalog schema trước quyết định
liên quan.

### Bước ngay sau F1

F2: Catalog vertical slice — import preview/publish và lookup barcode `0 hoặc 1`.
F2 phải dùng catalog fixtures trong golden plan, định nghĩa rõ state scan
`found/not-found/error` và giữ scanner/manual-input affordance đã inventory; chưa
mở rộng thành KPH UI khi F4 gate chưa đạt.
