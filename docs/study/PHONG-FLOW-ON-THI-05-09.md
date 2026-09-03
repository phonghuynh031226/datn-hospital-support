# Tài liệu ôn thi code của Phong - ngày 05/09

## 1. Công thức trả lời mọi câu hỏi flow

Khi thầy chỉ vào một nút và hỏi “chức năng này chạy thế nào?”, trả lời theo 7 bước:

1. Người dùng mở URL, `router/index.js` chọn Vue component.
2. Người dùng bấm nút hoặc submit form, sự kiện `@click` hoặc `@submit.prevent` gọi một function.
3. Function lấy dữ liệu từ `ref()`/form, kiểm tra hợp lệ rồi gọi `axios` trong `services/api.js`.
4. `api.js` ghép `baseURL = http://localhost:8080/api`, gửi JSON và cookie `JSESSIONID` vì có `withCredentials: true`.
5. Spring Security kiểm tra API công khai hay cần đăng nhập/quyền. Controller nhận request và chuyển DTO sang Service.
6. Service kiểm tra nghiệp vụ, gọi Repository; Repository dùng JPA đọc/ghi Entity vào bảng database.
7. Backend trả JSON → `await axios...` nhận `res.data` → cập nhật `ref()` → Vue tự render lại giao diện.

Sơ đồ nhớ nhanh:

```text
Nút trên Vue
  -> function JavaScript
  -> axios /api/...
  -> SecurityConfig
  -> @RestController
  -> Service interface
  -> ServiceImpl
  -> JpaRepository
  -> bảng database
  -> JSON response
  -> res.data
  -> ref/computed thay đổi
  -> Vue render lại
```

Các file nền tảng phải nhớ:

- `Frontend/hospital_support/src/router/index.js`: URL nào mở component nào và điều hướng theo vai trò.
- `Frontend/hospital_support/src/services/api.js`: cấu hình Axios, `/api`, cookie session, xử lý ảnh và lỗi 401.
- `Backend/hospital_support/src/main/java/com/poly/hospital_support/config/SecurityConfig.java`: API công khai, API cần role và logout.
- `controller`: nhận HTTP, lấy path/query/body, trả status và JSON.
- `service` + `impl`: nghiệp vụ chính.
- `repository`: truy vấn database.
- `entity`: ánh xạ object Java với bảng.
- `dto`: dữ liệu request/response, không cho frontend làm việc trực tiếp với toàn bộ entity.

## 2. Trang chủ

### Flow

```text
URL /
-> router: TrangChuView.vue
-> onMounted()
-> GET /api/cai-dat      -> cấu hình/banner
-> GET /api/bac-si       -> bác sĩ nổi bật
-> GET /api/khoa         -> danh sách khoa
-> GET /api/tin-tuc?size=100 -> tin tức
-> gán response vào các ref
-> Vue dùng v-for hiển thị dữ liệu
```

### File cần mở khi trình bày

- View: `Frontend/hospital_support/src/views/public/TrangChuView.vue`
- Controller: `CaiDatHeThongController.java`, `NhanVienController.java`, `KhoaController.java`, `TinTucController.java`
- Service: các interface và file `...ServiceImpl` tương ứng.
- Repository/entity: `CaiDatHeThongRepository`/`CaiDatHeThong`, `NhanVienRepository`/`NhanVien`, `KhoaRepository`/`Khoa`, `TinTucRepository`/`TinTuc`.

### Code trọng tâm

```javascript
onMounted(() => {
  // View gọi các hàm load dữ liệu khi component xuất hiện.
})

const response = await axios.get('/tin-tuc?size=100')
// api.js biến nó thành http://localhost:8080/api/tin-tuc?size=100
```

Câu nói ngắn: “Trang chủ là trang tổng hợp. Khi mounted, frontend gọi nhiều API GET công khai, mỗi controller gọi service/repository lấy dữ liệu, trả JSON và Vue render các section.”

## 3. Giới thiệu bệnh viện - 4 tab

View chung: `Frontend/hospital_support/src/views/public/GioiThieuView.vue`.

### Chuyển tab

```javascript
function switchTab(tab) {
  activeTab.value = tab
  router.push({ query: { tab } })
}
```

Query như `/gioi-thieu?tab=doctors` giúp mở đúng tab và giữ được trạng thái trên URL.

### Tab giới thiệu

```text
GET /api/gioi-thieu
-> GioiThieuController.getIntroduction()
-> GioiThieuService.getIntroduction()
-> GioiThieuServiceImpl
-> GioiThieuRepository
-> bảng gioi_thieu
-> nội dung giới thiệu trả về view
```

### Tab sơ đồ

```text
GET /api/so-do-benh-vien -> danh sách tầng/sơ đồ -> bảng so_do_benh_vien
GET /api/vi-tri-phong    -> vị trí các phòng    -> bảng vi_tri_phong
-> view ghép phòng vào tầng, hỗ trợ tìm và chọn kết quả
```

File backend: `SoDoBenhVienController/Service/ServiceImpl/Repository/Entity` và `ViTriPhongController/Service/ServiceImpl/Repository/Entity`.

### Tab khoa

```text
GET /api/khoa
-> KhoaController.getDepartments(...)
-> KhoaServiceImpl
-> KhoaRepository
-> bảng khoa
-> click một khoa: selectedDept = dept
-> Vue mở popup chi tiết, không cần gọi API lần hai
```

### Tab bác sĩ

```text
GET /api/bac-si
-> NhanVienController.getAllDoctors(...)
-> NhanVienServiceImpl
-> NhanVienRepository (+ BacSiKhoaRepository/BioBacSiRepository)
-> bảng nhan_vien và dữ liệu liên quan
-> click bác sĩ: selectedDoctor = doc
-> popup chi tiết
```

Câu nói ngắn: “Bốn tab dùng chung một component. Chuyển tab chỉ đổi state và query URL; mỗi tab load đúng API dữ liệu của nó. Popup khoa/bác sĩ dùng object đã tải nên thao tác nhanh.”

## 4. Tin tức và chi tiết tin

### Danh sách

```text
URL /tin-tuc
-> DanhSachTinTucView.vue
-> onMounted: GET /api/danh-muc-tin-tuc
-> loadNews: GET /api/tin-tuc?page=...&size=...&categoryId=...&search=...
-> TinTucController.getNews(...)
-> TinTucServiceImpl.getNews(...)
-> TinTucRepository trả Page<TinTuc>
-> res.data.content hiển thị, metadata điều khiển phân trang
```

File: `DanhSachTinTucView.vue`, `DanhMucTinTucController.java`, `TinTucController.java`, `TinTucServiceImpl.java`, `TinTucRepository.java`, entity `TinTuc.java` và `DanhMucTinTuc.java`.

### Chi tiết

```text
Click một tin -> RouterLink /tin-tuc/{id}
-> ChiTietTinTucView.vue đọc route.params.id
-> GET /api/tin-tuc/{id}
-> TinTucController.getNewsById(id)
-> service -> repository.findById(id)
-> bảng tin_tuc
-> gán news.value
-> GET /api/tin-tuc?size=6 lấy tin liên quan
-> lọc bỏ chính bài hiện tại và render
```

Code trọng tâm:

```javascript
const currentId = computed(() => route.params.id)
const res = await axios.get(`/tin-tuc/${currentId.value}`)
news.value = res.data
```

## 5. Liên hệ và gửi liên hệ

### Hiển thị thông tin bệnh viện

```text
LienHeView.vue onMounted
-> GET /api/thong-tin-lien-he
-> ThongTinLienHeController
-> ThongTinLienHeServiceImpl
-> ThongTinLienHeRepository
-> bảng thong_tin_lien_he
-> hiện địa chỉ, điện thoại, email...
```

### Gửi form

```text
<form @submit.prevent="submitContact">
-> kiểm tra form
-> POST /api/lien-he + JSON họ tên/email/số điện thoại/nội dung
-> YeuCauLienHeController.submitInquiry(@Valid @RequestBody ...)
-> YeuCauLienHeServiceImpl.submitInquiry(...)
-> YeuCauLienHeRepository.save(inquiry)
-> INSERT bảng yeu_cau_lien_he
-> EmailService gửi nội dung đến email tiếp nhận của bệnh viện
-> trả response thành công
-> frontend reset form và hiện thông báo
```

Code trọng tâm:

```javascript
await axios.post('/lien-he', {
  // dữ liệu lấy từ form reactive/ref
})
```

`@Valid` khiến backend kiểm tra dữ liệu lần nữa. Frontend validation giúp trải nghiệm; backend validation mới là lớp bảo vệ dữ liệu thật.

## 6. Trang hướng dẫn

```text
URL /huong-dan
-> HuongDanView.vue
-> GET /api/huong-dan?search={từ khóa}
-> HuongDanController.getGuides(categoryId, search)
-> HuongDanServiceImpl
-> HuongDanRepository.findByTieuDeContainingIgnoreCase(...)
-> bảng huong_dan (liên kết danh_muc_huong_dan)
-> guides.value = res.data
-> computed lọc/nhóm và template render
-> click toggleGuide(id) chỉ đóng/mở nội dung trên frontend
```

File: `HuongDanView.vue`, `HuongDanController.java`, `HuongDanServiceImpl.java`, `HuongDanRepository.java`, `HuongDan.java`, `DanhMucHuongDan.java`.

## 7. Đăng ký

Route `/dang-ky` dùng `DangKyView.vue`, sau đó hiển thị logic form dùng chung trong `XacThucView.vue`.

```text
Submit đăng ký
-> handleRegister()
-> validation schema kiểm tra tên, SĐT, email, mật khẩu, xác nhận mật khẩu
-> POST /api/auth/register + RegisterRequest
-> AuthController.register(@Valid ...)
-> AuthServiceImpl.register()
-> kiểm tra trùng SĐT/email bằng TaiKhoanRepository
-> mã hóa mật khẩu bằng `BCrypt.hashpw(..., BCrypt.gensalt())`
-> save TaiKhoan vào bảng tai_khoan
-> save BenhNhan vào bảng benh_nhan, liên kết tài khoản
-> trả AuthResponse
-> frontend chuyển sang đăng nhập/thông báo thành công
```

Code backend cần hiểu:

```java
if (taiKhoanRepository.findBySoDienThoai(request.getPhone()).isPresent()) {
    throw new RuntimeException("...");
}
tk = taiKhoanRepository.save(tk);
benhNhanRepository.save(bn);
```

Không lưu mật khẩu thuần; dự án dùng thư viện `org.mindrot.jbcrypt.BCrypt` để tạo chuỗi hash.

## 8. Đăng nhập, session và phân quyền

```text
Submit đăng nhập
-> XacThucView.handleLogin()
-> POST /api/auth/login + {username, password}
-> AuthController.login()
-> AuthServiceImpl.login()
-> TaiKhoanRepository.findBySoDienThoaiOrEmail(...)
-> `BCrypt.checkpw(mật khẩu nhập, chuỗi hash trong database)`
-> lấy hồ sơ BenhNhan hoặc NhanVien
-> trả AuthResponse gồm id, role, thông tin người dùng
-> Controller tạo Authentication với ROLE_...
-> SecurityContextRepository lưu vào HttpSession
-> server gửi cookie JSESSIONID
-> frontend lưu currentUser để hiển thị và chuyển trang theo role
```

Code quan trọng:

```java
var authentication = new UsernamePasswordAuthenticationToken(
    response, null,
    List.of(new SimpleGrantedAuthority("ROLE_" + normalizeRole(response.getRole())))
);
securityContextRepository.saveContext(context, httpRequest, httpResponse);
```

```javascript
if (role === 'patient') router.push('/dat-lich')
else if (role === 'nurse') router.push('/dieu-duong')
```

`normalizeRole()` đổi `giam-doc`, `giam doc`, `Giam_Doc` về `GIAM_DOC` để Spring Security nhận đúng `ROLE_GIAM_DOC`.

## 9. Quên mật khẩu và đặt lại mật khẩu

Toàn bộ 3 bước nằm trong `QuenMatKhauView.vue`.

### Bước 1 - gửi OTP

```text
POST /api/auth/forgot-password {username}
-> AuthController.forgotPassword()
-> AuthServiceImpl.forgotPassword()
-> tìm TaiKhoan theo SĐT hoặc email
-> tạo OTP + thời gian hết hạn, lưu tạm
-> EmailService gửi OTP đến email tài khoản
-> frontend step = 2
```

### Bước 2 - xác thực OTP

```text
POST /api/auth/verify-otp {username, otp}
-> AuthServiceImpl.verifyOtp()
-> so OTP, tài khoản và thời hạn
-> hợp lệ thì frontend step = 3
```

### Bước 3 - đổi mật khẩu

```text
POST /api/auth/reset-password {username, otp, newPassword}
-> AuthServiceImpl.resetPassword()
-> kiểm tra OTP lần cuối
-> tìm TaiKhoan
-> `BCrypt.hashpw(newPassword, BCrypt.gensalt())`
-> TaiKhoanRepository.save(tk)
-> xóa OTP đã dùng
-> frontend chuyển /dang-nhap
```

Điểm thầy dễ hỏi: “Tại sao reset vẫn gửi OTP lần nữa?” — để backend không tin state ở frontend; request đổi mật khẩu phải tự chứng minh OTP hợp lệ.

## 10. Đặt lịch khám

View: `Frontend/hospital_support/src/views/patient/DatLichView.vue`.

### Load dữ liệu form

```text
onMounted
-> đọc currentUser
-> GET /api/khoa
-> GET /api/bac-si
-> GET /api/lich-hen/patient/{accountId} để biết lịch đang có
-> GET /api/benh-an/patient/{accountId} để hỗ trợ loại tái khám
```

Khi chọn bác sĩ/ngày:

```text
GET /api/ca-lam-viec/doctor/{doctorId} -> ca làm của bác sĩ
GET /api/lich-hen/booked-slots?doctorId=...&ngayHen=...
-> backend đếm số lịch từng khung giờ chưa hủy
-> frontend chỉ cho chọn giờ còn chỗ
```

### Tạo lịch

```text
<form @submit.prevent="triggerSubmit">
-> validate và mở modal xác nhận
-> nút xác nhận gọi confirmBooking()
-> tạo LichHenRequest từ form
-> POST /api/lich-hen
-> LichHenController.createAppointment()
-> LichHenServiceImpl.createAppointment()
-> xác định bệnh nhân từ tài khoản
-> kiểm tra khoa, bác sĩ thuộc khoa, ngày/giờ và sức chứa slot
-> tạo LichHen trạng thái CHO_XAC_NHAN
-> LichHenRepository.save(lh) -> bảng lich_hen
-> tạo ThanhToanLichHen trạng thái CHO_THANH_TOAN
-> ThanhToanLichHenRepository.save(tt) -> bảng thanh_toan_lich_hen
-> trả LichHenResponse
```

### Sửa lịch

```text
Chọn sửa lịch -> form chứa dữ liệu cũ -> isEditing = true
-> PUT /api/lich-hen/{id}
-> LichHenServiceImpl.updateAppointment()
-> kiểm tra lịch thuộc bệnh nhân đăng nhập
-> kiểm tra bác sĩ/slot mới
-> LichHenRepository.save(lh)
-> response cập nhật danh sách trên view
```

Các bảng chính: `lich_hen`, `benh_nhan`, `nhan_vien`, `khoa`, `bac_si_khoa`, `ca_lam_viec`, `thanh_toan_lich_hen`, sau thanh toán có `so_thu_tu`.

## 11. Thanh toán VNPAY

Các file VNPAY được lấy theo tài liệu nhà cung cấp; khi thi nên giải thích flow tích hợp, không nhận là tự viết thuật toán chữ ký.

### Tạo thanh toán

```text
Sau khi POST /lich-hen thành công và chọn VNPAY
-> DatLichView POST /api/vnpay/create-payment
   body: lichHenId, orderInfo
-> VNPayController.createPayment()
-> VNPayServiceImpl.createPayment()
-> tìm lịch hẹn/thanh toán
-> tạo vnp_TxnRef, tham số giao dịch
-> ký checksum bằng VNPayConfig
-> lưu payUrl/mã giao dịch vào thanh_toan_lich_hen
-> trả VNPayResponse.paymentUrl
-> window.location.href = paymentUrl
-> trình duyệt sang cổng VNPAY
```

### Kết quả quay về

```text
VNPAY redirect về /payment/result?...tham số...
-> router mở PaymentResultView.vue
-> GET /api/vnpay/return với toàn bộ query
-> VNPayController.handleReturn()
-> VNPayServiceImpl.handleReturnCallback()
-> kiểm tra checksum, response code, số tiền, mã giao dịch
-> thành công: thanh_toan_lich_hen = DA_THANH_TOAN
-> lich_hen được cập nhật
-> LichHenService.confirmPayment() cấp SoThuTu
-> thất bại: thanh toán THAT_BAI và hủy lịch chờ nếu phù hợp
-> trả kết quả cho PaymentResultView
-> GET /api/lich-hen/{id} lấy STT/phòng
-> hiển thị kết quả cho bệnh nhân
```

### IPN và Return khác nhau

- `return`: trình duyệt bệnh nhân gọi để hiển thị kết quả.
- `ipn`: server VNPAY gọi trực tiếp về backend để xác nhận giao dịch; đáng tin hơn việc chỉ dựa vào trang người dùng.
- Backend kiểm tra checksum để phát hiện tham số bị sửa.

File: `DatLichView.vue`, `PaymentResultView.vue`, `VNPayController.java`, `VNPayService.java`, `VNPayServiceImpl.java`, `VNPayConfig.java`, `VNPayRequest/Response.java`, `ThanhToanLichHen.java` và repository.

## 12. Hồ sơ bệnh nhân, đổi mật khẩu, lịch đặt và bệnh án/đơn thuốc

View: `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue`.

### Cập nhật hồ sơ

```text
Submit form -> handleUpdateProfile()
-> PUT /api/auth/update-profile/{accountId}
-> SecurityConfig yêu cầu đăng nhập
-> AuthController.requireOwnerOrDirector(id, authentication)
-> chỉ chính chủ hoặc GIAM_DOC được sửa
-> AuthServiceImpl.updateProfile()
-> kiểm tra trùng SĐT/email
-> save bảng tai_khoan
-> nếu bệnh nhân: save bảng benh_nhan
-> trả AuthResponse
-> cập nhật currentUser/localStorage và view
```

Hàm bảo vệ:

```java
if (!director && !account.getId().equals(requestedId)) {
    throw new AccessDeniedException("Cannot modify another account");
}
```

### Đổi mật khẩu

```text
handleChangePassword()
-> POST /api/auth/change-password/{id}
-> requireOwnerOrDirector
-> AuthServiceImpl.changePassword()
-> `BCrypt.checkpw(oldPassword, hash hiện tại)`
-> `BCrypt.hashpw(newPassword, BCrypt.gensalt())`
-> TaiKhoanRepository.save(tk)
-> view đóng modal/form và báo thành công
```

### Tab lịch sử đặt lịch

```text
GET /api/lich-hen/patient/{accountId}
-> LichHenController
-> LichHenServiceImpl xác định bệnh nhân hiện tại
-> LichHenRepository.findByBenhNhan...()
-> map LichHenResponse có thanh toán/STT/phòng
-> bookings.value = res.data
```

Hủy lịch:

```text
Click Hủy -> modal -> confirmCancelBooking()
-> PUT /api/lich-hen/{id}/cancel
-> kiểm tra chủ sở hữu và trạng thái/STT
-> đặt lich_hen.trang_thai = DA_HUY
-> save
-> frontend load lại danh sách
```

### Tab bệnh án và đơn thuốc

```text
GET /api/benh-an/patient/{accountId}
-> BenhAnController -> BenhAnServiceImpl -> BenhAnRepository
-> bảng benh_an

GET /api/don-thuoc/patient/{accountId}
-> DonThuocController -> DonThuocServiceImpl -> DonThuocRepository
-> bảng don_thuoc và chi_tiet_don_thuoc
-> frontend ghép đơn thuốc vào lần khám và render
```

## 13. Tiếp đón: tra cứu, thu phí, check-in, in phiếu và đăng ký tại chỗ

View: `Frontend/hospital_support/src/views/nurse/DieuDuongCheckin.vue`.

### Tra cứu

```text
onMounted hoặc đổi bộ lọc
-> GET /api/dieu-duong/lich-hen?keyword=...&ngayHen=...
-> DieuDuongController.getLichHen()
-> DieuDuongServiceImpl.getLichHen()
-> LichHenRepository lấy lịch
-> ghép ThanhToanLichHen + SoThuTu + bệnh án/khoa/ca
-> lọc theo keyword, phương thức/trạng thái thanh toán, trạng thái lịch
-> trả List<LichHenResponse>
-> bookings.value, computed tiếp tục lọc và render bảng
```

### Thu phí tại quầy

```text
Click Thu phí -> collectPaymentAtCounter(id)
-> POST /api/dieu-duong/thu-phi/{id}
-> DieuDuongServiceImpl.thuPhiTaiQuay()
-> tìm LichHen
-> cập nhật/tạo ThanhToanLichHen = DA_THANH_TOAN
-> cấp phòng và SoThuTu qua SoThuTuAllocator
-> cập nhật trạng thái lịch
-> save thanh_toan_lich_hen, lich_hen, so_thu_tu
-> response -> load lại danh sách và có thể in phiếu
```

### Check-in lịch thanh toán online

```text
Click Xác nhận -> PUT /api/dieu-duong/xac-nhan-checkin/{id}
-> kiểm tra lịch và giao dịch đã thanh toán
-> cập nhật lịch sang trạng thái tiếp nhận
-> cập nhật/cấp STT sang CHO_GOI
-> save -> trả response -> reload view
```

### In phiếu

```text
Click In phiếu -> GET /api/dieu-duong/in-phieu/{id}
-> service tìm LichHen + SoThuTu + ThanhToanLichHen
-> map PhieuKhamResponse
-> frontend mở modal phiếu
-> click In gọi printTicketContent() và chức năng in trình duyệt
```

### Đăng ký khám tại chỗ

```text
Điều dưỡng nhập form -> registerWalkInAtCounter()
-> POST /api/dieu-duong/dang-ky-truoc-tiep
-> nếu SĐT đã có: tìm TaiKhoan và BenhNhan
-> nếu chưa có: tạo TaiKhoan + BenhNhan
-> tìm khoa/bác sĩ
-> tạo LichHen tại quầy
-> trả lịch mới
-> frontend POST /api/dieu-duong/thu-phi/{newAppointmentId}
-> thu phí, cấp phòng và STT
-> reload bảng tiếp đón
```

## 14. Hàng đợi khám từng phòng

Hai component phối hợp:

- `DieuDuongDashboard.vue`: tải lịch hôm nay từ `/dieu-duong/lich-hen`, giữ danh sách chung và truyền `bookings` xuống component con.
- `DieuDuongQueue.vue`: nhận `props.bookings`, dùng `computed` chia theo phòng, Làn 1, Làn 2, đang xét nghiệm và trong phòng.

### Gọi bệnh nhân

```text
Click nút Gọi ở bệnh nhân đầu làn
-> callSpecificPatient(id)
-> PUT /api/dieu-duong/chuyen-lan-kham/{id}?trangThai=DANG_KHAM
-> DieuDuongController.chuyenLanKham()
-> DieuDuongServiceImpl.chuyenLanKham()
-> cập nhật lich_hen/so_thu_tu theo trạng thái mới
-> WebSocketNotificationService gửi thông báo nếu được cấu hình
-> response thành công
-> emit('reload-bookings') cho Dashboard tải lại dữ liệu
-> hàng đợi render lại
```

### Có kết quả xét nghiệm

```text
Click “Đã có kết quả”
-> confirmLabResults(id)
-> PUT ...?lanKham=LAN_2&trangThai=CHO_GOI
-> backend cập nhật làn khám và trạng thái STT
-> reload-bookings
-> bệnh nhân xuất hiện ở Làn 2
```

Điểm Vue cần giải thích:

```javascript
const lane1Queue = computed(() =>
  filteredBookings.value.filter(b => b.status === 'Làn 1')
)

emit('reload-bookings')
```

`props` truyền dữ liệu từ cha xuống con; `emit` báo sự kiện từ con lên cha; `computed` tự tính lại khi bookings thay đổi.

## 15. Hồ sơ điều dưỡng và đổi mật khẩu

### Load hồ sơ

```text
/dieu-duong/ho-so
-> DieuDuongDashboard mở DieuDuongProfile.vue
-> đọc currentUser trong localStorage/session frontend
-> Dashboard GET /api/bac-si/profile/{accountId}
-> NhanVienController.getProfileByTaiKhoanId()
-> NhanVienServiceImpl -> NhanVienRepository.findByTaiKhoanId()
-> bảng nhan_vien + tai_khoan
-> truyền user/profile xuống view và render
```

### Đổi mật khẩu

```text
Click Đổi mật khẩu -> openChangePassword() mở modal
-> nhập mật khẩu cũ/mới/xác nhận
-> handleChangePassword()
-> POST /api/auth/change-password/{user.id}
-> AuthController.requireOwnerOrDirector()
-> AuthServiceImpl.changePassword()
-> kiểm tra mật khẩu cũ, mã hóa mật khẩu mới, save TaiKhoan
-> frontend đóng modal và báo thành công
```

## 16. Những câu thầy rất dễ hỏi

### `@RestController` là gì?

Kết hợp `@Controller` và `@ResponseBody`; giá trị trả về được Spring chuyển thành JSON.

### Controller và Service khác gì?

Controller lo HTTP: URL, method, body, query, status. Service lo quy tắc nghiệp vụ. Repository lo truy vấn database. Tách lớp để dễ bảo trì và test.

### `@RequestBody`, `@PathVariable`, `@RequestParam`?

- `@RequestBody`: JSON gửi trong body, ví dụ dữ liệu đăng ký.
- `@PathVariable`: nằm trên URL, ví dụ ID trong `/lich-hen/{id}`.
- `@RequestParam`: query string, ví dụ `?ngayHen=...`.

### `@Valid` làm gì?

Chạy các annotation validation trong DTO/entity trước khi vào nghiệp vụ. Dữ liệu sai sẽ được `GlobalExceptionHandler` đổi thành response lỗi phù hợp.

### `ResponseEntity` làm gì?

Cho phép trả cả body và HTTP status như 200, 400, 401, 403, 404.

### `@Transactional` dùng khi nào?

Khi một nghiệp vụ ghi nhiều bảng. Nếu một bước lỗi, transaction rollback để tránh bảng này đã lưu nhưng bảng kia chưa lưu.

### Tại sao có DTO?

DTO chỉ mang trường API cần, tránh lộ entity/quan hệ nhạy cảm, giảm vòng lặp JSON và tách giao diện API khỏi cấu trúc database.

### Vue `ref`, `computed`, `onMounted`?

- `ref`: state có thể thay đổi; trong JavaScript dùng `.value`.
- `computed`: giá trị tự tính lại từ state phụ thuộc.
- `onMounted`: chạy sau khi component xuất hiện, thường dùng tải dữ liệu.

### Tại sao có `@submit.prevent`?

Chặn form reload cả trang, rồi gọi function Vue để validate và gửi Axios theo kiểu SPA.

### Session hoạt động thế nào?

Login thành công tạo `Authentication`, lưu trong `HttpSession`. Browser giữ cookie `JSESSIONID`; Axios gửi cookie ở request sau nhờ `withCredentials: true`; Spring Security phục hồi người dùng và role.

### 401 và 403 khác nhau?

- 401: chưa đăng nhập.
- 403: đã đăng nhập nhưng không có quyền hoặc không phải chủ dữ liệu.

### Vì sao không tin ID do frontend gửi?

Frontend có thể bị sửa bằng DevTools/Postman. Backend phải lấy user từ session và so quyền/chủ sở hữu, ví dụ `requireOwnerOrDirector` và `assertPatientOwns`.

## 17. Kế hoạch học từ 02/09 đến tối 04/09

### Ngày 02/09 - hiểu nền và public/auth

- Học mục 1, tự vẽ lại sơ đồ 7 bước không nhìn tài liệu.
- Mở `router/index.js`, `api.js`, `SecurityConfig.java` và giải thích từng vai trò.
- Chạy và nói flow trang chủ, giới thiệu, tin tức, liên hệ, hướng dẫn.
- Học đăng ký, đăng nhập, session, quên mật khẩu.

### Ngày 03/09 - bệnh nhân và thanh toán

- Học kỹ tạo/sửa/hủy lịch và các bảng liên quan.
- Tập nói VNPAY: create-payment → cổng VNPAY → return/IPN → cập nhật DB → cấp STT.
- Học hồ sơ, đổi mật khẩu, lịch sử lịch hẹn, bệnh án, đơn thuốc.
- Tự chọn 5 nút trên view và lần theo tới Repository.

### Ngày 04/09 - điều dưỡng và thi thử

- Học tiếp đón, thu phí, check-in, đăng ký tại chỗ, in phiếu.
- Học hàng đợi: props, computed, emit, chuyển làn/trạng thái.
- Học hồ sơ điều dưỡng.
- Tự trả lời toàn bộ mục 16, mỗi câu dưới 60 giây.
- Tối: thi thử 3 vòng — mô tả flow, mở đúng file, giải thích một đoạn code thầy chỉ ngẫu nhiên.

## 18. Mẫu trả lời 30 giây

“Ví dụ nút Thu phí tại quầy nằm trong `DieuDuongCheckin.vue`. Sự kiện click gọi `collectPaymentAtCounter(id)`, Axios POST đến `/api/dieu-duong/thu-phi/{id}`. Do `api.js` đã có base URL `/api` và gửi session cookie nên Spring Security kiểm tra role điều dưỡng. `DieuDuongController` nhận ID rồi gọi `DieuDuongServiceImpl.thuPhiTaiQuay`. Service tìm lịch bằng `LichHenRepository`, cập nhật bảng thanh toán, cấp phòng và số thứ tự, sau đó lưu database. Backend trả `LichHenResponse`; frontend tải lại danh sách và Vue tự render trạng thái mới.”

Nếu quên chi tiết, vẫn giữ đúng trục: **View → Axios → Security → Controller → Service → Repository → Database → JSON → View**.

## 19. Bảng file CHÍNH XÁC theo từng chức năng

Phần này dùng khi thầy yêu cầu mở code. Không nói “file tương ứng”; hãy mở lần lượt đúng các file trong mỗi dòng.

### 19.1 Public, đăng nhập và tài khoản

| Chức năng | File frontend | Controller | Service interface | Service xử lý | Repository | Entity/bảng |
|---|---|---|---|---|---|---|
| Trang chủ - cấu hình | `Frontend/hospital_support/src/views/public/TrangChuView.vue` | `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/CaiDatHeThongController.java` | `service/CaiDatHeThongService.java` | `impl/CaiDatHeThongServiceImpl.java` | `repository/CaiDatHeThongRepository.java` | `entity/CaiDatHeThong.java` → `cai_dat_he_thong` |
| Trang chủ - bác sĩ | `views/public/TrangChuView.vue` | `controller/NhanVienController.java` | `service/NhanVienService.java` | `impl/NhanVienServiceImpl.java` | `repository/NhanVienRepository.java` | `entity/NhanVien.java` → `nhan_vien` |
| Trang chủ - khoa | `views/public/TrangChuView.vue` | `controller/KhoaController.java` | `service/KhoaService.java` | `impl/KhoaServiceImpl.java` | `repository/KhoaRepository.java` | `entity/Khoa.java` → `khoa` |
| Trang chủ - tin | `views/public/TrangChuView.vue` | `controller/TinTucController.java` | `service/TinTucService.java` | `impl/TinTucServiceImpl.java` | `repository/TinTucRepository.java` | `entity/TinTuc.java` → `tin_tuc` |
| Giới thiệu | `views/public/GioiThieuView.vue` | `controller/GioiThieuController.java` | `service/GioiThieuService.java` | `impl/GioiThieuServiceImpl.java` | `repository/GioiThieuRepository.java` | `entity/GioiThieu.java` → `gioi_thieu` |
| Sơ đồ tầng | `views/public/GioiThieuView.vue` | `controller/SoDoBenhVienController.java` | `service/SoDoBenhVienService.java` | `impl/SoDoBenhVienServiceImpl.java` | `repository/SoDoBenhVienRepository.java` | `entity/SoDoBenhVien.java` → `so_do_benh_vien` |
| Vị trí phòng | `views/public/GioiThieuView.vue` | `controller/ViTriPhongController.java` | `service/ViTriPhongService.java` | `impl/ViTriPhongServiceImpl.java` | `repository/ViTriPhongRepository.java` | `entity/ViTriPhong.java` → `vi_tri_phong` |
| Danh sách tin | `views/public/DanhSachTinTucView.vue` | `controller/TinTucController.java` | `service/TinTucService.java` | `impl/TinTucServiceImpl.java` | `repository/TinTucRepository.java` | `entity/TinTuc.java` → `tin_tuc` |
| Danh mục tin | `views/public/DanhSachTinTucView.vue` | `controller/DanhMucTinTucController.java` | `service/DanhMucTinTucService.java` | `impl/DanhMucTinTucServiceImpl.java` | `repository/DanhMucTinTucRepository.java` | `entity/DanhMucTinTuc.java` → `danh_muc_tin_tuc` |
| Chi tiết tin | `views/public/ChiTietTinTucView.vue` | `controller/TinTucController.java` | `service/TinTucService.java` | `impl/TinTucServiceImpl.java` | `repository/TinTucRepository.java` | `entity/TinTuc.java` |
| Thông tin liên hệ | `views/public/LienHeView.vue` | `controller/ThongTinLienHeController.java` | `service/ThongTinLienHeService.java` | `impl/ThongTinLienHeServiceImpl.java` | `repository/ThongTinLienHeRepository.java` | `entity/ThongTinLienHe.java` → `thong_tin_lien_he` |
| Gửi liên hệ | `views/public/LienHeView.vue` | `controller/YeuCauLienHeController.java` | `service/YeuCauLienHeService.java` | `impl/YeuCauLienHeServiceImpl.java` | `repository/YeuCauLienHeRepository.java` | `entity/YeuCauLienHe.java` → `yeu_cau_lien_he` |
| Hướng dẫn | `views/public/HuongDanView.vue` | `controller/HuongDanController.java` | `service/HuongDanService.java` | `impl/HuongDanServiceImpl.java` | `repository/HuongDanRepository.java` | `entity/HuongDan.java` → `huong_dan` |
| Đăng nhập/đăng ký | `views/auth/DangNhapView.vue`, `DangKyView.vue`, logic tại `XacThucView.vue` | `controller/AuthController.java` | `service/AuthService.java` | `impl/AuthServiceImpl.java` | `repository/TaiKhoanRepository.java`, `BenhNhanRepository.java`, `NhanVienRepository.java` | `TaiKhoan.java`, `BenhNhan.java`, `NhanVien.java` |
| Quên/reset mật khẩu | `views/auth/QuenMatKhauView.vue` | `controller/AuthController.java` | `service/AuthService.java`, `EmailService.java` | `impl/AuthServiceImpl.java`, `EmailServiceImpl.java` | `repository/TaiKhoanRepository.java` | `entity/TaiKhoan.java` → `tai_khoan` |

Tất cả đường dẫn backend trong bảng tính từ thư mục `Backend/hospital_support/src/main/java/com/poly/hospital_support/` nếu ô đã viết ngắn dạng `controller/...`, `service/...`.

### 19.2 Bệnh nhân, lịch hẹn và thanh toán

| Chức năng | File frontend | Controller | Service interface | Service xử lý | Repository | DTO/entity |
|---|---|---|---|---|---|---|
| Load/tạo/sửa/hủy lịch | `Frontend/hospital_support/src/views/patient/DatLichView.vue`, `HoSoBenhNhanView.vue` | `controller/LichHenController.java` | `service/LichHenService.java` | `impl/LichHenServiceImpl.java` | `LichHenRepository`, `BenhNhanRepository`, `NhanVienRepository`, `KhoaRepository`, `ThanhToanLichHenRepository`, `SoThuTuRepository` | `LichHenRequest`, `LichHenResponse`, `LichHen`, `ThanhToanLichHen`, `SoThuTu` |
| Ca bác sĩ | `views/patient/DatLichView.vue` | `controller/CaLamViecController.java` | `service/CaLamViecService.java` | `impl/CaLamViecServiceImpl.java` | `repository/CaLamViecRepository.java` | `CaLamViecResponse`, `CaLamViec` |
| VNPAY | `views/patient/DatLichView.vue`, `PaymentResultView.vue` | `controller/VNPayController.java` | `service/VNPayService.java` | `impl/VNPayServiceImpl.java` | `ThanhToanLichHenRepository`, `LichHenRepository` | `VNPayRequest`, `VNPayResponse`, `ThanhToanLichHen` |
| Hồ sơ/đổi mật khẩu | `views/patient/HoSoBenhNhanView.vue` | `controller/AuthController.java` | `service/AuthService.java` | `impl/AuthServiceImpl.java` | `TaiKhoanRepository`, `BenhNhanRepository` | `UpdateProfileRequest`, `ChangePasswordRequest`, `AuthResponse` |
| Bệnh án | `views/patient/HoSoBenhNhanView.vue` | `controller/BenhAnController.java` | `service/BenhAnService.java` | `impl/BenhAnServiceImpl.java` | `repository/BenhAnRepository.java` | `entity/BenhAn.java` → `benh_an` |
| Đơn thuốc bệnh nhân | `views/patient/HoSoBenhNhanView.vue` | `controller/DonThuocController.java` | `service/DonThuocService.java` | `impl/DonThuocServiceImpl.java` | `DonThuocRepository`, `CTDonThuocRepository` | `DonThuocResponse`, `DonThuoc`, `CTDonThuoc` |

### 19.3 Điều dưỡng

| Chức năng | File frontend | Controller | Service interface | Service xử lý | Repository/entity |
|---|---|---|---|---|---|
| Dashboard/load lịch | `Frontend/hospital_support/src/views/nurse/DieuDuongDashboard.vue` | `controller/DieuDuongController.java` | `service/DieuDuongService.java` | `impl/DieuDuongServiceImpl.java` | `LichHenRepository`, `ThanhToanLichHenRepository`, `SoThuTuRepository` |
| Tra cứu/thu phí/check-in/in phiếu/đăng ký tại chỗ | `views/nurse/DieuDuongCheckin.vue` | `controller/DieuDuongController.java` | `service/DieuDuongService.java` | `impl/DieuDuongServiceImpl.java` | `LichHen`, `ThanhToanLichHen`, `SoThuTu`, `TaiKhoan`, `BenhNhan` và repository cùng tên |
| Hàng đợi/chuyển làn | `views/nurse/DieuDuongQueue.vue` (nhận dữ liệu từ `DieuDuongDashboard.vue`) | `controller/DieuDuongController.java` | `service/DieuDuongService.java` | `impl/DieuDuongServiceImpl.java` | `LichHenRepository`, `SoThuTuRepository`, `YeuCauDichVuRepository` |
| Cấp số | Không gọi trực tiếp từ view | Không có controller riêng trong flow này | `service/SoThuTuAllocator.java` | chính file `SoThuTuAllocator.java`, được service lịch hẹn/điều dưỡng gọi | `SoThuTuRepository`, entity `SoThuTu` |
| Hồ sơ điều dưỡng | `views/nurse/DieuDuongDashboard.vue`, `DieuDuongProfile.vue` | `controller/NhanVienController.java`, `AuthController.java` | `NhanVienService`, `AuthService` | `NhanVienServiceImpl`, `AuthServiceImpl` | `NhanVienRepository`, `TaiKhoanRepository` |

## 20. Code thực tế phải biết chỉ vào

### 20.1 Axios đi qua đâu?

File `Frontend/hospital_support/src/services/api.js`:

```javascript
const apiClient = axios.create({
  baseURL: `${BACKEND_URL}/api`,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})
```

Do đó code view chỉ ghi `axios.get('/khoa')` nhưng request thật là `http://localhost:8080/api/khoa`. `withCredentials` gửi cookie session.

### 20.2 Trang chủ - từ frontend đến repository

File `Frontend/hospital_support/src/views/public/TrangChuView.vue`:

```javascript
const response = await axios.get('/khoa')
departments.value = response.data
```

File `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/KhoaController.java`:

```java
@RestController
@RequestMapping("/api/khoa")
public class KhoaController {
    @GetMapping
public ResponseEntity<List<KhoaResponse>> getDepartments(...) {
        return ResponseEntity.ok(khoaService.getDepartments(...));
    }
}
```

File `Backend/hospital_support/src/main/java/com/poly/hospital_support/impl/KhoaServiceImpl.java` gọi `KhoaRepository`; file `repository/KhoaRepository.java`:

```java
public interface KhoaRepository extends JpaRepository<Khoa, Integer> {
    List<Khoa> findByTenKhoaContainingIgnoreCase(String tenKhoa);
}
```

`JpaRepository` cung cấp sẵn `findAll`, `findById`, `save`, `deleteById`; không cần tự viết SQL cho CRUD cơ bản.

### 20.3 Tin tức - method đầy đủ

```text
DanhSachTinTucView.loadNews()
-> GET /tin-tuc
-> TinTucController.getNews(categoryId, search, pageable)
-> TinTucService.getNews(...)
-> TinTucServiceImpl.getNews(...)
-> TinTucRepository.findByDanhMucIdAndTieuDeContainingIgnoreCase(...)
   hoặc findByTieuDeContainingIgnoreCase(...)
-> Page<TinTuc>
```

File `Frontend/hospital_support/src/views/public/ChiTietTinTucView.vue`:

```javascript
const currentId = computed(() => route.params.id)
const res = await axios.get(`/tin-tuc/${currentId.value}`)
news.value = res.data
```

File `controller/TinTucController.java`:

```java
@GetMapping("/{id}")
public ResponseEntity<?> getNewsById(@PathVariable Integer id) {
    return ResponseEntity.ok(tinTucService.getNewsById(id));
}
```

File `impl/TinTucServiceImpl.java`:

```java
public TinTuc getNewsById(Integer id) {
    return repository.findById(id)
            .orElseThrow(() -> new RuntimeException("Không tìm thấy tin tức"));
}
```

### 20.4 Gửi liên hệ - code ghi database

File `Frontend/hospital_support/src/views/public/LienHeView.vue`:

```javascript
async function submitContact() {
  await axios.post('/lien-he', {
    hoTen: form.value.fullName,
    email: form.value.email || null,
    soDienThoai: form.value.phone,
    chuDe: form.value.title || 'Không có chủ đề',
    noiDung: form.value.message,
  })
}
```

File `controller/YeuCauLienHeController.java`:

```java
@PostMapping
public ResponseEntity<?> submitInquiry(@Valid @RequestBody YeuCauLienHe inquiry) {
    return ResponseEntity.ok(service.submitInquiry(inquiry));
}
```

File `impl/YeuCauLienHeServiceImpl.java`:

```java
public YeuCauLienHe submitInquiry(YeuCauLienHe inquiry) {
    String hospitalEmail = thongTinLienHeRepository.findAll().stream()
            .map(contact -> contact.getEmail())
            .filter(email -> email != null && !email.isBlank())
            .findFirst()
            .orElseThrow();
    YeuCauLienHe saved = yeuCauLienHeRepository.save(inquiry);
    emailService.sendSimpleEmail(hospitalEmail, subject, body);
    return saved;
}
```

File `repository/YeuCauLienHeRepository.java`:

```java
public interface YeuCauLienHeRepository
        extends JpaRepository<YeuCauLienHe, Integer> {
}
```

### 20.5 Đăng ký - code từ DTO đến hai bảng

File `views/auth/XacThucView.vue`:

```javascript
await axios.post('/auth/register', submission.payload)
```

File `controller/AuthController.java`:

```java
@PostMapping("/register")
public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
    AuthResponse response = authService.register(request);
    return ResponseEntity.ok(response);
}
```

File `impl/AuthServiceImpl.java`, method `register`:

```java
if (taiKhoanRepository.findBySoDienThoai(request.getPhone()).isPresent()) {
    throw new RuntimeException("Số điện thoại đã tồn tại");
}
String hashedPw = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt());
tk.setMatKhau(hashedPw);
tk = taiKhoanRepository.save(tk);
bn.setTaiKhoan(tk);
benhNhanRepository.save(bn);
```

Repository thật: `repository/TaiKhoanRepository.java` và `repository/BenhNhanRepository.java`; bảng thật: `tai_khoan` và `benh_nhan`.

### 20.6 Đăng nhập - code tạo session

File `impl/AuthServiceImpl.java`, method `login`:

```java
TaiKhoan tk = taiKhoanRepository
    .findBySoDienThoaiOrEmail(request.getUsername(), request.getUsername())
    .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));

if (!BCrypt.checkpw(request.getPassword(), tk.getMatKhau())) {
    throw new RuntimeException("Mật khẩu không đúng");
}
```

File `controller/AuthController.java`, method `login`:

```java
var authentication = new UsernamePasswordAuthenticationToken(
    response,
    null,
    List.of(new SimpleGrantedAuthority("ROLE_" + normalizeRole(response.getRole())))
);
var context = SecurityContextHolder.createEmptyContext();
context.setAuthentication(authentication);
securityContextRepository.saveContext(context, httpRequest, httpResponse);
```

Service kiểm tra tài khoản/mật khẩu; Controller tạo session sau khi xác thực thành công.

### 20.7 Quên mật khẩu - đúng ba method

```text
QuenMatKhauView.handleSendOTP()
-> AuthController.forgotPassword()
-> AuthServiceImpl.forgotPassword()
-> TaiKhoanRepository.findBySoDienThoaiOrEmail()
-> EmailService.sendSimpleEmail(email, subject, body)

QuenMatKhauView.handleVerifyOTP()
-> AuthController.verifyOtp()
-> AuthServiceImpl.verifyOtp()

QuenMatKhauView.handleResetPassword()
-> AuthController.resetPassword()
-> AuthServiceImpl.resetPassword()
-> BCrypt.hashpw(newPassword, BCrypt.gensalt())
-> TaiKhoanRepository.save()
```

Frontend thật:

```javascript
await axios.post('/auth/forgot-password', submission.payload)
await axios.post('/auth/verify-otp', { username, otp })
await axios.post('/auth/reset-password', submission.payload)
```

### 20.8 Đặt lịch - code ghi lịch và giao dịch chờ

File `views/patient/DatLichView.vue`, method `confirmBooking`:

```javascript
const res = await axios.post('/lich-hen', requestBody)
const appointment = res.data
```

File `controller/LichHenController.java`:

```java
@PostMapping
public ResponseEntity<?> createAppointment(@RequestBody LichHenRequest request) {
    return ResponseEntity.ok(lichHenService.createAppointment(request));
}
```

File `impl/LichHenServiceImpl.java`, method `createAppointment` thực hiện:

```java
BenhNhan bn = benhNhanRepository.findById(request.getPatientId())
    .orElseGet(() -> benhNhanRepository
        .findByTaiKhoanId(request.getPatientId())
        .orElseThrow(() -> new RuntimeException("Không tìm thấy bệnh nhân")));

lh.setTrangThai("CHO_XAC_NHAN");
lh = lichHenRepository.save(lh);

ThanhToanLichHen tt = ThanhToanLichHen.builder()
    .lichHen(lh)
    .trangThai("CHO_THANH_TOAN")
    .build();
thanhToanLichHenRepository.save(tt);
```

File repository được gọi trực tiếp: `LichHenRepository.java`, `BenhNhanRepository.java`, `NhanVienRepository.java`, `KhoaRepository.java`, `BacSiKhoaRepository.java`, `ThanhToanLichHenRepository.java`.

### 20.9 VNPAY - code frontend cần chỉ

File `views/patient/DatLichView.vue`:

```javascript
const vnpayRes = await axios.post('/vnpay/create-payment', {
  lichHenId: newBooking.id,
  orderInfo: `Thanh toan tam ung kham benh - ${doctorName} - Ngay ${form.value.date}`,
})
window.location.href = vnpayRes.data.paymentUrl
```

File `controller/VNPayController.java`:

```java
@PostMapping("/create-payment")
public ResponseEntity<?> createPayment(
        @RequestBody VNPayRequest request,
        HttpServletRequest servletRequest) {
    return ResponseEntity.ok(vnPayService.createPayment(request, servletRequest));
}

@GetMapping("/return")
public ResponseEntity<?> handleReturn(@RequestParam Map<String, String> params) {
    return ResponseEntity.ok(vnPayService.handleReturnCallback(params));
}
```

File `impl/VNPayServiceImpl.java`, flow thành công có các lệnh chính:

```java
thanhToan.setTrangThai("DA_THANH_TOAN");
thanhToan.setMaGiaoDich(vnp_TxnRef);
thanhToanLichHenRepository.save(thanhToan);
lichHenService.confirmPayment(thanhToan.getLichHen().getId());
```

File `impl/LichHenServiceImpl.java`, method `confirmPayment`:

```java
lh.setTrangThai("DA_XAC_NHAN");
lichHenRepository.save(lh);
soThuTuAllocator.allocate(lh, "CHO_XAC_NHAN");
```

### 20.10 Hồ sơ - code kiểm tra chính chủ

File `views/patient/HoSoBenhNhanView.vue`:

```javascript
const res = await axios.put(
  `/auth/update-profile/${currentUser.value.id}`,
  profilePayload
)
await axios.post(`/auth/change-password/${currentUser.value.id}`, passwordPayload)
```

File `controller/AuthController.java`:

```java
@PutMapping("/update-profile/{id}")
public ResponseEntity<?> updateProfile(
        @PathVariable Integer id,
        @Valid @RequestBody UpdateProfileRequest request,
        Authentication authentication) {
    requireOwnerOrDirector(id, authentication);
    return ResponseEntity.ok(authService.updateProfile(id, request));
}
```

```java
private void requireOwnerOrDirector(Integer requestedId, Authentication authentication) {
    if (authentication == null
            || !(authentication.getPrincipal() instanceof AuthResponse account)) {
        throw new AccessDeniedException("Unauthenticated");
    }
    boolean director = authentication.getAuthorities().stream()
        .anyMatch(a -> "ROLE_GIAM_DOC".equals(a.getAuthority()));
    if (!director && !account.getId().equals(requestedId)) {
        throw new AccessDeniedException("Cannot modify another account");
    }
}
```

### 20.11 Bệnh án và đơn thuốc - method thật

```text
HoSoBenhNhanView.loadMedicalHistory()
-> GET /benh-an/patient/{id}
-> BenhAnController.getPatientMedicalHistory(patientId, search)
-> BenhAnServiceImpl.getPatientMedicalHistory(patientId, search)
-> BenhAnRepository.findByPatientIdAndSearch(...)

HoSoBenhNhanView.loadMedicalHistory()
-> GET /don-thuoc/patient/{id}
-> DonThuocController.getPrescriptionsByPatient(patientId)
-> DonThuocServiceImpl.getDonThuocResponseByPatientId(patientId)
-> DonThuocRepository.findByBenhNhanId(...) hoặc findByBenhNhanTaiKhoanId(...)
```

### 20.12 Tiếp đón - đúng code của từng nút

File `views/nurse/DieuDuongCheckin.vue`:

```javascript
// Tra cứu
await axios.get('/dieu-duong/lich-hen', { params: filters })

// Thu phí
await axios.post(`/dieu-duong/thu-phi/${id}`)

// Check-in
await axios.put(`/dieu-duong/xac-nhan-checkin/${id}`)

// Lấy dữ liệu in phiếu
await axios.get(`/dieu-duong/in-phieu/${id}`)

// Tạo lịch tại chỗ rồi thu phí lịch mới
const createRes = await axios.post('/dieu-duong/dang-ky-truoc-tiep', payload)
const newAppointmentId = createRes.data.id
await axios.post(`/dieu-duong/thu-phi/${newAppointmentId}`)
```

File `controller/DieuDuongController.java` ánh xạ lần lượt vào:

```java
service.getLichHen(...);
service.thuPhiTaiQuay(lichHenId);
service.xacNhanCheckIn(lichHenId);
service.getPhieuIn(lichHenId);
service.dangKyTruocTiep(request);
```

File `impl/DieuDuongServiceImpl.java` chứa đúng các method cùng tên tại khoảng dòng 245, 321, 355, 391 và 440. Các repository chính là `LichHenRepository`, `ThanhToanLichHenRepository`, `SoThuTuRepository`, `TaiKhoanRepository`, `BenhNhanRepository`.

### 20.13 Hàng đợi - code cha/con và API

File `views/nurse/DieuDuongDashboard.vue` tải dữ liệu:

```javascript
const res = await axios.get('/dieu-duong/lich-hen', {
  params: { ngayHen: today }
})
bookings.value = res.data
```

File `views/nurse/DieuDuongQueue.vue` nhận và chia dữ liệu:

```javascript
const props = defineProps({ bookings: Array })
const emit = defineEmits(['reload-bookings', 'update-last-called-lane'])

const lane1Queue = computed(() =>
  filteredBookings.value
    .filter(b => b.status === 'Làn 1')
    .sort((a, b) => a.stt - b.stt)
)
```

Nút gọi:

```javascript
function callSpecificPatient(id) {
  axios.put(`/dieu-duong/chuyen-lan-kham/${id}?trangThai=DANG_KHAM`)
    .then(() => emit('reload-bookings'))
}
```

File `controller/DieuDuongController.java`:

```java
@PutMapping("/chuyen-lan-kham/{lichHenId}")
public ResponseEntity<?> chuyenLanKham(
        @PathVariable Integer lichHenId,
        @RequestParam(required = false) String lanKham,
        @RequestParam(required = false) String trangThai,
        @RequestParam(required = false) String danhSachDichVu) {
    service.chuyenLanKham(lichHenId, lanKham, trangThai, danhSachDichVu);
    return ResponseEntity.ok(Map.of("message", "Cập nhật làn khám thành công"));
}
```

File `impl/DieuDuongServiceImpl.java`, method `chuyenLanKham` tìm lịch/STT, cập nhật `lanKham`, `trangThai`, lưu repository và phát thông báo cần thiết.

### 20.14 Hồ sơ điều dưỡng - code frontend/backend

File `views/nurse/DieuDuongDashboard.vue`:

```javascript
const res = await axios.get(`/bac-si/profile/${u.id}`)
```

File `controller/NhanVienController.java`:

```java
@GetMapping("/profile/{taiKhoanId}")
public ResponseEntity<?> getProfileByTaiKhoanId(@PathVariable Integer taiKhoanId) {
    // Controller gọi service lấy nhân viên theo mã tài khoản.
}
```

File `repository/NhanVienRepository.java`:

```java
Optional<NhanVien> findByTaiKhoanId(Integer taiKhoanId);
```

File `views/nurse/DieuDuongProfile.vue`, method đổi mật khẩu:

```javascript
await axios.post(`/auth/change-password/${user.id}`, {
  oldPassword: passwordForm.value.oldPassword,
  newPassword: passwordForm.value.newPassword,
})
```

Backend tiếp tục đi qua `AuthController.changePassword` → `AuthServiceImpl.changePassword` → `TaiKhoanRepository.save`.
