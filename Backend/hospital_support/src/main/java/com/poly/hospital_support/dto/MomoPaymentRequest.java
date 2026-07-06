package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MomoPaymentRequest {
    /** ID lịch hẹn cần thanh toán */
    private Integer lichHenId;
    /** Số tiền (VND) - Tối thiểu 1000, tối đa 50,000,000 */
    private Long amount;
    /** Mô tả đơn hàng (ví dụ: "Phí khám - BS Nguyễn Văn A") */
    private String orderInfo;
}
