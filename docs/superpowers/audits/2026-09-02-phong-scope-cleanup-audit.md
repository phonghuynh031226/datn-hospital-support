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

Chưa kiểm kê.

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

Chưa có đề xuất xóa ở bước baseline.

