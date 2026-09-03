# Thiết kế rà soát và làm gọn chức năng của Phong

## Mục tiêu

Rà soát và làm gọn code thuộc các chức năng do Huỳnh Thanh Phong phụ trách trên nhánh `feature/phong-patient-payment`, đồng thời giữ nguyên hành vi hiện tại và không ảnh hưởng phần việc của thành viên khác.

Code sau khi chỉnh sửa phải dễ đọc, dễ giải thích với sinh viên FPT Polytechnic đã học Java/Spring Boot. Dự án tiếp tục dùng phiên bản Java và Spring Boot hiện có; không hạ phiên bản Java.

## Phạm vi chức năng

- Trang chủ.
- Trang giới thiệu bệnh viện, gồm các tab giới thiệu, sơ đồ, bác sĩ và khoa.
- Danh sách và chi tiết tin tức.
- Trang liên hệ và gửi liên hệ.
- Trang hướng dẫn.
- Đăng nhập và đăng ký.
- Quên mật khẩu và đặt lại mật khẩu.
- Đặt lịch khám.
- Hồ sơ bệnh nhân, đổi mật khẩu, lịch sử đặt lịch, bệnh án và đơn thuốc.
- Tra cứu, thu phí tiếp đón và hỗ trợ đăng ký khám tại chỗ.
- Hàng đợi khám của từng phòng.
- Hồ sơ điều dưỡng và đổi mật khẩu.

Các module bác sĩ, dược sĩ, kho thuốc và giám đốc nằm ngoài phạm vi. API dùng chung với các module đó phải được giữ tương thích.

## Vùng VNPAY chỉ đọc

Các file cấu hình, controller, service, implementation và DTO dành riêng cho VNPAY chỉ được đọc để hiểu quan hệ phụ thuộc. Không sửa hoặc xóa các file này và không xóa các endpoint tạo thanh toán, IPN, return hoặc status.

Phần đặt lịch và trang kết quả thanh toán có thể được làm gọn nhưng phải giữ nguyên hợp đồng với API VNPAY. Nếu phát hiện vấn đề trong vùng VNPAY, chỉ ghi vào báo cáo để Phong quyết định sau.

## Phương pháp xác định code thừa

Mỗi chức năng được truy vết theo chuỗi:

`Trang Vue -> endpoint -> controller method -> service method -> repository/DTO`

Một file, method, endpoint, biến hoặc nhánh xử lý chỉ được đề nghị xóa khi không có tham chiếu từ frontend, backend, test hoặc cấu hình Spring. Trước khi kết luận còn phải kiểm tra callback bên ngoài, annotation của Spring, lịch chạy tự động và quan hệ dùng chung với module ngoài phạm vi.

API quản trị dữ liệu công khai vẫn được giữ nếu màn hình của thành viên khác sử dụng. API callback như VNPAY IPN không được xem là thừa chỉ vì frontend không gọi trực tiếp.

## Quy tắc phê duyệt xóa

Không xóa code tự động. Trước mỗi nhóm code có cùng nguyên nhân cần xóa, Codex phải cung cấp:

1. File và thành phần dự kiến xóa.
2. Bằng chứng cho thấy thành phần không còn được dùng.
3. Ảnh hưởng và mức rủi ro dự kiến.
4. Câu hỏi xin Phong đồng ý.

Chỉ thực hiện xóa sau khi Phong đồng ý rõ ràng. Nếu Phong chưa đồng ý, thành phần được ghi vào danh sách nghi ngờ thừa và giữ nguyên.

## Nguyên tắc đơn giản hóa

- Giữ cấu trúc quen thuộc `Controller -> Service -> Repository`.
- Giữ nguyên URL, HTTP method, mã trạng thái và cấu trúc dữ liệu mà frontend hoặc module khác đang sử dụng.
- Ưu tiên tên biến và method tiếng Việt không dấu hoặc tiếng Anh nhất quán với code hiện tại.
- Dùng câu lệnh điều kiện rõ ràng; không thêm pattern hoặc abstraction khi chưa cần.
- Chỉ tách method dài khi việc tách giúp thể hiện một bước nghiệp vụ có tên rõ ràng.
- Không refactor ngoài phạm vi chỉ vì code đó có thể đẹp hơn.
- Bảo toàn mọi thay đổi chưa commit hiện có.

## Các đợt rà soát

### 1. Trang công khai

Rà trang chủ, giới thiệu, sơ đồ, bác sĩ, khoa, tin tức, liên hệ và hướng dẫn. Tìm component trùng, import/biến/hàm không dùng, lời gọi API lặp và endpoint đọc không còn người dùng.

### 2. Xác thực và hồ sơ

Rà đăng nhập, đăng ký, quên/đặt lại mật khẩu, cập nhật hồ sơ và đổi mật khẩu. Làm gọn nhánh xử lý trùng nhưng giữ hợp đồng lỗi mà frontend đang hiển thị.

### 3. Bệnh nhân và đặt lịch

Rà đặt lịch, lịch sử, bệnh án và đơn thuốc. Giữ đúng dữ liệu giao diện cần và giữ nguyên quan hệ với VNPAY.

### 4. Tiếp đón và điều dưỡng

Rà tra cứu, thu phí, đăng ký tại chỗ, hàng đợi theo phòng và hồ sơ điều dưỡng. `DieuDuongServiceImpl` được ưu tiên đánh giá vì có kích thước lớn, nhưng không chia nhỏ máy móc.

## Kiểm thử và tiêu chí hoàn thành

- Ghi nhận trạng thái test/build ban đầu trước khi sửa.
- Với thay đổi hành vi hoặc refactor nghiệp vụ, viết test thất bại đúng nguyên nhân trước khi sửa code.
- Sau mỗi nhóm thay đổi, chạy test backend liên quan và test/build frontend liên quan.
- Cuối cùng chạy toàn bộ bộ test khả dụng và build frontend.
- Không tuyên bố thành công nếu lỗi kiểm thử mới xuất hiện so với trạng thái ban đầu.

Báo cáo cuối cùng phân loại rõ:

- Code đã xóa sau khi được Phong phê duyệt.
- Code đã đơn giản hóa mà không đổi API.
- Code nghi ngờ thừa nhưng được giữ vì thiếu bằng chứng hoặc chưa được duyệt.
- Code nằm ngoài phạm vi nên không chỉnh sửa.

