# Database

PostgreSQL là nguồn dữ liệu trung tâm. Schema được quản lý hoàn toàn bằng
migration trong version control.

Quy tắc:

- Migration đã merge là bất biến.
- Mọi identifier nghiệp vụ như barcode/SKU/NCC dùng text/varchar.
- Query giao dịch luôn có store scope.
- Dùng constraint/index để cưỡng chế invariant, không chỉ validation ở UI.
- Seed chỉ chứa dữ liệu tổng hợp.
