# Công việc kế tiếp

Chỉ duy trì một milestone đang hoạt động. Khi milestone hoàn tất, chuyển kết quả
sang `CURRENT_STATE.md`, cập nhật roadmap rồi thay nội dung file này.

## Milestone F3 — Identity và store isolation

### Mục tiêu

Xây nền tảng tài khoản, phiên đăng nhập, role và store membership để mọi request
KPH/catalog về sau được backend xác định đúng danh tính và cửa hàng, không có
đường truy cập chéo tenant.

### Đã hoàn tất trong milestone

- F2 Catalog đã hoàn tất. Kết quả và evidence được chuyển vào
  `docs/CURRENT_STATE.md`; không còn task catalog mở trong milestone hiện tại.
- F3-ID-01: migration identity/store membership, Spring Security session/CSRF,
  login/logout, role guard, store contract, revoke refresh và security matrix đã
  pass; OpenAPI/generated client và Admin Web login gate đã đồng bộ.

### Task cộng tác kế tiếp

**F3-ID-02 — user/store provisioning contract.** Chốt boundary quản trị để tạo,
  vô hiệu hóa và cập nhật user, store, global role và membership; thêm audit-safe
  validation và test matrix cho các thay đổi quyền. Chưa mở public registration,
  SSO/MFA hoặc nối mutation KPH trước khi policy provisioning được khóa.

Không mở rộng sang KPH UI, ảnh, offline sync hoặc production infrastructure trong
task này. `STORE_MANAGER` đúng membership vẫn là authority tạm thời duy nhất cho
các thao tác KPH theo ADR-0006; `CHAIN_ADMIN` không có bypass ngầm.

### Phạm vi

- Migration và module `identity`/`stores` theo package-by-feature.
- User, role, store và membership với identifier bất biến, trạng thái active và
  constraint membership không trùng.
- Session cookie an toàn, logout và boundary xác thực ở HTTP.
- Authorization decision thuần cho membership hiện tại; không tin store identity
  từ client khi xử lý dữ liệu tenant.
- Security matrix tối thiểu cho user × role × store × action, gồm request thiếu
  membership và cross-store access.

### Ngoài phạm vi

- KPH UI, ngày/hạn lùi, ảnh và Excel output nghiệp vụ.
- Offline sync và production infrastructure.
- SSO/MFA và policy retention chính thức; nếu cần sẽ tạo ADR riêng.

### Acceptance criteria

- Migration áp dụng được từ database trống và session không chứa secret nhạy cảm.
- Request không xác thực bị từ chối; user đúng membership chỉ thấy store được
  phép, còn cross-store read/write bị từ chối ở backend.
- Role/action matrix khóa việc `STORE_MANAGER` đúng membership là authority KPH
  tạm thời; `CHAIN_ADMIN` không tự động bypass các thao tác KPH.
- Logout vô hiệu hóa session; cookie có thuộc tính bảo mật phù hợp môi trường.
- Unit/integration/security tests và docs check pass; không log password, session
  hoặc dữ liệu cá nhân đầy đủ.

### Quyết định cần giữ nguyên

- Store identity được quyết định từ session và membership ở backend, không từ
  payload client.
- `STORE_MANAGER` đúng membership là role KPH authority tạm thời duy nhất.
- SSO/MFA chưa được suy diễn; cần ADR trước khi mở rộng auth policy.
