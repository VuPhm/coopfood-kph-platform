# Trạng thái hiện tại

Cập nhật: 2026-08-14

## Giai đoạn

`F4 — KPH online MVP đang triển khai; F4-KPH-01 online demo slice đã hoàn tất`

Repository mới đã được tách khỏi ứng dụng GitHub Pages hiện tại. Runtime F1 đã
được scaffold và xác nhận local với Java 21/Spring Boot/Maven Wrapper, PostgreSQL
Compose, Flyway baseline và Testcontainers smoke test. Repository GitHub đã được
tạo, branch foundation đã push và draft PR #1 đã pass cả Docs check lẫn Backend
check với PostgreSQL Testcontainers; chưa có environment cloud hoặc dữ liệu
production.

Baseline legacy extraction F1 đã hoàn tất ở mức tài liệu từ nhánh
`codex/deploy-single-pages`, commit
`c4592977409ab6cff001b754d7fed86fd8d1e4e3`. Chưa tạo screenshot/golden file
được phê duyệt và chưa implement test executable.

## Đã chốt

- Hệ thống mới phát triển ở repository độc lập.
- Hình thái triển khai đầu tiên là modular monolith.
- ADR-0012 chốt nguyên tắc lựa chọn kỹ thuật theo mức phù hợp, tiêu chuẩn và toàn
  vòng đời: không tối ưu số dependency/framework tự thân, tránh cả
  underengineering lẫn overengineering; bằng chứng gồm nghiệp vụ, bảo mật, tích
  hợp, độ tin cậy, vận hành, bảo trì, provider, chi phí, roadmap và tải.
- Backend ưu tiên Java/Spring Boot, PostgreSQL và object storage private.
- Backend runtime là Java 21, Spring Boot 4.1.0 và Maven Wrapper 3.9.16 theo
  ADR-0005; F1 sẽ dùng Spring MVC executable JAR.
- F1 đã có local PostgreSQL-only Compose, Flyway `V1` không chứa domain schema,
  Actuator health/readiness và CI backend check dùng JDK 21 + Testcontainers.
- Xác nhận local F1 ngày 2026-08-12: `mvn verify` chạy 1 Testcontainers smoke
  test pass; Compose PostgreSQL healthy; backend local trả health/readiness `UP`.
- Store PWA và Admin Web là hai entry point trong cùng monorepo.
- Catalog import có staging/validation/publish.
- Một barcode active chỉ trả về một sản phẩm active; một SKU có thể có nhiều
  barcode.
- Dữ liệu giao dịch được cô lập theo cửa hàng.
- Offline dùng IndexedDB + outbox + idempotency, triển khai sau MVP online.
- Giao diện mới phải trích xuất và kế thừa có chủ đích UI DNA từ repository
  `tool-kph`; không thiết kế lại từ trang trắng và không copy bundle minified.
- Logic nghiệp vụ legacy phải được behavior-inventory và khóa bằng golden tests.
- Hệ thống mới bổ sung login, role và store membership; tenant isolation là
  trách nhiệm backend.
- UI DNA, behavior inventory, screen map và kế hoạch golden fixture hiện có tại
  `docs/legacy/`; chúng phân biệt rõ behavior cần giữ, cải tiến có chủ đích và nợ
  kỹ thuật không được copy.
- Legacy scanner hiện chỉ điền raw SKU/UPC, chưa lookup catalog; lookup tự điền
  SKU/tên sản phẩm/NCC là capability mới phải giữ cardinality `0 hoặc 1`.
- Barcode lookup không tìm thấy cho phép quét lại hoặc fallback nhập tay có cờ
  `NOT_FOUND`; fallback không suy diễn product hay hiển thị danh sách lựa chọn.
- `HSD == NSX` là validation error. Nội dung condition/resolution `Khác` là
  optional và normalize về nhãn legacy khi trống.
- Tạm thời chỉ `STORE_MANAGER` (CHT) đúng membership được sửa, duyệt hoặc vô hiệu
  hóa phiếu; `CHAIN_ADMIN` không có bypass KPH ngầm.
- Một NCC có thể cung cấp nhiều sản phẩm. Cả ảnh original và stamped được giữ
  private theo vòng đời phiếu; Excel/logo approved dùng legacy read-only làm
  provenance, chỉ descriptor/asset đã duyệt mới vào repo mới.
- ADR-0011 đã chốt technical baseline từ legacy cho tem ảnh và form Excel. Tem
  gồm giờ/thứ/ngày + store code/name ở góc dưới trái, JPEG không upscale trong
  `1280×720`, target nén `550 KiB`, timestamp precedence EXIF → `lastModified` →
  controlled/server clock. Form Excel generated baseline giữ 16 cột, O:Q ảnh,
  R approver, footer/protection/formula guard; legacy không có workbook/template
  và code export không chèn logo.
- Legacy chỉ cache app shell; record/ảnh KPH sống trong memory, còn store profile
  và tối đa năm detected-by sống trong localStorage. Đây không phải offline sync
  hoặc tenant isolation của hệ thống mới.
- Baseline Excel source đã inventory được 16 cột logic, layout ảnh mở rộng O:Q,
  sheet protection và formula-injection guard; mẫu nghiệp vụ approved vẫn cần
  được tạo bằng dữ liệu tổng hợp.
- F3 dùng Spring Security cho HTTP/session/CSRF, BCryptPasswordEncoder cho
  password hash và server-side HttpSession; SSO/MFA chưa được suy diễn.
- Store identity được xác định từ session và membership phía backend. Role toàn
  cục là `CATALOG_ADMIN`/`CHAIN_ADMIN`; membership theo store là
  `EMPLOYEE`/`STORE_MANAGER`, không cho client tự chọn scope.

## Dữ liệu mẫu đã khảo sát

File mẫu input ngày 12.08 đã được khảo sát read-only; có một sheet `Sheet1`, 91
dòng dữ liệu và năm cột:

```text
NCC | Tên NCC | UPC | SKU | Tên sản phẩm
```

Quan sát tại thời điểm khảo sát: 91 UPC duy nhất, 85 SKU (sáu SKU có hai UPC), 40
NCC và 84 tên sản phẩm; không UPC nào ánh xạ tới nhiều SKU. `NCC`, `UPC`, `SKU`
là numeric cell trong sample và header `Tên sản phẩm ` có whitespace cuối; importer
phải đọc chúng thành string exact. File thật không được đưa vào Git; xem
`docs/legacy/EXCEL_COMPATIBILITY.md`.

## Chưa chốt

- Nhà cung cấp hosting/PostgreSQL/object storage.
- Quy tắc chọn NCC chính khi một SKU có nhiều NCC trong tương lai.
- Yêu cầu SSO/MFA và retention dữ liệu chính thức.
- Mức độ thay đổi visual/interaction nào được chấp nhận so với UI legacy.
- Product approval cho render tem/form Excel, template/provenance/logo (nếu có)
  và policy approver/phạm vi store/audit để mở export/full approval.
- Cửa sổ thời gian sửa/duyệt, quyền override khẩn cấp và thời hạn retention sau
  MVP cho bản gốc/stamped.

## Rủi ro hiện tại

- Source nghiệp vụ hệ thống cũ nằm trong bundle lớn; cần trích hợp đồng bằng test
  và golden fixtures, không copy nguyên bundle.
- Offline, ảnh và quyền chéo cửa hàng là các phần rủi ro cao nhất.
- Dữ liệu master ban đầu có thể chứa mã dài/leading zero; importer phải đọc mọi
  identifier dạng chuỗi.
- Nếu scaffold UI trước khi có UI/behavior inventory, dự án dễ mất các affordance
  quen thuộc hoặc vô tình thay đổi nghiệp vụ.
- Nếu so XLSX theo raw bytes, password/hash và package metadata không xác định sẽ
  tạo golden test giả; cần canonical structural assertions + render review.
- Focus trap/restore focus và Escape chưa nhất quán trong legacy; không được coi
  nợ accessibility này là parity requirement.

## Gate và blocker

- Không có blocker để tiếp tục foundation/catalog slice không chạm KPH UI.
- F1 đã đạt evidence local và GitHub Actions trên draft PR #1: Docs check và
  Backend check đều pass. Không còn blocker để bắt đầu F2 Catalog vertical slice.
- F2-CAT-01 đã hoàn tất: migration `V2` tạo staging/import rows, catalog version,
  supplier/product/barcode tables; PostgreSQL constraints giữ identifier dạng
  text, một barcode active không thể trỏ hai product và chỉ có một version current.
- Fixture CSV tổng hợp cho identifier exact, leading zero và barcode conflict đã
  được thêm vào backend test resources; persistence contract test chạy trên
  PostgreSQL Testcontainers.
- Bản test tay đầu tiên đã chạy qua backend local: upload CSV hợp lệ trả
  `VALIDATED` với 3 dòng; upload barcode conflict trả `REJECTED`; cả hai không
  tạo `catalog_version`. Backend và PostgreSQL local đã được dừng sau kiểm tra.
- F2-CAT-02 đã hoàn tất CSV/XLSX preview-staging: XLSX đọc theo cell type, giữ
  identifier exact, chặn formula/error/precision-loss và áp giới hạn mặc định
  10 MiB/10.000 dòng. OpenAPI preview đã cập nhật.
- F2-CAT-03 đã hoàn tất publish/lookup contract: batch `VALIDATED` được publish
  nguyên tử vào version current, retry cùng batch trả lại cùng version; lookup
  chỉ đọc catalog current và trả `found`/`not-found`, không lộ staging.
- F2-CAT-04 đã hoàn tất handoff frontend tối thiểu: client TypeScript được sinh
  từ OpenAPI và dùng chung cho Admin Web/Store PWA; Admin Web đã có upload →
  preview staging → publish, khóa publish với batch `REJECTED` và hiển thị lỗi
  theo batch/dòng. Vite proxy local và build static đã được kiểm tra.
- F2-CAT-05 đã hoàn tất acceptance closeout ngày 2026-08-12: `mvn verify` chạy
  19 test với PostgreSQL Testcontainers và Flyway từ database trống; docs check,
  generated client check, Admin Web type-check và static build đều pass.
- Manual acceptance dùng fixture tổng hợp: batch hợp lệ 3 dòng giữ nguyên
  leading zero, publish tạo đúng một catalog version và lookup trả một product;
  barcode chưa có trả `not-found`. Batch conflict trả `REJECTED` với lỗi theo
  dòng `BARCODE_CONFLICT`, và backend trả `409 BATCH_NOT_PUBLISHABLE` khi thử
  publish trực tiếp. Vite Admin Web phục vụ entry point và proxy lookup thành
  công.
- F3-ID-01 đã hoàn tất: migration `V3` tạo users, global roles, stores và
  store memberships với unique/active constraints; login/logout, session cookie,
  CSRF và `/api/auth`/`/api/stores` contract đã có. `/api/admin/**` yêu cầu
  `CATALOG_ADMIN`; catalog/stores yêu cầu authenticated; membership bị revoke
  được reload từ database ở mỗi request.
- F3-ID-01 evidence: full backend `verify` pass 27 tests trên PostgreSQL
  Testcontainers; security tests khóa unauthenticated 401, employee/chain-admin
  denial, cross-store denial, duplicate membership, logout, CSRF mutation và
  revoke membership trong session cũ. OpenAPI 0.3, generated client và Admin Web
  login gate đã được cập nhật; client build/type-check và static build pass.
- F3-ID-02 đã hoàn tất: migration `V4` bổ sung `updated_at` cho membership và
  append-only `audit_events`; boundary provisioning server-side cho user/store/
  global role/membership chỉ mở cho `CHAIN_ADMIN`.
- F3-ID-02 contract gồm create/update/deactivate, role replacement, membership
  upsert/list, identifier bất biến, BCrypt password policy, active-target
  validation và error contract; `CATALOG_ADMIN` bị chặn ở boundary provisioning.
- F3-ID-02 evidence: backend `verify` pass 31 test trên PostgreSQL Testcontainers;
  security HTTP tests khóa CSRF, role denial, inactive target, session revoke
  sau deactivate và audit metadata không chứa password/session; OpenAPI 0.4,
  generated client và docs check đã đồng bộ.
- Ngày 2026-08-14, CSRF được siết theo chuẩn state-changing request: `POST
  /api/auth/logout` không còn được miễn CSRF; security test xác nhận request thiếu
  token bị từ chối nhưng logout có token vẫn hủy session. API client hiện có đã
  gửi token cho mutation nên không đổi public contract.
- F4-GATE-01 đang triển khai: thêm executable synthetic contract fixtures và pure
  policy tests cho date, KPH option matrix, image timestamp/resize manifest và
  Excel 16-column/O:Q/R/formula guard. Test class `GoldenFixtureContractTests`
  hiện pass 9 test methods; fixture đã bổ sung biên validation ngày, precedence
  trạng thái, detail optional của `Khác`, kiểm tra aspect ratio/no-upscale và
  safe formula values. Manifest synthetic/provenance và presentation date
  `dd/mm/yyyy` đã được khóa bằng test; fixtures đặt trong backend test resources
  và có trace tới behavior inventory. Ma trận screenshot tổng hợp đã được chuẩn
  bị tại `docs/legacy/SCREENSHOT_ACCEPTANCE_MATRIX.md`; tất cả scenario còn
  `pending-product-review` dù Store PWA runtime demo đã được mở.
- Screenshot product review vẫn pending; các feature cần cửa sổ sửa/duyệt hoặc
  override khẩn cấp vẫn bị gate tới khi policy đó được chốt. Online demo UI đã
  được mở theo ADR-0010 với phạm vi create/list rõ ràng.
- Ngày 2026-08-14, product owner tạm hoãn screenshot/product review sang một
  round UI riêng. Trạng thái vẫn là `pending-product-review`; round hiện tại chỉ
  tiếp tục task kỹ thuật ngoài phạm vi thay đổi presentation/UI.

## F4-KPH-01 online demo slice đã hoàn tất

- Migration `V5` tạo `kph_records` và `kph_photos`; record thuộc store, giữ actor,
  business date, quantity/unit, condition/resolution, lookup status và snapshot
  catalog tại thời điểm tạo. Không có hard delete hoặc cross-store query trong
  slice này.
- Backend có `GET/POST /api/stores/{storeId}/kph` và endpoint đọc stamped photo
  private. Store scope lấy từ URL nhưng luôn đối chiếu membership active trong
  session; actor và store name/code không nhận từ payload client.
- Barcode found được resolve lại ở backend và snapshot SKU/tên/NCC; barcode
  không tìm thấy giữ `NOT_FOUND`, cho phép manual name/SKU/NCC và không gán product
  reference. `STORE_MANAGER` không được bypass membership.
- Local private media adapter nhận đúng JPEG/PNG theo signature thực tế (không chỉ
  MIME khai báo), tạo original + stamped JPEG, resize không upscale trong envelope
  `1280×720`, lưu checksum/key trong PostgreSQL và phục vụ ảnh với `private,
  no-store`. Boundary canonical path cũng chặn traversal qua symlink khi đọc/ghi;
  lỗi ghi dẫn xuất cũng cleanup file original vừa tạo; production object storage
  chưa được chọn.
- Adapter local đã align technical baseline ADR-0011: ưu tiên EXIF
  `DateTimeOriginal`/`DateTimeDigitized`/`DateTime` → metadata text tương đương
  → `lastModified` → controlled clock, stamp JPEG hai dòng ở góc dưới trái với
  giờ/thứ/ngày + store identity, ellipsis tên dài, envelope không upscale và nén
  best-effort mục tiêu `550 KiB`.
  `captured_at` là evidence timestamp, còn audit vẫn dùng server time; không coi
  stamp/render hiện tại là product approval.
- Store PWA đã có login/session, store context, form hai loại phiếu (nhãn UI:
  **Thực phẩm khô & khác** / **Thực phẩm tươi sống**; enum hợp đồng vẫn là
  `TPCN`/`TPTS`), conditional `Khác`, barcode lookup, 1–3 ảnh, responsive
  history và reload đọc lại dữ liệu backend. UI online tái hiện workspace legacy
  có chủ đích: hai entry rõ loại, tab/count/selection theo loại, table desktop/
  card mobile, modal sectioned, trigger lịch riêng, preview/lightbox ảnh, focus
  trap/restore và Escape nhất quán. Synthetic seed bật bằng `KPH_DEMO_SEED=true`.
- Selection hiện là affordance review danh sách; export vẫn disabled minh bạch vì
  chưa có workflow/backend contract. Invalidation đã được mở ở F4-KPH-02 với
  manager guard, reason và audit; không mô phỏng hard delete hoặc export
  client-only để tạo parity giả.
- Evidence: `KphOnlineHttpTests` pass 4 test trên PostgreSQL Testcontainers;
  manual browser smoke pass login → lookup → form matrix → JPEG upload → save →
  stamped private photo/list. F4-KPH-02 bổ sung Store PWA presentation test
  (label enum-safe, `dd/mm/yyyy` và business timezone), type-check/static build,
  và visual smoke synthetic desktop `1440×900` / mobile `390×844` cho workspace,
  tab selection, modal, date trigger và Escape; console không có error. Product
  screenshot review vẫn `pending-product-review`. `npm run test:store`,
  `npm run check:store` và `npm run build:store` pass.
- Store PWA demo nay nhận `VITE_DEMO_BUSINESS_DATE=2026-01-16` riêng cho
  screenshot evidence để đóng băng ngày hiển thị/default theo matrix; khi không
  đặt biến thì vẫn dùng business clock `Asia/Ho_Chi_Minh`. Cấu hình không đổi
  contract hay business date backend. Runtime smoke synthetic đã xác nhận lại
  manager invalidation có reason/audit và mobile card layout; không có browser
  console error.
- ADR-0010 ghi rõ demo slice không đồng nghĩa screenshot product review đã
  approved. Offline sync, camera scanner thật, Excel export và approval đầy đủ
  vẫn là phần tiếp theo; invalidation đã có contract riêng trong F4-KPH-02.
- F4-KPH-02 lifecycle slice đã hoàn tất phần vô hiệu hóa: migration `V6` thêm
  `kph_status_history`; `POST /api/stores/{storeId}/kph/invalidate` nhận nhiều
  phiếu cùng loại, kiểm tra `STORE_MANAGER` đúng membership, yêu cầu reason,
  cập nhật atomic từ `SUBMITTED` sang `INVALIDATED` và ghi cả audit JSONB lẫn
  status history. Store PWA có modal reason, focus/Escape và hiển thị trạng thái;
  generated client/OpenAPI đã đồng bộ. `KphOnlineHttpTests` pass 4 test trên
  database sạch/Testcontainers, gồm role denial, reason bắt buộc, audit và
  retry conflict. Excel export vẫn chưa triển khai; screenshot product review
  vẫn `pending-product-review`.
- Runtime evidence sau F4-KPH-02 phát hiện tab loại phiếu active bị cắt ở
  viewport mobile `390×844`. Store PWA đã bổ sung auto-reveal theo chiều ngang
  sau đổi tab (không animation), giữ tab active trong vùng nhìn thấy và không
  đổi API/schema. Browser smoke synthetic xác nhận cả hai tab active nằm trong
  bounds của viewport; `npm run test:store`, `npm run check:store`,
  `npm run build:store`, `./scripts/check-docs.sh` và backend `verify` 48 test
  đều pass. Screenshot product review vẫn giữ `pending-product-review`.
- Round handoff readiness đã khóa 14 `data-testid` seam cho login/workspace,
  store context, create/history, lookup/photo và invalidation overlay bằng
  `scripts/check-store-ui-contract.mjs`. Đây là seam kiểm thử/presentation,
  không phải yêu cầu giữ DOM/CSS; UI legacy chỉ được chuyển sau khi đối chiếu
  screen map/behavior inventory và giữ nguyên API, session authority, lifecycle
  cùng accessibility policy.
