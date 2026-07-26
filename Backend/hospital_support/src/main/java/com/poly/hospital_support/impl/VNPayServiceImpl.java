package com.poly.hospital_support.impl;

import com.poly.hospital_support.config.VNPayConfig;
import com.poly.hospital_support.dto.VNPayRequest;
import com.poly.hospital_support.dto.VNPayResponse;
import com.poly.hospital_support.service.VNPayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class VNPayServiceImpl implements VNPayService {

    @Autowired
    private VNPayConfig VNPayConfig; // Khớp chính xác với tên file VNPayConfig của bạn

    @Override
    public VNPayResponse createPayment(VNPayRequest request, HttpServletRequest servletRequest) {
        try {
            long amount = request.getAmount() * 100L; // VNPAY tính theo đơn vị VND * 100
            String bankCode = request.getBankCode();

            Map<String, String> vnp_Params = new HashMap<>();
            vnp_Params.put("vnp_Version", VNPayConfig.getVnpVersion());
            vnp_Params.put("vnp_Command", VNPayConfig.getVnpCommand());
            vnp_Params.put("vnp_TmnCode", VNPayConfig.getVnpTmnCode());
            vnp_Params.put("vnp_Amount", String.valueOf(amount));
            vnp_Params.put("vnp_CurrCode", "VND");

            if (bankCode != null && !bankCode.isEmpty()) {
                vnp_Params.put("vnp_BankCode", bankCode);
            }

            String txnRef = com.poly.hospital_support.config.VNPayConfig.getRandomNumber(8);
            vnp_Params.put("vnp_TxnRef", txnRef);
            vnp_Params.put("vnp_OrderInfo", request.getOrderInfo() != null ? request.getOrderInfo() : "Thanh toan don hang VNPAY");
            vnp_Params.put("vnp_OrderType", VNPayConfig.getVnpOrderType());

            // 🌟 Tùy chỉnh ReturnUrl riêng cho quầy Dược sĩ
            if (request.getOrderType() != null && request.getOrderType().equals("duoc-si")) {
                vnp_Params.put("vnp_ReturnUrl", "http://localhost:5173/duoc-si/vnpay-callback");
            } else {
                vnp_Params.put("vnp_ReturnUrl", VNPayConfig.getVnpReturnUrl());
            }

            vnp_Params.put("vnp_Locale", "vn");

            String ipAddress = com.poly.hospital_support.config.VNPayConfig.getIpAddress(servletRequest);
            vnp_Params.put("vnp_IpAddr", ipAddress);

            Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
            SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
            String vnp_CreateDate = formatter.format(cld.getTime());
            vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

            cld.add(Calendar.MINUTE, 15);
            String vnp_ExpireDate = formatter.format(cld.getTime());
            vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

            // Build dữ liệu để tạo chữ ký Hash
            List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
            Collections.sort(fieldNames);
            StringBuilder hashData = new StringBuilder();
            StringBuilder query = new StringBuilder();
            Iterator<String> itr = fieldNames.iterator();

            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = vnp_Params.get(fieldName);
                if ((fieldValue != null) && (!fieldValue.isEmpty())) {
                    // Build hash data
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII)); // Bỏ .toString()

                    // Build query
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII)); // Bỏ .toString()
                    query.append('=');
                    query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII)); // Bỏ .toString()

                    if (itr.hasNext()) {
                        query.append('&');
                        hashData.append('&');
                    }
                }
            }

            String queryUrl = query.toString();
            String vnp_SecureHash = com.poly.hospital_support.config.VNPayConfig.hmacSHA512(VNPayConfig.getVnpHashSecret(), hashData.toString());
            queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;
            String paymentUrl = VNPayConfig.getVnpPayUrl() + "?" + queryUrl;

            return VNPayResponse.builder()
                    .code("00")
                    .message("success")
                    .paymentUrl(paymentUrl) // ✅ Sửa lại đúng tên trường paymentUrl trong VNPayResponse của bạn
                    .txnRef(txnRef)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Lỗi khi tạo URL thanh toán VNPAY: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, String> handleIpnCallback(Map<String, String> params) {
        // Giữ nguyên các phương thức khác của bạn nếu có sẵn
        return null;
    }

    @Override
    public Map<String, Object> handleReturnCallback(Map<String, String> params) {
        return null;
    }

    @Override
    public VNPayResponse checkPaymentStatus(String txnRef) {
        return null;
    }
}