# Security baseline

## Mô hình quyền ban đầu

| Vai trò | Phạm vi |
|---|---|
| `EMPLOYEE` | Tạo và xem dữ liệu được phép tại cửa hàng của mình |
| `STORE_MANAGER` | Quản lý/xuất dữ liệu cửa hàng được cấp quyền |
| `CATALOG_ADMIN` | Import và publish catalog |
| `CHAIN_ADMIN` | Quản trị toàn chuỗi |

Chi tiết sửa/duyệt/xóa cần business decision trước khi implement.

## Nguyên tắc

- Authorization ở backend cho mọi request.
- Deny by default.
- Store scope lấy từ membership/session và kiểm tra với resource.
- Admin endpoint tách namespace và quyền rõ.
- Cookie session `HttpOnly`, `Secure`, `SameSite` phù hợp khi cùng origin.
- CSRF protection cho cookie-authenticated mutation.
- Password hashing dùng implementation chuẩn của framework; không tự viết crypto.
- Secret qua environment/secret manager, không commit.
- Object storage private; URL tải ảnh ngắn hạn hoặc stream có authorization.

## Dữ liệu và logging

- TLS ở mọi môi trường ngoài local.
- Không log password, token, cookie, file ảnh hoặc nội dung PII đầy đủ.
- Upload kiểm tra MIME thực, dung lượng và giới hạn số ảnh.
- XLSX được coi là input không tin cậy; giới hạn kích thước/số dòng và chống
  formula injection khi xuất.
- Audit các thao tác import/publish, đổi quyền, vô hiệu hóa phiếu và truy cập
  nhạy cảm theo policy.

## Test bắt buộc

- User cửa hàng A không đọc/sửa tài nguyên cửa hàng B dù đoán ID.
- Employee không gọi admin endpoint.
- Catalog staging không lộ qua lookup.
- Ảnh private không tải được khi thiếu quyền hoặc URL hết hạn.
- Retry mutation không tạo trùng.
- Export neutralize chuỗi bắt đầu bằng `=`, `+`, `-`, `@` khi cần.

## Production gate

- Threat model luồng auth, import, media và sync.
- Dependency/container scan.
- Backup/restore test.
- MFA cho admin nếu identity solution hỗ trợ.
- Key rotation và incident contacts được ghi trong runbook riêng tư phù hợp.
