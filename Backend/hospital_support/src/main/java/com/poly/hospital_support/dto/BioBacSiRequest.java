package com.poly.hospital_support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BioBacSiRequest {

    @NotNull(message = "Mã tài khoản bác sĩ không được để trống")
    private Integer maTaiKhoan;

    @NotBlank(message = "Nội dung Bio không được để trống")
    private String noiDung;
}