package com.poly.hospital_support.impl;

import com.poly.hospital_support.config.VNPayConfig;
import com.poly.hospital_support.dto.VNPayRequest;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.service.LichHenService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class VNPayServiceImplTest {

    @Mock private VNPayConfig vnPayConfig;
    @Mock private LichHenRepository lichHenRepository;
    @Mock private ThanhToanLichHenRepository thanhToanLichHenRepository;
    @Mock private LichHenService lichHenService;
    @Mock private HttpServletRequest servletRequest;

    @InjectMocks
    private VNPayServiceImpl service;

    @Test
    void createPaymentUsesServerStoredDepartmentFeeInsteadOfClientAmount() {
        LichHen appointment = LichHen.builder().id(15).build();
        ThanhToanLichHen payment = ThanhToanLichHen.builder()
                .lichHen(appointment)
                .soTien(new BigDecimal("350000.00"))
                .phuongThuc("ONLINE")
                .trangThai("CHO_THANH_TOAN")
                .build();
        VNPayRequest request = new VNPayRequest();
        request.setLichHenId(15);
        request.setAmount(200000L);

        when(lichHenRepository.findById(15)).thenReturn(Optional.of(appointment));
        when(thanhToanLichHenRepository.findByLichHen_Id(15)).thenReturn(Optional.of(payment));
        when(thanhToanLichHenRepository.save(any(ThanhToanLichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(vnPayConfig.getVnpVersion()).thenReturn("2.1.0");
        when(vnPayConfig.getVnpCommand()).thenReturn("pay");
        when(vnPayConfig.getVnpTmnCode()).thenReturn("TEST");
        when(vnPayConfig.getVnpOrderType()).thenReturn("other");
        when(vnPayConfig.getVnpReturnUrl()).thenReturn("http://localhost/payment-result");
        when(vnPayConfig.getVnpPayUrl()).thenReturn("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        when(vnPayConfig.getVnpHashSecret()).thenReturn("secret");
        when(servletRequest.getRemoteAddr()).thenReturn("127.0.0.1");

        var response = service.createPayment(request, servletRequest);

        assertEquals(new BigDecimal("350000.00"), payment.getSoTien());
        assertTrue(response.getPaymentUrl().contains("vnp_Amount=35000000"));
    }

    @Test
    void cancelledVnPayReturnCancelsPendingAppointment() {
        LichHen appointment = LichHen.builder().id(15).trangThai("CHO_XAC_NHAN").build();
        ThanhToanLichHen payment = ThanhToanLichHen.builder()
                .lichHen(appointment)
                .soTien(new BigDecimal("350000.00"))
                .maGiaoDich("LH15_123")
                .trangThai("CHO_THANH_TOAN")
                .build();
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", "LH15_123");
        params.put("vnp_ResponseCode", "24");
        params.put("vnp_Amount", "35000000");
        params.put("vnp_SecureHash", VNPayConfig.hashAllFields(params, "secret"));

        when(vnPayConfig.getVnpHashSecret()).thenReturn("secret");
        when(thanhToanLichHenRepository.findByMaGiaoDich("LH15_123")).thenReturn(Optional.of(payment));
        when(thanhToanLichHenRepository.save(any(ThanhToanLichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(lichHenRepository.save(any(LichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> result = service.handleReturnCallback(params);

        assertEquals(false, result.get("success"));
        assertEquals("THAT_BAI", payment.getTrangThai());
        assertEquals("DA_HUY", appointment.getTrangThai());
    }

    @Test
    void successfulIpnDoesNotHideQueueNumberAllocationFailure() {
        LichHen appointment = LichHen.builder().id(16).trangThai("CHO_XAC_NHAN").build();
        ThanhToanLichHen payment = ThanhToanLichHen.builder()
                .lichHen(appointment)
                .soTien(new BigDecimal("350000.00"))
                .maGiaoDich("LH16_123")
                .trangThai("CHO_THANH_TOAN")
                .build();
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", "LH16_123");
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TransactionStatus", "00");
        params.put("vnp_Amount", "35000000");
        params.put("vnp_SecureHash", VNPayConfig.hashAllFields(params, "secret"));

        when(vnPayConfig.getVnpHashSecret()).thenReturn("secret");
        when(thanhToanLichHenRepository.findByMaGiaoDich("LH16_123")).thenReturn(Optional.of(payment));
        when(thanhToanLichHenRepository.save(any(ThanhToanLichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(lichHenRepository.save(any(LichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalStateException("cannot allocate queue number"))
                .when(lichHenService).confirmPayment(16);

        assertThrows(IllegalStateException.class, () -> service.handleIpnCallback(params));
    }
}
