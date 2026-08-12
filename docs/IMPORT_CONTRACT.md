# Hợp đồng import catalog

## Định dạng đầu vào hiện tại

CSV hoặc workbook XLSX có một bảng với các header sau; importer trim khoảng trắng và so khớp
không phân biệt hoa thường nhưng không tự đoán cột không rõ nghĩa:

| Header | Bắt buộc | Kiểu logic |
|---|---:|---|
| `NCC` | Có | Chuỗi identifier |
| `Tên NCC` | Có | Chuỗi |
| `UPC` | Có | Chuỗi identifier |
| `SKU` | Có | Chuỗi identifier |
| `Tên sản phẩm` | Có | Chuỗi |

Không đưa workbook thật vào repository. Profile file vận hành hiện tại và các
quy tắc numeric-cell/header whitespace nằm ở
[Excel compatibility](legacy/EXCEL_COMPATIBILITY.md). Test dùng fixture tổng hợp
gồm barcode 13 và 14 chữ số, leading zero và các trường hợp xung đột.

## Pipeline

```text
Upload → Parse → Normalize → Validate → Preview → Publish
```

- Upload lưu checksum và metadata file.
- Parse không chuyển identifier qua floating point. Numeric cell hợp lệ được đọc
  bằng biểu diễn text exact trước normalization; cell scientific/formula/error hoặc
  precision không bảo toàn là row error.
- Normalize chỉ trim/Unicode/canonicalization đã công bố; giữ raw payload.
- Validate trả lỗi theo dòng và lỗi toàn batch.
- Preview không làm thay đổi catalog published.
- Publish chạy transaction và tạo `catalog_version` mới.

Giới hạn mặc định của preview là 10 MiB cho file và 10.000 dòng dữ liệu (không
tính header). Giới hạn phải được áp dụng trước khi staging; file hoặc batch vượt
giới hạn bị từ chối và không tạo `catalog_version`.

## Validation

### Chặn publish

- Thiếu header hoặc trường bắt buộc.
- Barcode chứa giá trị không được policy chấp nhận.
- Cùng barcode ánh xạ tới nhiều SKU/sản phẩm/NCC khác nhau.
- Cùng SKU có tên sản phẩm không nhất quán trong cùng batch.
- File không đọc được hoặc vượt giới hạn đã cấu hình.

### Hợp lệ/cảnh báo

- Nhiều barcode cùng một SKU là hợp lệ.
- Một NCC có thể cung cấp nhiều SKU/sản phẩm và không tạo warning chỉ vì quan hệ
  một NCC → nhiều sản phẩm.
- Dòng lặp hoàn toàn được gộp và cảnh báo.
- Barcode checksum sai: policy chặn/cảnh báo cần được chốt từ dữ liệu vận hành.
- SKU có nhiều NCC: giữ trong staging; cần quy tắc NCC primary trước khi publish.

## Idempotency

- Cùng checksum đã publish không tạo phiên bản trùng nếu không có override có
  audit.
- Retry publish cùng batch không tạo dữ liệu trùng.

## Khả năng mở rộng

Giai đoạn đầu xử lý trong process nếu SLA đáp ứng. API và schema vẫn dùng batch
status để có thể chuyển sang worker/queue sau này mà không đổi contract UI.
