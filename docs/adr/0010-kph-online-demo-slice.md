# ADR-0010: KPH online demo slice và private media adapter local

- Trạng thái: Accepted
- Ngày: 2026-08-13
- Người quyết định: Nhóm platform

## Bối cảnh

F4 đã có executable pure contract cho date/KPH/image/Excel nhưng screenshot
product review chưa hoàn tất. Nếu chờ toàn bộ visual approval mới có runtime,
không thể kiểm chứng vertical slice online với session, snapshot catalog và
private media trong cùng một luồng.

## Quyết định

- Mở một demo slice online có phạm vi rõ: login, store-scoped list/create KPH,
  TPCN/TPTS option matrix, barcode lookup found/not-found manual, catalog
  snapshot và 1–3 ảnh JPEG/PNG.
- `storeId` chỉ là scope trên URL; backend đối chiếu membership từ session cho
  mọi request. Client không được gửi actor/store identity để backend tin cậy.
- KPH record giữ snapshot SKU/tên/NCC và trạng thái lookup; catalog thay đổi sau
  khi tạo không làm thay đổi record cũ.
- Local demo dùng adapter lưu file dưới `kph.media-root` và PostgreSQL chỉ giữ
  private storage key/checksum/metadata. Adapter này là temporary local
  implementation; trước pilot phải thay bằng object storage private có
  lifecycle/backup/authorization tương ứng.
- Screenshot matrix vẫn là `pending-product-review`; runtime demo không tự biến
  thành approval hoặc tuyên bố parity visual đã đóng.

## Ngoài phạm vi

Approval/invalidation, Excel export, offline outbox/sync, camera scanner thật,
object storage production, retention chính thức và screenshot approval không
được suy diễn từ slice này.

## Hệ quả

Migration V5 và OpenAPI KPH được thêm cùng generated client, security/integration
tests chạy trên database sạch bằng Testcontainers, và Store PWA có thể được mở
local bằng synthetic seed. Cần hoàn tất product review screenshot, export,
workflow và production media adapter trước khi gọi F4 pilot-ready.
