# Quy trình phát triển

## Setup kỳ vọng

F1 dùng Java 21, Spring Boot 4.1.0 và Maven Wrapper 3.9.16 theo ADR-0005. Một
checkout sạch dùng Docker/OrbStack và JDK 21 có các lệnh chuẩn:

```bash
cp .env.example .env
docker compose up -d postgres
./backend/mvnw -f backend/pom.xml spring-boot:run
./backend/mvnw -f backend/pom.xml verify
```

Lệnh `verify` phải khởi động PostgreSQL bằng Testcontainers ở local lẫn CI. Khi
Docker chưa chạy, test phải báo lỗi môi trường thay vì bị bỏ qua; môi trường đó
không đủ evidence để đóng acceptance test database.

Các lệnh hoàn chỉnh khi F1 đóng sẽ bao gồm:

- Khởi động dependency local.
- Chạy backend.
- Chạy Store PWA/Admin Web.
- Chạy unit/integration/E2E.
- Reset local database từ migration + synthetic seed.

Store PWA/Admin Web, reset seed và E2E sẽ được document khi module tương ứng được
scaffold; chúng chưa thuộc F1 slice hiện tại.

## Workflow hằng ngày

1. Đồng bộ `main`, đọc `CURRENT_STATE.md` và `NEXT.md`.
2. Chọn task có acceptance criteria nhỏ.
3. Nếu cần schema, thông báo/khóa phạm vi để không có hai agent cùng sửa.
4. Viết test/fixture cho invariant trước hoặc cùng implementation.
5. Chạy kiểm tra hẹp khi phát triển, full relevant suite trước bàn giao.
6. Cập nhật docs nếu trạng thái/quyết định thay đổi.

## Schema workflow

- Migration bất biến sau khi merge.
- Không đổi production schema trực tiếp bằng dashboard/console.
- Migration phải được thử từ database sạch.
- Migration dữ liệu lớn cần batching/lock analysis và rollback/roll-forward note.
- Seed chỉ dùng dữ liệu tổng hợp; không seed production bằng dev seed.

## Dependency workflow

Chỉ thêm dependency khi:

- Có use case cụ thể.
- Không thể giải quyết hợp lý bằng platform/framework hiện có.
- License và maintenance health phù hợp.
- Có test và removal path.

Dependency nền tảng hoặc có ảnh hưởng kiến trúc cần ADR.

## Debt

Debt phải ghi điều kiện trả nợ, không chỉ ghi “refactor later”. Debt ảnh hưởng
bảo mật/toàn vẹn được ưu tiên ngay; debt thẩm mỹ không chặn vertical slice.
