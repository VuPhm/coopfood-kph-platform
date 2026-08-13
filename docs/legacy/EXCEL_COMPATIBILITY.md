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

Legacy không track workbook/template `.xlsx`. Form export được sinh bằng ExcelJS
trong `assets/js/app.js` tại commit `c459297`; vì vậy layout dưới đây là
**generated legacy baseline**, chưa phải template export approved.

### Layout đã trích xuất và chốt làm baseline

- Một worksheet cho một loại phiếu; tên là `Thực phẩm khô & khác` hoặc
  `Thực phẩm tươi sống`; landscape, fit-to-width 1, footer `BM-331.CF`, `Lần ban
  hành: 01`, `Trang &P / &N`.
- A1/A2/A3 lần lượt là công ty, `CO.OP FOOD: <store name>`, `STORE: <store code>`;
  title ở hàng 5; header hai tầng ở hàng 7–8.
- 16 cột logic giữ thứ tự như fixture. Sau bước gắn ảnh, A5:P5 thành A5:R5,
  O7:Q8 là vùng `ẢNH MINH CHỨNG`, R7:R8 là `BĐH THEO DÕI XỬ LÝ`.
- O/P/Q có tối đa ba ảnh theo thứ tự; ảnh fit giữ tỷ lệ trong row height 105.
  Legacy dùng Blob ảnh đã đi qua `image-stamp.js`, nên export baseline dùng
  stamped JPEG, không dùng original.
- Protection dùng password ngẫu nhiên và spin count 100000; không kiểm raw hash.
  Chuỗi nguy hiểm sau trim-left được prefix apostrophe để chống formula injection.

### Kết luận provenance

`assets/images/coopfood-logo.png` có trong repo legacy, nhưng code export không
chèn logo vào workbook. Không có bằng chứng từ repo cũ để chốt logo trong form.
Do đó repo mới chỉ chốt descriptor/fixture cấu trúc; chưa copy workbook/logo
vào runtime và chưa mở export/full approval. Product review phải duyệt một render
synthetic, template/provenance/logo (nếu cần), và policy approver/phạm vi
store/audit trước khi enable.

Các layout này được kiểm bởi [behavior inventory](BEHAVIOR_INVENTORY.md) và
[golden fixture plan](GOLDEN_FIXTURES_PLAN.md); file import catalog không thay
thế form export.

## Intake asset tạm thời

Logo approved từ legacy là `assets/images/coopfood-logo.png`: PNG RGBA 1024×550,
264 KiB, SHA-256 `fa3d5a219e9137bbb34c5fc340363827f9b18c8aa62c499d62c260e937708dde`.
Nó là wordmark sáng trên nền trong suốt, do đó chỉ dùng trên nền có contrast phù
hợp hoặc với biến thể approved khác.

Logo **chưa được copy** vào repository mới ở F1. Khi một slice UI/Excel có nhu
cầu thực tế, intake phải copy đúng asset đã duyệt, ghi source commit/hash, review
render desktop/mobile/XLSX và thêm test/acceptance criteria. Không intake ảnh
cửa hàng, workbook vận hành hoặc dữ liệu catalog thật làm asset tạm.
