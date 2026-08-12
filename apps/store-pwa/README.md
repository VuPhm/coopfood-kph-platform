# Store PWA

Entry point cho nhân viên và cửa hàng trưởng: quét barcode, lập KPH, xem trạng
thái đồng bộ và xuất dữ liệu được phép.

F4-KPH-01 đã scaffold runtime online tối thiểu cho demo: đăng nhập, store
context từ session, tạo/list **Thực phẩm khô & khác** (`TPCN`) và **Thực phẩm
tươi sống** (`TPTS`), barcode lookup và upload 1–3 ảnh. `TPCN`/`TPTS` vẫn là
enum hợp đồng API/database, không phải nhãn hiển thị cho người dùng. Offline
sync, approval/invalidation và export Excel vẫn để milestone sau.

Ranh giới chính:

- Mobile-first và offline-tolerant.
- Barcode scanner qua adapter camera hoặc hardware keyboard.
- IndexedDB là cache/outbox, không phải source of truth.
- Không chứa admin catalog/user management.
