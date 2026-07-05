package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.MomoPaymentRequest;
import com.poly.hospital_support.dto.MomoPaymentResponse;
import java.util.Map;

public interface MomoPaymentService {

    /**
     * Khởi tạo giao dịch thanh toán MoMo cho lịch hẹn.
     * @return MomoPaymentResponse chứa payUrl để redirect user
     */
    MomoPaymentResponse createPayment(MomoPaymentRequest request);

    /**
     * Xử lý IPN callback từ MoMo (server-to-server notification).
     * Cập nhật trạng thái thanh toán trong database.
     */
    void handleIpnCallback(Map<String, String> params);

    /**
     * Kiểm tra trạng thái giao dịch theo orderId.
     */
    MomoPaymentResponse checkPaymentStatus(String orderId);
}
