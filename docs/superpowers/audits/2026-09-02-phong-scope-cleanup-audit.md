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

### Chuỗi phụ thuộc đang hoạt động

| Chức năng | Frontend/API | Backend | Kết luận |
|---|---|---|---|
| Tải lịch và giới hạn slot | `GET /lich-hen/patient/{id}`, `/booked-slots`, `/ca-lam-viec/doctor/{id}` | `LichHenService`, `CaLamViecService`, repository lịch/ca | Giữ; đang dùng khi tải form và lịch sử. |
| Tạo/sửa/hủy lịch | `POST /lich-hen`, `PUT /lich-hen/{id}`, `PUT /lich-hen/{id}/cancel` | `LichHenServiceImpl` | Giữ; ba action chính của bệnh nhân. |
| Bệnh án/đơn thuốc | `GET /benh-an/patient/{id}`, `/don-thuoc/patient/{id}` | service/repository bệnh án và đơn thuốc | Giữ; dùng ở đặt tái khám và tab hồ sơ. |
| Thanh toán | `POST /vnpay/create-payment`, `GET /vnpay/return` | vùng VNPAY chỉ đọc | Giữ nguyên, không sửa. |
| Kết quả thanh toán | `GET /lich-hen/{id}` | không có mapping tương ứng | Lỗi tích hợp; xem mục riêng. |

Các API lịch hẹn `/pay`, `/checkin`, `/today`, `/status` không có client trực tiếp trong SPA hiện tại. `confirmPayment` còn được VNPAY gọi nội bộ; các endpoint còn lại có thể phục vụ Postman hoặc luồng nhân viên. Theo hướng an toàn, ghi `nghi ngờ nhưng giữ`.

### Ứng viên code thừa

- Vị trí: import `computed` trong `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue:2`.
- Bằng chứng: `computed` chỉ xuất hiện ở dòng import; toàn bộ state của view dùng `ref`, `onMounted` và `watch`.
- Ảnh hưởng/rủi ro: thấp; chỉ xóa import không dùng.
- Đề xuất: xin phép xóa.

- Vị trí: khối code đã comment trong `Frontend/hospital_support/src/views/patient/DatLichView.vue`, khoảng dòng 464-483.
- Bằng chứng: toàn bộ khối không thể chạy. Ràng buộc ngày quá khứ đã có `:min="todayString"`; slot trong ngày đã được `availableTimeSlots` lọc qua `isSlotOpenAt` và có test utility.
- Ảnh hưởng/rủi ro: thấp; xóa comment cũ, không đổi hành vi.
- Đề xuất: xin phép xóa khối comment.

- Vị trí: endpoint cũ đã comment trong `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/DonThuocController.java:78-97`.
- Bằng chứng: ngay sau khối comment là endpoint `PUT /{id}/trang-thai` đang hoạt động, có validation trạng thái đầy đủ hơn. Khối cũ không biên dịch và trùng chức năng.
- Ảnh hưởng/rủi ro: thấp; xóa 20 dòng comment, không đổi bytecode/API.
- Đề xuất: xin phép xóa khối comment.

### Lỗi tích hợp kết quả thanh toán

- Triệu chứng: sau thanh toán thành công, `PaymentResultView.vue` gọi `GET /api/lich-hen/{id}` để hiển thị STT, bác sĩ và phòng. Request luôn nhận 404/405 vì `LichHenController` không có `@GetMapping("/{id}")`; lỗi bị `catch` và chỉ ghi warning nên thẻ `bookingDetail` không xuất hiện.
- Nguồn gốc: lời gọi frontend đã tồn tại từ commit lịch sử `7d293fb`; phiên bản controller cùng thời điểm cũng không có endpoint tương ứng. Đây là hợp đồng tích hợp chưa từng được hoàn thành, không phải regression do cleanup.
- Phụ thuộc: `LichHenServiceImpl.mapToResponse` đã tạo đủ `soThuTu`, `phongKham`, `doctorName`; chỉ thiếu method lấy một lịch theo id. Không cần sửa file VNPAY.
- Rủi ro bảo mật: không nên gọi trực tiếp repository từ controller. Method service mới phải dùng `assertPatientOwns` để bệnh nhân không xem lịch của tài khoản khác; nhân viên hợp lệ vẫn dùng được theo session/role hiện tại.
- Phương án đã được Phong giao Codex quyết định: thêm `getAppointmentById(Integer id)` vào service/implementation, thêm `GET /api/lich-hen/{id}` vào controller và kiểm tra quyền sở hữu trước khi trả response.

### Quyết định và kiểm chứng

- Phong giao Codex thực hiện nếu hợp lý; đã xóa import `computed`, khối validation ngày/giờ đã comment và khối endpoint đơn thuốc cũ đã comment.
- Đã thêm endpoint lịch hẹn còn thiếu mà không sửa bất kỳ file VNPAY nào.
- TDD RED: test mới không biên dịch với lỗi `cannot find symbol getAppointmentById(int)`.
- TDD GREEN: hai test mới pass, gồm trả lịch thuộc tài khoản hiện tại và ném `AccessDeniedException` với lịch của bệnh nhân khác.
- Backend sau thay đổi: 56/56 test pass, 0 failure/error.
- Frontend sau thay đổi: 34/34 validation test pass; Vite production build thành công với 139 modules.

## Tiếp đón và điều dưỡng

### Chuỗi phụ thuộc đang hoạt động

| Chức năng | Frontend/API | Backend | Kết luận |
|---|---|---|---|
| Tra cứu lịch | dashboard/check-in gọi `GET /dieu-duong/lich-hen` | `getLichHen` cùng map thanh toán, STT, bệnh án, khoa và ca | Giữ; đang dùng cho danh sách tiếp đón và hàng đợi. |
| Thu phí tại quầy | `POST /dieu-duong/thu-phi/{id}` | `thuPhiTaiQuay`, cấp STT/phòng | Giữ; action đang dùng. |
| Check-in online | `PUT /dieu-duong/xac-nhan-checkin/{id}` | `xacNhanCheckIn` | Giữ; action đang dùng. |
| In phiếu | `GET /dieu-duong/in-phieu/{id}` | `getPhieuIn` | Giữ; action đang dùng và có test khi chưa có STT. |
| Đăng ký tại chỗ | `POST /dieu-duong/dang-ky-truoc-tiep` rồi thu phí | `dangKyTruocTiep` | Giữ; đang tạo lịch tại quầy. |
| Chuyển làn/trạng thái | `PUT /dieu-duong/chuyen-lan-kham/{id}` | overload bốn tham số; overload ba tham số được test và gọi delegate | Giữ; dùng cho gọi bệnh nhân và kết quả xét nghiệm. |

Không có private method backend nào không có caller. Hai overload mapper phục vụ đường map đơn và đường map danh sách tối ưu; xóa/gộp vội sẽ làm code query phức tạp hơn. Theo hướng an toàn, giữ nguyên backend điều dưỡng.

### Ứng viên code thừa trong hàng đợi

- Vị trí: `Frontend/hospital_support/src/views/nurse/DieuDuongQueue.vue:98-108`, `donePatients` và `stats`.
- Bằng chứng: `stats` chỉ xuất hiện tại khai báo, template không hiển thị nó. `donePatients` chỉ được `stats` không dùng đọc, nên cả hai không tạo hành vi.
- Ảnh hưởng/rủi ro: thấp; các số lượng hiển thị hiện tại lấy trực tiếp từ `roomSummaryMap`, `lane1Queue`, `lane2Queue` và `atLabPatients`.
- Đề xuất: xin phép xóa hai computed.

- Vị trí: `DieuDuongQueue.vue:111-113`, function `getLaneLabel`.
- Bằng chứng: chỉ xuất hiện tại khai báo; label trong template được viết trực tiếp.
- Ảnh hưởng/rủi ro: thấp; không đổi chữ đang hiển thị.
- Đề xuất: xin phép xóa.

- Vị trí: `DieuDuongQueue.vue:115-152`, function `callNextPatient`.
- Bằng chứng: không có button/event nào gọi function. Template dùng `callSpecificPatient` cho bệnh nhân đầu từng làn.
- Ảnh hưởng/rủi ro: thấp với giao diện hiện tại; xóa logic gọi luân phiên tự động chưa được nối UI. `lastCalledLane` vẫn được `callSpecificPatient` cập nhật nên chưa xóa prop/state liên quan.
- Đề xuất: xin phép xóa function không thể chạy.

- Vị trí: `DieuDuongQueue.vue:180-202`, `classifyToLane1` và `classifyToLane2`.
- Bằng chứng: cả hai không có caller. Template chỉ gọi `confirmLabResults`, dùng cùng endpoint để chuyển sang làn 2 sau xét nghiệm.
- Ảnh hưởng/rủi ro: thấp với UI hiện tại; không xóa endpoint backend.
- Đề xuất: xin phép xóa hai function.

### Quyết định và kiểm chứng

- Phong đã đồng ý xóa sáu phần frontend không có caller.
- Đã xóa `donePatients`, `stats`, `getLaneLabel`, `callNextPatient`, `classifyToLane1` và `classifyToLane2`.
- Không sửa controller, service, repository hoặc endpoint backend điều dưỡng.
- `npm run test:validation`: đạt 34/34 test.
- `npm run build`: thành công, Vite transform 139 modules.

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
6. Nhóm bệnh nhân không còn đề xuất xóa chờ duyệt; ba phần thừa đã được Phong giao Codex quyết định và đã xóa.
7. Endpoint `GET /api/lich-hen/{id}` đã được bổ sung bằng TDD để trang kết quả thanh toán tải được STT/phòng.
8. Sáu phần không có caller trong hàng đợi điều dưỡng đã được Phong duyệt và xóa.
