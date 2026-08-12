# Chiến lược kiểm thử

## Kim tự tháp theo rủi ro

### Unit

- Luật ngày/hạn lùi và edge cases.
- `HSD == NSX`/`HSD < NSX` bị reject; content `Khác` rỗng được chấp nhận và
  normalize theo contract.
- Normalize/validate identifier.
- Scan not-found cho phép retry/manual nhưng manual record giữ flag `NOT_FOUND`.
- Permission decisions thuần.
- State transition của KPH/import/sync.

### Integration

- Repository/query với PostgreSQL thật qua Testcontainers.
- Flyway từ database sạch và upgrade path.
- Transaction publish catalog.
- Unique constraint barcode và primary supplier.
- Session/auth/authorization ở HTTP boundary.
- Object storage adapter với local compatible service hoặc test double có contract.

### Security/tenant isolation

Ma trận user × role × store × action. Đây là release gate, không phải test bổ
sung tùy chọn.

Ma trận phải chứng minh chỉ CHT cùng membership được sửa, duyệt/vô hiệu hóa phiếu;
`CHAIN_ADMIN` không có bypass ngầm cho ba thao tác này.

### Contract

- OpenAPI validation.
- Generated TypeScript client build.
- Backward compatibility cho client offline trong cửa sổ phiên bản hỗ trợ.

### E2E

- Admin import → preview → publish.
- Store scan → autofill → tạo phiếu → tải ảnh → xem/xuất.
- Offline create → reload → reconnect → sync không trùng.

### Golden

- Luật ngày so với fixture được phê duyệt.
- Excel so cấu trúc/cột/ảnh/protection với mẫu chuẩn.
- Import fixture kiểm tra raw/normalized/error output.

### Thiết bị thật

- iPhone Safari/PWA.
- Android Chrome/PWA.
- Máy quét cầm tay giả lập bàn phím.
- Camera trước/sau, quyền camera và điều kiện mạng kém.

## Release gate tối thiểu

- Test module đã chạm thành công.
- Migration test thành công.
- Tenant isolation test thành công khi chạm dữ liệu/auth.
- Không có known critical/high security issue chưa được chấp nhận bằng văn bản.
- Manual evidence cho UI/offline/Excel tùy phạm vi.

## Fixture

Fixture phải tổng hợp hoặc ẩn danh, bao gồm:

- Barcode 8/12/13/14 chữ số và leading zero.
- Nhiều barcode cùng SKU.
- Một barcode xung đột nhiều SKU.
- Duplicate row.
- Tên Unicode và khoảng trắng header.
- Mất mạng ở từng bước upload/sync.
