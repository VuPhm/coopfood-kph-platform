# Changelog

Tuân theo [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) ở mức đơn
giản. Chỉ ghi thay đổi người dùng/vận hành cần biết; lịch sử kỹ thuật chi tiết nằm
trong Git và ADR.

## [Unreleased]

### Added

- Khởi tạo repository, bộ tài liệu nền và mô hình vận hành tiến hóa.
- Handoff packet, init prompt và contract trích xuất UI/business DNA từ legacy.
- Baseline UI DNA, behavior inventory, screen map và kế hoạch golden fixtures từ
  legacy read-only; bổ sung gate rõ cho F1/F2 trước khi xây KPH UI.
- Chốt Java 21, Spring Boot 4.1.0 và Maven Wrapper 3.9.16 cho F1 qua ADR-0005.
- Scaffold F1: PostgreSQL Compose local, Flyway baseline, health/readiness,
  Testcontainers smoke test và CI backend check.
- Chốt policy MVP qua ADR-0006: barcode not-found retry/manual, HSD khác NSX,
  nội dung Khác optional, CHT authority KPH, original/stamped media và
  provenance Excel/logo legacy.
- Khảo sát read-only file input catalog 12.08; thêm profile numeric-cell/header
  whitespace, fixture requirement và intake manifest cho logo legacy chưa import.
- Xác nhận F1 local bằng JDK 21 + OrbStack: Testcontainers/Flyway smoke test,
  PostgreSQL Compose và health/readiness đều pass.
- Đóng F1 sau khi branch foundation được push lên GitHub và draft PR #1 pass
  Docs check cùng Backend check trên GitHub Actions.
- F2-CAT-01: thêm catalog/import persistence contract V2, constraint barcode active
  và fixture CSV tổng hợp cho identifier exact, leading zero và barcode conflict.
- F2-CAT-02 bước đầu: thêm CSV preview API, normalize/validation theo dòng và
  manual smoke test happy path/conflict; chưa publish catalog.
- F2-CAT-02 tiếp: thêm XLSX cell-type adapter, giữ identifier exact, chặn formula/
  error/precision-loss và áp giới hạn file/dòng trước staging.
- F2-CAT-03: thêm publish transaction idempotent theo batch và barcode lookup chỉ
  đọc catalog current với trạng thái `found`/`not-found`.
- F2-CAT-04: thêm generated TypeScript API client dùng chung và Admin Web handoff
  tối thiểu cho upload → preview staging → publish; batch `REJECTED` không thể
  publish từ UI.
- F2-CAT-05: đóng catalog vertical slice sau khi backend verify 19 test, frontend/
  docs checks và manual acceptance happy path, lookup `found`/`not-found` cùng
  batch `REJECTED` đều pass bằng fixture tổng hợp.
- F3-ID-01: thêm migration identity/store membership, Spring Security session và
  CSRF, login/logout, role guard, tenant-aware store API, security tests, OpenAPI
  client và Admin Web login gate; chưa có public registration hoặc SSO/MFA.
- F3-ID-02: thêm provisioning contract cho `CHAIN_ADMIN` với user/store/global
  role/membership, deactivate thay hard delete, BCrypt password policy, CSRF/role
  tests, append-only audit metadata đã lọc, migration V4 và generated client;
  chưa mở public registration, invitation, SSO/MFA hoặc quyền KPH cho
  `CHAIN_ADMIN`.
- F4-GATE-01 bước đầu: thêm synthetic executable contract fixtures và pure policy
  tests khóa date rounding/status, option matrix TPCN/TPTS, image timestamp/
  resize manifest và Excel structural/formula guard; chưa đóng screenshot,
  actual media/export runtime hoặc approval gate.
- F4-GATE-01 hardening: mở rộng fixture/test cho ngày cùng/ngược, status
  precedence, detail `Khác` optional, aspect ratio/no-upscale và giá trị Excel
  an toàn; chưa đóng screenshot, actual media/export runtime hoặc approval gate.
- F4-GATE-01 traceability: thêm manifest provenance synthetic, approval status và
  kiểm tra presentation date `dd/mm/yyyy`; fixture vẫn chờ product review.
- F4-GATE-01 screenshot readiness: thêm ma trận scenario/viewport/seed/trace cho
  screenshot tổng hợp; không tạo screenshot giả hoặc mở KPH UI trước approval.
- F4-GATE-01 date hardening: khóa biên warning và chứng minh kết quả `LocalDate`
  không đổi theo default timezone của runner.
- F4-KPH-01: thêm migration/backend contract và Store PWA online demo cho login,
  store-scoped KPH create/list, TPCN/TPTS option matrix, barcode snapshot,
  NOT_FOUND manual fallback và private original/stamped JPEG media local; thêm
  synthetic demo seed, OpenAPI/generated client và HTTP integration tests.
- F4-KPH-02 UI parity: Store PWA kế thừa workspace legacy có chủ đích (entry rõ
  loại, tab/count/selection, table desktop/card mobile, modal sectioned, lịch
  trigger-only, image preview/lightbox và focus/Escape nhất quán). Nhãn người
  dùng đổi thành “Thực phẩm khô & khác” và “Thực phẩm tươi sống”; enum hợp đồng
  `TPCN`/`TPTS` không đổi để tương thích API/database.
- F4-KPH-02 invalidation workflow: thêm lifecycle history, batch endpoint có
  tenant/role enforcement cho `STORE_MANAGER`, reason bắt buộc, append-only
  audit/status history, OpenAPI/generated client và modal Store PWA; Excel export
  và approval đầy đủ vẫn để slice sau do contract/provenance chưa chốt.
- F4-KPH-02 mobile evidence hardening: tab loại phiếu active tự cuộn vào vùng
  nhìn thấy ở viewport hẹp, giữ ngữ cảnh TPCN/TPTS thao tác được mà không đổi
  API hoặc schema.
- F4-KPH-02 presentation handoff readiness: khóa 14 selector seam cho Store PWA
  và thêm check để round chuyển UI từ legacy không làm mất biên behavior/API.
- Security hardening: yêu cầu CSRF token cho `POST /api/auth/logout`; client
  hiện có đã tương thích vì mọi mutation đều gửi token.
- Private media hardening: xác nhận signature ảnh thực tế chỉ là JPEG/PNG, tránh
  nhận nhầm format khác khi MIME bị thiếu hoặc khai báo không đáng tin cậy.
- Private media path hardening: xác thực canonical path nằm trong media root để
  chặn traversal qua symlink khi đọc/ghi ảnh.
- Private media failure handling: cleanup file original vừa tạo nếu ghi stamped
  thất bại, không xóa file đích đã tồn tại.
