package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VNPayRequest {

    /** Mã lịch hẹn cần thanh toán */
    private Integer lichHenId;

    private Integer donThuocId;
    private java.util.List<ExtraMedicine> extraMedicines;

    @Data
    public static class ExtraMedicine {
        private String name;
        private Integer qty;
    }

    /** Số tiền thanh toán (VND). Nếu null, hệ thống tự lấy từ viện phí tạm tính */
    private Long amount;

    /** Mô tả thông tin giao dịch */
    private String orderInfo;

    /** Mã ngân hàng (ví dụ: NCB, VNPAYQR, INTCARD,...) - tùy chọn */
    private String bankCode;

    /** Ngôn ngữ giao diện thanh toán ("vn" hoặc "en") */
    private String language;

    /** Tùy chọn URL callback trả về sau khi thanh toán */
    private String returnUrl;
}
