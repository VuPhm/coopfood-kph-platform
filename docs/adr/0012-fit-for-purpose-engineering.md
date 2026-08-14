# ADR-0012: Lựa chọn kỹ thuật theo mức phù hợp và toàn vòng đời

- Trạng thái: Accepted
- Ngày: 2026-08-13
- Người quyết định: Nhóm dự án Co.op Food KPH

## Bối cảnh

Các ADR trước chọn modular monolith và giới hạn việc thêm hạ tầng khi chưa có nhu
cầu. Nếu diễn giải các giới hạn này thành mục tiêu giảm tối đa dependency,
framework hoặc công nghệ, dự án có thể rơi vào underengineering: tự viết lại
capability tiêu chuẩn, dồn complexity vào code/thao tác thủ công hoặc thiếu mô
hình vận hành và bảo trì.

Ngược lại, cho phép mọi công nghệ chỉ vì nó hiện đại hoặc có thể hữu ích trong
tương lai sẽ tạo overengineering. Cần một tiêu chí thống nhất để đánh giá giải
pháp mà không thiên về một trong hai cực.

## Quyết định

- Chọn kiến trúc, framework, thư viện và hạ tầng theo mức phù hợp với contract,
  tiêu chuẩn, bảo mật, độ tin cậy, khả năng vận hành, bảo trì và tổng chi phí sở
  hữu. Số lượng thành phần hoặc dòng code ít hơn không phải mục tiêu tự thân.
- Ưu tiên giải pháp tiêu chuẩn đã được duy trì tốt thay cho code tự xây khi nó
  giảm rủi ro và chi phí toàn vòng đời. Code tự xây vẫn phù hợp cho domain đặc
  thù hoặc contract nhỏ khi lợi ích kiểm soát lớn hơn chi phí bảo trì.
- “Có bằng chứng/nhu cầu” bao gồm contract nghiệp vụ, security/compliance, chuẩn
  tích hợp, SLO/phục hồi, giới hạn provider, khả năng vận hành/bảo trì, chi phí
  và roadmap đã chấp nhận; không chỉ benchmark tải hoặc sự cố đã xảy ra.
- Dependency nền tảng, topology và data contract vẫn cần ADR. ADR phải nêu
  trade-off, ownership, test, observability, upgrade và removal/migration path
  tương xứng.
- Tiếp tục modular monolith theo ADR-0002. Quyết định này không tự động mở
  microservice, Redis, queue, search engine, Kubernetes hoặc framework cụ thể;
  nó xác định tiêu chí để đánh giá công bằng khi có requirement phù hợp.

## Hệ quả

- Không trì hoãn một công nghệ cần cho bảo mật, chuẩn tích hợp, độ tin cậy hoặc
  vận hành chỉ vì chưa có bottleneck hiệu năng.
- Không dùng “chuẩn” hoặc “dễ mở rộng” như lý do chung chung; giải pháp vẫn phải
  có use case, phạm vi, acceptance evidence và mô hình vận hành cụ thể.
- Review kỹ thuật phải xem cả nguy cơ overengineering lẫn underengineering.
- `docs/ENGINEERING_PRINCIPLES.md` là hướng dẫn áp dụng quyết định này trong công
  việc hằng ngày.

## Quan hệ với ADR trước

ADR này bổ sung cách diễn giải ADR-0002, ADR-0005 và ADR-0007; không supersede
runtime, frontend tooling hoặc topology đã chốt trong các ADR đó.

## Điều kiện xem xét lại

Xem xét lại khi tổ chức có architecture standard, platform bắt buộc, compliance
framework hoặc mô hình ownership mới cần thứ tự ưu tiên khác. Mọi thay đổi vẫn
phải giữ business contract và tenant isolation đã chốt.
