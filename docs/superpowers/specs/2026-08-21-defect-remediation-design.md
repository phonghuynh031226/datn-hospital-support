# Thiết kế xử lý defect kiểm thử thủ công

## Mục tiêu

Rà soát và xử lý danh sách 58 test case hiện được ghi nhận là `Không đạt` trong `58_defect_khong_dat.xlsx`. Kết quả cuối cùng phải phản ánh đúng hành vi của dự án, không sửa mã nguồn chỉ để thỏa một kỳ vọng test case sai hoặc dữ liệu kiểm thử không tồn tại.

## Nguyên tắc phân loại

Mỗi defect được đưa vào một trong ba nhóm trước khi sửa:

1. **Lỗi mã nguồn:** hành vi thực tế trái yêu cầu nghiệp vụ hợp lệ. Defect được tái hiện, bổ sung test hồi quy rồi sửa.
2. **Lỗi dữ liệu hoặc môi trường kiểm thử:** chức năng đúng nhưng thiếu bản ghi, trạng thái hoặc tích hợp cần thiết. Không sửa logic ứng dụng; ghi rõ dữ liệu tiền điều kiện cần bổ sung.
3. **Test case sai hoặc ngoài phạm vi:** kỳ vọng không tồn tại trong mô hình dự án, hoặc yêu cầu khắt khe hơn tiêu chí người dùng đã xác nhận. Cập nhật kết quả test thay vì thêm chức năng ngoài phạm vi.

## Thứ tự xử lý

1. Nhóm mức Cao: phân quyền và IDOR, xác thực/mật khẩu/OTP, thanh toán, lịch hẹn, quy trình khám, đơn thuốc và tồn kho.
2. Nhóm mức Trung bình: nghiệp vụ quản trị, điều dưỡng, bác sĩ, dược sĩ và thủ kho không làm gián đoạn toàn hệ thống.
3. Nhóm mức Thấp: tìm kiếm, lọc, popup, nhãn, thông báo và chi tiết trình bày.

Trong từng mức, ưu tiên lỗi có thể tái hiện ổn định và ít phụ thuộc dữ liệu trước.

## Quy trình cho từng defect

1. Đọc test case gốc, kết quả thực tế và mã nguồn liên quan.
2. Tái hiện bằng test tự động hoặc một kịch bản API/UI tối thiểu.
3. Xác định nguyên nhân gốc tại đúng tầng frontend, controller, service, repository hoặc dữ liệu.
4. Nếu là lỗi mã nguồn, viết test hồi quy thất bại trước khi thay đổi production code.
5. Thực hiện thay đổi nhỏ nhất giải quyết nguyên nhân gốc.
6. Chạy test mục tiêu, test liên quan và build của frontend/backend.
7. Kiểm thử lại hành vi trên ứng dụng localhost khi phù hợp.
8. Cập nhật bảng defect: nguyên nhân chuẩn xác, trạng thái và bằng chứng kiểm thử lại.

## Phạm vi thay đổi

- Frontend Vue trong `Frontend/hospital_support`.
- Backend Spring Boot trong `Backend/hospital_support`.
- Test tự động tương ứng của hai dự án.
- File kết quả defect sau khi kiểm thử lại.

Không tự ý thay đổi dữ liệu người dùng, thông tin kết nối trong `application.properties`, file upload có sẵn hoặc bổ sung module không tồn tại trong dự án.

## Kiểm soát dữ liệu và trạng thái hiện có

Worktree hiện chứa thay đổi của người dùng tại `application.properties`, các file upload và tài liệu kiểm thử. Những nội dung này được giữ nguyên. Nếu một defect cần tạo dữ liệu, dữ liệu phải tối thiểu, có mã nhận diện kiểm thử và không ghi đè bản ghi ngoài phạm vi.

## Tiêu chí hoàn thành

Một defect chỉ được chuyển sang `Đã sửa` khi:

- nguyên nhân gốc đã được xác định;
- test hồi quy hoặc kịch bản tái hiện ban đầu thất bại và sau sửa đã thành công;
- build/test liên quan không phát sinh lỗi mới;
- hành vi thực tế khớp yêu cầu hợp lệ;
- bảng defect được cập nhật bằng bằng chứng cụ thể.

Defect phụ thuộc dữ liệu hoặc test case sai sẽ được ghi nhận đúng nhóm, không được báo `Đã sửa` như một thay đổi mã nguồn.
