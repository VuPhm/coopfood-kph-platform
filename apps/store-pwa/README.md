# Store PWA

Entry point cho nhân viên và cửa hàng trưởng: quét barcode, lập KPH, xem trạng
thái đồng bộ và xuất dữ liệu được phép.

Chưa scaffold runtime. Xem `docs/NEXT.md` và ADR trước khi thêm framework.

Ranh giới chính:

- Mobile-first và offline-tolerant.
- Barcode scanner qua adapter camera hoặc hardware keyboard.
- IndexedDB là cache/outbox, không phải source of truth.
- Không chứa admin catalog/user management.
