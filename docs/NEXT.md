# Công việc kế tiếp

Chỉ duy trì một milestone đang hoạt động. Khi milestone hoàn tất, chuyển kết quả
sang `CURRENT_STATE.md`, cập nhật roadmap rồi thay nội dung file này.

## Milestone F4 — KPH online MVP (gate-first)

### Mục tiêu

Đóng executable golden/acceptance gate trước khi dựng KPH UI chính; sau đó mới
triển khai vertical slice KPH online với store identity từ session, snapshot
catalog và các contract ngày/ảnh/Excel đã được khóa.

### Đã hoàn tất trong milestone trước

- F2 Catalog đã hoàn tất. Kết quả và evidence được chuyển vào
  `docs/CURRENT_STATE.md`; không còn task catalog mở trong milestone hiện tại.
- F3-ID-01: migration identity/store membership, Spring Security session/CSRF,
  login/logout, role guard, store contract, revoke refresh và security matrix đã
  pass; OpenAPI/generated client và Admin Web login gate đã đồng bộ.
- F3-ID-02: provisioning user/store/global role/membership, audit-safe validation,
  active lifecycle và authorization boundary `CHAIN_ADMIN` đã pass; xem
  `docs/CURRENT_STATE.md` và ADR-0009.

### Task cộng tác kế tiếp

**F4-GATE-01 — executable golden fixture gate.** Chuyển kế hoạch fixture hiện có
  thành test chạy được cho business date/KPH state/image metadata/Excel structure
  và chuẩn bị screenshot tổng hợp để duyệt. Chưa dựng màn hình KPH chính hoặc
  nối mutation KPH nếu gate chưa đạt.

Không mở rộng sang KPH UI, ảnh, offline sync hoặc production infrastructure trong
task này. `STORE_MANAGER` đúng membership vẫn là authority tạm thời duy nhất cho
các thao tác KPH theo ADR-0006; `CHAIN_ADMIN` không có bypass ngầm.

### Phạm vi

- Golden fixture tổng hợp/ẩn danh và test contract thuần cho date/KPH/image/Excel.
- Acceptance evidence cho các interaction/affordance cần giữ từ UI DNA.
- Chỉ sau khi gate pass mới mở migration/backend KPH slice đầu tiên.

### Ngoài phạm vi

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
- Không dựng KPH UI chính trước khi screenshot/golden gate được duyệt.
