# Tương thích Excel: catalog input và export KPH

## Phạm vi và provenance

Tài liệu này tách rõ hai artefact Excel để không suy diễn nhầm giao diện hoặc
layout export từ file import catalog:

- **Input catalog vận hành, read-only:** `file mẫu 12.08.xlsx` do nghiệp vụ cung
  cấp, nằm ngoài repository mới. Đã khảo sát ngày 2026-08-12; không copy file hay
  dòng dữ liệu vào Git.
- **Excel export KPH:** lấy legacy read-only làm reference implementation và
  template/logo approved làm provenance theo ADR-0006. Golden export dùng input,
  expected structure và ảnh tổng hợp, không dùng workbook vận hành.

## Profile file import đã khảo sát

Workbook có một sheet `Sheet1`, một header row và 91 dòng catalog có dữ liệu. Nó
không phải template export: không có title, logo, form sheet hay interaction/UI
DNA để tái sử dụng. Presentation chỉ là bảng lưới đơn giản; UI mới tiếp tục lấy
DNA từ [UI DNA](UI_DNA.md), không lấy từ workbook này.

Header quan sát được (sau trim):

| Header canonical | Header trong file | Kiểu cell quan sát | Hợp đồng importer |
|---|---|---|---|
| `NCC` | `NCC` | Numeric | Đọc display/raw text thành `supplier_code` string |
| `Tên NCC` | `Tên NCC` | Text | Trim/canonicalize theo contract, giữ raw payload |
| `UPC` | `UPC` | Numeric | Đọc display/raw text thành `barcode` string, không qua float hoặc scientific notation |
| `SKU` | `SKU` | Numeric | Đọc display/raw text thành `sku_code` string |
| `Tên sản phẩm` | `Tên sản phẩm ` (có khoảng trắng cuối) | Text | Trim header rồi match case-insensitive |

Trong file khảo sát, 91 UPC đều unique; có 85 SKU và sáu SKU có hai UPC. Có 40
NCC và 84 tên sản phẩm distinct. Tập dữ liệu này chưa chứng minh quan hệ một NCC
cung cấp nhiều sản phẩm, nên policy đó phải được kiểm bằng fixture tổng hợp thay
vì suy diễn từ sample nhỏ.

Không có leading zero ở ba identifier trong sample này, nhưng đó **không** phải
lý do được phép đổi identifier sang number. Fixture phải vẫn bao phủ leading zero,
14-digit barcode và cell text/numeric để chống mất dữ liệu ở nguồn sau này.

## Ràng buộc importer F2

- Header được trim trước khi đối chiếu case-insensitive; header ngoài năm cột
  canonical không tự đoán nghĩa.
- Reader phải phân biệt cell numeric và text, nhưng chuẩn hóa cả hai thành string
  trước validation/persist; không chuyển qua `double`, JavaScript `Number` hay
  floating-point parser khác.
- Numeric cell chỉ được chấp nhận khi có biểu diễn decimal không mơ hồ. Scientific
  notation, formula/error cell hoặc precision không bảo toàn phải thành row error,
  không được tự sửa mã.
- Batch source được lưu raw/normalized payload và checksum theo
  [hợp đồng import](../IMPORT_CONTRACT.md); file vận hành không vào fixture hay log.
- Chỉ catalog published mới xuất hiện trong store barcode lookup `0 hoặc 1`.

## Export KPH và logo

Các layout export hiện hữu (16 cột logic, vùng ảnh O:Q, người duyệt R, protection
và formula-injection guard) tiếp tục được mô tả ở
[behavior inventory](BEHAVIOR_INVENTORY.md) và kiểm bởi
[golden fixture plan](GOLDEN_FIXTURES_PLAN.md). File import trên không thay thế
mẫu export approved.

## Intake asset tạm thời

Logo approved từ legacy là `assets/images/coopfood-logo.png`: PNG RGBA 1024×550,
264 KiB, SHA-256 `fa3d5a219e9137bbb34c5fc340363827f9b18c8aa62c499d62c260e937708dde`.
Nó là wordmark sáng trên nền trong suốt, do đó chỉ dùng trên nền có contrast phù
hợp hoặc với biến thể approved khác.

Logo **chưa được copy** vào repository mới ở F1. Khi một slice UI/Excel có nhu
cầu thực tế, intake phải copy đúng asset đã duyệt, ghi source commit/hash, review
render desktop/mobile/XLSX và thêm test/acceptance criteria. Không intake ảnh
cửa hàng, workbook vận hành hoặc dữ liệu catalog thật làm asset tạm.
