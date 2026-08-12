# Runbook: Deploy

Trạng thái: `DRAFT — hoàn thiện tại F1/F6`.

## Preconditions

- Artefact/commit đã qua release gate.
- Target environment được xác nhận rõ.
- Migration và compatibility notes đã review.

## Procedure

Sẽ bổ sung lệnh cụ thể sau khi chọn hosting/pipeline. Không deploy production bằng
lệnh tùy hứng từ máy cá nhân.

## Verification

- Readiness healthy.
- Login, barcode lookup và create flow smoke test tùy release.
- Error/latency không tăng bất thường.

## Recovery

Theo release notes: rollback application khi schema tương thích, nếu không ưu
tiên roll-forward migration/fix.
