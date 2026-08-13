# Hợp đồng bàn giao presentation Store PWA

## Mục đích

Repo cũ `/Users/vup/Documents/tool-kph` là nguồn read-only để trích UI DNA và
behavior. Presentation có thể được chuyển sang từ repo cũ ở round sau, nhưng
không được kéo bundle minified, localStorage profile hoặc memory-only record vào
repo mới. API, session/store authority, lifecycle và accessibility policy của repo
mới vẫn là nguồn sự thật.

## Biên ổn định

Store PWA hiện giữ các `data-testid` trong `apps/store-pwa/index.html` để làm
handoff seam. Chúng không phải yêu cầu giữ nguyên DOM/CSS; khi thay presentation,
implementation mới phải giữ các seam hoặc cập nhật contract/test cùng round:

| Seam | Trách nhiệm |
|---|---|
| `login-view` | Login/session gate |
| `kph-workspace` | Authenticated KPH shell |
| `store-context` | Store identity do session/membership quyết định |
| `kph-create-actions` | Hai entry TPCN/TPTS |
| `kph-history` / `kph-type-tabs` | Lịch sử, filter loại và count |
| `kph-select-all` / `kph-invalidate-action` | Selection và lifecycle action |
| `kph-create-modal` / `kph-barcode-lookup` / `kph-photo-upload` | Create flow, lookup và 1–3 ảnh |
| `kph-invalidate-modal` | Reason-required invalidation |

Các seam `*-backdrop` dùng để kiểm tra open/close, focus restore và Escape; không
được dùng để bypass backend authorization.

## Quy tắc round chuyển UI

1. Đối chiếu từng screen/state với [screen map](SCREEN_MAP.md) và
   [behavior inventory](BEHAVIOR_INVENTORY.md) trước khi thay markup.
2. Giữ API client và payload contract; presentation không tự quyết định actor,
   store, role hoặc lifecycle state.
3. Giữ accessible name, keyboard/focus behavior và các state `found`,
   `NOT_FOUND`, validation, saving, invalidated; visual diff có tác động phải
   có acceptance criteria.
4. Chạy `npm run check:store`, `npm run test:store`, `npm run build:store`,
   `npm run check:store-ui-contract` và browser smoke synthetic trước khi bàn
   giao.
5. Không chuyển trạng thái `pending-product-review` sang `approved` bằng test
   hoặc snapshot tự động; product/tech owner vẫn phải duyệt từng scenario.
