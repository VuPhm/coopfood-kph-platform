# Runbook: User access

Trạng thái: `DRAFT — hoàn thiện tại F3`.

## Nguyên tắc

- Least privilege.
- Mọi thay đổi membership/role có audit.
- Không dùng chung tài khoản nhân viên.
- Thu hồi quyền khi chuyển cửa hàng/nghỉ việc theo quy trình đã chốt.

## Contract hiện tại

- `CHAIN_ADMIN` dùng provisioning API server-side để tạo/cập nhật/vô hiệu hóa
  user, store, global role và membership; `CATALOG_ADMIN` không có boundary này.
- Identifier username/store code không đổi sau khi tạo. Thu hồi dùng `active =
  false`, không hard delete.
- User/store phải active trước khi bật membership. Mọi mutation thành công có
  audit event đã lọc; không ghi password, session/token hoặc PII đầy đủ.
- Public registration, invitation, password reset, SSO/MFA và quy tắc tự khoá
  chain admin cuối cùng chưa nằm trong contract MVP.
