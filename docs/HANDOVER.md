# Bàn giao và khả năng tiếp quản

## Mục tiêu

Một kỹ sư khác có thể hiểu, chạy và vận hành dự án mà không cần lịch sử chat.

## Nội dung bàn giao bắt buộc trước pilot

- Sơ đồ môi trường và ownership account/domain/cloud.
- Hướng dẫn local setup từ checkout sạch.
- Danh sách biến môi trường, nơi quản lý secret và quy trình rotate.
- Database schema/migrations và restore procedure đã thử.
- Pipeline build/deploy và quyền cần thiết.
- Runbook sự cố, rollback catalog và quản lý truy cập.
- Known limitations/debt và roadmap gần nhất.
- Fixture/golden file hợp lệ không chứa dữ liệu nhạy cảm.

## Checklist khi kết thúc một milestone

- `CURRENT_STATE.md` phản ánh đúng runtime/deployment.
- `NEXT.md` có đúng một mục tiêu tiếp theo.
- ADR accepted/superseded được cập nhật.
- Lệnh build/test/setup trong README hoạt động.
- Runbook bị ảnh hưởng đã cập nhật.
- Không có secret hoặc file production trong Git history mới.
- Changelog mô tả thay đổi vận hành/người dùng đáng chú ý.

## Ownership

Repository, domain, cloud project, database, object storage và billing production
phải thuộc tổ chức/chủ sở hữu dự án; không phụ thuộc tài khoản cá nhân lâu dài.
