# Kiến trúc mục tiêu

## Hình thái

Hệ thống bắt đầu dưới dạng modular monolith:

```text
Store PWA ─┐
           ├─ HTTPS/API ─ Java application ─ PostgreSQL
Admin Web ─┘                    │
                               └─ Private object storage
```

Backend có thể phục vụ static assets của hai frontend trong deployment đầu.
Ranh giới source vẫn cho phép tách deployment sau này mà không thay domain.

## Module backend

| Module | Trách nhiệm |
|---|---|
| `catalog` | SKU, barcode, NCC, import, version và publish |
| `identity` | User profile, role, session và membership |
| `stores` | Cửa hàng và cấu hình vận hành |
| `kph` | Phiếu, trạng thái, luật nghiệp vụ và snapshot |
| `media` | Metadata ảnh, upload/download authorization |
| `sync` | Idempotency, mutation replay và catalog delta |
| `audit` | Sự kiện truy vết không sửa được bằng UI thường |
| `reporting` | Query/export, không sở hữu dữ liệu giao dịch |

Module chỉ truy cập module khác qua public application interface; không dùng
repository/entity nội bộ của nhau. Kiểm tra ranh giới bằng architecture test khi
runtime được scaffold.

## Frontend

- `store-pwa`: mobile-first, catalog cache, camera/hardware scanner adapter,
  local draft/outbox.
- `admin-web`: online-only, desktop-first, import/catalog/user/store operations.
- `api-client`: sinh từ OpenAPI; không viết tay nhiều client không đồng bộ.
- `domain-rules`: chỉ chứa rule thuần cần phản hồi offline; backend vẫn tái kiểm
  tra mọi dữ liệu gửi lên.

## Dữ liệu và consistency

- PostgreSQL là source of truth.
- Catalog có batch staging và một phiên bản published hiện hành.
- Publication là transaction nguyên tử.
- KPH giữ foreign key khi có thể và snapshot để bảo toàn lịch sử.
- Ảnh lưu object storage; PostgreSQL giữ metadata và trạng thái upload.
- Offline mutation có client-generated ID và idempotency record phía server.

## Môi trường

- `local`: dependency bằng container, fixture tổng hợp.
- `test`: Testcontainers/CI, tái tạo từ migration.
- `staging`: cấu hình gần production, không chứa bản sao dữ liệu thật mặc định.
- `production`: backup, monitoring, least privilege và controlled migration.

## Quy tắc scale

Tối ưu theo thứ tự:

1. Đo và sửa query/index/N+1/payload.
2. Tách read model/reporting query nếu cần.
3. Thêm cache hoặc background worker có scope rõ.
4. Chỉ tách service khi module có lý do scale/deploy/ownership độc lập.

Chi tiết quyết định nằm trong `docs/adr/`.
