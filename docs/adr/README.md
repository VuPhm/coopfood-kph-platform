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

Không sửa lịch sử của ADR đã accepted để thay đổi quyết định; tạo ADR mới và
đánh dấu ADR cũ `Superseded`.
