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

- Fixture JSON tổng hợp có trace tới behavior inventory và không chứa dữ liệu
  thật, secret hoặc production identifier.
- Date contract test khóa `HSD > NSX`, shelf life inclusive, round 20%/40%, hạn
  lùi, warning/danger/expired precedence và LocalDate không phụ thuộc timezone.
- KPH contract test khóa option/default matrix TPCN/TPTS và normalize detail
  optional cho condition/resolution `Khác`.
- Image contract test khóa precedence EXIF → lastModified → controlled clock,
  JPEG output, resize trong 1280×720 và không upscale.
- Excel contract test khóa 16 cột logic, vùng ảnh O:Q, approver R và
  formula-injection guard; không so raw workbook bytes.
- Backend full suite, fixture test và docs check pass. Actual media decoder/
  stamper, workbook render review và screenshot baseline vẫn là điều kiện đóng
  gate tiếp theo; chưa dựng KPH UI hoặc mutation trong task này.

### Quyết định cần giữ nguyên

- Store identity được quyết định từ session và membership ở backend, không từ
  payload client.
- `STORE_MANAGER` đúng membership là role KPH authority tạm thời duy nhất.
- Không dựng KPH UI chính trước khi screenshot/golden gate được duyệt.
