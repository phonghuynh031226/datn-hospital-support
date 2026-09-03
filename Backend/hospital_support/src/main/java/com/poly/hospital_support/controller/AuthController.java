package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.dto.ChangePasswordRequest;
import com.poly.hospital_support.dto.ForgotPasswordRequest;
import com.poly.hospital_support.dto.LoginRequest;
import com.poly.hospital_support.dto.RegisterRequest;
import com.poly.hospital_support.dto.ResetPasswordRequest;
import com.poly.hospital_support.dto.UpdateProfileRequest;
import com.poly.hospital_support.dto.VerifyOtpRequest;
import com.poly.hospital_support.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            AuthResponse response = authService.register(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        try {
            AuthResponse response = authService.login(request);
            String role = normalizeRole(response.getRole());
            var authentication = new UsernamePasswordAuthenticationToken(
                    response, null, java.util.List.of(new SimpleGrantedAuthority("ROLE_" + role)));
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            if (httpRequest.getSession(false) != null) {
                httpRequest.changeSessionId();
            }
            securityContextRepository.saveContext(context, httpRequest, httpResponse);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/update-profile/{id}")
    public ResponseEntity<?> updateProfile(@PathVariable Integer id, @Valid @RequestBody UpdateProfileRequest request,
                                           Authentication authentication) {
        requireOwnerOrDirector(id, authentication);
        try {
            AuthResponse response = authService.updateProfile(id, request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        try {
            authService.forgotPassword(request.getUsername());
        } catch (RuntimeException e) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE)
                    .body(java.util.Map.of(
                            "message",
                            "Không thể gửi mã OTP. Vui lòng kiểm tra email tài khoản hoặc cấu hình SMTP."
                    ));
        }
        return ResponseEntity.ok(java.util.Map.of("message", "Nếu tài khoản hợp lệ, mã OTP sẽ được gửi về email của bạn!"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        try {
            authService.resetPassword(request.getUsername(), request.getOtp(), request.getNewPassword());
            return ResponseEntity.ok(java.util.Map.of("message", "Đặt lại mật khẩu thành công!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        try {
            authService.verifyOtp(request.getUsername(), request.getOtp());
            return ResponseEntity.ok(java.util.Map.of("message", "Mã OTP hợp lệ!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/change-password/{id}")
    public ResponseEntity<?> changePassword(@PathVariable Integer id, @Valid @RequestBody ChangePasswordRequest request,
                                            Authentication authentication) {
        requireOwnerOrDirector(id, authentication);
        try {
            authService.changePassword(id, request.getOldPassword(), request.getNewPassword());
            return ResponseEntity.ok(java.util.Map.of("message", "Đổi mật khẩu thành công!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    private void requireOwnerOrDirector(Integer requestedId, Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthResponse account)) {
            throw new org.springframework.security.access.AccessDeniedException("Unauthenticated");
        }
        boolean director = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_GIAM_DOC".equals(authority.getAuthority()));
        if (!director && !account.getId().equals(requestedId)) {
            throw new org.springframework.security.access.AccessDeniedException("Cannot modify another account");
        }
    }

    private String normalizeRole(String role) {
        return role == null ? "" : role.trim().toUpperCase().replace('-', '_').replace(' ', '_');
    }
}
