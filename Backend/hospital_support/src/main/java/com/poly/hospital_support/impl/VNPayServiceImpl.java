package com.poly.hospital_support.impl;

import com.poly.hospital_support.config.VNPayConfig;
import com.poly.hospital_support.dto.VNPayRequest;
import com.poly.hospital_support.dto.VNPayResponse;

import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.service.LichHenService;
import com.poly.hospital_support.service.VNPayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Autowired;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class VNPayServiceImpl implements VNPayService {

    private final VNPayConfig vnPayConfig;
    private final LichHenRepository lichHenRepository;
    private final ThanhToanLichHenRepository thanhToanLichHenRepository;
    private final LichHenService lichHenService;
    private final com.poly.hospital_support.repository.DonThuocRepository donThuocRepository;
    private final com.poly.hospital_support.repository.CTDonThuocRepository ctDonThuocRepository;
    private final com.poly.hospital_support.repository.ThuocRepository thuocRepository;

    @Override
    @Transactional
    public VNPayResponse createPayment(VNPayRequest request, HttpServletRequest servletRequest) {
        com.poly.hospital_support.entity.DonThuoc prescription = null;
        LichHen lichHen;
        ThanhToanLichHen thanhToan = null;
        long amount;
        String vnp_TxnRef;
        if (request.getDonThuocId() != null) {
            prescription = donThuocRepository.findByIdForUpdate(request.getDonThuocId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn thuốc"));
            if (prescription.getNgayThanhToan() != null || "DA_PHAT_THUOC".equals(prescription.getTrangThai()))
                throw new IllegalArgumentException("Đơn thuốc đã được thanh toán");
            java.math.BigDecimal total = prescriptionTotal(prescription.getId(), request.getExtraMedicines());
            amount = total.longValueExact();
            vnp_TxnRef = "DT" + prescription.getId() + "_" + System.currentTimeMillis();
            prescription.setTongTien(total);
            prescription.setMaGiaoDich(vnp_TxnRef);
            prescription.setPhuongThucThanhToan("VNPAY");
            donThuocRepository.save(prescription);
            lichHen = prescription.getBenhAn().getLichHen();
        } else {
            lichHen = lichHenRepository.findById(request.getLichHenId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lịch hẹn"));
            thanhToan = thanhToanLichHenRepository.findByLichHen_Id(request.getLichHenId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thanh toán lịch hẹn"));
            if (thanhToan.getSoTien() == null || thanhToan.getSoTien().signum() <= 0)
                throw new IllegalArgumentException("Giá khám không hợp lệ");
            amount = thanhToan.getSoTien().longValueExact();
            vnp_TxnRef = "LH" + request.getLichHenId() + "_" + System.currentTimeMillis();
            thanhToan.setMaGiaoDich(vnp_TxnRef);
            thanhToan.setNhaCungCap("VNPAY");
            thanhToanLichHenRepository.save(thanhToan);
        }

        // 5. Chuẩn bị các tham số cho VNPay API
        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", vnPayConfig.getVnpVersion());
        vnp_Params.put("vnp_Command", vnPayConfig.getVnpCommand());
        vnp_Params.put("vnp_TmnCode", vnPayConfig.getVnpTmnCode());
        vnp_Params.put("vnp_Amount", String.valueOf(Math.multiplyExact(amount, 100))); // VNPay tính bằng đồng (nhân 100)
        vnp_Params.put("vnp_CurrCode", "VND");

        if (request.getBankCode() != null && !request.getBankCode().trim().isEmpty()) {
            vnp_Params.put("vnp_BankCode", request.getBankCode().trim());
        }

        vnp_Params.put("vnp_TxnRef", vnp_TxnRef);

        String orderInfo = request.getOrderInfo() != null && !request.getOrderInfo().trim().isEmpty()
                ? request.getOrderInfo()
                : "Thanh toan lich hen kham ID: " + lichHen.getId();
        vnp_Params.put("vnp_OrderInfo", orderInfo);

        vnp_Params.put("vnp_OrderType", vnPayConfig.getVnpOrderType());

        String locale = request.getLanguage() != null && !request.getLanguage().trim().isEmpty()
                ? request.getLanguage()
                : "vn";
        vnp_Params.put("vnp_Locale", locale);

        String returnUrl = request.getReturnUrl() != null && !request.getReturnUrl().trim().isEmpty()
                ? request.getReturnUrl().trim()
                : vnPayConfig.getVnpReturnUrl();
        vnp_Params.put("vnp_ReturnUrl", returnUrl);

        String ipAddr = VNPayConfig.getIpAddress(servletRequest);
        vnp_Params.put("vnp_IpAddr", ipAddr);

        // Bổ sung thông tin hóa đơn (Billing) tự động lấy từ thông tin bệnh nhân
        if (lichHen.getBenhNhan() != null) {
            String hoTen = lichHen.getBenhNhan().getHoTen();
            if (hoTen != null && !hoTen.trim().isEmpty()) {
                hoTen = hoTen.trim();
                int idx = hoTen.lastIndexOf(' ');
                if (idx > 0) {
                    vnp_Params.put("vnp_Bill_FirstName", hoTen.substring(idx + 1));
                    vnp_Params.put("vnp_Bill_LastName", hoTen.substring(0, idx));
                } else {
                    vnp_Params.put("vnp_Bill_FirstName", hoTen);
                    vnp_Params.put("vnp_Bill_LastName", hoTen);
                }
            }
            if (lichHen.getBenhNhan().getTaiKhoan() != null) {
                if (lichHen.getBenhNhan().getTaiKhoan().getSoDienThoai() != null) {
                    vnp_Params.put("vnp_Bill_Mobile", lichHen.getBenhNhan().getTaiKhoan().getSoDienThoai());
                }
                if (lichHen.getBenhNhan().getTaiKhoan().getEmail() != null) {
                    vnp_Params.put("vnp_Bill_Email", lichHen.getBenhNhan().getTaiKhoan().getEmail());
                }
            }
        }

        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String vnp_CreateDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        cld.add(Calendar.MINUTE, 15);
        String vnp_ExpireDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        // 6. Sắp xếp tham số theo alphabet và tạo chuỗi hash & query string
        List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();

        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = vnp_Params.get(fieldName);
            if ((fieldValue != null) && (fieldValue.length() > 0)) {
                try {
                    // Build hash data
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));

                    // Build query
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII.toString()));
                    query.append('=');
                    query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                } catch (Exception e) {
                    log.error("Lỗi encode tham số VNPay: {}", e.getMessage());
                }

                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }

        String queryUrl = query.toString();
        String vnp_SecureHash = VNPayConfig.hmacSHA512(vnPayConfig.getVnpHashSecret(), hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;

        String paymentUrl = vnPayConfig.getVnpPayUrl() + "?" + queryUrl;

        // 7. Lưu lại URL thanh toán vào DB
        if (thanhToan != null) {
            thanhToan.setPayUrl(paymentUrl);
            thanhToanLichHenRepository.save(thanhToan);
        }

        log.info("Tạo yêu cầu thanh toán VNPay thành công cho lịch hẹn ID: {}, vnp_TxnRef: {}",
                request.getLichHenId(), vnp_TxnRef);

        return VNPayResponse.builder()
                .code("00")
                .message("Thành công")
                .paymentUrl(paymentUrl)
                .txnRef(vnp_TxnRef)
                .build();
    }

    @Override
    @Transactional
    public Map<String, String> handleIpnCallback(Map<String, String> params) {
        if (params.getOrDefault("vnp_TxnRef", "").startsWith("DT")) return prescriptionCallback(params);
        Map<String, String> response = new HashMap<>();

        String vnp_SecureHash = params.get("vnp_SecureHash");
        Map<String, String> fields = new HashMap<>(params);
        fields.remove("vnp_SecureHashType");
        fields.remove("vnp_SecureHash");

        // 1. Kiểm tra chữ ký HMAC SHA512
        String signValue = VNPayConfig.hashAllFields(fields, vnPayConfig.getVnpHashSecret());
        if (!signValue.equalsIgnoreCase(vnp_SecureHash)) {
            log.warn("Chữ ký IPN VNPay không hợp lệ!");
            response.put("RspCode", "97");
            response.put("Message", "Invalid Checksum");
            return response;
        }

        String vnp_TxnRef = params.get("vnp_TxnRef");
        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        String vnp_TransactionStatus = params.get("vnp_TransactionStatus");
        long vnp_Amount = 0;
        try {
            vnp_Amount = Long.parseLong(params.get("vnp_Amount")) / 100;
        } catch (Exception e) {
            log.error("Lỗi ép kiểu số tiền VNPay: {}", params.get("vnp_Amount"));
        }

        // 2. Tìm đơn hàng trong DB
        ThanhToanLichHen thanhToan = thanhToanLichHenRepository
                .findByMaGiaoDich(vnp_TxnRef)
                .orElse(null);

        if (thanhToan == null && vnp_TxnRef != null && vnp_TxnRef.contains("LH")) {
            try {
                String idStr = vnp_TxnRef.split("_")[0].replace("LH", "");
                Integer lichHenId = Integer.parseInt(idStr);
                thanhToan = thanhToanLichHenRepository.findByLichHen_Id(lichHenId).orElse(null);
            } catch (Exception e) {
                log.warn("Không thể parse lichHenId từ vnp_TxnRef: {}", vnp_TxnRef);
            }
        }

        if (thanhToan == null) {
            log.warn("Không tìm thấy giao dịch thanh toán với maGiaoDich: {}", vnp_TxnRef);
            response.put("RspCode", "01");
            response.put("Message", "Order not Found");
            return response;
        }

        // 3. Kiểm tra số tiền
        if (thanhToan.getSoTien() != null && thanhToan.getSoTien().longValue() != vnp_Amount) {
            log.warn("Số tiền thanh toán VNPay không trùng khớp! DB: {}, VNPay: {}",
                    thanhToan.getSoTien(), vnp_Amount);
        }

        // 4. Kiểm tra trạng thái đơn hàng trước đó
        if (thanhToan.getSoTien() != null && thanhToan.getSoTien().longValue() != vnp_Amount) {
            response.put("RspCode", "04");
            response.put("Message", "Invalid Amount");
            return response;
        }

        if ("DA_THANH_TOAN".equals(thanhToan.getTrangThai())) {
            log.info("Đơn hàng đã được thanh toán trước đó với maGiaoDich: {}", vnp_TxnRef);
            // Callback có thể được gửi lại sau một lần cấp STT lỗi. confirmPayment là idempotent.
            lichHenService.confirmPayment(thanhToan.getLichHen().getId());
            response.put("RspCode", "02");
            response.put("Message", "Order already confirmed");
            return response;
        }

        // 5. Cập nhật trạng thái
        if ("00".equals(vnp_ResponseCode) && ("00".equals(vnp_TransactionStatus) || vnp_TransactionStatus == null)) {
            thanhToan.setTrangThai("DA_THANH_TOAN");
            thanhToan.setMaGiaoDich(vnp_TxnRef);
            thanhToanLichHenRepository.save(thanhToan);

            LichHen lh = thanhToan.getLichHen();
            if (lh != null) {
                lh.setTrangThai("DA_XAC_NHAN");
                lichHenRepository.save(lh);
            }

            // Không nuốt lỗi: transaction phải rollback nếu không cấp được STT.
            lichHenService.confirmPayment(thanhToan.getLichHen().getId());

            log.info("Thanh toán thành công qua VNPay cho lịch hẹn ID: {}", thanhToan.getLichHen().getId());
        } else {
            thanhToan.setTrangThai("THAT_BAI");
            thanhToanLichHenRepository.save(thanhToan);
            cancelPendingAppointment(thanhToan);
            log.info("Thanh toán thất bại qua VNPay với vnp_ResponseCode: {}", vnp_ResponseCode);
        }

        response.put("RspCode", "00");
        response.put("Message", "Confirm Success");
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> handleReturnCallback(Map<String, String> params) {
        if (params.getOrDefault("vnp_TxnRef", "").startsWith("DT")) {
            Map<String, String> callback = prescriptionCallback(params);
            boolean success = ("00".equals(callback.get("RspCode")) || "02".equals(callback.get("RspCode")))
                    && "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
            return Map.of("success", success, "message", callback.get("Message"));
        }
        Map<String, Object> result = new HashMap<>();

        String vnp_SecureHash = params.get("vnp_SecureHash");
        Map<String, String> fields = new HashMap<>(params);
        fields.remove("vnp_SecureHashType");
        fields.remove("vnp_SecureHash");

        String signValue = VNPayConfig.hashAllFields(fields, vnPayConfig.getVnpHashSecret());
        boolean isValidChecksum = signValue.equalsIgnoreCase(vnp_SecureHash);

        String vnp_TxnRef = params.get("vnp_TxnRef");
        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        String vnp_TransactionNo = params.get("vnp_TransactionNo");

        result.put("isValidChecksum", isValidChecksum);
        result.put("txnRef", vnp_TxnRef);
        result.put("transactionNo", vnp_TransactionNo);
        result.put("responseCode", vnp_ResponseCode);

        log.info("VNPay return callback - txnRef: {}, responseCode: {}, isValidChecksum: {}",
                vnp_TxnRef, vnp_ResponseCode, isValidChecksum);

        if (isValidChecksum && "00".equals(vnp_ResponseCode)) {
            if (isValidChecksum && vnp_TxnRef != null) {
                ThanhToanLichHen tt = thanhToanLichHenRepository.findByMaGiaoDich(vnp_TxnRef).orElse(null);

                if (tt == null && vnp_TxnRef.contains("LH")) {
                    try {
                        String idStr = vnp_TxnRef.split("_")[0].replace("LH", "");
                        Integer lichHenId = Integer.parseInt(idStr);
                        tt = thanhToanLichHenRepository.findByLichHen_Id(lichHenId).orElse(null);
                    } catch (Exception e) {
                        log.warn("Không thể parse lichHenId từ vnp_TxnRef: {}", vnp_TxnRef);
                    }
                }

                if (tt != null) {
                    tt.setTrangThai("DA_THANH_TOAN");
                    tt.setMaGiaoDich(vnp_TxnRef);
                    thanhToanLichHenRepository.save(tt);

                    LichHen lh = tt.getLichHen();
                    if (lh != null) {
                        lh.setTrangThai("DA_XAC_NHAN");
                        lichHenRepository.save(lh);
                    }

                    lichHenService.confirmPayment(tt.getLichHen().getId());
                    log.info("Cập nhật thành công DA_THANH_TOAN và DA_XAC_NHAN cho lịch hẹn ID: {}",
                            tt.getLichHen().getId());
                } else {
                    log.warn("Không tìm thấy ThanhToanLichHen ứng với vnp_TxnRef: {}", vnp_TxnRef);
                }
            }
            result.put("success", true);
            result.put("message", "Thanh toán thành công qua VNPay");
        } else {
            result.put("success", false);
            result.put("message", "Thanh toán thất bại hoặc bị hủy bỏ");
            if (vnp_TxnRef != null) {
                ThanhToanLichHen tt = thanhToanLichHenRepository.findByMaGiaoDich(vnp_TxnRef).orElse(null);
                if (tt == null && vnp_TxnRef.contains("LH")) {
                    try {
                        String idStr = vnp_TxnRef.split("_")[0].replace("LH", "");
                        Integer lichHenId = Integer.parseInt(idStr);
                        tt = thanhToanLichHenRepository.findByLichHen_Id(lichHenId).orElse(null);
                    } catch (Exception e) {
                        // ignore
                    }
                }
                if (tt != null) {
                    tt.setTrangThai("THAT_BAI");
                    thanhToanLichHenRepository.save(tt);
                    cancelPendingAppointment(tt);
                }
            }
        }

        return result;

    }

    public java.math.BigDecimal prescriptionTotal(Integer id, java.util.List<VNPayRequest.ExtraMedicine> extras) {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (var detail : ctDonThuocRepository.findByDonThuocId(id))
            total = total.add(medicineCost(detail.getMedicine(), detail.getSoLuong()));
        if (extras != null) for (var extra : extras) {
            var medicine = thuocRepository.findFirstByTenThuoc(extra.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thuốc mua thêm"));
            total = total.add(medicineCost(medicine, extra.getQty()));
        }
        if (total.signum() <= 0) throw new IllegalArgumentException("Tổng tiền đơn thuốc phải lớn hơn 0");
        return total;
    }

    private java.math.BigDecimal medicineCost(com.poly.hospital_support.entity.Thuoc medicine, Integer quantity) {
        if (medicine == null || medicine.getDonGia() == null || medicine.getDonGia().signum() <= 0
                || quantity == null || quantity <= 0) throw new IllegalArgumentException("Giá hoặc số lượng thuốc không hợp lệ");
        return medicine.getDonGia().multiply(java.math.BigDecimal.valueOf(quantity));
    }

    private Map<String, String> prescriptionCallback(Map<String, String> params) {
        Map<String, String> fields = new HashMap<>(params);
        fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");
        if (!VNPayConfig.hashAllFields(fields, vnPayConfig.getVnpHashSecret()).equalsIgnoreCase(params.get("vnp_SecureHash")))
            return Map.of("RspCode", "97", "Message", "Invalid Checksum");
        String ref = params.get("vnp_TxnRef");
        Integer id;
        try { id = Integer.valueOf(ref.substring(2).split("_")[0]); }
        catch (RuntimeException ex) { return Map.of("RspCode", "01", "Message", "Order not Found"); }
        var order = donThuocRepository.findByIdForUpdate(id).orElse(null);
        if (order == null || !ref.equals(order.getMaGiaoDich())) return Map.of("RspCode", "01", "Message", "Order not Found");
        try {
            if (order.getTongTien().multiply(java.math.BigDecimal.valueOf(100))
                    .compareTo(new java.math.BigDecimal(params.get("vnp_Amount"))) != 0)
                return Map.of("RspCode", "04", "Message", "Invalid Amount");
        } catch (RuntimeException ex) { return Map.of("RspCode", "04", "Message", "Invalid Amount"); }
        if (order.getNgayThanhToan() != null) return Map.of("RspCode", "02", "Message", "Order already confirmed");
        if ("00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"))) {
            order.setNgayThanhToan(java.time.LocalDateTime.now());
            donThuocRepository.save(order);
        }
        return Map.of("RspCode", "00", "Message", "Confirm Success");
    }

    private void cancelPendingAppointment(ThanhToanLichHen payment) {
        LichHen appointment = payment.getLichHen();
        if (appointment != null && "CHO_XAC_NHAN".equals(appointment.getTrangThai())) {
            appointment.setTrangThai("DA_HUY");
            lichHenRepository.save(appointment);
        }
    }

    @Override
    public VNPayResponse checkPaymentStatus(String txnRef) {
        ThanhToanLichHen thanhToan = thanhToanLichHenRepository
                .findByMaGiaoDich(txnRef)
                .orElse(null);

        if (thanhToan == null) {
            return VNPayResponse.builder()
                    .code("01")
                    .message("Không tìm thấy lịch hẹn thanh toán")
                    .build();
        }

        return VNPayResponse.builder()
                .code("DA_THANH_TOAN".equals(thanhToan.getTrangThai()) ? "00" : "99")
                .message(thanhToan.getTrangThai())
                .paymentUrl(thanhToan.getPayUrl())
                .txnRef(thanhToan.getMaGiaoDich())
                .build();
    }
}
