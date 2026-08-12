# Vận hành

## Mục tiêu

Một người có thể triển khai, quan sát, sao lưu, khôi phục và xử lý sự cố dựa trên
runbook; không phụ thuộc trí nhớ của tác giả.

## Deployment unit ban đầu

- Một application container cho backend và static frontend.
- Một PostgreSQL managed production.
- Một private object storage bucket.
- Reverse proxy/platform TLS.

Staging và production dùng account/project/database tách biệt.

## Observability baseline

- Structured JSON logs có request/correlation ID.
- Health: liveness không phụ thuộc downstream; readiness kiểm tra dependency cần
  thiết.
- Metrics: request latency/error, DB pool, import duration/errors, lookup miss,
  sync retry/conflict, media upload failure.
- Alert theo tác động người dùng, không alert mọi log error đơn lẻ.

## Backup

- Database backup tự động theo RPO/RTO được chốt trước pilot.
- Object storage versioning/lifecycle nếu nền tảng hỗ trợ.
- Restore drill định kỳ; backup chưa restore thử không được coi là kế hoạch phục
  hồi hoàn chỉnh.
- Export cấu hình/migration không thay thế backup dữ liệu.

## Migration production

- CI tạo artefact bất biến.
- Backup/checkpoint theo mức rủi ro.
- Apply migration tương thích ngược trước application khi có thể.
- Verify health và smoke flow sau deploy.
- Roll-forward ưu tiên; rollback application chỉ khi schema còn tương thích.

## Runbook cần hoàn thiện trước pilot

- `runbooks/DEPLOY.md`
- `runbooks/RESTORE.md`
- `runbooks/INCIDENT.md`
- `runbooks/CATALOG_ROLLBACK.md`
- `runbooks/USER_ACCESS.md`

Các file hiện tại là khung; không được coi là runbook production cho đến khi có
môi trường thật và được diễn tập.
