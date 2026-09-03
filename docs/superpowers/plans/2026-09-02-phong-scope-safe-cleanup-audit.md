# Phong Scope Safe Cleanup Audit Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Lập kiểm kê có bằng chứng cho code/API thuộc chức năng của Phong, xin duyệt từng đề xuất xóa và tạo đầu vào chính xác cho các đợt refactor an toàn.

**Architecture:** Truy vết từ Vue route và lời gọi Axios qua Spring controller, service, repository và DTO. Kết quả được lưu trong một báo cáo kiểm kê; vùng VNPAY và module của thành viên khác chỉ được đọc. Kế hoạch này không xóa production code: mỗi nhóm xóa được chuyển thành kế hoạch thay đổi riêng sau khi Phong duyệt.

**Tech Stack:** Vue 3, Vue Router, Axios, Vite, Java 17/21 theo cấu hình hiện tại, Spring Boot 4, Spring MVC, Spring Data JPA, Maven, Node test runner.

**Spec:** `docs/superpowers/specs/2026-09-02-phong-scope-safe-cleanup-design.md`

## Global Constraints

- Chỉ rà và sửa các chức năng được liệt kê trong spec.
- Không sửa hoặc xóa code VNPAY; chỉ ghi nhận phát hiện.
- Không sửa module bác sĩ, dược sĩ, kho thuốc hoặc giám đốc.
- Không ghi đè các thay đổi chưa commit hiện có.
- Không xóa code trước khi cung cấp bằng chứng và nhận được sự đồng ý rõ ràng của Phong.
- Giữ nguyên phiên bản Java và Spring Boot hiện có.

---

### Task 1: Chốt baseline và dấu vết thay đổi hiện hữu

**Files:**
- Create: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`
- Read: `Backend/hospital_support/pom.xml`
- Read: `Frontend/hospital_support/package.json`

**Interfaces:**
- Consumes: working tree hiện tại trên `feature/phong-patient-payment`.
- Produces: baseline test/build và danh sách file đã bẩn trước khi triển khai để các task sau không nhận nhầm thay đổi của Phong là thay đổi mới.

- [ ] **Step 1: Ghi snapshot working tree**

Run:

```powershell
git branch --show-current
git status --short
git diff --name-only
git ls-files --others --exclude-standard
```

Expected: nhánh là `feature/phong-patient-payment`; toàn bộ file sửa/mới được chép nguyên trạng vào mục `Baseline working tree` của báo cáo.

- [ ] **Step 2: Chạy baseline backend**

Run:

```powershell
./mvnw.cmd test
```

Working directory: `Backend/hospital_support`

Expected: ghi số test pass/fail, tên test fail và nguyên nhân đầu tiên vào mục `Baseline backend`. Không sửa lỗi ở bước này.

- [ ] **Step 3: Chạy baseline frontend**

Run:

```powershell
npm run test:validation
npm run build
```

Working directory: `Frontend/hospital_support`

Expected: ghi riêng kết quả test và build vào mục `Baseline frontend`. Không nhận lỗi baseline là lỗi do cleanup.

- [ ] **Step 4: Tạo báo cáo baseline**

Create `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md` với các mục cố định:

```markdown
# Kiểm kê code chức năng của Phong

## Baseline working tree
## Baseline backend
## Baseline frontend
## Trang công khai
## Xác thực và hồ sơ
## Bệnh nhân và đặt lịch
## Tiếp đón và điều dưỡng
## VNPAY chỉ đọc
## Ngoài phạm vi
## Tổng hợp đề xuất cần Phong duyệt
```

- [ ] **Step 5: Commit riêng báo cáo baseline**

```powershell
git add -- docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md
git commit -m "docs: record cleanup audit baseline"
```

### Task 2: Kiểm kê trang công khai

**Files:**
- Inspect: `Frontend/hospital_support/src/views/public/*.vue`
- Inspect: `Frontend/hospital_support/src/components/HeaderChung.vue`
- Inspect: `Frontend/hospital_support/src/components/FooterChung.vue`
- Inspect: `Frontend/hospital_support/src/router/index.js`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/{CaiDatHeThong,GioiThieu,SoDoBenhVien,ViTriPhong,NhanVien,Khoa,TinTuc,DanhMucTinTuc,ThongTinLienHe,YeuCauLienHe,HuongDan}Controller.java`
- Inspect: service, implementation, repository và DTO/entity được các controller trên gọi.
- Modify: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`

**Interfaces:**
- Consumes: Vue routes `/`, `/gioi-thieu`, `/tin-tuc`, `/tin-tuc/:id`, `/lien-he`, `/huong-dan`, `/bac-si`, `/so-do`.
- Produces: bảng `Vue file | API | Controller | Service | Repository/DTO | Người dùng khác | Kết luận` cho nhóm public.

- [ ] **Step 1: Liệt kê route và lời gọi API public**

Run:

```powershell
rg -n "path:|axios\.(get|post|put|delete|patch)" Frontend/hospital_support/src/router/index.js Frontend/hospital_support/src/views/public Frontend/hospital_support/src/components/HeaderChung.vue Frontend/hospital_support/src/components/FooterChung.vue
```

Expected: đối chiếu được các API `/cai-dat`, `/gioi-thieu`, `/so-do-benh-vien`, `/vi-tri-phong`, `/bac-si`, `/khoa`, `/tin-tuc`, `/danh-muc-tin-tuc`, `/thong-tin-lien-he`, `/lien-he`, `/huong-dan`.

- [ ] **Step 2: Truy vết backend và người dùng chéo**

Run `rg -n` cho từng tên controller, service method, repository method và URL trên toàn bộ `Backend/hospital_support/src` và `Frontend/hospital_support/src`.

Expected: mỗi endpoint có ít nhất một kết luận `đang dùng`, `dùng bởi module khác`, `callback/framework`, hoặc `nghi ngờ thừa`; không kết luận chỉ dựa vào một thư mục frontend.

- [ ] **Step 3: Kiểm tra code nội bộ frontend**

Đối chiếu mọi import, `ref`, `computed`, function và event handler trong sáu view public với phần template. Ghi ứng viên không tham chiếu kèm số dòng và kết quả tìm kiếm toàn file.

- [ ] **Step 4: Ghi phát hiện public**

Mỗi ứng viên phải có đúng bốn trường:

```markdown
- Vị trí: `đường-dẫn:dòng`, tên thành phần.
- Bằng chứng: kết quả tham chiếu và chuỗi phụ thuộc.
- Ảnh hưởng/rủi ro: thấp, vừa hoặc cao cùng lý do.
- Đề xuất: giữ, đơn giản hóa, hoặc xin phép xóa.
```

- [ ] **Step 5: Dừng xin duyệt nếu có đề xuất xóa**

Trình nguyên văn từng nhóm cùng nguyên nhân cho Phong. Không sửa/xóa trong task này. Nếu không có ứng viên chắc chắn, báo rõ không đề nghị xóa.

### Task 3: Kiểm kê xác thực và hồ sơ

**Files:**
- Inspect: `Frontend/hospital_support/src/views/auth/*.vue`
- Inspect: `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue`
- Inspect: `Frontend/hospital_support/src/views/nurse/DieuDuongProfile.vue`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/AuthController.java`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/AuthService.java`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/impl/AuthServiceImpl.java`
- Inspect: các DTO auth và `TaiKhoanRepository`, `BenhNhanRepository`, `NhanVienRepository` được gọi trực tiếp.
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/controller/AuthForgotPasswordControllerTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/controller/AuthProfileControllerValidationTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/impl/AuthServiceImplForgotPasswordTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/dto/AuthRequestValidationTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/dto/UpdateProfileRequestValidationTest.java`
- Modify: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`

**Interfaces:**
- Consumes: `/auth/login`, `/auth/register`, `/auth/logout`, `/auth/forgot-password`, `/auth/verify-otp`, `/auth/reset-password`, `/auth/update-profile/{id}`, `/auth/change-password/{id}`.
- Produces: dependency table and candidates for auth/profile without changing session behavior or response messages.

- [ ] **Step 1: Đối chiếu wrapper view auth**

Xác minh `DangNhapView.vue`, `DangKyView.vue`, `DatLaiMatKhauView.vue`, `QuenMatKhauView.vue` và `XacThucView.vue` đang render/chuyển hướng thế nào. Ghi rõ wrapper mỏng là chủ ý route hay file trùng có thể bỏ.

- [ ] **Step 2: Truy vết tám endpoint auth**

Tìm toàn repo theo URL và tên method interface/implementation. Kiểm tra thêm `SecurityConfig`, `SecurityContextRepository`, email OTP và test trước khi đánh dấu bất kỳ method nào.

- [ ] **Step 3: Đánh giá code lặp và độ khó**

Ghi các `try/catch`, chuẩn hóa role, tra tài khoản, kiểm tra quyền sở hữu hoặc validate mật khẩu bị lặp. Đề xuất đơn giản hóa chỉ khi giữ nguyên HTTP status, JSON `message`, session và phân quyền.

- [ ] **Step 4: Ghi phát hiện auth/profile và dừng xin duyệt xóa**

Dùng đúng mẫu bốn trường của Task 2. Không sửa/xóa production code.

### Task 4: Kiểm kê bệnh nhân và đặt lịch

**Files:**
- Inspect: `Frontend/hospital_support/src/views/patient/DatLichView.vue`
- Inspect: `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue`
- Inspect: `Frontend/hospital_support/src/views/patient/PaymentResultView.vue`
- Inspect: `Frontend/hospital_support/src/utils/bookingTime.js`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/{LichHen,BenhAn,DonThuoc,CaLamViec}Controller.java`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/{LichHen,BenhAn,DonThuoc,CaLamViec}Service.java`
- Inspect: implementations, repositories và DTO được các service trên gọi.
- Read only: mọi file có tên `VNPay` và endpoint `/api/vnpay/**`.
- Test reference: `Frontend/hospital_support/src/utils/bookingTime.test.js`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/impl/LichHenServiceImplPaymentTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/impl/CaLamViecServiceImplTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/AppointmentExpirationServiceTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/SoThuTuAllocatorTest.java`
- Modify: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`

**Interfaces:**
- Consumes: các API đặt/sửa/hủy lịch, booked slots, lịch theo bệnh nhân, ca bác sĩ, bệnh án và đơn thuốc bệnh nhân.
- Produces: dependency table, phát hiện code lặp trong hai view lớn và danh sách nghi ngờ thừa; VNPAY chỉ có ghi chú.

- [ ] **Step 1: Lập bảng state/action của `DatLichView.vue`**

Với từng function trong `<script setup>`, ghi trigger từ template/watcher/lifecycle, API được gọi và state được cập nhật. Function không có trigger phải được tìm toàn repo trước khi ghi ứng viên.

- [ ] **Step 2: Lập bảng tab hồ sơ bệnh nhân**

Truy vết tab thông tin, đổi mật khẩu, lịch sử lịch hẹn, bệnh án và đơn thuốc. Xác minh redirect `/lich-su-kham` và `/don-thuoc` trước khi coi route/tab là trùng.

- [ ] **Step 3: Truy vết service đặt lịch**

Đối chiếu toàn bộ method `LichHenService` với controller, `DieuDuongService`, bác sĩ và callback thanh toán. Method phục vụ thành viên khác được ghi `ngoài phạm vi/dùng chung`, không đề nghị xóa.

- [ ] **Step 4: Ghi chú VNPAY chỉ đọc**

Ghi quan hệ từ `DatLichView.vue` và `PaymentResultView.vue` tới VNPAY. Mọi lỗi hoặc độ phức tạp phát hiện trong file VNPAY chỉ đi vào mục `VNPAY chỉ đọc`, không trở thành đề xuất sửa.

- [ ] **Step 5: Ghi phát hiện patient/booking và dừng xin duyệt xóa**

Dùng đúng mẫu bốn trường của Task 2. Không sửa/xóa production code.

### Task 5: Kiểm kê tiếp đón và điều dưỡng

**Files:**
- Inspect: `Frontend/hospital_support/src/views/nurse/DieuDuongDashboard.vue`
- Inspect: `Frontend/hospital_support/src/views/nurse/DieuDuongCheckin.vue`
- Inspect: `Frontend/hospital_support/src/views/nurse/DieuDuongQueue.vue`
- Inspect: `Frontend/hospital_support/src/views/nurse/DieuDuongProfile.vue`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/DieuDuongController.java`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/DieuDuongService.java`
- Inspect: `Backend/hospital_support/src/main/java/com/poly/hospital_support/impl/DieuDuongServiceImpl.java`
- Inspect: repository, DTO, queue allocator, websocket và scheduling code được `DieuDuongServiceImpl` gọi.
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/impl/DieuDuongServiceImplTest.java`
- Test reference: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/SoThuTuAllocatorTest.java`
- Modify: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`

**Interfaces:**
- Consumes: `/dieu-duong/lich-hen`, `/thu-phi/{id}`, `/xac-nhan-checkin/{id}`, `/in-phieu/{id}`, `/dang-ky-truoc-tiep`, `/chuyen-lan-kham/{id}` và API hồ sơ dùng chung.
- Produces: dependency table cho tra cứu, thu phí, đăng ký tại chỗ, hàng đợi từng phòng và hồ sơ điều dưỡng.

- [ ] **Step 1: Lập sơ đồ trạng thái tiếp đón**

Ghi điều kiện đầu vào và thay đổi trạng thái cho thanh toán tại quầy, check-in online, in phiếu và đăng ký trực tiếp. Xác minh thời điểm cấp phòng và số thứ tự để tránh coi logic bảo vệ là code thừa.

- [ ] **Step 2: Lập sơ đồ hàng đợi**

Truy vết các giá trị `CHO_GOI`, `DANG_KHAM`, `KHAM_MOI`, `LAN_2`, phòng và websocket. Kiểm tra các lời gọi lặp trong `DieuDuongQueue.vue` là các action khác nhau hay thực sự trùng.

- [ ] **Step 3: Đánh giá `DieuDuongServiceImpl` theo nghiệp vụ**

Nhóm method private theo sáu endpoint công khai. Method private dùng bởi nhiều luồng được giữ; method không có caller mới được ghi ứng viên. Đề xuất tách method chỉ khi tên mới mô tả được một bước nghiệp vụ độc lập.

- [ ] **Step 4: Ghi phát hiện nurse và dừng xin duyệt xóa**

Dùng đúng mẫu bốn trường của Task 2. Không sửa/xóa production code.

### Task 6: Chốt kiểm kê và tạo kế hoạch thay đổi được duyệt

**Files:**
- Modify: `docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md`
- Create: một plan riêng trong `docs/superpowers/plans/` cho từng phân hệ có thay đổi được Phong duyệt.

**Interfaces:**
- Consumes: bốn bảng kiểm kê và các quyết định giữ/xóa của Phong.
- Produces: báo cáo cuối kiểm kê và kế hoạch TDD có file/method/test chính xác; không chứa ứng viên chưa được duyệt.

- [ ] **Step 1: Phân loại toàn bộ phát hiện**

Đưa mỗi mục vào đúng một nhóm: `xin phép xóa`, `đơn giản hóa không đổi API`, `nghi ngờ nhưng giữ`, `VNPAY chỉ đọc`, hoặc `ngoài phạm vi`.

- [ ] **Step 2: Xác nhận từng quyết định của Phong trong báo cáo**

Ghi `Đồng ý xóa`, `Giữ lại`, hoặc `Chưa quyết định` cùng nội dung quyết định. Chỉ mục `Đồng ý xóa` được phép xuất hiện trong kế hoạch thay đổi tiếp theo.

- [ ] **Step 3: Viết plan thay đổi theo TDD**

Mỗi thay đổi hành vi/refactor phải chỉ rõ test sẽ thất bại trước sửa, lệnh chứng minh RED, implementation tối thiểu, lệnh GREEN và regression suite. Xóa import/biến frontend chỉ được đưa vào plan cùng lệnh `npm run build`; xóa Spring method/API phải có test biên dịch hoặc controller/service test chứng minh hợp đồng còn lại.

- [ ] **Step 4: Commit báo cáo kiểm kê và plan được duyệt**

```powershell
git add -- docs/superpowers/audits/2026-09-02-phong-scope-cleanup-audit.md docs/superpowers/plans
git commit -m "docs: complete Phong feature cleanup audit"
```

- [ ] **Step 5: Bàn giao sang triển khai thay đổi**

Chỉ bắt đầu production code từ các plan đã được Phong duyệt; dùng `superpowers:test-driven-development` và `superpowers:verification-before-completion` cho từng plan.

