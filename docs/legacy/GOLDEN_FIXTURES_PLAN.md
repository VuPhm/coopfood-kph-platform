# Kế hoạch golden fixtures legacy

## Mục tiêu và trạng thái

Kế hoạch này chuyển các behavior đã inventory thành bằng chứng chạy lặp lại,
không sao chép bundle legacy. Hiện trạng: **đã có executable contract fixtures
cho date/KPH/image/Excel; chưa duyệt golden file hoặc screenshot baseline**.
Runtime demo online đã được mở theo ADR-0010 để tạo evidence; screenshot/product
gate vẫn đang mở trước pilot.

Fixture phải tổng hợp hoặc ẩn danh; không dùng workbook, ảnh, tên nhân viên, mã
cửa hàng hoặc catalog production. Không commit secret/password thực.

## Nguyên tắc

- Mỗi fixture có ID nối tới
  [behavior inventory](BEHAVIOR_INVENTORY.md), mục đích, input, expected output
  và người/ngày phê duyệt.
- Expected business result được viết độc lập với DOM/CSS selector và minified
  function name.
- File nhị phân không so raw bytes nếu chứa timestamp, random salt/hash hoặc
  metadata không quyết định nghiệp vụ; so cấu trúc canonical và render có chủ
  đích.
- Visual golden chỉ dùng dữ liệu tổng hợp, font/runtime được cố định và có
  tolerance nhỏ được công bố.
- Khi fixture phát hiện mâu thuẫn hợp đồng, dừng và xin quyết định; không “chọn
  theo implementation” âm thầm.
- Fixture đã approved là append-only về meaning. Muốn đổi expected result phải
  có acceptance criteria/ADR hoặc xác nhận nghiệp vụ tương ứng.

## Cấu trúc dự kiến

Chỉ tạo khi module/runtime liên quan đã có ADR và scaffold:

```text
test-fixtures/
├── catalog/
│   ├── valid-identifiers.csv
│   ├── conflicts.csv
│   └── expected/*.json
├── dates/
│   ├── return-date-cases.json
│   └── duration-sync-cases.json
├── kph/
│   ├── records.json
│   └── expected-snapshots.json
├── images/
│   ├── source/*.jpg|png|heic
│   └── expected-manifest.json
├── excel/
│   ├── inputs/*.json
│   └── expected-structure/*.json
└── visual/
    ├── scenarios/*.json
    └── approved/*.png
```

Tên/mã tổng hợp đề xuất: store `CF-DEMO-001`, người dùng `Nguyễn An Demo`, NCC
`NCC-0007`, SKU `SKU-000042`, barcode `0890123456789`, sản phẩm
`Sản phẩm thử nghiệm 01`. Chúng không được trùng dữ liệu thật đã khảo sát.

## Executable contract slice F4-GATE-01

Slice đầu tiên được đặt tại `backend/src/test/resources/golden/` và được chạy bởi
`GoldenFixtureContractTests`:

- `fixture-manifest.json`: provenance synthetic, trạng thái approval và danh mục
  resource/trace prefix; manifest phải giữ `approved=false` cho tới khi nghiệp vụ
  duyệt fixture.
- `dates/return-date-cases.json` và `dates/invalid-date-cases.json`: shelf life
  inclusive, round 20%/40%, hạn lùi, warning window, status precedence, biên
  `HSD == NSX`/`HSD < NSX` và trace DATE.
- `kph/field-policy-cases.json`: option matrix/default của TPCN/TPTS và normalize
  `Khác`/`KHÁC`, trace KPH.
- `images/expected-manifest.json`: timestamp precedence EXIF → lastModified →
  controlled clock, resize trong 1280×720 và không upscale, trace IMG.
- `excel/expected-structure.json`: 16 cột logic, mở ảnh O:Q, approver R và
  formula-injection neutralization, trace XLSX.

Đây là contract/policy evidence tổng hợp, không phải golden binary. Actual image
decoder/stamper, workbook generator/render review và screenshot baseline vẫn cần
được scaffold/duyệt trước khi đóng gate.

## Golden ngày và duration

### Return-date core

Fixture JSON dùng ISO date cho expected machine contract và kèm display
`dd/mm/yyyy`. Tối thiểu:

| Case | NSX → HSD | Shelf life | Expected |
|---|---|---:|---|
| D-001 | 01/01/2026 → 09/01/2026 | 9 | Hạn lùi = 09/01; không có warning window |
| D-002 | 01/01/2026 → 10/01/2026 | 10 | round20=2, round40=4; hạn lùi 08/01; warning window 2 ngày |
| D-003 | 01/01/2026 → 12/01/2026 | 12 | round20=2, round40=5; hạn lùi 10/01; warning window 3 ngày |
| D-004 | 01/01/2026 → 13/01/2026 | 13 | round20=3, round40=5; hạn lùi 10/01; warning window 2 ngày |
| D-005 | Sản phẩm >=10 ngày, today = ngày hạn lùi | — | Danger “Đến hạn lùi hàng” |
| D-006 | Sản phẩm >=10 ngày, today sau hạn lùi, trước/đúng HSD | — | Danger “Đã qua hạn lùi” |
| D-007 | Today đúng HSD | — | Chưa “Đã hết HSD” |
| D-008 | Today sau HSD một ngày | — | Expired, luôn ưu tiên trạng thái hết hạn |
| D-009 | Năm nhuận qua 29/02 | — | Không lệch ngày/timezone |
| D-010 | DST-independent Asia/Ho_Chi_Minh | — | Kết quả LocalDate không đổi theo UTC offset của runner |
| D-011 | 01/01/2026 → 01/01/2026 | — | Validation error `HSD phải sau NSX`; không có return-date result |
| D-012 | 02/01/2026 → 01/01/2026 | — | Validation error; không có return-date result |

Case `HSD == NSX` phải có expected validation error, không tạo return-date result;
thêm case `HSD < NSX` với cùng outcome. Công thức inclusive chỉ chạy khi `HSD > NSX`.

### Sync field

- NSX + inclusive số ngày → HSD và HSD + số ngày → NSX.
- NSX 31/01 + 1 tháng → ngày cuối tháng 2; có cả năm thường/năm nhuận.
- HSD 31/03 - 1 tháng → cuối tháng 2.
- Đổi ngày xóa months và cập nhật days; đổi days/months xóa/ghi các field đúng
  direction.
- Partial/invalid `dd/mm/yyyy` không bị normalize thành ngày khác.
- Rounding phải cố định theo hành vi `Math.round` positive hiện tại; backend
  implementation khác ngôn ngữ phải chứng minh parity.

## Golden catalog và barcode

Tạo workbook/CSV tổng hợp từ `IMPORT_CONTRACT.md`, mọi identifier được đọc như
chuỗi:

- Barcode 8/12/13/14 digit, leading zero, Code 128/Code 39 alphanumeric nếu
  policy importer cho phép.
- Header `Tên sản phẩm ` có whitespace cuối và tất cả tổ hợp identifier cell text/
  numeric; numeric cell phải normalize sang string exact, không qua float/scientific
  notation. Formula/error/precision-loss cell là row error.
- Hai barcode khác nhau → cùng SKU/product là hợp lệ.
- Một barcode → hai SKU/product là batch-blocking conflict.
- Duplicate row hoàn toàn được gộp + warning.
- Tên Unicode, whitespace/case ở header, SKU/NCC leading zero.
- Preview không xuất hiện trong store lookup; chỉ catalog published được lookup.
- Lookup mỗi barcode expected là `null` hoặc một object, không bao giờ array.
- Object expected gồm barcode, SKU, product name, supplier code/name primary.
- Barcode not-found fixture: hiển thị `Quét lại` và `Nhập tay`; chọn manual giữ
  barcode scan (nếu có), `catalogLookupStatus=NOT_FOUND`, product reference null
  và không có product-picker array.

## Golden phiếu KPH

JSON fixture không chứa Blob; ảnh tham chiếu bằng fixture ID. Bao phủ:

- TPCN và TPTS với exact conditional option matrix.
- `EA` số nguyên và `kg` số thập phân dương.
- Condition/resolution “Khác” có/không detail; cả hai valid và bản trống normalize
  thành nhãn `Khác`/`KHÁC` tương ứng.
- Một, hai, ba ảnh; ảnh thứ tư bị reject.
- Invalid detected/resolution date, quantity 0/NaN, thiếu actor, thiếu ảnh, thiếu
  cả SKU và product name.
- Catalog found record giữ product reference + snapshot; sau khi catalog đổi,
  snapshot record cũ không đổi.
- Session store/actor không khớp payload client; backend phải dùng/validate
  authorized context và chặn cross-store.
- Idempotency: replay cùng client mutation trả cùng record, không tạo bản sao.
- Invalidate thay hard delete, có actor/reason/audit; chỉ CHT cùng membership được
  sửa, duyệt/vô hiệu hóa, `CHAIN_ADMIN` không bypass ngầm.

Expected snapshot gồm tối thiểu: type, business dates, actor/store IDs, scanned
barcode, catalog reference, SKU/product/supplier snapshot, quantity/unit,
condition/resolution/detail, ordered photo references và lifecycle state.

## Golden ảnh

Sinh ảnh bằng script fixture sau khi runtime test được scaffold; không dùng ảnh
cửa hàng. Bộ input:

- JPEG landscape 1600×900 có EXIF DateTimeOriginal xác định.
- JPEG portrait 900×1600 chỉ có `lastModified` xác định.
- PNG square 800×800 có text metadata xác định.
- JPEG nhỏ hơn envelope để xác minh không upscale.
- Ảnh entropy cao để chạy nhiều pass compression.
- HEIC/HEIF tổng hợp hoặc fixture license rõ để test iOS conversion riêng.
- File giả MIME/wrong magic bytes để server reject.

Manifest expected kiểm:

- Output không vượt 1280×720 và giữ aspect ratio; ảnh nhỏ không upscale.
- JPEG output, thứ tự không đổi, mục tiêu 550 KiB được ghi là best-effort legacy
  chứ không assertion tuyệt đối nếu vòng nén đã chạm floor.
- Timestamp chọn đúng precedence EXIF → metadata/lastModified → controlled clock.
- Stamp có store code/name synthetic và không tràn card ở portrait/landscape.
- Backend lưu/checksum/order và không tin client-provided audit timestamp.
- Record giữ private cả original và stamped reference; expected manifest kiểm đủ
  hai version, thứ tự và quyền truy cập thay vì chỉ kiểm output stamped.

Pixel golden chỉ chạy trên browser/font image cố định. Test logic/dimension/size
và metadata là primary; screenshot crop stamp là visual review phụ để tránh
flaky test do rasterization.

## Golden Excel

### Input matrix

- Một TPCN không ảnh (generator domain-level), một TPCN 1–3 ảnh, một TPTS 1–3
  ảnh, nhiều dòng trộn `EA`/`kg` và Unicode.
- Field bắt đầu bằng `=`, `+`, `-`, `@` ở SKU/tên/NCC/note-like exported cell.
- Tên store/code synthetic, có leading zero.

### Structural assertions

Không so toàn file byte-for-byte. Mở workbook và canonicalize:

- Tên/số sheet, page setup, print fit, gridline, merge ranges.
- A1:A3 company/store, title A5, header values hàng 7–8, footer.
- Thứ tự/cỡ cột, font/alignment/border/fill, row heights.
- Mapping dữ liệu vào cột; marker X cho HỦY/ĐỔI/XUẤT TRẢ; KHÁC vào text column.
- Model dựng sheet ban đầu có 16 cột logic, nhưng export cuối luôn mở O:Q cho
  tối đa ba ảnh và chuyển signer sang R, kể cả record không có ảnh; image
  anchor/ext giữ aspect ratio trong cell khi ảnh tồn tại.
- Sheet protection tồn tại và permission flags đúng; bỏ qua salt/hash/password
  random trong canonical comparison.
- Formula-injection input được lưu như literal có apostrophe, không thành formula.
- Filename loại phiếu + ngày business local.

Sau structural test, render PDF/PNG bằng tool cố định để review các trang mẫu:
title/header không vỡ, ảnh không crop, row/signature area đọc được. Template/logo
approved lấy legacy read-only làm provenance, nhưng không lấy workbook vận hành thật
làm golden: trích descriptor/canonical expectations và chỉ dùng asset đã được duyệt.

## Visual screenshot baseline

Ma trận acceptance chi tiết nằm trong
[SCREENSHOT_ACCEPTANCE_MATRIX.md](SCREENSHOT_ACCEPTANCE_MATRIX.md). Dùng scenario
trong [screen map](SCREEN_MAP.md), seed toàn dữ liệu synthetic và
đóng băng business clock. Capture tối thiểu desktop 1440×900, mobile 390×844 và
narrow 360×800 ở light color scheme:

- Empty/list selected/table/card.
- TPCN/TPTS form, conditional “Khác”, validation error, focus-visible.
- Picker open, scanner ready/permission denied/not found/found.
- Ảnh 1/3 và lightbox desktop/touch.
- Lookup placeholder/error/safe/warning/danger.
- Export/invalidate confirm, offline/online/update/sync states.

Không snapshot animation giữa chừng. `prefers-reduced-motion` có test riêng. Cho
phép anti-alias tolerance nhỏ; layout/color/text difference ngoài tolerance phải
được review, không auto-update golden.

## Thứ tự triển khai và approval

| Giai đoạn | Việc nhỏ | Gate/owner |
|---|---|---|
| F1 | Review inventory và plan; chốt nơi lưu fixture + test runner sau ADR runtime | Tech owner + nghiệp vụ |
| F2 | Tạo catalog/import/lookup fixtures và contract tests `0/1` | Catalog owner/nghiệp vụ |
| F3 | Thêm identity/tenant synthetic fixtures và security matrix | Security/tech owner |
| Trước F4 pilot | Duyệt date/KPH/media/Excel fixture chứa các policy đã chốt; screenshot review và intentional deviation phải có owner | Product/nghiệp vụ |
| F4 | Chạy date/KPH/image/Excel golden; duyệt screenshot baseline | Product/nghiệp vụ + tech owner |
| F5 | Thêm offline/retry/idempotency/device scenarios | Pilot owner |

## Điều kiện đóng golden gate

- Không còn expected `pending-business-decision` cho flow KPH đang implement.
- Fixture manifest ghi provenance tổng hợp và approval.
- Date, KPH, image và Excel golden chạy trong CI hoặc có manual device evidence
  được link rõ khi không thể tự động hóa.
- Screenshot desktop/mobile trọng yếu được duyệt; intentional deviation có
  acceptance criteria.
- Không có dữ liệu thật, secret, ảnh cá nhân hoặc production identifier trong
  Git history.
