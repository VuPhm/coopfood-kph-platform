# ADR-0006: Chính sách vận hành phiếu KPH giai đoạn MVP

- Trạng thái: Accepted
- Ngày: 2026-08-12
- Người quyết định: Nhóm nghiệp vụ Co.op Food KPH

## Bối cảnh

Baseline legacy để lại một số tình huống cần quyết định trước khi làm catalog,
identity và KPH UI: barcode không tìm thấy, biên ngày cùng ngày, nội dung `Khác`,
quyền thao tác phiếu, chứng cứ ảnh và template Excel/logo. Không để UI hoặc schema
tự chọn các behavior này theo implementation thuận tiện.

## Quyết định

- Khi barcode lookup không tìm thấy product, người dùng có thể quét lại. Nếu chọn
  nhập tay, form cho phép fallback manual nhưng phải giữ barcode đã quét (nếu có)
  và trạng thái lookup `NOT_FOUND`; không mở danh sách product để chọn.
- `HSD` phải **sau** `NSX`. `HSD == NSX` là validation error; không tạo kết quả
  hạn lùi cho input này.
- Khi condition hoặc resolution là `Khác`, nội dung chi tiết là optional. Giá trị
  trống được biểu diễn bằng nhãn `Khác`/`KHÁC` tương ứng, nhất quán với legacy.
- Tạm thời chỉ `STORE_MANAGER` (cửa hàng trưởng, gọi tắt CHT) có membership tại
  đúng cửa hàng của phiếu mới được sửa, duyệt hoặc vô hiệu hóa phiếu. Các role khác,
  kể cả `CHAIN_ADMIN`, không nhận quyền KPH này một cách ngầm định. Vô hiệu hóa vẫn
  cần lý do và audit; không hard delete phiếu đã đồng bộ.
- Mỗi ảnh KPH giữ private cả bản gốc đã upload và bản stamped dẫn xuất, theo vòng
  đời phiếu; chưa có auto-expiry trong MVP. Bản stamped không thay thế evidence bản
  gốc và client timestamp không phải audit timestamp đáng tin cậy.
- Mẫu Excel và logo approved lấy repository legacy read-only làm provenance. Chỉ
  mô tả/canonical fixture tổng hợp và asset đã được duyệt mới được đưa sang repo
  mới; không commit workbook vận hành, dữ liệu thật hoặc ảnh nhạy cảm.
- Một NCC có thể cung cấp nhiều sản phẩm. Quy tắc nhiều NCC cho cùng một SKU/product
  và cách chọn NCC primary vẫn là quyết định riêng, chưa được suy diễn từ ADR này.

## Hệ quả

- F2 cần contract test lookup `0/1`, không tìm thấy → quét lại/manual có flag; F4
  cần hiển thị affordance tương ứng theo UI DNA.
- Validator ngày và golden fixture phải reject cùng ngày, dù công thức inclusive có
  thể biểu diễn shelf life một ngày về mặt toán học.
- F3 phải có ma trận authorization chứng minh chỉ CHT đúng membership được thực
  hiện ba mutation KPH nói trên; UI visibility không thay cho backend enforcement.
- Data model/media module sau này cần hai reference private (original và stamped),
  thứ tự ảnh và audit, không chỉ URL output đã stamp.
- Golden Excel không được so raw workbook legacy; phải trích cấu trúc/logo approved
  thành expectation tổng hợp và review render.

## Ngoài phạm vi và điều kiện xem xét lại

- Không quyết định cửa sổ thời gian sửa/duyệt, role override khẩn cấp, thời hạn
  retention sau MVP, hay policy primary supplier. Các phần đó cần quyết định nghiệp
  vụ mới trước implementation.
- Nếu cần cho `CHAIN_ADMIN` hoặc role khác thao tác KPH, hay đổi manual fallback
  thành bắt buộc/chặn, phải có ADR/acceptance criteria mới và security tests tương
  ứng.
