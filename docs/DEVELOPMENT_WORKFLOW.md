# Quy trình phát triển

## Setup kỳ vọng

Khi F1 hoàn tất, một checkout sạch phải có các lệnh chuẩn cho:

- Khởi động dependency local.
- Chạy backend.
- Chạy Store PWA/Admin Web.
- Chạy unit/integration/E2E.
- Reset local database từ migration + synthetic seed.

Các lệnh cụ thể sẽ được ghi vào README sau khi runtime ADR được chấp nhận.

## Workflow hằng ngày

1. Đồng bộ `main`, đọc `CURRENT_STATE.md` và `NEXT.md`.
2. Chọn task có acceptance criteria nhỏ.
3. Nếu cần schema, thông báo/khóa phạm vi để không có hai agent cùng sửa.
4. Viết test/fixture cho invariant trước hoặc cùng implementation.
5. Chạy kiểm tra hẹp khi phát triển, full relevant suite trước bàn giao.
6. Cập nhật docs nếu trạng thái/quyết định thay đổi.

## Schema workflow

- Migration bất biến sau khi merge.
- Không đổi production schema trực tiếp bằng dashboard/console.
- Migration phải được thử từ database sạch.
- Migration dữ liệu lớn cần batching/lock analysis và rollback/roll-forward note.
- Seed chỉ dùng dữ liệu tổng hợp; không seed production bằng dev seed.

## Dependency workflow

Chỉ thêm dependency khi:

- Có use case cụ thể.
- Không thể giải quyết hợp lý bằng platform/framework hiện có.
- License và maintenance health phù hợp.
- Có test và removal path.

Dependency nền tảng hoặc có ảnh hưởng kiến trúc cần ADR.

## Debt

Debt phải ghi điều kiện trả nợ, không chỉ ghi “refactor later”. Debt ảnh hưởng
bảo mật/toàn vẹn được ưu tiên ngay; debt thẩm mỹ không chặn vertical slice.
