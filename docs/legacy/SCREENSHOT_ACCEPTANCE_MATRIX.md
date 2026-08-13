# Ma trận duyệt screenshot tổng hợp F4

## Mục đích và trạng thái

Đây là danh sách acceptance cho screenshot baseline của Store PWA trước khi mở
KPH UI chính. Ma trận dùng dữ liệu tổng hợp, không phải screenshot đã duyệt.
Trạng thái hiện tại của toàn bộ scenario là `pending-product-review`; không tự
đổi thành `approved` theo implementation hoặc snapshot chạy local.

Screenshot chỉ được tạo sau khi Store PWA có runtime tương ứng. Khi đó mỗi ảnh
phải ghi viewport, browser/runtime, seed synthetic, commit và trạng thái
`prefers-reduced-motion`; không commit ảnh có dữ liệu thật.

Khi chạy local, đặt `VITE_DEMO_BUSINESS_DATE=2026-01-16` trước khi khởi động
Store PWA để đóng băng ngày hiển thị/default. Cấu hình chỉ dành cho evidence,
không làm thay đổi business date backend.

## Synthetic seed cố định

| Field | Giá trị |
|---|---|
| Store | `CF-DEMO-001` / `Co.op Food Demo 01` |
| Actor | `Nguyễn An Demo` |
| Supplier | `NCC-0007` |
| SKU | `SKU-000042` |
| Barcode | `0890123456789` |
| Product | `Sản phẩm thử nghiệm 01` |
| Business clock | `2026-01-16`, timezone `Asia/Ho_Chi_Minh` |
| Color scheme | light |
| Motion | reduced-motion scenario riêng; baseline không chụp giữa animation |

## Viewport và scenario

| ID | Viewport | State cần chụp | Trace | Expected evidence | Status |
|---|---:|---|---|---|---|
| SS-D-001 | 1440×900 | Workspace rỗng | KPH-01, ID-05, UI-01 | Brand, store từ session, hai entry **Thực phẩm khô & khác** / **Thực phẩm tươi sống** (enum `TPCN`/`TPTS` không hiển thị), empty state rõ scope | pending-product-review |
| SS-D-002 | 1440×900 | TPCN history có selection | UI-01–03, XLSX-01 | Tab/count, table desktop, selection, export/invalidate affordance | pending-product-review |
| SS-D-003 | 390×844 | TPTS card list | KPH-03, UI-01–02 | Mobile card, choice/type context, thao tác không tràn safe area | pending-product-review |
| SS-D-004 | 390×844 | Create TPCN đầu modal | KPH-02, KPH-04, KPH-08 | Default date/quantity/unit/options, modal header/footer | pending-product-review |
| SS-D-005 | 390×844 | Create TPCN cuối modal | KPH-06, KPH-07, IMG-01 | Conditional `Khác`, 1–3 thumbnails, validation/status gần actions | pending-product-review |
| SS-D-006 | 360×800 | Narrow choice grid | KPH-02–07, UI-07 | Card vẫn chạm được, không cắt label, reduced-motion không nhảy layout | pending-product-review |
| SS-D-007 | 390×844 | Date picker open/invalid | DATE-10, DATE-11 | Trigger-only picker, `dd/mm/yyyy`, close bằng ngoài/Escape, không overwrite partial | pending-product-review |
| SS-D-008 | 1440×900 | Lookup safe/warning/danger/expired | DATE-03–06, DATE-12 | Result card ổn định, màu semantic, timeline bốn mốc, HSD precedence | pending-product-review |
| SS-D-009 | 390×844 | Scanner permission denied/not-found | SCAN-01–07 | Retry và manual fallback, `NOT_FOUND`, không product-picker nhiều kết quả | pending-product-review |
| SS-D-010 | 390×844 | Catalog found | SCAN-05–06, KPH-15 | Barcode, SKU, tên, NCC được điền; snapshot intent hiển thị rõ | pending-product-review |
| SS-D-011 | 1440×900 | Image lightbox 1/3 ảnh | IMG-01, IMG-07, IMG-09 | Thứ tự ảnh, contain, close/Escape, original/stamped distinction không lộ private URL | pending-product-review |
| SS-D-012 | 1440×900 | Export/invalidate confirm | UI-03, XLSX-01, ID-06 | Summary count/type/store, reason required cho invalidate, action danger phân biệt | pending-product-review |
| SS-D-013 | 390×844 | Focus-visible/modal restore | UI-04–07 | Focus trap/restore, Escape policy, scroll lock, reduced-motion | pending-product-review |
| SS-D-014 | 390×844 | Offline/online/update/sync states | PWA-03–05 | Toast/page state không giả làm source of truth; pending/error phân biệt | pending-product-review |

## Quy trình approval

1. Store PWA runtime tạo scenario từ seed trên và ghi screenshot artifact path
   ngoài repository hoặc trong thư mục artifact CI.
2. Reviewer kiểm tra copy, semantic state, responsive layout, focus và
   intentional deviation so với UI DNA; không approve chỉ vì pixel diff pass.
3. Nếu khác biệt có tác động người dùng, thêm acceptance criteria hoặc cập nhật
   behavior inventory trước khi đổi expected.
4. Chỉ khi product/tech owner ký duyệt mới chuyển từng dòng sang `approved` và
   link artifact/commit; chưa được auto-update golden.

## Ranh giới gate

- Ma trận này không tạo KPH UI, scanner, image pipeline, offline sync hay
  mutation.
- `pending-product-review` là trạng thái trung thực cho tới khi có artifact và
  người duyệt; vì vậy KPH UI chính vẫn bị gate.
- Seed và trace phải đồng nhất với
  [`fixture-manifest.json`](../../backend/src/test/resources/golden/fixture-manifest.json)
  và [screen map](SCREEN_MAP.md).
