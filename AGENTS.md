# Hướng dẫn cho coding agent

Áp dụng cho toàn bộ repository Co.op Food KPH Platform.

## Thứ tự đọc bắt buộc

1. `docs/CURRENT_STATE.md` — trạng thái thực tế, không suy đoán từ roadmap.
2. `docs/NEXT.md` — mục tiêu đang được phép thực hiện.
3. `docs/ENGINEERING_PRINCIPLES.md` — tiêu chí chọn giải pháp và công nghệ.
4. Tài liệu domain/module liên quan.
5. ADR đã chấp nhận trong `docs/adr/`.

Nếu tài liệu mâu thuẫn: hợp đồng nghiệp vụ và ADR được chấp nhận ưu tiên hơn
roadmap; dừng và ghi rõ mâu thuẫn nếu không thể giải quyết an toàn.

## Ranh giới sản phẩm

- Đây là hệ thống mới; không sửa repository Pages cũ từ repository này.
- Kiến trúc mục tiêu là modular monolith, không tạo microservice nếu chưa có ADR.
- Store PWA và Admin Web là hai entry point nhưng dùng chung API contract.
- Backend là nơi quyết định authorization và tính toàn vẹn dữ liệu.
- PostgreSQL là nguồn dữ liệu trung tâm; IndexedDB chỉ là cache/outbox phía máy.
- Repository `/Users/vup/Documents/tool-kph` là reference legacy read-only để
  trích xuất UI DNA và business behavior; không chỉnh sửa từ project này.

## Hợp đồng không được thay đổi ngầm

- Ngày hiển thị/nhập là `dd/mm/yyyy`, timezone nghiệp vụ
  `Asia/Ho_Chi_Minh`; backend lưu ngày nghiệp vụ bằng kiểu ngày, không lưu chuỗi.
- `shelfLife = HSD - NSX + 1`; dưới 10 ngày thì hạn lùi bằng HSD.
- `HSD` phải sau `NSX`; `HSD == NSX` là validation error.
- Từ 10 ngày: hạn lùi `round(20%)`; cảnh báo là
  `round(40%) - round(20%)`; sau HSD luôn hết hạn.
- Giữ hai loại phiếu TPCN/TPTS, tối đa ba ảnh và định dạng Excel đã được nghiệm
  thu từ hệ thống hiện tại.
- Barcode, SKU và mã NCC là identifier dạng chuỗi, không dùng kiểu số.
- Một barcode active chỉ ánh xạ tới một sản phẩm active; một SKU có thể có
  nhiều barcode.
- Lookup barcode trả `0 hoặc 1`, không trả danh sách để người dùng chọn.
- Barcode không tìm thấy cho phép quét lại hoặc fallback nhập tay có trạng thái
  `NOT_FOUND`; không được suy diễn product.
- Phiếu KPH phải giữ snapshot catalog tại thời điểm tạo.
- UI mới phải giữ các interaction/affordance đã được chấp nhận trong UI DNA;
  mọi khác biệt có tác động người dùng cần acceptance criteria.
- Login/role/store membership mới không được làm thay đổi ngầm logic KPH/date/
  image/Excel; store identity và detected-by chuyển sang session theo quyền.
- Nội dung condition/resolution `Khác` là optional; `STORE_MANAGER` đúng membership
  là role tạm thời duy nhất được sửa, duyệt hoặc vô hiệu hóa phiếu.
- Giữ private cả ảnh gốc và ảnh stamped theo vòng đời phiếu; Excel/logo approved
  lấy legacy read-only làm provenance, không đưa file vận hành thật vào Git.

## Quy tắc thay đổi

1. Làm theo vertical slice nhỏ: migration → backend → client → test → docs.
2. Chỉ một thay đổi schema đang hoạt động tại một thời điểm; migration đã merge
   không được sửa, phải thêm migration mới.
3. Thay đổi public API phải cập nhật OpenAPI và generated client trong cùng PR.
4. Thay đổi kiến trúc, dependency nền hoặc hợp đồng dữ liệu cần ADR.
5. Chọn giải pháp theo `docs/ENGINEERING_PRINCIPLES.md`: không né framework,
   thư viện hay hạ tầng phù hợp chỉ để giảm số dependency; đồng thời không thêm
   Redis, queue, search engine, microservice, Kubernetes hoặc abstraction nền
   khi chưa có bằng chứng phù hợp và ADR. Bằng chứng có thể đến từ nghiệp vụ,
   bảo mật, chuẩn tích hợp, độ tin cậy, vận hành, bảo trì, provider hoặc tải.
6. Không log secret, mật khẩu, session, ảnh hoặc dữ liệu cá nhân đầy đủ.
7. Không đưa file dữ liệu thật vào repository; fixture phải tổng hợp hoặc ẩn danh.
8. Không vô hiệu hóa test/bảo mật để làm CI xanh.

## Definition of Done

- Acceptance criteria của task đã đạt.
- Unit/integration/security test tương xứng với rủi ro đã chạy.
- Migration có thể áp dụng từ database sạch.
- Không tạo đường truy cập chéo cửa hàng.
- Logging/audit phù hợp và không lộ dữ liệu nhạy cảm.
- `docs/CURRENT_STATE.md`, `docs/NEXT.md`, changelog hoặc ADR được cập nhật khi
  thay đổi thực tế làm chúng lỗi thời.
- `./scripts/check-docs.sh` và các lệnh kiểm tra module đã chạm đều thành công.

## Bàn giao giữa agent

Mỗi lần bàn giao phải nêu:

- Kết quả đã hoàn thành và file đã thay đổi.
- Lệnh kiểm tra đã chạy, kết quả.
- Giả định hoặc quyết định mới.
- Rủi ro/blocker còn lại.
- Bước nhỏ tiếp theo, không mô tả chung chung.
