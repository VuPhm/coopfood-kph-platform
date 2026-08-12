# ADR-0002: Modular monolith trước microservice

- Trạng thái: Accepted
- Ngày: 2026-08-12

## Bối cảnh

Dự án do một người phát triển chính với coding agent, cần triển khai nhanh nhưng
vẫn có khả năng mở rộng. Microservice tạo thêm network contracts, deployment,
observability và consistency burden khi chưa có tải/ownership độc lập.

## Quyết định

Backend bắt đầu là một deployable modular monolith, package-by-feature với ranh
giới module được kiểm thử. PostgreSQL và object storage là dependency ngoài.

## Hệ quả

- Transaction và local development đơn giản.
- Module boundaries phải được duy trì chủ động.
- Có thể thêm worker/cache hoặc tách module khi số liệu chứng minh nhu cầu; việc
  tách không phải mục tiêu mặc định.
