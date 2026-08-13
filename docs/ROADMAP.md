# Roadmap

Roadmap là định hướng, không phải trạng thái. Trạng thái thật nằm trong
`CURRENT_STATE.md` và công việc đang làm nằm trong `NEXT.md`.

## F0 — Foundation documents

- Repository, quy tắc agent, kiến trúc và hợp đồng nghiệp vụ.
- ADR nền, template, docs checks.

## F1 — Executable foundation

- Java backend, PostgreSQL, Flyway, health, Testcontainers và CI.
- Trích xuất/review UI DNA, behavior inventory, screen map và golden fixture plan
  từ legacy read-only, có source provenance và dữ liệu tổng hợp.
- Biến inventory thành gate traceable; chưa scaffold KPH UI trong F1.

## F2 — Catalog vertical slice

Trạng thái: hoàn tất ngày 2026-08-12. Backend, migration, contract tests,
generated API client, Admin Web handoff và manual acceptance evidence đã được
đóng; chi tiết nằm trong `docs/CURRENT_STATE.md`.

- Import XLSX preview.
- Validation theo dòng và theo batch.
- Publish catalog nguyên tử.
- Lookup barcode trả 0 hoặc 1 sản phẩm.
- Admin UI tối thiểu.
- Tạo catalog/import/lookup golden fixtures, gồm nhiều barcode cùng SKU và
  conflict một barcode → nhiều product.
- Định nghĩa state scanner `found/not-found/error` theo UI DNA, nhưng chưa dựng
  màn hình KPH chính khi golden gate chưa đóng; `not-found` cho quét lại hoặc
  fallback manual có cờ `NOT_FOUND`.

## F3 — Identity và store isolation

Trạng thái: hoàn tất ngày 2026-08-12. F3-ID-01 (identity/store membership
contract) và F3-ID-02 (server-side provisioning + audit boundary) đã đóng; chi
tiết/evidence nằm trong `docs/CURRENT_STATE.md`.

- Tài khoản, vai trò, membership cửa hàng.
- Session/cookie security.
- Tenant-aware authorization và security tests.
- Chuyển store identity/detected-by sang session + membership theo policy đã chốt.
- Security matrix: chỉ CHT cùng membership được sửa, duyệt/vô hiệu hóa phiếu;
  không có bypass `CHAIN_ADMIN` ngầm.

## F4 — KPH online MVP (đang triển khai; online demo slice đã có)

- Quét/nhập barcode.
- Tạo TPCN/TPTS, tối đa ba ảnh.
- Giữ private original + stamped photo theo vòng đời phiếu; Excel/logo approved
  lấy legacy read-only làm provenance và kiểm bằng fixture tổng hợp.
- Snapshot catalog.
- Luật ngày và Excel golden test.
- Tái tạo giao diện từ UI DNA và kiểm tra behavior parity có chủ đích.
- Pure contract gate đã có executable evidence. Screenshot product review vẫn là
  gate trước pilot; phạm vi demo online được mở theo ADR-0010 để kiểm chứng
  session/snapshot/media end-to-end.

## F5 — Offline và đồng bộ

- Catalog cache IndexedDB.
- Local draft/outbox.
- Idempotent mutation replay.
- Upload ảnh hai giai đoạn và trạng thái đồng bộ.

## F6 — Pilot readiness

- Audit, backup/restore, logging, monitoring và runbook.
- Test thiết bị thật, security review và rollout 1–2 cửa hàng.

## F7 — Controlled rollout

- Sửa lỗi từ pilot.
- Mở theo cụm cửa hàng.
- Đánh giá tải, độ tin cậy, tích hợp, vận hành và chi phí sở hữu theo ADR-0012
  trước khi quyết định cache, queue hoặc tách service.
