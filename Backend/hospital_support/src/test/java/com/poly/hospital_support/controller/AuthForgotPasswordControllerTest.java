package com.poly.hospital_support.controller;

import com.poly.hospital_support.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthForgotPasswordControllerTest {

    private MockMvc mockMvc;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(
                authService, mock(SecurityContextRepository.class))).build();
    }

    @Test
    void reportsDeliveryFailureInsteadOfAdvancingToOtpStep() throws Exception {
        doThrow(new RuntimeException("SMTP chưa được cấu hình"))
                .when(authService).forgotPassword("0912345678");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"0912345678\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message")
                        .value("Không thể gửi mã OTP. Vui lòng kiểm tra email tài khoản hoặc cấu hình SMTP."));
    }

    @Test
    void verifiesOtpWithBackendBeforeShowingPasswordForm() throws Exception {
        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"0912345678\",\"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Mã OTP hợp lệ!"));
    }
}
