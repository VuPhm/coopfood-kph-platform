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

## Chạy Admin Web catalog slice

F2-CAT-04 dùng npm workspaces và client TypeScript sinh từ OpenAPI. Từ root,
sau khi backend local đang chạy:

```bash
npm install
npm run generate:api-client
npm run --workspace apps/admin-web dev
```

Mở `http://localhost:5173`; Vite proxy `/api` tới backend ở port 8080. Build
static assets bằng `npm run build:admin`. Không coi dữ liệu preview là catalog
published: UI chỉ bật publish cho batch `VALIDATED`, còn backend vẫn tái kiểm
tra trạng thái và tính toàn vẹn staging.

## Chạy Store PWA KPH online demo

Store PWA online demo và synthetic seed được hướng dẫn tại
[`DEMO.md`](DEMO.md). Chỉ dùng khi PostgreSQL local đang chạy; seed không được
dùng cho môi trường pilot/production. Trước khi bàn giao thay đổi Store PWA:

```bash
npm run test:store
npm run check:store
npm run build:store
```

Visual smoke là evidence kỹ thuật, không thay product review trong
`docs/legacy/SCREENSHOT_ACCEPTANCE_MATRIX.md`.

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

Dependency được chọn theo [nguyên tắc kỹ thuật](ENGINEERING_PRINCIPLES.md). Có
thể thêm thư viện/framework/dịch vụ khi:

- Có use case, rủi ro hoặc requirement cụ thể trong phạm vi/roadmap được chấp
  nhận.
- Giải pháp tiêu chuẩn làm giảm rủi ro, code tự xây hoặc chi phí vận hành/bảo
  trì so với phương án hiện có.
- License và maintenance health phù hợp.
- Có test, observability/cấu hình cần thiết và removal/migration path.

Không tự viết lại capability phổ biến chỉ để giảm dependency. Cũng không thêm
dependency chỉ để tiết kiệm vài dòng code nếu nó tạo thêm runtime, security hoặc
upgrade burden không tương xứng. Dependency nền tảng hoặc có ảnh hưởng kiến trúc
cần ADR mô tả cả trade-off và mô hình vận hành.

## Debt

Debt phải ghi điều kiện trả nợ, không chỉ ghi “refactor later”. Debt ảnh hưởng
bảo mật/toàn vẹn được ưu tiên ngay; debt thẩm mỹ không chặn vertical slice.
