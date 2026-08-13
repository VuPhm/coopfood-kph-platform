# Store PWA

Entry point cho nhân viên và cửa hàng trưởng: quét barcode, lập KPH, xem trạng
thái đồng bộ và xuất dữ liệu được phép.

F4-KPH-02 hiện có demo online: đăng nhập, store context từ session, tạo/list
**Thực phẩm khô & khác** (`TPCN`) và **Thực phẩm tươi sống** (`TPTS`), barcode
lookup, upload 1–3 ảnh private và vô hiệu hóa batch có reason/audit cho đúng
`STORE_MANAGER` membership. `TPCN`/`TPTS` vẫn là enum hợp đồng API/database,
không phải nhãn hiển thị cho người dùng. Offline sync, scanner camera thật,
Excel export và approval đầy đủ chưa thuộc slice này.

Ranh giới chính:

- Mobile-first; demo hiện là online-only.
- Barcode nhập hoặc hardware keyboard; scanner camera là capability kế tiếp.
- IndexedDB cache/outbox chưa được triển khai và không phải source of truth.
- Không chứa admin catalog/user management.
