# Mô hình dữ liệu khái niệm

Đây là mô hình logic, không thay thế migration SQL.

## Identity và cửa hàng

```text
users ──< store_memberships >── stores
               │
               └── role
```

Một người có thể thuộc nhiều cửa hàng trong tương lai. Request store-scoped phải
được đối chiếu membership ở backend; không tin `store_id` do client tự gửi.

## Catalog

```text
suppliers ──< product_suppliers >── products ──< product_barcodes
                                          │
catalog_import_batches ──< import_rows ───┘
```

Catalog published được version hóa bất biến: `products`, `suppliers` và các
mapping barcode thuộc một `catalog_version`; lookup chỉ join version đang
`current`. Vì vậy barcode có thể xuất hiện lại ở version lịch sử khác, nhưng
trong cùng một version active barcode chỉ được ánh xạ tới một product.

Các invariant:

- `products.sku_code`: unique trong tập active theo policy đã chốt.
- `product_barcodes.barcode`: unique trong catalog active/published.
- Nhiều barcode có thể trỏ cùng product.
- Một supplier có thể liên kết với nhiều product.
- Một product có tối đa một supplier primary đang hiệu lực.
- Import rows giữ raw/normalized payload và validation messages đủ để audit.

## KPH và ảnh

```text
stores ──< kph_records >── products
              │
              ├──< kph_photos
              ├──< kph_status_history
              └──< audit_events
```

KPH chứa:

- ID do client tạo hoặc ID tương thích offline.
- `store_id`, `created_by`, timestamps.
- Product reference nếu lookup thành công.
- Barcode đã quét.
- Trạng thái catalog lookup; fallback manual sau scan not-found giữ `NOT_FOUND`
  cùng barcode đã quét (nếu có), không gán product reference.
- Snapshot SKU/tên sản phẩm/mã và tên NCC.
- Loại, ngày, số lượng, tình trạng, biện pháp và ghi chú.
- Trạng thái lifecycle/sync tách biệt khi cần.

Mỗi `kph_photo` sau này giữ reference private, checksum và thứ tự cho cả original
upload lẫn stamped derivative. Hai version được giữ theo vòng đời record; không
lưu URL public hoặc nội dung ảnh trong audit event.

## Đồng bộ

```text
processed_mutations
- client_mutation_id
- user_id / device scope
- operation
- result reference
- processed_at
```

Server phải trả lại cùng kết quả cho một mutation đã xử lý thay vì tạo bản ghi
mới. Retention của idempotency records được chốt trước pilot offline.

## Audit

Audit event tối thiểu gồm actor, action, target, store scope, timestamp và metadata
đã lọc. Không lưu password/session token hoặc nội dung ảnh trong audit metadata.
