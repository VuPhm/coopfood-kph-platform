# ADR-0011: Baseline tem ảnh chứng cứ và form Excel KPH từ legacy

- Trạng thái: Accepted — baseline kỹ thuật; chưa phải product approval
- Ngày: 2026-08-13
- Người quyết định: Nhóm platform theo yêu cầu chốt contract trước product review

## Bối cảnh

Repository legacy read-only `/Users/vup/Documents/tool-kph` tại commit
`c4592977409ab6cff001b754d7fed86fd8d1e4e3` có implementation cho tem ảnh và
form Excel, nhưng không có workbook `.xlsx` hoặc template Excel được quản lý
trong Git. Vì vậy cần chốt phần có thể tái tạo từ code, đồng thời không gọi
implementation legacy là template/provenance đã được nghiệp vụ phê duyệt.

## Quyết định

### 1. Tem ảnh chứng cứ

- Nhận JPEG/PNG; output dẫn xuất là JPEG. Giữ riêng bản gốc upload và bản
  stamped dẫn xuất, cả hai đều private và theo vòng đời phiếu. Stamp không thay
  thế bản gốc.
- Resize giữ tỷ lệ, không upscale, trong envelope tối đa `1280×720`. Legacy
  hướng tới kích thước JPEG `550 KiB` bằng các pass nén/giảm kích thước có giới
  hạn; đây là target chất lượng, không phải lý do để làm mất bản gốc.
- Stamp nằm ở góc dưới bên trái, dùng card bán trong suốt có nền lấy từ ảnh để
  dễ đọc. Nội dung gồm giờ `HH:mm`, thứ tiếng Việt, ngày `dd/mm/yyyy`, và
  identity `store code - store name`; text dài phải ellipsis thay vì tràn ảnh.
- Timestamp hiển thị lấy theo thứ tự: EXIF `DateTimeOriginal`,
  `DateTimeDigitized`, `DateTime`; metadata text tương đương; `lastModified`;
  sau cùng controlled/server clock. Hiển thị theo `Asia/Ho_Chi_Minh`.
- Timestamp chứng cứ và thời điểm server nhận/lưu ảnh là hai khái niệm khác
  nhau. Client metadata/stamp không phải audit truth; audit dùng server time.
- Store identity lấy từ session/membership được backend authorize, không lấy từ
  profile client. Không stamp lại ảnh đã stamped.

### 2. Form xuất Excel

Legacy sinh workbook bằng ExcelJS, không đọc một template file. Baseline layout
được chốt như sau:

- Mỗi lần xuất chỉ một loại phiếu (`TPCN` hoặc `TPTS`) và các dòng đã chọn trong
  tab hiện hành. Worksheet lần lượt tên `Thực phẩm khô & khác` hoặc
  `Thực phẩm tươi sống`.
- Landscape, fit-to-width `1`, không fit chiều cao; header/footer giữ mã biểu
  mẫu `BM-331.CF`, `Lần ban hành: 01`, và `Trang &P / &N`; font nội dung là
  Times New Roman.
- A1 là `CÔNG TY TNHH MTV THỰC PHẨM SAIGON CO.OP`; A2 là `CO.OP FOOD: <store
  name>`; A3 là `STORE: <store code>`. Title ở hàng 5.
- 16 cột logic giữ nguyên thứ tự: `STT`, `Ngày phát hiện`, `SKU/UPC`, `Tên
  hàng`, `NCC`, `ĐVT`, `Số lượng`, `Tình trạng`, `Người phát hiện`, `HỦY`,
  `ĐỔI`, `XUẤT TRẢ`, `KHÁC`, `Ngày xử lý`, `Ảnh`, `Người duyệt`.
- Khi có ảnh, vùng ảnh vật lý mở rộng thành `O:Q`, mỗi cột tối đa một ảnh,
  người duyệt chuyển sang `R`. Tối đa ba ảnh, giữ thứ tự, dùng ảnh stamped,
  giữ tỷ lệ và căn giữa trong row height `105`.
- Sheet protection là outcome bắt buộc: password ngẫu nhiên, `spinCount`
  `100000`, khóa format/insert/delete/sort/auto-filter/objects/scenarios; không
  so raw password hash hoặc raw XLSX bytes.
- Chuỗi sau trim-left bắt đầu bằng `=`, `+`, `-`, `@` phải prefix apostrophe;
  identifier và dữ liệu hiển thị vẫn là string.
- Filename giữ loại phiếu và ngày local dạng `dd-mm-yyyy`.

### 3. Ranh giới provenance và approval

- Source code legacy là provenance cho behavior/layout: `assets/js/image-stamp.js`
  và phần ExcelJS trong `assets/js/app.js`.
- `assets/images/coopfood-logo.png` tồn tại trong legacy (SHA-256
  `fa3d5a219e9137bbb34c5fc340363827f9b18c8aa62c499d62c260e937708dde`) nhưng
  code export không chèn logo vào workbook. Không được suy diễn rằng workbook
  phải có logo.
- Không có workbook/template approved trong legacy repo. Repo mới chỉ giữ
  descriptor, fixture tổng hợp và expectation cấu trúc; không commit workbook
  vận hành, dữ liệu thật hoặc ảnh thật.
- Excel export và full approval chưa được mở. Chỉ mở sau khi product review ký
  render baseline, chốt template/provenance/logo (nếu có), và chốt policy về
  approver, trạng thái được xuất, phạm vi store và audit. Cột `R` không được tự
  điền theo role hiện tại.

## Hệ quả

- `docs/legacy/EXCEL_COMPATIBILITY.md` mô tả layout canonical nhưng phải ghi rõ
  đây là generated baseline, không phải template file.
- Golden test dùng structural assertions, image-anchor assertions và render
  review; không so raw XLSX bytes. Screenshot matrix vẫn giữ trạng thái
  `pending-product-review`.
- Trước pilot, implementation stamper backend phải align với timestamp
  precedence/visual contract ở trên; demo hiện tại mới chứng minh private
  original + stamped và resize envelope.

## Ngoài phạm vi

- Chọn object storage production, retention chính thức, cửa sổ sửa/duyệt,
  approval workflow đầy đủ và logo placement trong workbook.
