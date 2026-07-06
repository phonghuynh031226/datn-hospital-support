package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MomoPaymentResponse {
    /** Mã kết quả: 0 = thành công */
    private Integer resultCode;
    /** Thông báo từ MoMo */
    private String message;
    /** URL để redirect người dùng đến trang thanh toán MoMo */
    private String payUrl;
    /** URL QR code (nếu có) */
    private String qrCodeUrl;
    /** Mã đơn hàng đã tạo */
    private String orderId;
    /** Deeplink mở app MoMo (dùng cho mobile) */
    private String deeplink;
}
