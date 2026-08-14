# Sổ ghi nhận có điều kiện

Cập nhật: 2026-08-14

## Mục đích

Tài liệu này giữ các gợi ý từ stakeholder có thể hữu ích về sau nhưng **chưa phải
quyết định, task hay roadmap**. Khi trigger của một mục chưa xảy ra, agent không
cần khảo sát thêm, triển khai thử hoặc làm thay đổi phạm vi milestone hiện tại.

Khi trigger xảy ra, người mở task phải kiểm chứng lại thông tin còn hiệu lực,
viết acceptance criteria và tạo ADR nếu lựa chọn ảnh hưởng hạ tầng, bảo mật,
topology hoặc data contract. Sau khi có quyết định, cập nhật nguồn sự thật liên
quan và đóng hoặc xóa mục khỏi sổ này.

Nguồn ghi nhận: trao đổi stakeholder nhận ngày 2026-08-14. Các mô tả ưu đãi,
quota, credit và thời hạn dùng thử của nhà cung cấp chưa được kiểm chứng và có
thể thay đổi.

## Các mục đang để chờ

### CN-01 — Managed PostgreSQL cho môi trường test từ xa

**Ghi nhận có chọn lọc:** Neon là một ứng viên managed PostgreSQL đáng khảo sát
khi cần môi trường test từ xa có ít dữ liệu text. Việc dùng console/AI hỗ trợ SQL
chỉ là tiện ích vận hành, không phải tiêu chí kiến trúc hay đường tích hợp của
Store PWA.

**Không ghi nhận:** Store PWA/mobile kết nối hoặc “sync” trực tiếp vào PostgreSQL.
Ranh giới đã chốt vẫn là client → HTTPS/API → backend → PostgreSQL; không phân
phối database credential, không bỏ qua authorization, validation, audit hoặc
tenant isolation phía backend. Ảnh private cần storage phù hợp riêng, không được
suy diễn là đã giải quyết chỉ vì có database.

**Trigger kích hoạt:** Có task được chấp nhận cần một trong các điều sau:

- demo nhiều thiết bị/người dùng không thể chạy trên máy local;
- staging từ xa để kiểm thử API/session/catalog sync;
- bắt đầu chọn PostgreSQL cho pilot hoặc production ở F6.

**Chỉ làm sau trigger:** So sánh Neon với các phương án phù hợp khác về region và
độ trễ từ Việt Nam, JDBC/Flyway/Testcontainers workflow, connection limit/pooling,
backup/restore, TLS, secret management, data residency, ownership, khả năng nâng
cấp/rời provider và tổng chi phí. Môi trường phải được dựng từ migration và dữ
liệu tổng hợp, không sửa schema thủ công qua console.

### CN-02 — VPS/cloud cho test ngắn hạn

**Ghi nhận có chọn lọc:** Oracle Cloud, Microsoft Azure, VPSMMO, InterData và
HOSTVN là các đầu mối có thể khảo sát cho một spike/test environment. Tên nhà
cung cấp trong danh sách này không tạo ưu tiên và không đồng nghĩa đã được duyệt.

**Không ghi nhận:** Các con số free tier, credit, cấu hình, điều kiện thẻ hoặc
thời hạn trial như cam kết hiện hành. Trial ngắn hạn không tự đủ điều kiện làm
pilot/production và việc hủy trước hạn không được giả định là luôn miễn phí.

**Trigger kích hoạt:** Có acceptance test bắt buộc chạy qua Internet trên thiết
bị thật, hoặc F6 mở task chọn hosting/staging với owner và ngân sách/giới hạn chi
phí rõ ràng.

**Chỉ làm sau trigger:** Kiểm chứng điều khoản trên nguồn chính thức tại thời
điểm đánh giá; sau đó so sánh region/latency, kiến trúc CPU và Java/container
compatibility, TLS/domain, firewall, secret, backup/restore, monitoring, quota,
billing guard, ownership bàn giao, data residency và đường migration. Dùng
account/project tách biệt; không đưa dữ liệu vận hành thật vào trial.

### CN-03 — User/Account trên Admin Web và timeout không hoạt động

**Ghi nhận có chọn lọc:** Nhu cầu nghiệp vụ là người dùng trên thiết bị công vụ
có thể login/logout, và Admin Web có nơi quản lý user/account/store. Backend hiện
đã có account, role, store membership, login/logout và provisioning boundary;
UI quản trị đầy đủ vẫn là một slice riêng. Không dùng chung account giữa nhân
viên chỉ vì dùng chung thiết bị.

Mốc `30 phút` được giữ như **đề xuất policy timeout khi không hoạt động**, chưa
phải contract. Cần phân biệt idle timeout với absolute session lifetime và không
được chỉ dựa vào timer phía client để thu hồi quyền.

**Trigger kích hoạt:**

- Admin Web mở task UI provisioning user/store/membership; hoặc
- chuẩn bị pilot trên thiết bị công vụ dùng chung và security/product owner cần
  chốt rủi ro phiên bị bỏ quên.

**Chỉ làm sau trigger:** Chốt actor/role được quản trị, luồng tạo/khóa/reset,
audit và acceptance UI. Với timeout, chốt thời lượng bằng policy, định nghĩa sự
kiện nào tính là activity, server-side invalidation, cảnh báo trước logout, xử lý
form chưa lưu, nhiều tab, offline/reconnect và cách test bằng clock kiểm soát.
Thay đổi session policy cần security test và ADR nếu ảnh hưởng mô hình session.

### CN-04 — Cấu hình endpoint khi đổi môi trường/server

**Ghi nhận có chọn lọc:** Client phải đổi target environment bằng cấu hình deploy,
không sửa business code. Ưu tiên HTTPS hostname ổn định và same-origin/reverse
proxy; IP thay đổi được xử lý ở DNS/platform config thay vì phát hành lại logic
ứng dụng.

**Trigger kích hoạt:** Có server đầu tiên ngoài local, frontend/backend được
deploy khác origin, hoặc quy trình promote staging → pilot cần cùng artifact với
cấu hình môi trường khác nhau.

**Chỉ làm sau trigger:** Chọn rõ build-time hay runtime configuration, allowlist
endpoint tin cậy, TLS/CORS/cookie/CSRF, cache invalidation, rollback và smoke
test. Không mở ô cho người dùng tùy ý nhập server URL vì có thể làm lộ session
hoặc dữ liệu sang endpoint giả mạo. Nếu cấu hình làm thay đổi deployment topology,
ghi ADR và cập nhật runbook deploy.

### CN-05 — Danh mục nhỏ để kiểm thử server ↔ Store PWA

**Ghi nhận có chọn lọc:** Có thể dùng khoảng 10–20 sản phẩm **hoàn toàn tổng hợp**
để kiểm thử lookup/sync từ thiết bị mà không cần danh mục vận hành đầy đủ. Repo
đã có fixture/seed tổng hợp nhỏ; không tăng số lượng chỉ để giống dữ liệu thật.

**Trigger kích hoạt:** Một test case đã được chấp nhận cần độ phủ mà fixture hiện
tại chưa có, ví dụ nhiều barcode cùng SKU, leading zero, not-found, catalog
version change hoặc kiểm thử từ thiết bị với server từ xa.

**Chỉ làm sau trigger:** Bổ sung số dòng tối thiểu bao phủ scenario vào fixture
synthetic, giữ identifier dạng chuỗi, provenance rõ và assertion cụ thể. Không
sao chép, suy đoán hoặc yêu cầu full catalog thật; không dùng sample sản phẩm
ngẫu nhiên nếu không gắn với acceptance case.

## Ghi chú không còn mở

Đề xuất “test sớm không kèm hình ảnh” không còn là lựa chọn cho trạng thái hiện
tại: F4 đã có online slice với 1–3 ảnh private và contract original/stamped.
Không loại ảnh khỏi slice đã hoàn tất để tối giản một môi trường test. Một test
catalog/identity riêng vẫn có thể không upload ảnh nếu acceptance criteria của
chính test đó không liên quan media.
