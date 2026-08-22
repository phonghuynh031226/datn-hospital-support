package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.exception.GlobalExceptionHandler;
import com.poly.hospital_support.service.AuthService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthProfileControllerValidationTest {

    private MockMvc mockMvc;
    private UsernamePasswordAuthenticationToken owner;

    @BeforeEach
    void setUp() {
        owner = new UsernamePasswordAuthenticationToken(
                AuthResponse.builder().id(7).role("BAC_SI").build(), null, List.of());
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(
                        mock(AuthService.class), mock(SecurityContextRepository.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsSharedFieldErrorsForInvalidProfile() throws Exception {
        mockMvc.perform(profileUpdate("{\"fullName\":\" \",\"phone\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.fullName").value("Họ tên không được để trống"))
                .andExpect(jsonPath("$.errors.phone").value("Số điện thoại phải có 10 chữ số"));
    }

    @Test
    void acceptsProfilePayloadWithoutRegistrationPassword() throws Exception {
        mockMvc.perform(profileUpdate("""
                        {
                          "fullName": "Nguyễn Văn An",
                          "phone": "0912345678",
                          "email": null,
                          "gender": "Nam",
                          "address": "Hà Nội",
                          "ngaySinh": "1990-01-01"
                        }
                        """))
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder profileUpdate(String json) {
        return put("/api/auth/update-profile/7")
                .with(request -> {
                    request.setUserPrincipal(owner);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }
}
