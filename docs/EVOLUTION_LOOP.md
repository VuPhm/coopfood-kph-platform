# Vòng tiến hóa dự án

Mục tiêu là tối ưu theo vòng lặp ngắn, có bằng chứng và có khả năng quay lại;
không tối ưu trước cho giả định chưa được kiểm chứng. Vòng lặp tuân theo
[nguyên tắc kỹ thuật](ENGINEERING_PRINCIPLES.md): bằng chứng gồm cả nghiệp vụ,
bảo mật, chuẩn tích hợp, độ tin cậy, vận hành và bảo trì, không chỉ số liệu tải.

```text
Quan sát → Chọn vấn đề → Ghi quyết định → Làm lát cắt nhỏ
   ↑                                      ↓
Học và cập nhật ← Đo sau release ← Kiểm chứng
```

## 1. Quan sát

Nguồn tín hiệu:

- Phản hồi cửa hàng pilot.
- Lỗi production và audit events.
- Thời gian thao tác/quét/tải ảnh.
- Tỷ lệ lookup miss, sync retry và import rejection.
- Chi phí vận hành và độ phức tạp bảo trì.

Không thu thập dữ liệu cá nhân hoặc nội dung ảnh nếu không cần cho chỉ số.

## 2. Chọn một vấn đề

Ưu tiên theo thứ tự:

1. Toàn vẹn/bảo mật dữ liệu.
2. Blocker vận hành tại cửa hàng.
3. Độ tin cậy và khả năng phục hồi.
4. Tốc độ thao tác.
5. Chi phí và developer experience.

Mỗi milestone chỉ có một outcome chính và được ghi trong `NEXT.md`.

## 3. Ghi quyết định

- Quyết định đảo ngược dễ: ghi trong issue/PR.
- Quyết định ảnh hưởng kiến trúc, dữ liệu, bảo mật hoặc vận hành: ADR.
- Chưa đủ dữ liệu: ghi assumption và ngày/điều kiện xem xét lại.

## 4. Làm lát cắt nhỏ

Ưu tiên vertical slice tạo ra một luồng kiểm thử được, tránh xây toàn bộ từng
tầng rồi mới tích hợp. Feature flag chỉ dùng khi thực sự cần triển khai dần.

## 5. Kiểm chứng

Kết hợp unit, integration, security, E2E và kiểm tra thiết bị thật tùy rủi ro.
Không dùng độ phủ code đơn thuần làm bằng chứng hoàn thành.

## 6. Đo sau release

Mỗi thay đổi vận hành phải trả lời:

- Kỳ vọng thay đổi chỉ số nào?
- Quan sát ở đâu?
- Mức nào cần rollback?
- Ai/điều gì xác nhận thành công?

## 7. Học và cập nhật

Sau milestone/pilot:

- Cập nhật `CURRENT_STATE.md` và `NEXT.md`.
- Ghi changelog/ADR nếu cần.
- Loại bỏ assumption sai và debt không còn giá trị.
- Thêm, thay hoặc loại bỏ hạ tầng khi vòng lặp chứng minh nó cải thiện tổng thể
  tính phù hợp, độ tin cậy, vận hành hoặc chi phí sở hữu.

## Ngưỡng xem xét kiến trúc

Tạo ADR đánh giá cache/queue/tách service hoặc công nghệ nền khác khi xuất hiện
ít nhất một điều kiện:

- SLO không đạt dù đã tối ưu hợp lý implementation/query hiện tại.
- Tác vụ dài gây timeout hoặc tranh chấp rõ ràng.
- Một module cần scale/deploy độc lập vì tải hoặc ownership thực tế.
- Yêu cầu tích hợp bắt buộc event delivery bền vững.
- Yêu cầu bảo mật, compliance, chuẩn tích hợp hoặc phục hồi không thể đáp ứng an
  toàn bằng topology hiện tại.
- Chi phí vận hành hiện tại cao hơn đáng kể giải pháp mới.

Ngưỡng này ngăn overengineering, không phải lệnh trì hoãn công nghệ đến khi hệ
thống gặp sự cố. Requirement đã được chấp nhận và risk analysis có thể là bằng
chứng đủ trước production.
