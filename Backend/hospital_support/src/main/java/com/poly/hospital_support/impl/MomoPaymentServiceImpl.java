package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.MomoPaymentRequest;
import com.poly.hospital_support.dto.MomoPaymentResponse;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.service.MomoPaymentService;
import com.poly.hospital_support.service.LichHenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MomoPaymentServiceImpl implements MomoPaymentService {

    private final LichHenRepository lichHenRepository;
    private final ThanhToanLichHenRepository thanhToanLichHenRepository;
    private final LichHenService lichHenService;
    private final RestTemplate restTemplate = new RestTemplate();

    // ===================== MoMo Config =====================
    @Value("${momo.partner-code}")
    private String partnerCode;

    @Value("${momo.access-key}")
    private String accessKey;

    @Value("${momo.secret-key}")
    private String secretKey;

    @Value("${momo.redirect-url}")
    private String redirectUrl;

    @Value("${momo.ipn-url}")
    private String ipnUrl;

    @Value("${momo.api-create-url}")
    private String apiCreateUrl;

    @Value("${momo.api-query-url}")
    private String apiQueryUrl;

    private static final String REQUEST_TYPE = "captureWallet";

    // ===================== Tạo thanh toán =====================
    @Override
    @Transactional
    public MomoPaymentResponse createPayment(MomoPaymentRequest request) {
        // 1. Lấy thông tin lịch hẹn
        LichHen lichHen = lichHenRepository.findById(request.getLichHenId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn ID: " + request.getLichHenId()));

        // 2. Tạo orderId duy nhất từ lichHenId + timestamp
        String requestId = partnerCode + "_LH" + request.getLichHenId() + "_" + new Date().getTime();
        String orderId = requestId;

        // 3. Tạo hoặc cập nhật bản ghi ThanhToanLichHen
        ThanhToanLichHen thanhToan = thanhToanLichHenRepository
                .findByLichHen_Id(request.getLichHenId())
                .orElse(ThanhToanLichHen.builder()
                        .lichHen(lichHen)
                        .phuongThuc("ONLINE")
                        .trangThai("CHO_THANH_TOAN")
                        .build());

        thanhToan.setSoTien(BigDecimal.valueOf(request.getAmount()));
        thanhToan.setMomoOrderId(orderId);
        thanhToanLichHenRepository.save(thanhToan);

        // 4. Tạo chữ ký HMAC SHA256
        String orderInfo = request.getOrderInfo() != null ? request.getOrderInfo() : "Thanh toan lich kham - " + lichHen.getId();
        String extraData = "";
        String rawSignature = String.format(
                "accessKey=%s&amount=%s&extraData=%s&ipnUrl=%s&orderId=%s&orderInfo=%s&partnerCode=%s&redirectUrl=%s&requestId=%s&requestType=%s",
                accessKey, request.getAmount(), extraData, ipnUrl, orderId, orderInfo,
                partnerCode, redirectUrl, requestId, REQUEST_TYPE);

        String signature;
        try {
            signature = signHmacSHA256(rawSignature, secretKey);
        } catch (Exception e) {
            log.error("Lỗi tạo chữ ký MoMo: {}", e.getMessage());
            throw new RuntimeException("Không thể tạo chữ ký thanh toán");
        }

        // 5. Gửi request đến MoMo API sử dụng RestTemplate
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("partnerCode", partnerCode);
        requestBody.put("accessKey", accessKey);
        requestBody.put("requestId", requestId);
        requestBody.put("amount", request.getAmount());
        requestBody.put("orderId", orderId);
        requestBody.put("orderInfo", orderInfo);
        requestBody.put("redirectUrl", redirectUrl);
        requestBody.put("ipnUrl", ipnUrl);
        requestBody.put("extraData", extraData);
        requestBody.put("requestType", REQUEST_TYPE);
        requestBody.put("signature", signature);
        requestBody.put("lang", "vi");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            Map<String, Object> responseMap = restTemplate.postForObject(apiCreateUrl, entity, Map.class);
            log.info("MoMo tạo thanh toán phản hồi: {}", responseMap);

            if (responseMap == null) {
                throw new RuntimeException("Không nhận được phản hồi từ MoMo");
            }

            Integer resultCode = (Integer) responseMap.get("resultCode");
            String message = (String) responseMap.get("message");
            String payUrl = (String) responseMap.get("payUrl");
            String qrCodeUrl = (String) responseMap.get("qrCodeUrl");
            String deeplink = (String) responseMap.get("deeplink");

            // Lưu payUrl vào DB nếu thành công (resultCode = 0)
            if (resultCode != null && resultCode == 0) {
                thanhToan.setMomoPayUrl(payUrl);
                thanhToanLichHenRepository.save(thanhToan);
            }

            return MomoPaymentResponse.builder()
                    .resultCode(resultCode)
                    .message(message)
                    .payUrl(payUrl)
                    .qrCodeUrl(qrCodeUrl)
                    .orderId(orderId)
                    .deeplink(deeplink)
                    .build();

        } catch (Exception e) {
            log.error("Lỗi kết nối MoMo API: {}", e.getMessage());
            throw new RuntimeException("Không thể kết nối đến cổng thanh toán MoMo: " + e.getMessage());
        }
    }

    // ===================== Xử lý IPN callback từ MoMo =====================
    @Override
    @Transactional
    public void handleIpnCallback(Map<String, String> params) {
        String orderId = params.get("orderId");
        String resultCodeStr = String.valueOf(params.get("resultCode"));
        int resultCode = -1;
        try {
            resultCode = Integer.parseInt(resultCodeStr);
        } catch (NumberFormatException e) {
            log.error("resultCode không phải số: {}", resultCodeStr);
        }

        log.info("Nhận MoMo IPN callback - orderId: {}, resultCode: {}", orderId, resultCode);

        // 1. Xác thực chữ ký IPN
        if (!verifyIpnSignature(params)) {
            log.warn("Chữ ký IPN không hợp lệ - orderId: {}", orderId);
            return;
        }

        // 2. Tìm bản ghi thanh toán theo orderId
        ThanhToanLichHen thanhToan = thanhToanLichHenRepository
                .findByMomoOrderId(orderId)
                .orElse(null);

        if (thanhToan == null) {
            log.warn("Không tìm thấy bản ghi thanh toán với momoOrderId: {}", orderId);
            return;
        }

        // 3. Cập nhật trạng thái
        if (resultCode == 0) {
            // Thanh toán thành công
            thanhToan.setTrangThai("DA_THANH_TOAN");
            thanhToanLichHenRepository.save(thanhToan);
            
            // Cập nhật trạng thái lịch hẹn và cấp số thứ tự khám
            try {
                lichHenService.confirmPayment(thanhToan.getLichHen().getId());
            } catch (Exception e) {
                log.error("Lỗi khi cấp số thứ tự tự động sau thanh toán MoMo: {}", e.getMessage());
            }
            
            log.info("Thanh toán thành công - lichHenId: {}", thanhToan.getLichHen().getId());
        } else {
            // Thanh toán thất bại hoặc bị hủy
            thanhToan.setTrangThai("THAT_BAI");
            thanhToanLichHenRepository.save(thanhToan);
            log.info("Thanh toán thất bại/hủy - resultCode: {}, lichHenId: {}", 
                    resultCode, thanhToan.getLichHen().getId());
        }
    }

    // ===================== Kiểm tra trạng thái giao dịch =====================
    @Override
    public MomoPaymentResponse checkPaymentStatus(String orderId) {
        String requestId = partnerCode + new Date().getTime();
        String rawSignature = String.format(
                "accessKey=%s&orderId=%s&partnerCode=%s&requestId=%s",
                accessKey, orderId, partnerCode, requestId);

        String signature;
        try {
            signature = signHmacSHA256(rawSignature, secretKey);
        } catch (Exception e) {
            throw new RuntimeException("Không thể tạo chữ ký");
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("partnerCode", partnerCode);
        requestBody.put("accessKey", accessKey);
        requestBody.put("requestId", requestId);
        requestBody.put("orderId", orderId);
        requestBody.put("signature", signature);
        requestBody.put("lang", "vi");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            Map<String, Object> responseMap = restTemplate.postForObject(apiQueryUrl, entity, Map.class);
            if (responseMap == null) {
                throw new RuntimeException("Không có phản hồi từ MoMo");
            }

            Integer resultCode = (Integer) responseMap.get("resultCode");
            String message = (String) responseMap.get("message");

            return MomoPaymentResponse.builder()
                    .resultCode(resultCode)
                    .message(message)
                    .orderId(orderId)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Không thể kiểm tra trạng thái giao dịch: " + e.getMessage());
        }
    }

    // ===================== Xác thực chữ ký IPN =====================
    private boolean verifyIpnSignature(Map<String, String> params) {
        try {
            String receivedSignature = params.getOrDefault("signature", "");
            String rawSignature = String.format(
                    "accessKey=%s&amount=%s&extraData=%s&message=%s&orderId=%s&orderInfo=%s" +
                    "&orderType=%s&partnerCode=%s&payType=%s&requestId=%s&responseTime=%s&resultCode=%s&transId=%s",
                    params.getOrDefault("accessKey", ""),
                    params.getOrDefault("amount", ""),
                    params.getOrDefault("extraData", ""),
                    params.getOrDefault("message", ""),
                    params.getOrDefault("orderId", ""),
                    params.getOrDefault("orderInfo", ""),
                    params.getOrDefault("orderType", ""),
                    params.getOrDefault("partnerCode", ""),
                    params.getOrDefault("payType", ""),
                    params.getOrDefault("requestId", ""),
                    params.getOrDefault("responseTime", ""),
                    params.getOrDefault("resultCode", ""),
                    params.getOrDefault("transId", ""));

            String computedSignature = signHmacSHA256(rawSignature, secretKey);
            return computedSignature.equals(receivedSignature);
        } catch (Exception e) {
            log.error("Lỗi xác thực chữ ký IPN: {}", e.getMessage());
            return false;
        }
    }

    // ===================== HMAC SHA256 =====================
    private String signHmacSHA256(String data, String key) throws Exception {
        Mac hmacSHA256 = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        hmacSHA256.init(secretKeySpec);
        byte[] hash = hmacSHA256.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
