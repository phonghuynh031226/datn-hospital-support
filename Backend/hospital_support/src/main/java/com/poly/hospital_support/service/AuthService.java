package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.dto.LoginRequest;
import com.poly.hospital_support.dto.RegisterRequest;
import com.poly.hospital_support.dto.UpdateProfileRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse updateProfile(Integer id, UpdateProfileRequest request);
    void forgotPassword(String username);
    void verifyOtp(String username, String otp);
    void resetPassword(String username, String otp, String newPassword);
    void changePassword(Integer id, String oldPassword, String newPassword);
}
