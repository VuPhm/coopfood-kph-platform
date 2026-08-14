# Co.op Food KPH Platform

Nền tảng ghi nhận hàng không phù hợp (KPH) cho nhiều cửa hàng Co.op Food.
Repository này là nơi phát triển hệ thống mới có tài khoản, phân quyền theo cửa
hàng, danh mục SKU dùng chung, quét barcode, đồng bộ offline và quản trị toàn
chuỗi.

Ứng dụng Pages hiện tại tiếp tục được bảo trì độc lập trong repository
`tool-kph`; không sao chép bundle/minified source từ hệ thống cũ vào đây.

## Trạng thái

- Giai đoạn: `F4 KPH online MVP đang triển khai`; F4-KPH-01 đã có Store PWA demo
  online end-to-end với session, catalog snapshot và ảnh private local.
- Mục tiêu gần nhất: đóng screenshot acceptance. Excel export và approval đầy đủ
  vẫn bị khóa bởi product review/template-policy; invalidation online đã có,
  offline sync vẫn để F5.
- Backend runtime: Java 21, Spring Boot 4.1.0, Maven Wrapper 3.9.16; modular
  monolith + PostgreSQL.
- Frontend: Store PWA và Admin Web trong cùng monorepo; API client dùng chung sinh
  từ OpenAPI.
- Chưa có môi trường production hoặc dữ liệu thật trong repository.
- Baseline UI/behavior legacy đã được khai thác read-only từ `tool-kph`; fixture
  và screenshot approval vẫn là gate trước KPH UI. Xem
  `docs/LEGACY_MIGRATION.md` và `docs/legacy/`.

Xem [trạng thái hiện tại](docs/CURRENT_STATE.md) và
[kế hoạch](docs/ROADMAP.md) trước khi bắt đầu công việc.

Muốn chạy demo local, xem [hướng dẫn demo](docs/DEMO.md).

## Bắt đầu làm việc

1. Đọc `AGENTS.md`.
2. Đọc `docs/CURRENT_STATE.md` và `docs/NEXT.md`.
3. Nếu thay đổi kiến trúc hoặc hợp đồng nghiệp vụ, tạo/cập nhật ADR trước.
4. Làm một vertical slice nhỏ, kèm test và cập nhật tài liệu liên quan.
5. Chạy `./scripts/check-docs.sh` trước khi bàn giao.

## Chạy foundation F1

Cần JDK 21 và Docker/OrbStack đang chạy. Từ root repository:

```bash
cp .env.example .env
docker compose up -d postgres
./backend/mvnw -f backend/pom.xml spring-boot:run
```

Health: `http://localhost:8080/actuator/health`; readiness:
`http://localhost:8080/actuator/health/readiness`. Kiểm tra backend gồm migration
từ PostgreSQL trống qua Testcontainers:

```bash
./backend/mvnw -f backend/pom.xml verify
```

Xem [backend README](backend/README.md) để biết behavior khi Docker local chưa
chạy và cách dừng dependency. `.env` chỉ dùng local, không đưa secret production
vào file này.

## Bản đồ repository

```text
apps/store-pwa/       PWA cho nhân viên và cửa hàng trưởng
apps/admin-web/       Quản trị catalog, cửa hàng, tài khoản
backend/              Java modular monolith
database/             Quy ước migration và schema
packages/             UI, API client và domain package dùng chung
docs/                 Kiến trúc, nghiệp vụ, ADR, vận hành và roadmap
samples/              Chỉ fixture tổng hợp/ẩn danh
scripts/              Kiểm tra cục bộ và công cụ vận hành
```

## Nguồn sự thật

| Nội dung | Tài liệu |
|---|---|
| Trạng thái và blocker | `docs/CURRENT_STATE.md` |
| Công việc kế tiếp | `docs/NEXT.md` |
| Phạm vi sản phẩm | `docs/PROJECT_CHARTER.md` |
| Nguyên tắc chọn giải pháp | `docs/ENGINEERING_PRINCIPLES.md` |
| Luật nghiệp vụ | `docs/DOMAIN_RULES.md` |
| Kiến trúc | `docs/ARCHITECTURE.md` và ADR |
| Dữ liệu/import | `docs/DATA_MODEL.md`, `docs/IMPORT_CONTRACT.md` |
| Bảo mật | `docs/SECURITY.md` |
| Chất lượng | `docs/TEST_STRATEGY.md` |
| UI/business DNA legacy | `docs/legacy/` |
| Triển khai/vận hành | `docs/OPERATIONS.md` |

## Nguyên tắc

- Một lần quét barcode trả về không quá một sản phẩm đang hiệu lực.
- Một SKU có thể có nhiều barcode.
- Mọi giao dịch KPH thuộc đúng một cửa hàng và được kiểm soát ở backend.
- Phiếu lịch sử giữ snapshot SKU/tên sản phẩm/NCC tại thời điểm lập.
- Chọn công nghệ theo chuẩn, mức phù hợp, khả năng vận hành và bảo trì; tránh cả
  overengineering lẫn underengineering, không tối ưu số dependency tự thân.
- Thiết kế sẵn đường mở rộng và triển khai hạ tầng khi có bằng chứng từ nghiệp
  vụ, bảo mật, tích hợp, độ tin cậy, vận hành, bảo trì, provider hoặc tải.
- Không đưa dữ liệu vận hành thật, thông tin nhân viên hoặc secret vào Git.
