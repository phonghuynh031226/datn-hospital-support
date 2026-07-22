package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.VNPayRequest;
import com.poly.hospital_support.dto.VNPayResponse;
import com.poly.hospital_support.service.VNPayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/vnpay")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class VNPayController {

    private final VNPayService vnPayService;

    /**
     * Tạo yêu cầu thanh toán VNPay cho lịch hẹn.
     * POST /api/vnpay/create-payment
     */
    @PostMapping("/create-payment")
    public ResponseEntity<?> createPayment(@RequestBody VNPayRequest request, HttpServletRequest servletRequest) {
        try {
            VNPayResponse response = vnPayService.createPayment(request, servletRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Lỗi khởi tạo thanh toán VNPay: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "code", "99",
                    "message", "Lỗi tạo thanh toán VNPay: " + e.getMessage()
            ));
        }
    }

    /**
     * VNPay gọi IPN (Instant Payment Notification) callback để cập nhật kết quả thanh toán (server-to-server).
     * GET /api/vnpay/ipn
     */
    @GetMapping("/ipn")
    public ResponseEntity<?> handleIpnGet(@RequestParam Map<String, String> params) {
        log.info("Nhận VNPay IPN callback (GET): {}", params);
        Map<String, String> result = vnPayService.handleIpnCallback(params);
        return ResponseEntity.ok(result);
    }

    /**
     * POST /api/vnpay/ipn
     */
    @PostMapping("/ipn")
    public ResponseEntity<?> handleIpnPost(@RequestParam Map<String, String> params) {
        log.info("Nhận VNPay IPN callback (POST): {}", params);
        Map<String, String> result = vnPayService.handleIpnCallback(params);
        return ResponseEntity.ok(result);
    }

    /**
     * VNPay redirect trình duyệt của người dùng về URL này sau khi thanh toán xong.
     * GET /api/vnpay/return
     */
    @GetMapping("/return")
    public ResponseEntity<?> handleReturn(@RequestParam Map<String, String> params) {
        log.info("Nhận VNPay return redirect: {}", params);
        Map<String, Object> result = vnPayService.handleReturnCallback(params);
        return ResponseEntity.ok(result);
    }

    /**
     * Kiểm tra trạng thái thanh toán của đơn hàng theo vnp_TxnRef.
     * GET /api/vnpay/status/{txnRef}
     */
    @GetMapping("/status/{txnRef}")
    public ResponseEntity<?> checkPaymentStatus(@PathVariable String txnRef) {
        VNPayResponse response = vnPayService.checkPaymentStatus(txnRef);
        return ResponseEntity.ok(response);
    }
}
