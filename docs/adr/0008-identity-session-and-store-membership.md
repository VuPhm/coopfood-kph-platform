# ADR-0008: Identity, session và store membership cho F3

- Trạng thái: Accepted
- Ngày: 2026-08-12
- Người quyết định: Nhóm platform

## Bối cảnh

F3 cần một boundary xác thực có thể kiểm thử ở HTTP trước khi nối authorization
vào KPH. Backend phải biết user, role và membership cửa hàng từ dữ liệu server;
không thể tin `store_id` do client gửi. F3 chưa chốt SSO/MFA hoặc topology nhiều
instance.

## Quyết định

- Dùng Spring Security cho filter chain, session cookie, authorization rule và
  CSRF protection; không tự viết crypto hoặc bearer-token flow.
- Dùng server-side `HttpSession` cho MVP local/online. Cookie có `HttpOnly`,
  `SameSite=Lax`; `Secure` bật ở môi trường ngoài local qua cấu hình.
- Dùng BCryptPasswordEncoder của Spring Security để lưu password hash; không
  log password, session hoặc token.
- `app_users` lưu account; `user_roles` lưu role toàn cục như `CATALOG_ADMIN` và
  `CHAIN_ADMIN`; `store_memberships` lưu đúng một role theo từng store cho
  `EMPLOYEE` hoặc `STORE_MANAGER`.
- Login trả user summary và CSRF token; mutation dùng cookie session phải gửi
  CSRF token. Logout invalidate session.
- `/api/admin/**` yêu cầu `CATALOG_ADMIN`; `/api/catalog/**` và
  `/api/stores/**` yêu cầu authenticated. Store endpoint chỉ trả membership của
  user hiện tại hoặc từ chối cross-store access.

## Hệ quả

- User có thể thuộc nhiều store nhưng không có quyền suy diễn từ payload client.
- Session hiện là state server-side; scale nhiều instance và SSO/MFA cần ADR mới.
- Admin Web F2 phải được nối login trước khi dùng với backend có security; các
  test catalog dùng authenticated test principal và CSRF test support.

## Ngoài phạm vi

SSO, MFA, password reset, invitation flow, session persistence ngoài process và
role override khẩn cấp chưa được chốt.
