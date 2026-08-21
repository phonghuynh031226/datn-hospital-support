# Thiết kế validation cho các form nhập liệu

## Mục tiêu

Bổ sung validation thống nhất cho tất cả form tạo, sửa hoặc gửi dữ liệu trong hệ thống bệnh viện. Người dùng phải thấy thông báo tiếng Việt ngay bên dưới trường sai trước khi gửi; backend vẫn là lớp bảo vệ cuối cùng và trả lỗi theo từng trường. Ô tìm kiếm và bộ lọc không thuộc phạm vi.

## Phạm vi

Áp dụng cho các luồng có ghi dữ liệu, gồm:

- Xác thực: đăng ký, đăng nhập, quên/đặt lại/đổi mật khẩu.
- Người dùng và nhân sự: hồ sơ bệnh nhân, hồ sơ nhân viên, tạo/sửa nhân viên, Bio bác sĩ.
- Khám chữa bệnh: đặt lịch, đăng ký trực tiếp, lịch làm việc, khám bệnh, kê đơn và hoàn thành khám.
- Quản trị: khoa, tầng, phòng, hướng dẫn, tin tức, giới thiệu, liên hệ và cấu hình hệ thống.
- Dược: danh mục thuốc, nhập lô, xuất/hủy/đổi thuốc và xác nhận cấp phát.

Không áp dụng cho ô tìm kiếm, bộ lọc, phân trang hoặc trường chỉ đọc.

## Kiến trúc

### Backend

Mỗi API ghi dữ liệu sử dụng một request DTO thay vì nhận trực tiếp entity hoặc `Map`. DTO khai báo Jakarta Bean Validation và controller dùng `@Valid`.

Một `@RestControllerAdvice` xử lý `MethodArgumentNotValidException` và trả HTTP 400 theo hợp đồng:

```json
{
  "message": "Dữ liệu không hợp lệ",
  "errors": {
    "phone": "Số điện thoại phải có 10 chữ số",
    "password": "Mật khẩu phải có từ 8 đến 72 ký tự"
  }
}
```

Lỗi nghiệp vụ không gắn trực tiếp với một trường vẫn trả `message`. Nếu một trường có nhiều lỗi, backend ưu tiên lỗi đầu tiên theo thứ tự ràng buộc hợp lý. Các request lồng nhau và danh sách sử dụng `@Valid` để lỗi có đường dẫn trường rõ ràng.

Validation định dạng không thay thế kiểm tra nghiệp vụ. Service tiếp tục kiểm tra email/số điện thoại trùng, tồn kho, lịch trùng, sức chứa ca, quyền truy cập và sự tồn tại của khóa ngoại.

### Frontend

Tạo module validation dùng chung, không thêm dependency. Module cung cấp:

- Các hàm chuẩn hóa và rule tái sử dụng cho chuỗi, email, điện thoại, mật khẩu, ngày, số lượng và giá tiền.
- Hàm lấy lỗi backend và ánh xạ `errors` vào state lỗi của form.
- Hàm hỗ trợ xóa lỗi của một trường khi người dùng sửa giá trị.

Mỗi form giữ một đối tượng `errors` có key trùng tên payload. Khi submit, form chuẩn hóa dữ liệu, chạy validation cục bộ, focus trường sai đầu tiên và chỉ gọi API nếu hợp lệ. Template đặt thông báo ngay dưới control tương ứng, thêm `aria-invalid`, `aria-describedby` và kiểu viền đỏ. Toast chỉ dùng cho lỗi toàn form, lỗi nghiệp vụ hoặc lỗi hệ thống.

Không tạo một component form tổng quát lớn; giữ giao diện hiện tại và tích hợp helper dùng chung vào từng form để hạn chế rủi ro thay đổi UI.

## Quy tắc dữ liệu dùng chung

- Chuỗi bắt buộc được `trim`; chuỗi chỉ có khoảng trắng là không hợp lệ.
- Họ tên: 2–100 ký tự, phải có chữ cái và không được chỉ gồm số/ký hiệu.
- Số điện thoại: đúng 10 chữ số, bắt đầu bằng `0`.
- Email: đúng định dạng; chỉ bắt buộc tại các nghiệp vụ đang yêu cầu email.
- Mật khẩu: 8–72 ký tự; xác nhận mật khẩu phải trùng.
- Ngày sinh: không ở tương lai.
- Ngày lịch khám/lịch làm khi tạo mới: không ở quá khứ. Khi sửa dữ liệu lịch sử, backend không áp quy tắc này nếu nghiệp vụ cho phép.
- Giá và số lượng: là số hữu hạn, không âm; số lượng nhập/xuất/cấp phát phải lớn hơn 0.
- Tiêu đề, nội dung, mô tả và địa chỉ: giới hạn độ dài theo kích thước cột hoặc giới hạn nghiệp vụ hiện có.
- Enum như vai trò, giới tính, trạng thái, ca làm và phương thức thanh toán: chỉ nhận các giá trị mà backend hỗ trợ.
- ID bác sĩ, khoa, phòng, thuốc và các quan hệ bắt buộc: không rỗng, là số dương và được service xác nhận tồn tại.
- Ảnh là tùy chọn, nhưng nếu có phải đúng loại và giới hạn dung lượng theo luồng upload hiện tại.

Quy tắc cụ thể của từng form phải phản ánh schema và nghiệp vụ đang có; không tự biến trường tùy chọn thành bắt buộc.

## Luồng xử lý lỗi

1. Người dùng submit form.
2. Frontend chuẩn hóa dữ liệu và kiểm tra cục bộ.
3. Nếu sai, hiển thị lỗi dưới trường, focus lỗi đầu tiên và không gửi API.
4. Nếu hợp lệ, frontend gửi payload.
5. Backend chạy Bean Validation rồi kiểm tra nghiệp vụ trong service.
6. Lỗi 400 có `errors` được gắn về đúng trường; lỗi chỉ có `message` hiển thị bằng toast.
7. Khi người dùng sửa trường, lỗi trường đó biến mất và được kiểm tra lại ở lần submit tiếp theo.

## Thứ tự triển khai

Triển khai theo nhóm để dễ kiểm thử và hạn chế ảnh hưởng lên worktree hiện đang có nhiều thay đổi:

1. Nền tảng backend: response lỗi chung, advice, helper/test hợp đồng lỗi.
2. Nền tảng frontend: rule dùng chung, parser lỗi API và kiểu hiển thị lỗi.
3. Xác thực và hồ sơ.
4. Nhân sự, khoa, phòng, Bio, lịch làm.
5. Đặt lịch, tiếp nhận, khám bệnh và đơn thuốc.
6. Kho dược.
7. Tin tức, hướng dẫn, giới thiệu, liên hệ và cấu hình.

Mỗi nhóm chỉ sửa file trực tiếp liên quan và giữ nguyên các thay đổi hiện có của người dùng.

## Kiểm thử

Backend:

- Unit/MVC test cho giá trị rỗng, sai định dạng, biên nhỏ nhất/lớn nhất và request hợp lệ.
- Test hợp đồng HTTP 400 bảo đảm `message` và `errors` đúng tên trường.
- Test nghiệp vụ hiện có tiếp tục chạy để phát hiện hồi quy.

Frontend:

- Kiểm tra helper validation bằng các trường hợp hợp lệ, không hợp lệ và giá trị biên.
- Build sau từng nhóm form.
- Kiểm tra thủ công các form chính: lỗi nằm dưới đúng ô, không gọi API khi sai, lỗi biến mất khi sửa và lỗi backend được ánh xạ đúng.

## Tiêu chí hoàn thành

- Mọi API tạo/sửa/gửi dữ liệu đều có DTO và validation backend phù hợp.
- Mọi form tương ứng đều kiểm tra trước khi gửi và hiển thị lỗi tiếng Việt dưới đúng trường.
- Không còn hiển thị chuỗi kỹ thuật như `Validation failed for object` cho người dùng.
- Search/filter hoạt động như cũ và không bị validation cản trở.
- Không thay đổi database và không làm mất dữ liệu.
- Backend test và frontend build đều thành công.
