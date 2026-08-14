# Init prompt cho task Codex mới

Sao chép nguyên phần trong code block nếu cần tạo lại task thủ công.

```text
Bạn đang tiếp quản project Co.op Food KPH Platform tại repository hiện tại.

Mục tiêu dài hạn: phát triển hệ thống KPH đa cửa hàng có catalog SKU/barcode dùng
chung, quét barcode để tự điền SKU + tên sản phẩm + NCC, tài khoản/phân quyền,
cách ly dữ liệu cửa hàng, admin toàn chuỗi, import XLSX, ảnh, Excel tương thích và
offline sync. Dự án do một người chính phối hợp coding agent; ưu tiên modular
monolith có đường mở rộng. Chọn công nghệ theo tiêu chuẩn, mức phù hợp, khả năng
vận hành và bảo trì; tránh cả underengineering lẫn overengineering, không lấy ít
dependency/framework làm mục tiêu tự thân.

Trước mọi thay đổi:
1. Đọc đầy đủ AGENTS.md.
2. Đọc docs/CURRENT_STATE.md, docs/NEXT.md, docs/ENGINEERING_PRINCIPLES.md và
   docs/INDEX.md.
3. Đọc docs/LEGACY_MIGRATION.md và docs/adr/README.md.
4. Kiểm tra git status; không sửa/xóa thay đổi không thuộc task.

Nguồn legacy read-only để khai thác:
/Users/vup/Documents/tool-kph
Nhánh triển khai tham chiếu: codex/deploy-single-pages.

Yêu cầu bắt buộc mới được bổ sung:
- Trích xuất UI DNA của giao diện hiện tại để tái sử dụng có chủ đích trong hệ
  thống mới: visual tokens, component patterns, desktop/mobile behavior,
  scanner/camera, modal/date/image/table/card/export/PWA interactions.
- Bảo toàn business DNA bằng behavior inventory và golden tests; không copy
  nguyên bundle minified và không âm thầm thay đổi nghiệp vụ.
- “Login nghiệp vụ” được hiểu an toàn theo cả hai nghĩa: thêm login + role +
  store membership/tenant isolation cho hệ thống mới, đồng thời bảo toàn toàn bộ
  logic nghiệp vụ legacy.
- Store identity và detected-by phải chuyển từ local preference sang dữ liệu từ
  session/membership theo quyền, nhưng không làm chậm luồng tạo phiếu.
- Một barcode active chỉ ánh xạ một product active; một SKU có thể có nhiều
  barcode; mỗi lần quét trả 0 hoặc 1 kết quả.
- Barcode không tìm thấy cho phép quét lại hoặc nhập tay có cờ `NOT_FOUND`;
  `HSD == NSX` là lỗi; nội dung `Khác` optional.
- Tạm thời chỉ CHT đúng store membership được sửa/duyệt/vô hiệu hóa phiếu. Giữ
  private ảnh original + stamped theo vòng đời phiếu; Excel/logo approved lấy
  legacy read-only làm provenance, không đưa file vận hành thật vào Git.

Task đầu tiên của bạn không phải viết lại UI ngay. Hãy:
1. Rà lại handoff packet và repository state.
2. Đọc legacy read-only, tạo docs/legacy/UI_DNA.md,
   docs/legacy/BEHAVIOR_INVENTORY.md, docs/legacy/SCREEN_MAP.md và kế hoạch golden
   fixtures. Dùng screenshot tổng hợp nếu cần, không commit dữ liệu thật.
3. Cập nhật CURRENT_STATE/NEXT/ROADMAP để UI-DNA extraction trở thành workstream
   rõ trong F1/F2 và là gate trước KPH UI.
4. Chỉ sau đó đề xuất vertical slice kế tiếp; chưa scaffold/chọn dependency mới
   nếu chưa có ADR.
5. Chạy ./scripts/check-docs.sh, commit một baseline handoff rõ ràng và báo cáo
   file đã tạo, kiểm tra đã chạy, điều chưa chốt và bước tiếp theo.

Không tạo microservice, Redis, queue, Kubernetes hoặc framework phụ chỉ theo xu
hướng hay giả định chưa kiểm chứng. Không né công nghệ phù hợp nếu contract,
bảo mật, chuẩn tích hợp, độ tin cậy, vận hành, bảo trì, provider hoặc roadmap đã
chứng minh nhu cầu và ADR ghi rõ trade-off. Không sửa repo legacy. Không đưa file
mẫu thật vào Git.
```
