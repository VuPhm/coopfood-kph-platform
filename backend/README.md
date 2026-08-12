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

## Manual smoke test catalog preview

Bản manual dùng fixture CSV/XLSX tổng hợp để kiểm tra upload → normalize →
validate → staging; endpoint catalog hiện yêu cầu session authenticated và CSRF
token. Preview không tạo `catalog_version`. XLSX bị giới hạn 10 MiB và 10.000
dòng dữ liệu theo cấu hình mặc định. F3 chưa có public registration/provisioning
API; cần account local đã được provision trước, hoặc dùng
`IdentitySecurityHttpTests` làm fixture contract.

```bash
docker compose up -d postgres
KPH_DATABASE_URL=jdbc:postgresql://localhost:5432/kph_platform \
KPH_DATABASE_USERNAME=kph_app KPH_DATABASE_PASSWORD=kph_local_dev \
./backend/mvnw -f backend/pom.xml spring-boot:run

curl -c /tmp/kph-cookies.txt -sS -X POST \
	-H 'Content-Type: application/json' \
	-d '{"username":"<provisioned-user>","password":"<password>"}' \
	http://localhost:8080/api/auth/login

curl -b /tmp/kph-cookies.txt -X POST \
	-H "X-XSRF-TOKEN: $(awk '$6 == \"XSRF-TOKEN\" {print $7}' /tmp/kph-cookies.txt)" \
  -F 'file=@backend/src/test/resources/catalog/valid-identifiers.csv;type=text/csv' \
  http://localhost:8080/api/admin/catalog/imports/preview
```

Expected happy path: `batchStatus=VALIDATED`, `rowCount=3`, `errorCount=0`,
leading zero vẫn giữ nguyên. Dùng `conflicting-barcode.csv` để thấy
`batchStatus=REJECTED` và `BARCODE_CONFLICT`.

Publish batch đã validate và lookup barcode dùng các endpoint:

```bash
curl -X POST \
  http://localhost:8080/api/admin/catalog/imports/{batchId}/publish
curl 'http://localhost:8080/api/catalog/lookup?barcode=0890123456789'
```

Publish retry cùng `batchId` trả cùng catalog version. Lookup chỉ đọc version
current; barcode chưa có trả `status=not-found` và không có `product`.

Test integration khởi động PostgreSQL Testcontainers, áp dụng Flyway `V1` từ
database trống rồi kiểm tra health/readiness. Docker phải hoạt động để test này
thành công ở local lẫn CI; không được bỏ qua test để làm kiểm tra xanh.

## Ranh giới source F1

Các module sau sẽ nằm dưới root package `vn.coopfood.kph.platform` theo
package-by-feature: `catalog`, `identity`, `stores`, `kph`, `media`, `sync`,
`audit`, `reporting`. F1 chưa tạo table/entity/API domain; không import internal
repository/entity xuyên module khi các module được thêm.
