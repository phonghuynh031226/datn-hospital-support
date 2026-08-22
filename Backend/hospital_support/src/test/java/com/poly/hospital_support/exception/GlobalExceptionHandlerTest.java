package com.poly.hospital_support.exception;

import com.poly.hospital_support.controller.AuthController;
import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.dto.RegisterRequest;
import com.poly.hospital_support.service.AuthService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private Authentication owner;

    @BeforeEach
    void setUp() {
        owner = new UsernamePasswordAuthenticationToken(
                AuthResponse.builder().id(1).build(), null, List.of());
        SecurityContextHolder.getContext().setAuthentication(owner);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(mock(AuthService.class), mock(SecurityContextRepository.class)),
                        new TestValidationController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void prioritizesRequiredMessageWhenRealDtoHasMultipleFullNameViolations() throws Exception {
        mockMvc.perform(post("/test-validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegisterJson("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.fullName").value("Họ tên không được để trống"));
    }

    @Test
    void returnsVietnameseSizeMessageForRealRegisterDto() throws Exception {
        mockMvc.perform(post("/test-validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegisterJson("A")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").value("Họ tên phải từ 2 đến 100 ký tự"));
    }

    @Test
    void rejectsBlankUsernameWhenRequestingPasswordReset() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").value("Tài khoản không được để trống"));
    }

    @Test
    void rejectsFiveDigitOtpWhenResettingPassword() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user\",\"otp\":\"12345\",\"newPassword\":\"matkhau8\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.otp").value("Mã OTP phải gồm 6 chữ số"));
    }

    @Test
    void rejectsSixCharacterNewPasswordWhenChangingPassword() throws Exception {
        mockMvc.perform(post("/api/auth/change-password/1")
                        .with(request -> {
                            request.setUserPrincipal(owner);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"matkhaucu\",\"newPassword\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").value("Mật khẩu phải có từ 8 đến 72 ký tự"));
    }

    @RestController
    static class TestValidationController {

        @PostMapping("/test-validation")
        void validate(@Valid @RequestBody RegisterRequest request) {
        }
    }

    private String validRegisterJson(String fullName) {
        return """
                {
                  "fullName": "%s",
                  "phone": "0912345678",
                  "email": "an@example.com",
                  "gender": "Nam",
                  "password": "matkhau8",
                  "address": "Hà Nội",
                  "ngaySinh": "2000-01-01"
                }
                """.formatted(fullName);
    }
}
