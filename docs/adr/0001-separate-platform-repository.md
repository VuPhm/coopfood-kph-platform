# ADR-0001: Tách repository hệ thống mới

- Trạng thái: Accepted
- Ngày: 2026-08-12

## Bối cảnh

Ứng dụng hiện tại được deploy trực tiếp từ một nhánh GitHub Pages, dùng HTML/CSS/
JavaScript tĩnh và bundle lớn không có source module rõ. Hệ thống mới cần backend,
database, auth, offline sync và admin.

## Quyết định

Phát triển nền tảng mới trong repository `coopfood-kph-platform`. Repository
`tool-kph` tiếp tục là legacy Pages cho tới kế hoạch chuyển đổi riêng.

## Hệ quả

- Lịch sử và deployment của Pages không bị xáo trộn.
- Có thể thiết lập build/migration/CI chuẩn từ đầu.
- Phải quản lý hai sản phẩm trong giai đoạn chuyển tiếp và viết golden tests để
  bảo toàn nghiệp vụ.
