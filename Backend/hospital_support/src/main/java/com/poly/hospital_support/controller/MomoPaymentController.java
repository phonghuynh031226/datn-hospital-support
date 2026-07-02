package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.MomoPaymentRequest;
import com.poly.hospital_support.dto.MomoPaymentResponse;
import com.poly.hospital_support.service.MomoPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/momo")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MomoPaymentController {

    private final MomoPaymentService momoPaymentService;

    /**
     * Tạo yêu cầu thanh toán MoMo cho lịch hẹn.
     * Frontend gọi API này → nhận payUrl → redirect user đến MoMo.
     *
     * POST /api/momo/create-payment
     * Body: { "lichHenId": 1, "amount": 100000, "orderInfo": "Phí khám - BS Nguyễn" }
     */
    @PostMapping("/create-payment")
    public ResponseEntity<?> createPayment(@RequestBody MomoPaymentRequest request) {
        try {
            MomoPaymentResponse response = momoPaymentService.createPayment(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Lỗi tạo thanh toán MoMo: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * MoMo gọi endpoint này để thông báo kết quả thanh toán (IPN - server-to-server).
     * Backend nhận IPN → cập nhật trạng thái DB → trả về 200 OK cho MoMo.
     *
     * POST /api/momo/ipn
     */
    @PostMapping("/ipn")
    public ResponseEntity<String> handleIpn(@RequestBody Map<String, String> params) {
        log.info("Nhận MoMo IPN: orderId={}, resultCode={}",
                params.get("orderId"), params.get("resultCode"));
        try {
            momoPaymentService.handleIpnCallback(params);
            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            log.error("Lỗi xử lý IPN: {}", e.getMessage());
            // Luôn trả 200 để MoMo không retry
            return ResponseEntity.ok("PROCESSED");
        }
    }

    /**
     * MoMo redirect user về URL này sau khi thanh toán xong (client-side).
     * Thường dùng để hiển thị trang "Thanh toán thành công / thất bại".
     *
     * GET /api/momo/return?orderId=...&resultCode=...
     */
    @GetMapping("/return")
    public ResponseEntity<?> handleReturn(@RequestParam Map<String, String> params) {
        String orderId = params.getOrDefault("orderId", "");
        int resultCode = Integer.parseInt(params.getOrDefault("resultCode", "-1"));
        log.info("MoMo return redirect - orderId: {}, resultCode: {}", orderId, resultCode);

        return ResponseEntity.ok(Map.of(
                "orderId", orderId,
                "resultCode", resultCode,
                "message", resultCode == 0 ? "Thanh toán thành công" : "Thanh toán thất bại hoặc bị hủy"
        ));
    }

    /**
     * Kiểm tra trạng thái giao dịch theo orderId.
     *
     * GET /api/momo/status/{orderId}
     */
    @GetMapping("/status/{orderId}")
    public ResponseEntity<?> checkStatus(@PathVariable String orderId) {
        try {
            MomoPaymentResponse response = momoPaymentService.checkPaymentStatus(orderId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
