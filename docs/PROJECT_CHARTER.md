# Project charter

## Vấn đề

Công cụ KPH hiện tại là PWA tĩnh phục vụ từng thiết bị, chưa có catalog dùng
chung, tài khoản, cách ly dữ liệu cửa hàng hoặc quản trị toàn chuỗi. Hệ thống mới
cần giảm thao tác nhập bằng quét barcode và tạo nền dữ liệu tin cậy cho vận hành
nhiều cửa hàng.

## Mục tiêu sản phẩm

- Nhân viên quét barcode để nhận SKU, tên sản phẩm và NCC chính xác.
- Lập phiếu KPH nhanh trên thiết bị di động, kể cả khi kết nối không ổn định.
- Mỗi cửa hàng chỉ truy cập dữ liệu được cấp quyền.
- Cửa hàng trưởng quản lý dữ liệu của cửa hàng.
- Admin chuỗi quản lý catalog, cửa hàng, tài khoản và tra cứu tổng hợp.
- Import hàng nghìn dòng SKU có validation, audit và khả năng truy vết.
- Giữ tương thích nghiệp vụ ngày và định dạng Excel đã vận hành.

## Không phải mục tiêu ban đầu

- Thay thế ERP/POS hoặc master data management toàn doanh nghiệp.
- Realtime analytics hoặc data warehouse.
- Microservice/multi-region.
- Ứng dụng native iOS/Android.
- Tự xây identity provider doanh nghiệp.

## Mục tiêu kỹ thuật

- Tuân theo chuẩn phổ biến và dùng công nghệ phù hợp với contract thay vì tối ưu
  số lượng dependency hoặc độ ngắn của implementation.
- Dễ triển khai, quan sát, backup/restore, nâng cấp và xử lý sự cố bởi người tiếp
  quản không phụ thuộc lịch sử chat.
- Dễ bảo trì bằng ranh giới module rõ, test tương xứng rủi ro và quyết định có
  điều kiện xem xét lại.
- Tránh cả overengineering lẫn underengineering theo
  [nguyên tắc kỹ thuật](ENGINEERING_PRINCIPLES.md).

## Nhóm người dùng

- Nhân viên cửa hàng.
- Cửa hàng trưởng.
- Quản trị catalog.
- Quản trị chuỗi.
- Người kiểm toán/chỉ đọc trong giai đoạn sau.

## Chỉ số pilot

- Lookup barcode chính xác và không trả nhiều kết quả.
- Không có truy cập chéo cửa hàng trong security tests.
- Không tạo phiếu trùng khi retry đồng bộ.
- Tỷ lệ đồng bộ thành công sau khi có mạng trở lại đạt mục tiêu pilot đã chốt.
- Thời gian tạo phiếu và tỷ lệ phải nhập tay giảm so với công cụ cũ.
- Export Excel đạt golden test.

Giá trị mục tiêu cụ thể được xác lập sau khi đo baseline tại cửa hàng pilot.
