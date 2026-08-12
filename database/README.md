# Database

PostgreSQL là nguồn dữ liệu trung tâm. Schema được quản lý hoàn toàn bằng
migration trong version control.

F1 bắt đầu history bằng `backend/src/main/resources/db/migration/V1__foundation_baseline.sql`.
Migration này chưa tạo domain table; catalog, identity và KPH phải thêm migration
mới trong vertical slice của chính chúng.

Quy tắc:

- Migration đã merge là bất biến.
- Mọi identifier nghiệp vụ như barcode/SKU/NCC dùng text/varchar.
- Query giao dịch luôn có store scope.
- Dùng constraint/index để cưỡng chế invariant, không chỉ validation ở UI.
- Seed chỉ chứa dữ liệu tổng hợp.
