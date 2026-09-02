# Kiểm kê code chức năng của Phong

## Baseline working tree

- Nhánh: `feature/phong-patient-payment`.
- Commit checkpoint trước cleanup: `a177814` (`chore: checkpoint feature work before cleanup`).
- Working tree sau checkpoint: sạch.
- Remote tracking: `origin/feature/phong-patient-payment`.
- Trạng thái so với remote tại thời điểm baseline: ahead 3 commits, gồm hai commit tài liệu và một commit checkpoint code.

## Baseline backend

- Lệnh: `Backend/hospital_support/mvnw.cmd test`.
- Kết quả: `BUILD SUCCESS`.
- Tổng: 54 test; 54 pass; 0 failure; 0 error; 0 skipped.
- Cảnh báo không chặn: Mockito tự gắn Java agent; đây là cảnh báo tương thích JDK tương lai, không phải lỗi test.

## Baseline frontend

- Lệnh test: `npm run test:validation`.
- Kết quả test: 34 test; 34 pass; 0 fail.
- Lệnh build: `npm run build`.
- Lần chạy trong sandbox lỗi `spawn EPERM` khi Vite tạo tiến trình con.
- Chạy lại cùng lệnh ngoài sandbox: thành công; Vite biến đổi 140 modules và hoàn tất production build.
- Kết luận: lỗi lần đầu thuộc giới hạn sandbox, không phải lỗi source code.

## Trang công khai

### Chuỗi phụ thuộc đang hoạt động

| Trang/component | API đang gọi | Backend chính | Kết luận |
|---|---|---|---|
| `TrangChuView.vue` | `GET /cai-dat`, `/bac-si`, `/khoa`, `/tin-tuc` | controller/service cấu hình, nhân viên, khoa, tin tức | Giữ; đều cấp dữ liệu hiển thị. |
| `GioiThieuView.vue` | `GET /gioi-thieu`, `/so-do-benh-vien`, `/vi-tri-phong`, `/khoa`, `/bac-si` | controller/service giới thiệu, sơ đồ, vị trí, khoa, nhân viên | Giữ; bốn tab đang dùng. |
| `DanhSachTinTucView.vue` | `GET /danh-muc-tin-tuc`, `/tin-tuc` | danh mục và tin tức | Giữ; dùng cho lọc, tìm kiếm và phân trang. |
| `ChiTietTinTucView.vue` | `GET /tin-tuc/{id}`, `/tin-tuc?size=6` | tin tức | Giữ; dùng cho bài hiện tại và bài liên quan. |
| `LienHeView.vue` | `GET /thong-tin-lien-he`, `POST /lien-he` | thông tin liên hệ và yêu cầu liên hệ | Giữ; dùng hiển thị và gửi biểu mẫu. |
| `HuongDanView.vue` | `GET /huong-dan?search=...` | hướng dẫn | Giữ; dùng tìm kiếm hướng dẫn. |
| `HeaderChung.vue` | `GET /cai-dat`, `POST /auth/logout` | cấu hình và Spring Security logout | Giữ; dùng logo/tên bệnh viện và đăng xuất. |
| `FooterChung.vue` | `GET /cai-dat`, `/thong-tin-lien-he`, `/khoa` | cấu hình, liên hệ và khoa | Giữ; dùng dữ liệu footer. |

Các API ghi dữ liệu của sơ đồ, vị trí phòng, khoa, tin tức, danh mục, hướng dẫn và cấu hình đang được màn hình giám đốc gọi. Đây là code của thành viên khác hoặc API dùng chung nên không được đề nghị xóa.

### Ứng viên frontend rủi ro thấp

- Vị trí: `Frontend/hospital_support/src/views/public/ChiTietTinTucView.vue:9`, biến `fontSizeClass`.
- Bằng chứng: toàn file chỉ có đúng một lần xuất hiện tại chỗ khai báo; template dùng class viết trực tiếp và không đọc biến này.
- Ảnh hưởng/rủi ro: thấp; xóa một hằng chuỗi không được sử dụng, không đổi giao diện hoặc API.
- Đề xuất: xin phép xóa.

- Vị trí: `Frontend/hospital_support/src/views/public/LienHeView.vue:35` và dòng gán tại khoảng dòng 88, state `isSubmitted`.
- Bằng chứng: state chỉ được khai báo rồi gán `true` sau khi gửi; script và template không đọc giá trị.
- Ảnh hưởng/rủi ro: thấp; toast và reset form vẫn chạy độc lập.
- Đề xuất: xin phép xóa khai báo và dòng gán.

- Vị trí: `Frontend/hospital_support/src/views/public/GioiThieuView.vue:224-234`, function `viewDoctorDetail`.
- Bằng chứng: function không có caller. Click thẻ bác sĩ tại khoảng dòng 504 gán thẳng `selectedDoctor = doc`, vì vậy lời gọi `GET /bac-si/{id}` bên trong function chưa bao giờ chạy.
- Ảnh hưởng/rủi ro: thấp đối với hành vi hiện tại; popup tiếp tục dùng dữ liệu bác sĩ đã tải từ `GET /bac-si`. Có rủi ro chức năng dự định tải lại bio từng bác sĩ chưa được nối vào template.
- Đề xuất: xin phép xóa function không thể chạy; không tự động xóa endpoint ở cùng bước.

### Endpoint không có client hiện tại, cần quyết định riêng

- `GET /api/bac-si/{id}`: chỉ xuất hiện trong function frontend không có caller. Service `getDoctorById` chỉ phục vụ endpoint này. Rủi ro vừa vì có thể là API chi tiết được dự định dùng sau.
- `GET /api/tin-tuc/slug/{slug}`: không có route tin tức theo slug hoặc client gọi; `getNewsBySlug` vẫn được service dùng để kiểm tra slug khi lưu nên chỉ mapping GET là ứng viên. Rủi ro vừa vì API có thể được gọi từ ngoài SPA.
- `GET /api/khoa/{id}` và `GET /api/khoa/slug/{slug}`: SPA chỉ lấy danh sách khoa; màn hình giám đốc dùng PUT/DELETE theo id nhưng không GET chi tiết. Rủi ro vừa vì đây là API REST chi tiết hợp lệ dù chưa có client.
- `GET /api/huong-dan/{id}`: cả public và giám đốc dùng danh sách; giám đốc sửa từ object trong danh sách. Không thấy client GET chi tiết. Rủi ro vừa vì có thể phục vụ client ngoài SPA.
- `GET /api/danh-muc-tin-tuc/{id}`: client dùng danh sách và PUT/DELETE theo id, không GET chi tiết. Service `getById` vẫn dùng nội bộ cho update/delete nên chỉ mapping controller là ứng viên. Rủi ro vừa vì có thể phục vụ client ngoài SPA.

Nhóm endpoint này chưa được đề nghị xóa cùng frontend. Cần Phong duyệt riêng sau khi quyết định có coi Swagger/Postman hoặc client tương lai là hợp đồng cần giữ hay không.

### Quyết định và kiểm chứng

- Phong đã đồng ý xóa ba ứng viên frontend rủi ro thấp.
- Đã xóa `fontSizeClass`, state `isSubmitted` cùng dòng gán, và function `viewDoctorDetail` không có caller.
- Sau khi xóa: frontend validation 34/34 test pass; Vite production build thành công với 140 modules.
- Sáu endpoint GET chi tiết được giữ lại theo hướng an toàn vì thiếu bằng chứng về client ngoài repo. Phong giao Codex chọn phương án hợp lý; kết luận là `nghi ngờ nhưng giữ`.

## Xác thực và hồ sơ

### Chuỗi phụ thuộc đang hoạt động

| Chức năng | Frontend | Backend | Kết luận |
|---|---|---|---|
| Đăng nhập | `DangNhapView.vue` bọc `XacThucView.vue` | `POST /auth/login` -> `AuthController.login` -> `AuthService.login` | Giữ; wrapper chọn đúng tab và login còn tạo Spring Security session. |
| Đăng ký | `DangKyView.vue` bọc `XacThucView.vue` | `POST /auth/register` -> service/repository tài khoản, bệnh nhân | Giữ; wrapper tránh nhân đôi form. |
| Quên/đặt lại mật khẩu | `QuenMatKhauView.vue` có ba bước | `forgot-password`, `verify-otp`, `reset-password` -> auth/email/OTP | Giữ; cả ba endpoint được gọi và có test. |
| Hồ sơ bệnh nhân | `HoSoBenhNhanView.vue` | `PUT /auth/update-profile/{id}` | Giữ; cập nhật và local storage dùng response. |
| Đổi mật khẩu bệnh nhân/điều dưỡng | hai view hồ sơ | `POST /auth/change-password/{id}` | Giữ; endpoint còn dùng chung với bác sĩ, dược sĩ và kho. |
| Đăng xuất | header công khai/nhân viên | Spring Security `logoutUrl("/api/auth/logout")` | Giữ; không có controller method vì framework xử lý. |

### Ứng viên state không được sử dụng

- Vị trí: `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue:198`, `selectedPrescriptionModal`.
- Bằng chứng: chỉ xuất hiện tại chỗ khai báo; không được script hoặc template đọc/ghi.
- Ảnh hưởng/rủi ro: thấp; dữ liệu đơn thuốc được ghép trực tiếp vào `medicalVisits` và hiển thị theo tab.
- Đề xuất: xin phép xóa khai báo.

- Vị trí: `Frontend/hospital_support/src/views/nurse/DieuDuongProfile.vue:24-31`, `isEditingProfile`, `profileErrors`, `profileInputIds`.
- Bằng chứng: ba symbol chỉ xuất hiện tại chỗ khai báo. View hiện chỉ hiển thị hồ sơ và có modal đổi mật khẩu; không có form sửa hồ sơ sử dụng chúng.
- Ảnh hưởng/rủi ro: thấp; không thay đổi phần hiển thị hoặc đổi mật khẩu.
- Đề xuất: xin phép xóa ba khai báo.

### Trang đặt lại mật khẩu độc lập bị trùng và không nối API

- Vị trí: `Frontend/hospital_support/src/views/auth/DatLaiMatKhauView.vue` cùng route `/dat-lai-mat-khau` trong `router/index.js`.
- Bằng chứng: không có link hoặc `router.push` nào tới route này; chỉ router và `authPaths` nhắc tới nó. View tự báo thành công rồi chuyển về đăng nhập nhưng không gọi `POST /auth/reset-password`. Luồng thật đã nằm trọn trong ba bước của `QuenMatKhauView.vue`.
- Ảnh hưởng/rủi ro: vừa; giữ view có thể gây hiểu nhầm rằng mật khẩu đã đổi dù backend chưa đổi. Xóa thẳng route làm URL cũ không khớp route.
- Đề xuất: xin phép xóa file view, đổi route `/dat-lai-mat-khau` thành redirect tới `/quen-mat-khau`, và giữ đường dẫn trong `authPaths` để người đã đăng nhập vẫn được điều hướng theo vai trò.

### Backend auth

Không có API auth thừa đủ bằng chứng để xóa. Tám hành vi login, register, logout, forgot, verify OTP, reset, update profile và change password đều có caller hoặc do Spring Security xử lý. Các khối `try/catch` lặp có thể gom bằng global handler nhưng sẽ làm thay đổi status/message ở phạm vi lớn; theo hướng an toàn, giữ nguyên.

### Quyết định và kiểm chứng

- Phong giao Codex xóa nếu hợp lý; bốn khai báo không được dùng đã được xóa.
- `DatLaiMatKhauView.vue` giả lập thành công mà không gọi backend đã được xóa. Route cũ `/dat-lai-mat-khau` được giữ dưới dạng redirect tới `/quen-mat-khau`.
- Sau thay đổi: frontend validation 34/34 test pass; Vite production build thành công và số module giảm từ 140 xuống 139.
- Phát hiện bổ sung sau khi đọc import: `prepareProfileSubmission` và `profileSchema` trong `DieuDuongProfile.vue` mỗi tên chỉ xuất hiện tại dòng import. Đây là tàn dư của form sửa hồ sơ chưa tồn tại trong view hiện tại; Phong đã duyệt và hai import đã được xóa.

## Bệnh nhân và đặt lịch

Chưa kiểm kê.

## Tiếp đón và điều dưỡng

Chưa kiểm kê.

## VNPAY chỉ đọc

Không sửa hoặc xóa file/API VNPAY theo quyết định của Phong.

## Ngoài phạm vi

Các module bác sĩ, dược sĩ, kho thuốc và giám đốc được giữ nguyên.

## Tổng hợp đề xuất cần Phong duyệt

1. Nhóm public không còn đề xuất chờ duyệt.
2. Ba ứng viên frontend đã được duyệt và xóa; sáu mapping GET chi tiết được giữ vì rủi ro với Swagger/Postman hoặc client tương lai.
3. Bốn state/khai báo đã được duyệt và xóa.
4. View đặt lại mật khẩu giả đã được xóa; URL cũ redirect sang luồng thật.
5. Hai import không được dùng `prepareProfileSubmission` và `profileSchema` trong hồ sơ điều dưỡng đã được duyệt và xóa.
