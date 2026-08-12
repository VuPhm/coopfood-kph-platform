# Admin Web

Entry point online-only cho catalog import/publish, cửa hàng, tài khoản và tra cứu
toàn chuỗi theo quyền. F3-ID-01 bổ sung login/session server-side và client tự
gửi CSRF token cho mutation. F2-CAT-04 hiện cung cấp handoff tối thiểu cho catalog:

`upload file → preview staging → chỉ publish khi VALIDATED`.

Preview chỉ đọc kết quả staging. Batch `REJECTED` bị khóa nút publish; việc
publish vẫn do backend kiểm tra lại và thực hiện trong transaction nguyên tử.
Admin Web ẩn catalog khi chưa đăng nhập; account phải được provision ở backend,
không có public registration trong F3.

## Chạy local

Từ root repository, sau khi backend và PostgreSQL đang chạy ở port 8080:

```bash
npm install
npm run generate:api-client
npm run --workspace apps/admin-web dev
```

Mở `http://localhost:5173`. Vite proxy `/api` tới backend local. Có thể dùng
`VITE_API_BASE_URL` khi frontend và backend chạy khác origin.

Build production static assets:

```bash
npm run build:admin
```

Client dùng chung nằm tại `packages/api-client/src/generated/` và chỉ được sửa
bằng cách cập nhật OpenAPI rồi chạy `npm run generate:api-client`.
