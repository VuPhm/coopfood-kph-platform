# Công việc kế tiếp

Chỉ duy trì một milestone đang hoạt động. Khi milestone hoàn tất, chuyển kết quả
sang `CURRENT_STATE.md`, cập nhật roadmap rồi thay nội dung file này.

## Milestone F4 — KPH online MVP (đang triển khai; online demo slice đã có)

### Mục tiêu

Đóng executable golden/acceptance gate và hoàn thiện online demo với store
identity từ session, snapshot catalog và các contract ngày/ảnh/Excel đã được
khóa. Screenshot product review vẫn là gate trước pilot.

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

**F4-KPH-02 — closeout kỹ thuật demo và acceptance evidence (đang triển khai).**
  Phần workflow vô hiệu hóa đã có contract backend/UI và test; screenshot/product
  review được defer sang round UI riêng, không tự chuyển sang `approved`. Round
  hiện tại tiếp tục evidence và hardening kỹ thuật không thay đổi presentation/UI.
  Excel export và approval đầy đủ vẫn chưa được mở trong
  slice này: export còn thiếu template/logo approved, còn approval state/cửa sổ
  thao tác chưa có policy hoàn chỉnh. Không mở offline sync hoặc production
  infrastructure. Trong round hiện tại, presentation handoff seam được khóa
  bằng selector contract; round chuyển UI từ legacy chỉ mở sau khi đối chiếu
  screen map/behavior inventory và không đổi API/domain contract.

Không mở rộng sang offline sync hoặc production infrastructure trong task kế tiếp.
`STORE_MANAGER` đúng membership vẫn là authority tạm thời duy nhất cho các thao
tác KPH theo ADR-0006; `CHAIN_ADMIN` không có bypass ngầm.

Kết quả khảo sát legacy và technical baseline tem ảnh/form Excel nằm ở ADR-0011.
Baseline này không mở export: legacy không có workbook/template và code export
không chứng minh logo trong form. Product review screenshot được theo dõi ở round
UI riêng; chỉ sau khi duyệt render, provenance/template/logo và policy approver /
phạm vi store / audit mới mở Excel hoặc full approval.

### Phạm vi

- Golden fixture tổng hợp/ẩn danh và test contract thuần cho date/KPH/image/Excel.
- Acceptance evidence kỹ thuật và contract hardening; interaction/affordance
  visual sẽ xử lý trong round UI riêng.
- Vô hiệu hóa batch có reason/audit, tenant isolation và role enforcement đã có
  executable evidence; không hard delete record hoặc ảnh.
- Executable pure gate đã pass; online demo đã mở theo ADR-0010. Screenshot
  product review vẫn là gate riêng trước pilot và không được tự động đánh dấu
  approved theo implementation.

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
- Technical baseline phải trace tới ADR-0011: stamp góc dưới trái có giờ/thứ/ngày
  + store identity; Excel là generated baseline, không được gọi là template
  approved khi chưa có render/product review.
- Backend full suite, fixture test và docs check pass. Local media adapter đã có
  test executable cho decoder/stamper theo ADR-0011; workbook render review và
  screenshot baseline được defer sang round UI riêng nhưng vẫn là điều kiện đóng
  gate trước pilot. Approval đầy đủ,
  export, offline và camera scanner thật chưa thuộc slice hiện tại; invalidation
  đã được đóng riêng theo ADR-0006. Store PWA phải giữ presentation handoff
  selectors và check contract khi thay markup/CSS.

### Quyết định cần giữ nguyên

- Store identity được quyết định từ session và membership ở backend, không từ
  payload client.
- `STORE_MANAGER` đúng membership là role KPH authority tạm thời duy nhất.
- Invalidation chỉ nhận record thuộc cùng store, chuyển trạng thái atomic và ghi
  reason vào audit/status history; retry record đã invalidated trả conflict.
- Store PWA demo được mở theo ADR-0010; không đánh dấu screenshot approved trước
  product review.
