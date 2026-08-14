# Chạy demo KPH online local

Demo dùng dữ liệu tổng hợp, không dùng catalog hay ảnh vận hành thật.

## Khởi động

Từ thư mục repository:

```bash
docker compose up -d postgres
KPH_DEMO_SEED=true KPH_MEDIA_ROOT=.local/demo-media \
  ./backend/mvnw -f backend/pom.xml spring-boot:run
```

Ở terminal thứ hai:

```bash
npm --workspace apps/store-pwa run dev -- --host 127.0.0.1
```

Khi tạo evidence screenshot theo matrix F4, dùng business clock cố định từ seed:

```bash
VITE_DEMO_BUSINESS_DATE=2026-01-16 \
  npm --workspace apps/store-pwa run dev -- --host 127.0.0.1
```

Biến này chỉ ảnh hưởng ngày hiển thị/default của Store PWA demo. Nếu không đặt,
app vẫn hiển thị ngày hiện tại theo `Asia/Ho_Chi_Minh`; backend luôn quyết định
và lưu ngày nghiệp vụ do request hợp lệ gửi lên.

Mở [Store PWA](http://127.0.0.1:5174/) và đăng nhập:

```text
Tên đăng nhập: demo-manager
Mật khẩu: demo-password-123
Cửa hàng: CF-DEMO-001 / Co.op Food Demo 01
Barcode mẫu: 0890123456789
```

## Luồng demo

1. Mở **Thực phẩm khô & khác** hoặc **Thực phẩm tươi sống**; option và default
   khác nhau theo loại phiếu. `TPCN`/`TPTS` chỉ là enum tương thích nội bộ, không
   phải nhãn giao diện.
2. Nhập barcode mẫu và bấm `Tra barcode`; kết quả một sản phẩm sẽ được hiển thị.
3. Chọn 1–3 ảnh JPEG/PNG tổng hợp, rồi bấm `Lưu phiếu`.
4. Phiếu xuất hiện trong lịch sử cùng snapshot catalog, store/actor session và
   ảnh stamped. Reload trang để kiểm tra list đọc lại từ backend.
5. Dùng barcode không có trong seed để xem trạng thái `NOT_FOUND` và fallback
  nhập tay; backend không mở product picker hoặc suy diễn product.
6. Tài khoản `STORE_MANAGER` có thể chọn một hoặc nhiều phiếu cùng loại, bấm
  **Vô hiệu hóa**, nhập lý do và kiểm tra trạng thái `Đã vô hiệu hóa`; backend
  ghi reason vào audit và không xóa cứng record/ảnh.

Backend health: [http://127.0.0.1:8080/actuator/health](http://127.0.0.1:8080/actuator/health).

## Ranh giới demo

Slice này chưa bao gồm offline sync, camera scanner thật, Excel export, approval
đầy đủ và object storage production. Invalidation đã có trong online workflow;
screenshot acceptance vẫn
theo dõi riêng trong
[`docs/legacy/SCREENSHOT_ACCEPTANCE_MATRIX.md`](legacy/SCREENSHOT_ACCEPTANCE_MATRIX.md).
