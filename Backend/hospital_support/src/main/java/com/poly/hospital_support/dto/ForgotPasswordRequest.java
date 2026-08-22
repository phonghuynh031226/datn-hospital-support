package com.poly.hospital_support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ForgotPasswordRequest {

    @NotBlank(message = "Tài khoản không được để trống")
    @Size(max = 255, message = "Tài khoản tối đa 255 ký tự")
    private String username;
}
