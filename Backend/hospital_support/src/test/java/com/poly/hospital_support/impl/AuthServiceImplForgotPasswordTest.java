package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.EmailService;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceImplForgotPasswordTest {

    @Test
    void failedEmailDeliveryDoesNotLeaveAnOtpThatCanBeVerified() {
        TaiKhoanRepository accountRepository = mock(TaiKhoanRepository.class);
        EmailService emailService = mock(EmailService.class);
        AuthServiceImpl service = new AuthServiceImpl(
                accountRepository,
                mock(BenhNhanRepository.class),
                mock(NhanVienRepository.class),
                emailService);
        TaiKhoan account = TaiKhoan.builder()
                .email("patient@example.com")
                .build();
        when(accountRepository.findBySoDienThoaiOrEmail("0912345678", "0912345678"))
                .thenReturn(Optional.of(account));
        doThrow(new RuntimeException("SMTP unavailable"))
                .when(emailService).sendSimpleEmail(anyString(), anyString(), anyString());

        assertThrows(RuntimeException.class, () -> service.forgotPassword("0912345678"));

        RuntimeException resetError = assertThrows(RuntimeException.class,
                () -> service.resetPassword("0912345678", "000000", "matkhau8"));
        assertEquals("Yêu cầu khôi phục mật khẩu không hợp lệ!", resetError.getMessage());
    }

    @Test
    void verifiesDeliveredOtpWhileItIsStillValid() {
        TestContext context = contextWithSuccessfulEmail();

        context.service().forgotPassword("0912345678");
        String otp = captureSentOtp(context.emailService());

        assertDoesNotThrow(() -> context.service().verifyOtp("0912345678", otp));
    }

    @Test
    void rejectsDeliveredOtpAfterItsExpiryTime() throws Exception {
        TestContext context = contextWithSuccessfulEmail();
        context.service().forgotPassword("0912345678");
        String otp = captureSentOtp(context.emailService());

        var cacheField = AuthServiceImpl.class.getDeclaredField("otpCache");
        cacheField.setAccessible(true);
        Map<?, ?> cache = (Map<?, ?>) cacheField.get(context.service());
        Object otpData = cache.get("0912345678");
        var expiryField = otpData.getClass().getDeclaredField("expiryTime");
        expiryField.setAccessible(true);
        expiryField.setLong(otpData, System.currentTimeMillis() - 1);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> context.service().verifyOtp("0912345678", otp));
        assertEquals("Mã OTP đã hết hạn sử dụng!", error.getMessage());
    }

    private TestContext contextWithSuccessfulEmail() {
        TaiKhoanRepository accountRepository = mock(TaiKhoanRepository.class);
        EmailService emailService = mock(EmailService.class);
        TaiKhoan account = TaiKhoan.builder().email("patient@example.com").build();
        when(accountRepository.findBySoDienThoaiOrEmail("0912345678", "0912345678"))
                .thenReturn(Optional.of(account));
        AuthServiceImpl service = new AuthServiceImpl(
                accountRepository,
                mock(BenhNhanRepository.class),
                mock(NhanVienRepository.class),
                emailService);
        return new TestContext(service, emailService);
    }

    private String captureSentOtp(EmailService emailService) {
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendSimpleEmail(anyString(), anyString(), bodyCaptor.capture());
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(bodyCaptor.getValue());
        if (!matcher.find()) {
            throw new AssertionError("Email body did not contain a six-digit OTP");
        }
        return matcher.group(1);
    }

    private record TestContext(AuthServiceImpl service, EmailService emailService) {
    }
}
