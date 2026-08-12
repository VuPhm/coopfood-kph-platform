# ADR-0004: Hợp đồng ngày nghiệp vụ

- Trạng thái: Accepted
- Ngày: 2026-08-12

## Bối cảnh

Ứng dụng hiện tại dùng ngày local định dạng Việt Nam và có quy tắc hạn lùi đã vận
hành. ISO timestamp hoặc UTC conversion không phù hợp để biểu diễn ngày NSX/HSD.

## Quyết định

- UI nhập/hiển thị `dd/mm/yyyy`.
- Backend dùng `LocalDate`, PostgreSQL dùng `date` cho ngày nghiệp vụ.
- Timezone tác nghiệp là `Asia/Ho_Chi_Minh` cho “hôm nay” và timestamp hiển thị.
- Giữ công thức trong `DOMAIN_RULES.md` và cố định bằng golden tests.

## Hệ quả

- Tránh lệch ngày do UTC.
- API cần format ngày chuẩn máy đọc (dự kiến ISO `yyyy-mm-dd`) trong khi UI chịu
  trách nhiệm định dạng Việt Nam.
- Timestamp audit vẫn dùng instant/timezone-aware type, tách khỏi business date.
