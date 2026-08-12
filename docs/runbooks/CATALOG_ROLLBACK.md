# Runbook: Catalog rollback

Trạng thái: `DRAFT — hoàn thiện tại F2`.

Catalog publication phải tạo version bất biến và giữ version trước đủ lâu để
rollback bằng thao tác admin có audit. Không rollback bằng sửa tay các dòng
production.

Runbook thực tế cần ghi:

- Cách xác định version lỗi và phạm vi thiết bị đã đồng bộ.
- Cách kích hoạt lại version trước.
- Cách phát version mới để client nhận thay đổi.
- Kiểm tra lookup và audit sau rollback.
