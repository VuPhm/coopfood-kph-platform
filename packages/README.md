# Shared packages

Dành cho UI components, generated API client, domain rule thuần cần chạy offline
và test fixtures. Không biến thư mục này thành nơi chứa utility không có owner.

`api-client` chứa TypeScript client dùng chung cho Admin Web và Store PWA. File
trong `packages/api-client/src/generated/` được sinh từ
`docs/api/catalog-import-preview.openapi.yaml`; cập nhật OpenAPI trước, sau đó
chạy `npm run generate:api-client`. Client có ba operation: preview import,
publish batch và lookup barcode.
