
# 🏥 datn-hospital-support

Hệ thống quản lý bệnh viện và hỗ trợ đặt lịch khám trực tuyến.

![HealthTech Banner](https://github.com/user-attachments/assets/c376c801-9a6c-419f-92b9-55a20dd045db)

## Thông tin nhóm

| | |
|---|---|
| **Nhóm** | HCM_265 · HealthTech |
| **GVHD** | Lê Anh Tú (tula) |
| **Môn** | PRO211 - Dự án tốt nghiệp (UDPM-Spring Boot) |
| **Thành lập** | 12/03/2026 |

## Thành viên

| MSSV | Họ và Tên | Vai trò | Chức vụ |
|------|-----------|---------|---------|
| PS44477 | Huỳnh Thanh Phong | Full-stack / API Master | Trưởng nhóm |
| PS44581 | Nguyễn Minh Nhựt | Backend / Tester 1 | Thành viên |
| PS44512 | Phạm Khắc Thành Lai | Backend / Tester 2 | Thành viên |
| PS45336 | Nguyễn Huỳnh Tỷ | Full-stack | Thành viên |
| PS45494 | Phan Đình Thịnh | Backend | Thành viên |
| PS44514 | Hồ Anh Quân | Full-stack | Thành viên |



<div align="center">

  # 🏥 Hospital Support System
  ### Hệ Thống Quản Lý Bệnh Viện Và Hỗ Trợ Đặt Lịch Khám Trực Tuyến

  > **Đồ án tốt nghiệp PRO211** — Ứng dụng web full-stack giúp số hóa quy trình đặt lịch,  
  > quản lý khám bệnh, kê đơn thuốc và hướng dẫn phòng khám trong bệnh viện.

  ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.3-brightgreen?logo=springboot)
  ![Vue.js](https://img.shields.io/badge/Vue.js-3.5-42b883?logo=vuedotjs)
  ![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql)
  ![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
  ![MoMo](https://img.shields.io/badge/MoMo-Payment-ae2070)
</div>

---

## 📋 Mục Lục

- [Giới thiệu](#-giới-thiệu)
- [Tính năng](#-tính-năng)
- [Công nghệ sử dụng](#-công-nghệ-sử-dụng)
- [Kiến trúc hệ thống](#-kiến-trúc-hệ-thống)
- [Yêu cầu cài đặt](#-yêu-cầu-cài-đặt)
- [Hướng dẫn cài đặt](#-hướng-dẫn-cài-đặt)
- [Cấu trúc dự án](#-cấu-trúc-dự-án)
- [Phân quyền người dùng](#-phân-quyền-người-dùng)
- [Cơ sở dữ liệu](#-cơ-sở-dữ-liệu)
- [Nhóm phát triển](#-nhóm-phát-triển)

---

## 🌟 Giới thiệu

**Hospital Support System** là một ứng dụng web full-stack được xây dựng nhằm số hóa quy trình đăng ký và quản lý khám bệnh tại bệnh viện. Hệ thống cho phép bệnh nhân đặt lịch hẹn trực tuyến, tra cứu thông tin phòng khám, thanh toán qua MoMo, đồng thời cung cấp các dashboard chuyên biệt cho từng vai trò nhân viên trong bệnh viện.

**Thời gian phát triển:** 12/03/2026  
**Team:** HealthTech Team  
**Tên dự án:** `datn-hospital-support`

---

## ✨ Tính năng

### 👤 Dành cho Bệnh Nhân (Patient)
- Đăng ký tài khoản, đăng nhập / đăng xuất
- Đặt lịch hẹn khám bệnh trực tuyến
- Chọn khoa, bác sĩ và ca làm việc phù hợp
- Thanh toán lịch hẹn qua **MoMo Payment Gateway** (Sandbox)
- Xem lịch sử khám bệnh và đơn thuốc
- Xem bản đồ / sơ đồ phòng khám trong bệnh viện
- Quản lý hồ sơ bệnh nhân cá nhân

### 👨‍⚕️ Dành cho Bác Sĩ (Doctor)
- Dashboard tổng quan ca khám trong ngày
- Thực hiện khám bệnh, ghi chép bệnh án
- Kê đơn thuốc cho bệnh nhân
- Xem lịch làm việc và lịch sử khám
- Quản lý hồ sơ cá nhân & chuyên môn

### 👩‍⚕️ Dành cho Điều Dưỡng (Nurse)
- Tiếp nhận bệnh nhân khi đến khám
- Quản lý hàng đợi khám bệnh
- Dashboard theo dõi trạng thái bệnh nhân
- Xem hướng dẫn quy trình nội bộ
- Quản lý hồ sơ cá nhân

### 💊 Dành cho Dược Sĩ (Pharmacist)
- Xem và xử lý danh sách đơn thuốc
- Quản lý hàng đợi cấp phát thuốc
- Báo cáo thống kê xuất/nhập kho thuốc
- Quản lý lịch làm việc
- Quản lý hồ sơ cá nhân

### 🏛️ Dành cho Giám Đốc / Admin (Director)
- Dashboard thống kê & phân tích toàn viện
- Quản lý tài khoản nhân viên
- Quản lý danh sách khoa và phòng khám
- Quản lý tin tức, bài viết nội bộ
- Cấu hình hệ thống (thông tin bệnh viện, banner, v.v.)
- Quản lý hồ sơ bác sĩ (Bio)

### 🌐 Trang công khai (Public)
- Trang chủ giới thiệu bệnh viện
- Danh sách bác sĩ và chuyên khoa
- Tin tức & bài viết y tế
- Hướng dẫn quy trình khám bệnh
- Câu hỏi thường gặp (FAQ)
- Trang liên hệ & phản hồi

---

## 🛠 Công Nghệ Sử Dụng

### Backend

| Công nghệ | Phiên bản | Mục đích |
|---|---|---|
| Java | 17 | Ngôn ngữ lập trình |
| Spring Boot | 4.0.3 | Framework chính |
| Spring Data JPA | — | ORM & truy cập CSDL |
| Spring Validation | — | Kiểm tra dữ liệu đầu vào |
| Spring Mail | — | Gửi email thông báo |
| Thymeleaf | — | Template engine (email) |
| Lombok | — | Giảm boilerplate code |
| MySQL Connector/J | — | Driver kết nối MySQL |
| jBCrypt | 0.4 | Mã hóa mật khẩu |
| OpenPDF | 2.0.3 | Xuất file PDF |
| MoMo Payment API | Sandbox | Thanh toán trực tuyến |
| Maven | — | Quản lý dependency |

### Frontend

| Công nghệ | Phiên bản | Mục đích |
|---|---|---|
| Vue.js | 3.5 | Framework UI chính |
| Vue Router | 5.1 | Điều hướng SPA |
| Vite | 8.0 | Build tool & dev server |
| Axios | 1.17 | HTTP client gọi API |
| Bootstrap | 5.3 | UI component library |
| TailwindCSS | 3.4 | Utility-first CSS |
| CKEditor 5 | 41.4 | Rich text editor |
| Multer | 2.1 | Upload file |

### Database & Deployment

| Công nghệ | Mục đích |
|---|---|
| MySQL | Hệ quản trị cơ sở dữ liệu |
| Railway | Cloud hosting database |

---

## 🏗 Kiến Trúc Hệ Thống

```
┌────────────────────────────────────────────────────────┐
│                     CLIENT (Browser)                   │
│              Vue 3 SPA + Vue Router + Vite             │
└──────────────────────────┬─────────────────────────────┘
                           │ HTTP/REST API (Axios)
┌──────────────────────────▼─────────────────────────────┐
│               BACKEND (Spring Boot 4.0)                │
│  Controller → Service → Repository → Entity (JPA)     │
│  ┌─────────┐  ┌────────┐  ┌──────────────────────┐   │
│  │  Auth   │  │  Mail  │  │  MoMo Payment API    │   │
│  └─────────┘  └────────┘  └──────────────────────┘   │
└──────────────────────────┬─────────────────────────────┘
                           │ JDBC / JPA
┌──────────────────────────▼─────────────────────────────┐
│                  MySQL Database                        │
│              (Railway Cloud / Local)                   │
└────────────────────────────────────────────────────────┘
```

**Pattern:** MVC (Model-View-Controller) với RESTful API

---

## 📦 Yêu Cầu Cài Đặt

Đảm bảo máy tính đã có các phần mềm sau:

| Phần mềm | Phiên bản tối thiểu |
|---|---|
| Java JDK | 17+ |
| Apache Maven | 3.8+ |
| Node.js | 18+ |
| npm | 9+ |
| MySQL Server | 8.0+ (nếu dùng local) |
| Git | — |

---

## 🚀 Hướng Dẫn Cài Đặt

### 1. Clone Repository

```bash
git clone https://github.com/Phonghuynh2006/datn-hospital-support.git
cd datn-hospital-support
```

### 2. Cài đặt Cơ sở dữ liệu

Nếu dùng Docker Desktop, khởi động Docker Desktop rồi chạy tại thư mục gốc dự án để tạo MySQL và nạp schema tự động:

```bash
docker compose up -d
```

MySQL sẽ lắng nghe tại `localhost:3306`. Mật khẩu root mặc định cho môi trường local là `123456`; có thể đổi bằng biến môi trường `DB_PASSWORD` trước khi tạo container. Nếu bạn đã có MySQL cài sẵn, tiếp tục theo các bước thủ công bên dưới.

```sql
-- Tạo database (nếu dùng MySQL local)
CREATE DATABASE hospital_support CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Sau đó import file SQL có sẵn:

```bash
mysql -u root -p hospital_support < hospital_support.sql
```

### 3. Cấu hình Backend

Mở file `Backend/hospital_support/src/main/resources/application.properties` và chỉnh sửa thông tin kết nối:

```properties
# Kết nối MySQL local
spring.datasource.url=jdbc:mysql://localhost:3306/hospital_support?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD

# Cấu hình Email (Gmail SMTP)
spring.mail.username=YOUR_EMAIL@gmail.com
spring.mail.password=YOUR_APP_PASSWORD

# Cấu hình MoMo (Sandbox)
momo.redirect-url=http://localhost:5173/payment/result
momo.ipn-url=http://localhost:8080/api/momo/ipn
```

> ⚠️ **Lưu ý:** Không commit thông tin nhạy cảm (mật khẩu, API key) lên repository công khai.

### 4. Chạy Backend

```bash
cd Backend/hospital_support
./mvnw spring-boot:run
```

Hoặc trên Windows:

```cmd
cd Backend\hospital_support
mvnw.cmd spring-boot:run
```

Backend sẽ chạy tại: `http://localhost:8080`

### 5. Cài đặt và chạy Frontend

```bash
cd Frontend/hospital_support
npm install
npm run dev
```

Frontend sẽ chạy tại: `http://localhost:5173`

### 6. Build Frontend (Production)

```bash
cd Frontend/hospital_support
npm run build
```

---

## 📁 Cấu Trúc Dự Án

```
datn-hospital-support/
├── Backend/
│   └── hospital_support/                  # Spring Boot Application
│       ├── src/main/java/com/poly/hospital_support/
│       │   ├── config/                    # Cấu hình Spring (CORS, Bean,...)
│       │   ├── controller/                # REST API Controllers
│       │   │   ├── AuthController.java
│       │   │   ├── LichHenController.java
│       │   │   ├── MomoPaymentController.java
│       │   │   ├── TinTucController.java
│       │   │   └── ...
│       │   ├── entity/                    # JPA Entities
│       │   │   ├── BenhNhan.java
│       │   │   ├── LichHen.java
│       │   │   ├── DonThuoc.java
│       │   │   ├── Thuoc.java
│       │   │   └── ...
│       │   ├── dto/                       # Data Transfer Objects
│       │   ├── repository/                # Spring Data JPA Repositories
│       │   ├── service/                   # Service Interfaces
│       │   └── impl/                      # Service Implementations
│       ├── src/main/resources/
│       │   ├── application.properties     # Cấu hình ứng dụng
│       │   └── static/                    # Static files
│       └── pom.xml
│
├── Frontend/
│   └── hospital_support/                  # Vue 3 + Vite Application
│       ├── src/
│       │   ├── views/
│       │   │   ├── auth/                  # Đăng nhập / Đăng ký
│       │   │   ├── public/                # Trang công khai
│       │   │   │   ├── TrangChuView.vue
│       │   │   │   ├── DanhSachBacSiView.vue
│       │   │   │   └── ...
│       │   │   ├── patient/               # Bệnh nhân
│       │   │   │   ├── DatLichView.vue
│       │   │   │   ├── LichSuKhamView.vue
│       │   │   │   └── ...
│       │   │   ├── doctor/                # Bác sĩ
│       │   │   │   ├── BacSiDashboard.vue
│       │   │   │   ├── BacSiCheckup.vue
│       │   │   │   └── ...
│       │   │   ├── nurse/                 # Điều dưỡng
│       │   │   │   ├── DieuDuongDashboard.vue
│       │   │   │   ├── DieuDuongCheckin.vue
│       │   │   │   └── ...
│       │   │   ├── pharmacist/            # Dược sĩ
│       │   │   │   ├── DuocSiDashboard.vue
│       │   │   │   ├── DuocSiPrescriptions.vue
│       │   │   │   └── ...
│       │   │   └── director/              # Giám đốc / Admin
│       │   │       ├── GiamDocDashboard.vue
│       │   │       ├── GiamDocStaff.vue
│       │   │       └── ...
│       │   ├── components/                # Reusable Components
│       │   ├── router/                    # Vue Router Config
│       │   ├── assets/                    # Hình ảnh, fonts,...
│       │   └── main.js
│       ├── package.json
│       └── vite.config.js
│
└── hospital_support.sql                   # Script khởi tạo CSDL
```

---

## 👥 Phân Quyền Người Dùng

| Vai trò | Mô tả | Quyền truy cập chính |
|---|---|---|
| **Giám đốc** | Quản trị toàn hệ thống | Dashboard, nhân viên, cấu hình, thống kê |
| **Bác sĩ** | Khám bệnh và kê đơn | Danh sách bệnh nhân, bệnh án, đơn thuốc |
| **Điều dưỡng** | Tiếp nhận và hỗ trợ | Check-in, hàng đợi, hướng dẫn |
| **Dược sĩ** | Cấp phát thuốc | Đơn thuốc, kho thuốc, báo cáo |
| **Bệnh nhân** | Đặt lịch khám | Đặt lịch, thanh toán, hồ sơ, lịch sử |
| **Khách** | Xem thông tin | Trang chủ, bác sĩ, tin tức, FAQ |

---

## 🗄 Cơ Sở Dữ Liệu

Các bảng chính trong hệ thống:

| Bảng | Mô tả |
|---|---|
| `tai_khoan` | Tài khoản người dùng |
| `nhan_vien` | Thông tin nhân viên |
| `benh_nhan` | Hồ sơ bệnh nhân |
| `khoa` | Danh sách khoa phòng |
| `lich_hen` | Lịch hẹn khám bệnh |
| `benh_an` | Bệnh án điện tử |
| `don_thuoc` | Đơn thuốc kê |
| `chi_tiet_don_thuoc` | Chi tiết từng loại thuốc trong đơn |
| `thuoc` | Danh mục thuốc |
| `nhap_kho_thuoc` | Lịch sử nhập kho thuốc |
| `xuat_kho_thuoc` | Lịch sử xuất kho thuốc |
| `ca_lam_viec` | Ca làm việc |
| `so_thu_tu` | Hàng đợi số thứ tự |
| `thanh_toan_lich_hen` | Thông tin thanh toán |
| `tin_tuc` | Bài viết & tin tức |
| `cai_dat_he_thong` | Cài đặt hệ thống |

> 📄 Xem chi tiết schema tại file [`hospital_support.sql`](./hospital_support.sql)

---

## 🤝 Nhóm Phát Triển

| Thông tin | Chi tiết |
|---|---|
| **Tên nhóm** | HealthTech Team |
| **Tên đề tài** | Hệ thống quản lý bệnh viện và hỗ trợ đặt lịch khám trực tuyến |
| **Môn học** | PRO211 - Dự án tốt nghiệp (UDPM-Spring Boot) |
| **Giảng viên hướng dẫn** | Lê Anh Tú (tula) |
| **Trường** | FPT Polytechnic |

### 👨‍💻 Thành Viên

| Mã SV | Họ và Tên | Chức Vụ | Vai trò Nghiệp vụ | Vai trò Kỹ thuật | Task Backend (CRUD) | Quản lý / Test |
|:---:|---|:---:|---|:---:|---|---|
| PS44477 | **Huỳnh Thanh Phong** ⭐ | Trưởng nhóm | Người dùng (Bệnh nhân) | Full-stack / API Master | CRUD Đăng ký, Đặt lịch, API Thanh toán (MoMo), Spring Security | Quản lý Trello, Agile, phê duyệt Git. **Product Owner & Scrum Master** |
| PS44581 | Nguyễn Minh Nhựt | Thành viên | Nhân viên kho thuốc | Backend / Tester 1 | CRUD Thuốc, Danh mục thuốc, Quản lý Nhập/Xuất kho | Viết Test Case, Test phân hệ Kho & Dược (Manual/Automation). Test Plan, Báo cáo kiểm thử |
| PS44512 | Phạm Khắc Thành Lai | Thành viên | Điều dưỡng hành chính | Backend / Tester 2 | CRUD Tin tức, CRUD Tiếp đón / Cấp số thứ tự khám | Viết Test Case, Test phân hệ Khám & User |
| PS45336 | Nguyễn Huỳnh Tỷ | Thành viên | Bác sĩ | Backend | CRUD Hồ sơ bệnh án, Kê đơn thuốc, Lịch trình khám của Bác sĩ | — |
| PS44494 | Phan Đình Thịnh | Thành viên | Giám đốc | Backend | CRUD Quản lý Nhân sự (Bác sĩ / Nhân viên), Báo cáo / Thống kê doanh thu | — |
| PS44514 | Hồ Anh Quân | Thành viên | Dược sĩ | Backend | CRUD Đơn thuốc chờ xuất, Lập hóa đơn thuốc cho bệnh nhân | — |

---

## 📄 License

Dự án được phát triển cho mục đích học thuật — Đồ án tốt nghiệp FPT Polytechnic.

---

<div align="center">
  <sub>Built with ❤️ by <b>HealthTech Team</b> · FPT Polytechnic · 2026</sub>
</div>

