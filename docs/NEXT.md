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

### Bước ngay sau F1

F2: Catalog vertical slice — import preview/publish và lookup barcode `0 hoặc 1`.
