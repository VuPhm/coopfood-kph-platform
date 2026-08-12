# ADR-0003: Barcode lookup trả tối đa một product

- Trạng thái: Accepted
- Ngày: 2026-08-12

## Bối cảnh

Dữ liệu mẫu đúng có 91 UPC và 85 SKU. Một số SKU có nhiều UPC nhưng không có UPC
nào trỏ tới nhiều SKU. Luồng cửa hàng cần quét nhanh, không hiển thị danh sách mơ
hồ.

## Quyết định

- Barcode và SKU lưu dạng chuỗi.
- Một SKU có thể có nhiều barcode.
- Một barcode active trong catalog published chỉ trỏ tới một product active.
- Lookup trả `0 hoặc 1`, không trả collection.
- Import chặn publication nếu một barcode ánh xạ tới nhiều product.

## Hệ quả

- UX quét xác định.
- Database/importer phải cưỡng chế uniqueness.
- Nếu dữ liệu tương lai thật sự cần barcode dùng chung, phải có ADR mới và không
  được âm thầm đổi API thành trả danh sách.
