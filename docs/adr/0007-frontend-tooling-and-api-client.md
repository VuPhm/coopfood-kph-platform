# ADR-0007: Frontend tooling và generated API client

- Trạng thái: Accepted
- Ngày: 2026-08-12
- Người quyết định: Nhóm platform

## Bối cảnh

F2 cần một Admin Web tối thiểu để nghiệm thu upload → preview → publish và một
client dùng chung cho Admin Web/Store PWA. Repository chưa có frontend runtime;
API contract đã nằm trong OpenAPI và phải có một nguồn sinh client để tránh hai
entry point gọi API không đồng bộ.

## Các lựa chọn

- Scaffold Vite + TypeScript trong npm workspaces, giữ UI F2 online-only và
  client ở package dùng chung.
- Chọn framework UI lớn hơn ngay trong F2, đổi thêm routing/state/design system
  trước khi có acceptance cho KPH UI.
- Viết client riêng trong từng app hoặc gọi `fetch` trực tiếp từ màn hình.

## Quyết định

Chấp nhận Vite + TypeScript cho Admin Web và npm workspaces cho các app/package
frontend. `packages/api-client/src/generated/` là output được sinh từ
`docs/api/catalog-import-preview.openapi.yaml` bằng
`npm run generate:api-client`; Admin Web và Store PWA dùng cùng package này.
F2 chỉ có một màn hình catalog tối thiểu, không mở rộng sang KPH UI, offline,
auth hoặc store membership.

## Hệ quả

Build frontend đơn giản và có thể kiểm tra độc lập bằng TypeScript/Vite; API
contract được kiểm tra trước khi sinh output. Repository phải duy trì
`package-lock.json` và cập nhật generated client cùng OpenAPI. Vite là tooling
build/dev hiện tại, không phải cam kết về design system hoặc deployment topology.

## Điều kiện xem xét lại

Xem xét lại khi có yêu cầu routing/auth phức tạp, SSR, offline bundling, hoặc
chi phí build/deploy đo được khiến Vite/npm workspace không còn phù hợp.
