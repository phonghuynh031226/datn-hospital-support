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

Chưa kiểm kê.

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
