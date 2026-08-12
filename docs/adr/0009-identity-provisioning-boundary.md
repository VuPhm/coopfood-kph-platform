# ADR-0009: Boundary provisioning user, store và membership

- Trạng thái: Accepted
- Ngày: 2026-08-12
- Người quyết định: Nhóm platform

## Bối cảnh

F3 cần một contract quản trị server-side để tạo và duy trì account, cửa hàng,
global role và store membership. `CATALOG_ADMIN` chỉ chịu trách nhiệm catalog;
cho phép role này cấp quyền identity sẽ tạo đường leo thang quyền ngoài policy.
Các thay đổi quyền cũng cần truy vết mà không làm lộ password, session hoặc PII
đầy đủ.

## Quyết định

- Chỉ `CHAIN_ADMIN` được gọi `/api/admin/identity/**` và
  `/api/admin/stores/**`. `CATALOG_ADMIN` không có quyền provisioning và không
  có bypass KPH.
- Username, store code và UUID là identifier server-owned, không có endpoint
  đổi identifier. User/store/membership được vô hiệu hóa bằng `active`; không
  hard delete qua contract này.
- Global role chỉ là `CATALOG_ADMIN` hoặc `CHAIN_ADMIN`; membership role chỉ là
  `EMPLOYEE` hoặc `STORE_MANAGER`. Membership active chỉ được bật khi user và
  store đều active.
- Password chỉ nhận qua create/update, phải dài 12–200 ký tự và chỉ lưu bằng
  BCrypt hash; response không trả password material.
- Mutation thành công ghi append-only `audit_events` với actor, action, target,
  store scope và metadata đã lọc. Metadata không chứa password, session/token,
  display name hoặc dữ liệu cá nhân đầy đủ.
- Boundary được kiểm bằng HTTP integration tests với CSRF, role denial, active
  lifecycle, membership validation và session refresh sau khi revoke.

## Hệ quả

- Admin Web có thể dùng cùng generated client cho provisioning nhưng chưa mở
  public registration, invitation, password reset, SSO hoặc MFA.
- Quy tắc tự khoá tài khoản chain admin cuối cùng, approval hai người và audit
  retention vẫn cần policy/ADR riêng trước production.
