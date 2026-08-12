# Backend

Backend là Java modular monolith theo ADR-0002 và runtime ADR-0005:

- Java 21 (không dùng preview/incubator API).
- Spring Boot 4.1.0, Spring MVC và executable JAR.
- Maven Wrapper 3.9.16; luôn dùng `./mvnw`, không cần Maven global.
- PostgreSQL qua Flyway; migration nằm ở `src/main/resources/db/migration` và bất
  biến sau khi merge.

## Chạy F1 local

Từ root repository, cần JDK 21 và Docker/OrbStack đang chạy:

```bash
cp .env.example .env
docker compose up -d postgres
./backend/mvnw -f backend/pom.xml spring-boot:run
```

Kiểm tra `http://localhost:8080/actuator/health` và
`http://localhost:8080/actuator/health/readiness`. Dừng dependency local bằng
`docker compose down`; dùng `docker compose down -v` chỉ khi chủ động xóa data
local.

## Kiểm tra

```bash
./backend/mvnw -f backend/pom.xml verify
```

Test integration khởi động PostgreSQL Testcontainers, áp dụng Flyway `V1` từ
database trống rồi kiểm tra health/readiness. Docker phải hoạt động để test này
thành công ở local lẫn CI; không được bỏ qua test để làm kiểm tra xanh.

## Ranh giới source F1

Các module sau sẽ nằm dưới root package `vn.coopfood.kph.platform` theo
package-by-feature: `catalog`, `identity`, `stores`, `kph`, `media`, `sync`,
`audit`, `reporting`. F1 chưa tạo table/entity/API domain; không import internal
repository/entity xuyên module khi các module được thêm.
