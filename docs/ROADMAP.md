# Roadmap

Roadmap là định hướng, không phải trạng thái. Trạng thái thật nằm trong
`CURRENT_STATE.md` và công việc đang làm nằm trong `NEXT.md`.

## F0 — Foundation documents

- Repository, quy tắc agent, kiến trúc và hợp đồng nghiệp vụ.
- ADR nền, template, docs checks.

## F1 — Executable foundation

- Java backend, PostgreSQL, Flyway, health, Testcontainers và CI.
- Trích xuất UI DNA, behavior inventory và screen map từ legacy read-only.

## F2 — Catalog vertical slice

- Import XLSX preview.
- Validation theo dòng và theo batch.
- Publish catalog nguyên tử.
- Lookup barcode trả 0 hoặc 1 sản phẩm.
- Admin UI tối thiểu.

## F3 — Identity và store isolation

- Tài khoản, vai trò, membership cửa hàng.
- Session/cookie security.
- Tenant-aware authorization và security tests.
- Chuyển store identity/detected-by sang session + membership theo policy đã chốt.

## F4 — KPH online MVP

- Quét/nhập barcode.
- Tạo TPCN/TPTS, tối đa ba ảnh.
- Snapshot catalog.
- Luật ngày và Excel golden test.
- Tái tạo giao diện từ UI DNA và kiểm tra behavior parity có chủ đích.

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
- Đo tải/thao tác trước khi quyết định cache, queue hoặc tách service.
