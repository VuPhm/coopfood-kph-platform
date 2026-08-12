# Kế hoạch khai thác hệ thống legacy

## Nguồn tham chiếu

Repository legacy nằm ngoài project mới tại:

```text
/Users/vup/Documents/tool-kph
```

Nhánh nguồn triển khai hiện tại: `codex/deploy-single-pages`.

Hệ thống mới không copy nguyên bundle/minified source. Legacy được dùng làm
reference implementation để trích xuất hai tài sản độc lập:

1. UI DNA — ngôn ngữ giao diện và interaction patterns đáng giữ.
2. Business DNA — hành vi nghiệp vụ phải được bảo toàn bằng test/fixtures.

## Nguyên tắc migration

- Inventory trước, implement sau.
- Mỗi hành vi legacy được phân loại: `giữ nguyên`, `cải tiến có chủ đích`, hoặc
  `loại bỏ có xác nhận`.
- Không coi CSS selector hoặc minified symbol là contract.
- Không đổi nghiệp vụ để phù hợp component/framework mới.
- Hệ thống mới có thể cải thiện accessibility, responsive behavior và design
  tokens miễn không làm mất affordance quen thuộc hoặc nghiệp vụ.
- Mọi khác biệt có tác động người dùng cần acceptance criteria hoặc ADR.

## Artefact cần tạo trước khi xây UI KPH mới

- `docs/legacy/UI_DNA.md`.
- `docs/legacy/BEHAVIOR_INVENTORY.md`.
- `docs/legacy/SCREEN_MAP.md`.
- `docs/legacy/EXCEL_COMPATIBILITY.md`.
- `docs/legacy/GOLDEN_FIXTURES_PLAN.md`.
- Screenshot baseline desktop/mobile của các luồng chính.
- Golden fixtures cho ngày, phiếu, ảnh và Excel.

Không đưa dữ liệu thật hoặc ảnh vận hành nhạy cảm vào Git. Screenshot/fixture phải
dùng dữ liệu tổng hợp.

## UI DNA cần trích xuất

### Visual language

- Màu thương hiệu và semantic colors.
- Typography scale, density, spacing, radius, shadow và border.
- Iconography và cách biểu thị trạng thái.
- Desktop/mobile breakpoints và vùng safe-area iOS.

### Components

- App/workspace header và store identity.
- Hai loại phiếu TPCN/TPTS.
- Form field, date input/picker, radio/card choices.
- KPH table và mobile cards.
- Modal, confirm dialog, empty/error/loading states.
- Image capture/preview/viewer.
- Barcode scanner và fallback nhập/máy quét cầm tay.
- Lookup result/timeline và export confirmation.

### Interaction rules

- Focus/keyboard/Escape/overlay behavior.
- Modal scroll locking.
- Camera permission/retry/switch camera.
- Date synchronization và lookup refresh.
- Selection/bulk export/delete.
- PWA install/update/offline affordance.

Kết quả không chỉ là bảng màu; phải mô tả điều gì tạo cảm giác “đúng Tool KPH” và
điều gì chỉ là nợ kỹ thuật legacy.

## Business DNA cần bảo toàn

- `dd/mm/yyyy`, local business date và quy tắc hạn lùi.
- TPCN/TPTS, tình trạng/biện pháp và field conditional.
- Tối đa ba ảnh, định dạng/ratio/thứ tự ảnh.
- Store identity và người phát hiện gần đây ở phạm vi phù hợp.
- Excel: thứ tự cột, logo/store, ảnh, protection và công thức/format liên quan.
- Barcode scan tự điền catalog; lookup phải trả không quá một product.
- Formula injection protection khi export.
- Validation/error messages có ý nghĩa tương đương.

## Login và authorization mới

Legacy chưa có login server-side. Hệ thống mới phải thêm login mà không làm thay
đổi ngầm business flow:

- Store identity lấy từ membership/session sau đăng nhập, không cho nhân viên tự
  đổi tùy ý như local profile.
- Người phát hiện mặc định từ tài khoản; chỉ cho chọn/ghi thay khi quyền cho phép.
- Role ban đầu: employee, store manager, catalog admin, chain admin.
- Tenant isolation ở backend; không chỉ ẩn UI.
- Tạm thời chỉ `STORE_MANAGER` (CHT) đúng membership được sửa, duyệt hoặc vô hiệu
  hóa phiếu; backend phải kiểm role × store. Cửa sổ thời gian và override khẩn cấp
  vẫn cần quyết định trước feature tương ứng.

Nếu yêu cầu “login nghiệp vụ” thực chất là “logic nghiệp vụ”, cả hai đều đã được
bao phủ: login/authorization mới và business logic legacy đều là release gate.

## Gate

Không bắt đầu làm lại màn hình KPH chính cho tới khi inventory tối thiểu hoàn tất
và business golden tests được xác định. Foundation/catalog/auth có thể tiến hành
song song nếu không thay đổi UI contract.

Baseline inventory và fixture plan đã được trích ngày 2026-08-12; xem
[UI DNA](legacy/UI_DNA.md),
[behavior inventory](legacy/BEHAVIOR_INVENTORY.md),
[screen map](legacy/SCREEN_MAP.md) và
[Excel compatibility](legacy/EXCEL_COMPATIBILITY.md),
[kế hoạch golden fixtures](legacy/GOLDEN_FIXTURES_PLAN.md). Gate chỉ đóng khi
fixture/screenshot cần thiết được phê duyệt và test tương ứng chạy được; tài liệu
inventory một mình chưa đủ để bắt đầu KPH UI.
