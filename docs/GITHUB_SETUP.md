# GitHub repository setup

Thực hiện sau khi tạo remote thuộc đúng tổ chức/chủ sở hữu dự án.

## Thiết lập khuyến nghị

- Default branch: `main`.
- Bật ruleset cho `main`:
  - Require pull request.
  - Require status checks; ban đầu là `Docs check / docs`.
  - Require conversation resolution.
  - Block force push và deletion.
- Secret scanning và Dependabot alerts nếu plan hỗ trợ.
- Chỉ cấp quyền admin cho số ít người cần thiết.
- Production environment cần approval khi bắt đầu deploy thật.

Không bắt buộc review của người thứ hai trong giai đoạn solo nếu điều đó khóa toàn
bộ flow, nhưng không bypass status checks. Khi có thêm maintainer, nâng ruleset
thành ít nhất một approval.

## Ownership

Remote, cloud, domain và billing production phải thuộc tổ chức dự án. Tài khoản
cá nhân có thể bootstrap nhưng phải có kế hoạch chuyển ownership trước pilot.
