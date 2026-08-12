# Quy trình release

## Phiên bản

Dùng semantic version cho application release sau MVP. Catalog có version riêng,
không dùng application version làm catalog version.

## Luồng

1. Merge PR đã qua checks vào `main`.
2. Tạo artefact/container bất biến từ commit.
3. Deploy staging, chạy migration và smoke/E2E liên quan.
4. Phê duyệt production khi release gate đạt.
5. Deploy có kiểm soát, kiểm tra health và critical flow.
6. Theo dõi error/latency/sync/import metrics.
7. Ghi changelog và rollback/roll-forward outcome nếu có sự cố.

## Compatibility

Store PWA có thể còn mở phiên bản cũ khi service worker cập nhật. API/database
change phải chịu được cửa sổ client lệch phiên bản đã chốt. Không xóa field/API
trong cùng release thêm replacement.

## Hotfix

- Nhánh từ production commit.
- Scope tối thiểu, có regression test.
- Deploy qua cùng pipeline, không sửa trực tiếp server/database.
- Merge kết quả trở lại `main`.
