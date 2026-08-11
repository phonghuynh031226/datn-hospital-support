package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.VNPayRequest;
import com.poly.hospital_support.dto.VNPayResponse;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public interface VNPayService {

     /**
      * 
      * Khởi tạo URL thanh toán VNPay cho lịch hẹn.
      * 
      */
     VNPayResponse createPayment(VNPayRequest request, HttpServletRequest servletRequest);

     /**
      * 
      * Xử lý IPN callback từ VNPay (server-to-server).
      * 
      */
     Map<String, String> handleIpnCallback(Map<String, String> params);

     /**
      * Xử lý return callback từ trình duyệt của người dùng sau thanh toán.
      */
     Map<String, Object> handleReturnCallback(Map<String, String> params);

     /**
      * Kiểm tra trạng thái giao dịch theo mã giao dịch vnp_TxnRef.
      */
     VNPayResponse checkPaymentStatus(String txnRef);

}
