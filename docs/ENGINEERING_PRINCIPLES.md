# Nguyên tắc kỹ thuật

Tài liệu này áp dụng quyết định tại
[ADR-0012](adr/0012-fit-for-purpose-engineering.md).

## Mục tiêu

Thiết kế và lựa chọn công nghệ phải **phù hợp mục đích, theo tiêu chuẩn, dễ vận
hành và dễ bảo trì**. Số lượng dependency, framework, service, abstraction hoặc
dòng code ít hơn không phải là mục tiêu tự thân.

Ưu tiên sự đơn giản khi nó là kết quả của ranh giới rõ, công cụ đúng và mô hình
vận hành mạch lạc. Không từ chối một công nghệ phù hợp chỉ vì nó mới, mạnh hoặc
có thêm khái niệm phải học; cũng không đưa công nghệ vào hệ thống chỉ vì xu
hướng hoặc khả năng có thể cần trong tương lai.

## Tiêu chí lựa chọn giải pháp

Đánh giá giải pháp theo toàn bộ vòng đời, không chỉ tốc độ viết code ban đầu:

1. Đáp ứng đúng hợp đồng nghiệp vụ, bảo mật, toàn vẹn dữ liệu và acceptance
   criteria.
2. Dùng chuẩn và giao thức phổ biến; có khả năng tích hợp, kiểm thử và thay thế
   rõ ràng.
3. Có mô hình vận hành phù hợp: cấu hình, quan sát, backup/restore, nâng cấp,
   xử lý lỗi và rollback/roll-forward.
4. Có khả năng bảo trì: ranh giới sở hữu rõ, tài liệu đủ, cộng đồng/vendor còn
   duy trì, license phù hợp và đội dự án có thể tiếp quản.
5. Độ phức tạp tỷ lệ với rủi ro và roadmap gần; tổng chi phí sở hữu hợp lý hơn
   các lựa chọn khác.
6. Có test strategy và đường loại bỏ/migration nếu giả định ban đầu thay đổi.

Ưu tiên framework, thư viện hoặc dịch vụ tiêu chuẩn đã giải quyết tốt một vấn đề
phổ biến thay vì tự viết lại chỉ để giảm dependency. Code tự xây vẫn phù hợp khi
domain đặc thù, contract nhỏ và lợi ích kiểm soát lớn hơn chi phí bảo trì.

## Tránh cả hai cực

### Overengineering

- Tách service, thêm queue/cache/platform hoặc dựng abstraction khi chưa có
  requirement, rủi ro hay roadmap gần chứng minh nhu cầu.
- Thiết kế cho tải, topology hoặc tích hợp giả định nhưng chưa có cách kiểm
  chứng.
- Chồng nhiều framework cùng trách nhiệm hoặc tạo general-purpose platform trước
  khi có consumer thực tế.

### Underengineering

- Tự viết security, protocol, migration, retry, parser hoặc tooling đã có giải
  pháp tiêu chuẩn phù hợp chỉ để tránh dependency.
- Chọn giải pháp ít thành phần nhưng đẩy complexity sang thao tác thủ công, class
  trung tâm, logic trùng lặp hoặc failure mode ẩn.
- Bỏ qua observability, tenant isolation, test, backup/restore, accessibility hay
  upgrade path để rút ngắn implementation ban đầu.

## Bằng chứng và quyết định

“Có nhu cầu/bằng chứng” không chỉ có nghĩa là benchmark tải. Bằng chứng hợp lệ
gồm contract nghiệp vụ, yêu cầu bảo mật/compliance, chuẩn tích hợp, SLO, khả năng
phục hồi, chi phí vận hành, năng lực bảo trì, giới hạn provider và roadmap đã
được chấp nhận.

- Quyết định đảo ngược dễ có thể ghi trong task/PR cùng lý do và test.
- Dependency nền tảng, topology, data contract hoặc thay đổi có tác động dài hạn
  cần ADR với lựa chọn, trade-off, mô hình vận hành và điều kiện xem xét lại.
- Khi chưa rõ, dùng spike/benchmark/threat model nhỏ để giảm bất định; không mặc
  định chọn phương án ít công nghệ nhất hoặc nhiều khả năng nhất.

Modular monolith là topology khởi đầu phù hợp hiện tại, không phải lệnh cấm dùng
framework, worker, cache, queue hay managed service. Những thành phần đó được mở
khi vượt qua các tiêu chí trên và có ownership/vận hành tương xứng.
