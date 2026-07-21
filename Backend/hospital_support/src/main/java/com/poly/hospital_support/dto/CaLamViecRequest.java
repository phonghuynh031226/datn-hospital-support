package com.poly.hospital_support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class CaLamViecRequest {

    @NotNull(message = "Vui lòng chọn bác sĩ")
    private Integer maBacSi;

    @NotNull(message = "Ngày làm không được để trống")
    private LocalDate ngayLam;

    @NotBlank(message = "Ca làm không được để trống")
    private String caLam;

    @NotBlank(message = "Phòng khám không được để trống")
    private String phongKham;

    private String trangThai;
}