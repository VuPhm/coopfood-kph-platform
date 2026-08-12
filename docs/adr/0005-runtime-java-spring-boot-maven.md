# ADR-0005: Java 21, Spring Boot 4.1 và Maven Wrapper cho backend

- Trạng thái: Accepted
- Ngày: 2026-08-12
- Người quyết định: Nhóm dự án Co.op Food KPH

## Bối cảnh

F1 cần một runtime/backend build reproducible để phát triển modular monolith,
chạy migration PostgreSQL, health/readiness, Testcontainers và CI từ checkout
sạch. Chưa có corporate parent POM, Java toolchain hoặc build convention tồn tại
trong repository.

Java 21 là LTS từ các nhà cung cấp phổ biến và Spring Boot 4.1.0 yêu cầu tối thiểu
Java 17, hỗ trợ tới Java 26; do đó Java 21 đáp ứng framework hiện hành mà vẫn là
baseline LTS quen thuộc cho local/CI. Spring Boot khuyến nghị Maven hoặc Gradle
với dependency management; Maven Wrapper cho phép project ghim và tự tải Maven
đúng version thay vì phụ thuộc Maven cài sẵn ở máy người dùng.

Nguồn kiểm chứng tại ngày quyết định:

- [OpenJDK 21](https://openjdk.org/projects/jdk/21/) xác nhận Java 21 là LTS.
- [Spring Boot 4.1 system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
  xác nhận range Java và Maven tối thiểu.
- [Spring Boot Maven plugin](https://docs.spring.io/spring-boot/maven-plugin/using.html)
  mô tả parent POM/dependency management.
- [Apache Maven releases](https://maven.apache.org/docs/history.html) xác nhận
  Maven 3.9.16 là release 3.9 hiện hành tại ngày quyết định.
- [Maven Wrapper](https://maven.apache.org/tools/mavenwrapper.html) mô tả wrapper
  và `./mvnw`/`mvnw.cmd`.

## Các lựa chọn

### Java 21 + Spring Boot 4.1 + Maven Wrapper 3.9.16

- Dùng Java LTS ổn định, Spring Boot GA hiện hành và Maven convention quen thuộc.
- Parent POM quản lý dependency/plugin version, giảm version drift cho một nhóm
  nhỏ; wrapper làm local/CI tái lập được.
- Cần theo dõi security patch của Boot 4.1.x và JDK distribution.

### Java 25 + Spring Boot 4.1 + Maven Wrapper 3.9.16

- Có LTS mới hơn và Boot 4.1 hỗ trợ.
- Tăng baseline toolchain khi chưa có nhu cầu ngôn ngữ/runtime; làm hẹp tập máy
  local/container có thể chạy F1 mà không đem lại requirement đo được.

### Java 21 + Spring Boot 4.1 + Gradle Wrapper

- Cũng được Spring Boot hỗ trợ và có wrapper reproducible.
- Không có lợi ích đo được cho backend monolith hiện chưa có multi-module build
  phức tạp; thêm một DSL/convention khác khi Maven parent phù hợp use case.

### Java 21 + Spring Boot 3.5 + Maven Wrapper

- Có đường enterprise-support dài hơn cho minor cuối của Boot 3.
- Tại ngày quyết định 3.5.x đã hết OSS support; project mới không nên bắt đầu ở
  generation đã kết thúc OSS support khi không có hợp đồng commercial support.

## Quyết định

Từ F1 backend sử dụng:

- Java **21** (`--release 21`), không dùng preview/incubator API.
- Spring Boot **4.1.0**, Spring MVC servlet stack và executable JAR.
- Maven **3.9.16** qua Maven Wrapper được commit (`./mvnw` và `mvnw.cmd`).
- `spring-boot-starter-parent` 4.1.0 cho dependency/plugin management; không
  override managed dependency version nếu chưa có security/compatibility evidence.
- Maven Enforcer ở scaffold F1 để fail sớm nếu Java runtime không phải 21; CI chỉ
  gọi Maven Wrapper với JDK 21.

Các dependency F1 tối thiểu (web MVC, validation, actuator, Flyway, PostgreSQL,
test và Testcontainers) sẽ được khai báo trong slice scaffold kế tiếp, không phải
ngầm thêm bởi ADR này. Không chọn UI framework, auth provider, object storage
client, Spring Cloud, WebFlux, native image hoặc runtime container trong ADR này.

## Hệ quả

- Local và CI có cùng Maven distribution; README sẽ chỉ document lệnh `./mvnw`.
- Project nhận lifecycle/packaging/dependency management chuẩn của Spring Boot;
  health/readiness F1 dùng Actuator thay vì endpoint tự viết.
- Java 21 là compatibility baseline cho code, Docker image và deployment về sau.
- Boot 4.1.0 phải được nâng theo patch release trong cùng line khi có security
  advisory; major/minor upgrade cần assessment/ADR nếu ảnh hưởng contract.
- Chưa dùng virtual threads, native image, reactive stack hay Spring Cloud chỉ vì
  runtime có hỗ trợ; các capability này cần use case và test riêng.

## Điều kiện xem xét lại

- Provider/deployment bắt buộc Java version khác, hoặc Java 21 không còn nhận
  security update từ distribution được chọn.
- Spring Boot 4.1.x không còn OSS support hoặc có incompatibility đã được xác
  minh với PostgreSQL/Flyway/Testcontainers cần thiết cho F1.
- Build profile thực tế cho thấy Maven gây chậm/khó chia module đáng kể so với
  Gradle, có benchmark và migration plan.
- Có yêu cầu native image/reactive throughput/Spring Cloud đã được đo; các yêu
  cầu đó là ADR riêng, không mở rộng quyết định này.
