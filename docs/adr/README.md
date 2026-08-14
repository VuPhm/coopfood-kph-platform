# Architecture Decision Records

ADR ghi quyết định có tác động dài hạn đến kiến trúc, dữ liệu, bảo mật hoặc vận
hành.

Trạng thái: `Proposed`, `Accepted`, `Rejected`, `Superseded`.

## Chỉ mục

| ADR | Trạng thái | Quyết định |
|---|---|---|
| [0001](0001-separate-platform-repository.md) | Accepted | Repository mới tách khỏi Pages legacy |
| [0002](0002-modular-monolith.md) | Accepted | Bắt đầu bằng modular monolith |
| [0003](0003-barcode-lookup-cardinality.md) | Accepted | Barcode lookup trả tối đa một product |
| [0004](0004-business-date-contract.md) | Accepted | LocalDate và hợp đồng ngày hiện hữu |
| [0005](0005-runtime-java-spring-boot-maven.md) | Accepted | Java 21, Spring Boot 4.1 và Maven Wrapper |
| [0006](0006-kph-mvp-operating-policies.md) | Accepted | Fallback barcode, ngày, KPH authority, media và Excel MVP |
| [0007](0007-frontend-tooling-and-api-client.md) | Accepted | Vite/TypeScript và generated API client dùng chung |
| [0008](0008-identity-session-and-store-membership.md) | Accepted | Identity, session và store membership cho F3 |
| [0009](0009-identity-provisioning-boundary.md) | Accepted | Boundary provisioning user, store và membership |
| [0010](0010-kph-online-demo-slice.md) | Accepted | KPH online demo slice và private media adapter local |
| [0011](0011-kph-evidence-stamp-and-excel-baseline.md) | Accepted | Baseline tem ảnh và form Excel KPH từ legacy; chưa mở product approval |
| [0012](0012-fit-for-purpose-engineering.md) | Accepted | Chọn kỹ thuật theo mức phù hợp, tiêu chuẩn và toàn vòng đời |

Không sửa lịch sử của ADR đã accepted để thay đổi quyết định; tạo ADR mới và
đánh dấu ADR cũ `Superseded`.
