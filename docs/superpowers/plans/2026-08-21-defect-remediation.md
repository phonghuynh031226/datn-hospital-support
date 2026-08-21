# Defect Remediation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Xác minh và xử lý 58 test case đang `Không đạt`, sửa lỗi mã nguồn thật và phân loại riêng các trường hợp thiếu dữ liệu hoặc sai kỳ vọng.

**Architecture:** Chia công việc thành năm lát dọc theo nghiệp vụ. Mỗi lát bắt đầu bằng một kiểm tra tái hiện, sửa tại tầng phát sinh lỗi và kết thúc bằng build/test cùng kiểm thử UI; cụm Dược sĩ được xử lý trước vì một lỗi trang trắng đang chặn 27 test case.

**Tech Stack:** Vue 3, Vue Router, Vite 8, Axios, Spring Boot, Spring Security, Spring Data JPA, JUnit 5, Maven, MySQL.

**Spec:** `docs/superpowers/specs/2026-08-21-defect-remediation-design.md`

## Global Constraints

- Không sửa mã nguồn để thỏa test case có kỳ vọng sai hoặc dữ liệu tiền điều kiện không tồn tại.
- Không thay đổi `Backend/hospital_support/src/main/resources/application.properties` đang có chỉnh sửa của người dùng.
- Không xóa hoặc ghi đè file upload và dữ liệu ngoài phạm vi kiểm thử.
- Mỗi lỗi mã nguồn phải có bằng chứng RED trước sửa và GREEN sau sửa.
- Chỉ chuyển defect sang `Đã sửa` sau khi build/test liên quan thành công và hành vi thực tế được kiểm thử lại.

---

### Task 1: Khôi phục toàn bộ giao diện Dược sĩ

**Files:**
- Modify: `Frontend/hospital_support/src/views/pharmacist/DuocSiDashboard.vue`
- Modify: `Frontend/hospital_support/src/views/pharmacist/DuocSiProfile.vue`
- Modify: `Frontend/hospital_support/src/router/index.js`
- Create: `Frontend/hospital_support/scripts/check-pharmacist-dashboard.mjs`
- Update: `outputs/manual-test-failed-71/58_defect_khong_dat.xlsx`

**Interfaces:**
- Consumes: `currentUser.role === 'pharmacist'`, route `/duoc-si`, API client từ `src/services/api.js`.
- Produces: trang `/duoc-si` render được các menu `prescriptions`, `queue`, `reports`, `profile`; lỗi tải một API không làm trắng toàn trang.

- [ ] **Step 1: Viết kiểm tra RED cho cấu trúc dashboard**

Tạo `scripts/check-pharmacist-dashboard.mjs` đọc SFC và biên dịch bằng `@vue/compiler-sfc`. Kiểm tra component có template, setup script, bốn menu và không tham chiếu component/import bị thiếu:

```js
import fs from 'node:fs/promises'
import { parse, compileScript, compileTemplate } from '@vue/compiler-sfc'

const file = new URL('../src/views/pharmacist/DuocSiDashboard.vue', import.meta.url)
const source = await fs.readFile(file, 'utf8')
const { descriptor, errors } = parse(source, { filename: file.pathname })
if (errors.length) throw errors[0]
compileScript(descriptor, { id: 'pharmacist-dashboard' })
const result = compileTemplate({ source: descriptor.template.content, filename: file.pathname, id: 'pharmacist-dashboard' })
if (result.errors.length) throw result.errors[0]
for (const menu of ['prescriptions', 'queue', 'reports', 'profile']) {
  if (!source.includes(`activeMenu === '${menu}'`)) throw new Error(`Missing menu: ${menu}`)
}
console.log('pharmacist-dashboard: ok')
```

- [ ] **Step 2: Chạy RED và ghi lỗi runtime thực tế**

Run: `node scripts/check-pharmacist-dashboard.mjs`

Run UI: đăng nhập Dược sĩ tại `http://localhost:5173/dang-nhap`, mở `/duoc-si`, thu thập `tab.dev.logs({ levels: ['error'] })`.

Expected: kiểm tra hoặc log trình duyệt chỉ ra biểu thức/import/API cụ thể làm dashboard không render; không chấp nhận kết luận chung “trang trắng”.

- [ ] **Step 3: Sửa tối thiểu nguyên nhân gốc**

Giữ shell và menu render độc lập với dữ liệu API. Các lời gọi `loadUser`, `loadStock`, `loadPrescriptions`, `syncQueueList` phải tự xử lý lỗi và gán mảng rỗng thay vì làm hỏng render. Hồ sơ Dược sĩ phải lấy đúng ID tài khoản đăng nhập và hiển thị trạng thái tải/lỗi trong vùng nội dung.

- [ ] **Step 4: Chạy GREEN**

Run: `node scripts/check-pharmacist-dashboard.mjs`

Run: `npm run build`

Expected: cả hai PASS; `/duoc-si` hiển thị sidebar và tab mặc định ngay cả khi danh sách đơn rỗng.

- [ ] **Step 5: Kiểm thử lại TC181–TC207**

Thực hiện từng test có đủ tiền điều kiện. Test phụ thuộc đơn thuốc/lô thuốc không tồn tại được ghi `Thiếu dữ liệu kiểm thử`, không sửa UI bằng dữ liệu giả.

- [ ] **Step 6: Commit**

```bash
git add Frontend/hospital_support/src/views/pharmacist/DuocSiDashboard.vue Frontend/hospital_support/src/views/pharmacist/DuocSiProfile.vue Frontend/hospital_support/src/router/index.js Frontend/hospital_support/scripts/check-pharmacist-dashboard.mjs
git commit -m "fix: restore pharmacist dashboard"
```

### Task 2: Đóng lỗ hổng hồ sơ nhân viên và đồng bộ mật khẩu

**Files:**
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/BacSiController.java`
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/AuthServiceImpl.java`
- Modify: `Frontend/hospital_support/src/views/nurse/DieuDuongProfile.vue`
- Modify: `Frontend/hospital_support/src/views/warehouse/KhoThuocProfile.vue`
- Modify: `Frontend/hospital_support/src/views/pharmacist/DuocSiProfile.vue`
- Test: `Backend/hospital_support/src/test/java/com/poly/hospital_support/controller/BacSiControllerSecurityTest.java`
- Test: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/AuthServiceImplTest.java`

**Interfaces:**
- Consumes: danh tính tài khoản từ Spring Security/session, `AuthServiceImpl.validateNewPassword`.
- Produces: endpoint hồ sơ chỉ trả về chủ tài khoản; đổi mật khẩu cá nhân thống nhất 8–72 ký tự.

- [ ] **Step 1: Viết test RED cho TC94, TC122 và TC175**

Tạo MockMvc test đăng nhập với tài khoản A rồi gọi hồ sơ ID của B:

```java
mockMvc.perform(get("/api/bac-si/profile/{id}", otherAccountId)
        .with(user("dieuduong@gmail.com").roles("DIEU_DUONG")))
    .andExpect(status().isForbidden());
```

Lặp lại cho vai trò Bác sĩ và Thủ kho.

- [ ] **Step 2: Chạy RED**

Run: `./mvnw -Dtest=BacSiControllerSecurityTest test`

Expected: FAIL vì endpoint hiện trả 200 cho ID khác.

- [ ] **Step 3: Sửa phân quyền cấp bản ghi**

Controller không tin `id` từ URL. Lấy tài khoản hiện tại từ principal và chỉ cho `GIAM_DOC` đọc hồ sơ khác trong endpoint quản trị riêng; các endpoint hồ sơ cá nhân trả 403 nếu ID không khớp.

- [ ] **Step 4: Viết và chạy RED cho giới hạn mật khẩu**

```java
assertThrows(RuntimeException.class, () -> service.changePassword(id, oldPassword, "1234567"));
assertThrows(RuntimeException.class, () -> service.changePassword(id, oldPassword, "x".repeat(73)));
```

Run: `./mvnw -Dtest=AuthServiceImplTest test`

- [ ] **Step 5: Đồng bộ frontend 8–72 ký tự**

Ba form hồ sơ dùng cùng điều kiện:

```js
if (password.length < 8 || password.length > 72) {
  alert('Mật khẩu mới phải có từ 8 đến 72 ký tự!')
  return
}
```

- [ ] **Step 6: Chạy GREEN và commit**

Run: `./mvnw -Dtest=BacSiControllerSecurityTest,AuthServiceImplTest test`

Run: `npm run build`

```bash
git add Backend/hospital_support/src Frontend/hospital_support/src/views/nurse/DieuDuongProfile.vue Frontend/hospital_support/src/views/warehouse/KhoThuocProfile.vue Frontend/hospital_support/src/views/pharmacist/DuocSiProfile.vue
git commit -m "fix: protect staff profiles and password policy"
```

### Task 3: Phân loại và sửa các luồng công khai, bệnh nhân, điều dưỡng và bác sĩ

**Files:**
- Modify: `Frontend/hospital_support/src/views/public/DanhSachBacSiView.vue`
- Modify: `Frontend/hospital_support/src/views/public/LienHeView.vue`
- Modify: `Frontend/hospital_support/src/views/patient/HoSoBenhNhanView.vue`
- Modify: `Frontend/hospital_support/src/views/nurse/DieuDuongCheckin.vue`
- Modify: `Frontend/hospital_support/src/views/doctor/BacSiProfile.vue`
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/AuthServiceImpl.java`
- Test: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/AuthServiceImplTest.java`

**Interfaces:**
- Consumes: query đặt lịch `doctorId`, API OTP, dữ liệu hồ sơ/lịch khám thực tế.
- Produces: CTA bác sĩ bảo toàn bác sĩ đã chọn sau đăng nhập; form liên hệ báo lỗi rõ; OTP chỉ chấp nhận mã thực; modal phiếu khám map đủ dữ liệu khi API cung cấp.

- [ ] **Step 1: Tái hiện từng TC68, TC72, TC80, TC85, TC108, TC115, TC118, TC123–TC148**

Ghi rõ cho mỗi test: lỗi code, thiếu dữ liệu, hoặc sai kỳ vọng. TC69 không được yêu cầu thêm trang thiết bị/giờ khám nếu entity `Khoa` không có thuộc tính tương ứng.

- [ ] **Step 2: Viết test RED cho luồng có lỗi code**

Test OTP phải chứng minh mã sai bị từ chối và mã vừa phát hành được chấp nhận một lần. Test query CTA phải giữ `doctorId` qua tham số redirect đăng nhập.

- [ ] **Step 3: Sửa tối thiểu từng lỗi đã xác nhận**

Không tạo BA-0001, DT-0001, bệnh nhân Làn 2 hoặc đơn `YEU_CAU_SUA_DON` giả trong component. Các trường hợp thiếu dữ liệu được cập nhật tiền điều kiện test.

- [ ] **Step 4: Chạy test và build**

Run: `./mvnw -Dtest=AuthServiceImplTest test`

Run: `npm run build`

- [ ] **Step 5: Commit**

```bash
git add Frontend/hospital_support/src Backend/hospital_support/src/test
git commit -m "fix: align public and clinical workflows"
```

### Task 4: Sửa thống kê, tìm kiếm và an toàn nhập kho

**Files:**
- Modify: `Frontend/hospital_support/src/views/warehouse/KhoThuocDashboard.vue`
- Modify: `Frontend/hospital_support/src/views/warehouse/KhoThuocCatalog.vue`
- Modify: `Frontend/hospital_support/src/views/warehouse/KhoThuocImport.vue`
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/service/NhapKhoThuocServiceImpl.java`
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/repository/NhapKhoThuocRepository.java`
- Test: `Backend/hospital_support/src/test/java/com/poly/hospital_support/service/NhapKhoThuocServiceImplTest.java`

**Interfaces:**
- Consumes: lô thuốc, hạn sử dụng, số lượng còn lại, số lượng tối thiểu.
- Produces: thống kê hết hạn/cận hạn khớp báo cáo; tìm kiếm trim khoảng trắng; chống tạo trùng số lô.

- [ ] **Step 1: Viết RED cho TC154, TC160 và TC166**

```java
assertThrows(IllegalArgumentException.class,
    () -> service.nhapKho(requestWithExistingLot("LOT-CIP-01")));
```

Thêm repository/service test với một lô quá hạn và một lô cận hạn để xác nhận số đếm dashboard.

- [ ] **Step 2: Chạy RED**

Run: `./mvnw -Dtest=NhapKhoThuocServiceImplTest test`

- [ ] **Step 3: Sửa logic**

Chuẩn hóa số lô bằng `trim`, kiểm tra tồn tại trong transaction và bổ sung unique constraint nếu schema hiện chưa có. Dashboard lấy cùng quy tắc ngày với báo cáo. Tìm kiếm frontend dùng `query.trim().toLocaleLowerCase('vi-VN')`.

- [ ] **Step 4: Chạy GREEN và build**

Run: `./mvnw -Dtest=NhapKhoThuocServiceImplTest test`

Run: `npm run build`

- [ ] **Step 5: Phân loại TC157, TC158 và TC170**

Nếu không có thuốc hết hàng/sắp hết hoặc lô hết hạn, ghi `Thiếu dữ liệu kiểm thử`; không chèn dữ liệu giả vào production code.

- [ ] **Step 6: Commit**

```bash
git add Backend/hospital_support/src Frontend/hospital_support/src/views/warehouse
git commit -m "fix: make warehouse inventory rules consistent"
```

### Task 5: Kiểm thử hồi quy và cập nhật bảng defect

**Files:**
- Modify: `outputs/manual-test-failed-71/58_defect_khong_dat.xlsx`
- Modify: `outputs/manual-test-failed-71/70_test_case_kiem_tra_lai.xlsx`

**Interfaces:**
- Consumes: kết quả kiểm thử tự động và UI của Tasks 1–4.
- Produces: trạng thái defect có bằng chứng, không còn gắn `Chưa sửa` cho test đã đạt hoặc test case sai.

- [ ] **Step 1: Chạy toàn bộ backend test**

Run: `./mvnw test`

Expected: BUILD SUCCESS.

- [ ] **Step 2: Chạy frontend build và kiểm tra SFC**

Run: `node scripts/check-pharmacist-dashboard.mjs`

Run: `npm run build`

Expected: cả hai thành công, không có lỗi compile.

- [ ] **Step 3: Kiểm thử lại UI theo vai trò**

Đăng nhập lần lượt Bệnh nhân, Điều dưỡng, Bác sĩ, Dược sĩ và Thủ kho; chỉ thực hiện test có đủ dữ liệu tiền điều kiện. Ghi nguyên văn thông báo và trạng thái HTTP có liên quan.

- [ ] **Step 4: Cập nhật workbook**

Mỗi dòng dùng một trong ba trạng thái: `Đã sửa`, `Thiếu dữ liệu kiểm thử`, `Test case cần sửa`. Không dùng `Đã sửa` nếu chỉ thay đổi tài liệu.

- [ ] **Step 5: Kiểm tra workbook**

Xác nhận có đúng 58 dòng defect, 6 cột, không trùng ID, không để trống nguyên nhân hoặc bước thực hiện; render preview để kiểm tra chữ không tràn ô.

- [ ] **Step 6: Commit**

```bash
git add outputs/manual-test-failed-71
git commit -m "docs: update defect retest results"
```
