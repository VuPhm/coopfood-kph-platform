# Quy trình đóng góp

## Nhánh

- `main` luôn ở trạng thái có thể triển khai.
- Dùng nhánh ngắn hạn: `codex/<muc-tieu>` cho coding agent hoặc
  `feature/<muc-tieu>`, `fix/<muc-tieu>` khi làm thủ công.
- Không dùng nhánh `develop` dài hạn.

## Một vòng thay đổi

1. Chọn một mục trong `docs/NEXT.md`.
2. Viết acceptance criteria và xác định tài liệu nguồn sự thật.
3. Tạo ADR nếu thay đổi kiến trúc/hợp đồng.
4. Triển khai vertical slice nhỏ nhất có thể kiểm thử.
5. Chạy kiểm tra tự động và kiểm tra thủ công có mục tiêu.
6. Cập nhật current state, next step và changelog nếu cần.
7. PR nhỏ, mô tả rủi ro và cách rollback.

## Commit

Ưu tiên Conventional Commits:

```text
feat(catalog): add barcode lookup
fix(sync): make mutation replay idempotent
docs(adr): accept catalog publication model
```

Không gộp thay đổi nghiệp vụ, refactor lớn và nâng dependency vào cùng một commit
nếu chúng có thể tách riêng.

## Pull request

PR phải có:

- Mục tiêu và phạm vi ngoài mục tiêu.
- Acceptance criteria.
- Test evidence.
- Ảnh/chụp màn hình nếu thay đổi UI.
- Migration/rollback notes nếu thay đổi database.
- Security/tenant-isolation notes nếu chạm auth hoặc dữ liệu cửa hàng.
