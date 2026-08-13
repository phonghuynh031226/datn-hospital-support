package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VNPayResponse {

    /** Mã phản hồi ("00" là thành công) */
    private String code;

    /** Thông báo kết quả */
    private String message;

    /** URL chuyển hướng người dùng đến cổng thanh toán VNPay */
    private String paymentUrl;

    /** Mã tham chiếu giao dịch (vnp_TxnRef) */
    private String txnRef;
}
