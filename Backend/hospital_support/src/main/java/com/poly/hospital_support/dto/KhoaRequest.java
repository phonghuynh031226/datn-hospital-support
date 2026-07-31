package com.poly.hospital_support.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class KhoaRequest {

    @NotBlank(message = "Tên chuyên khoa không được để trống")
    @Size(
            max = 150,
            message = "Tên chuyên khoa không được vượt quá 150 ký tự"
    )
    private String tenKhoa;

    @NotNull(message = "Giá khám không được để trống")
    @DecimalMin(
            value = "0",
            message = "Giá khám phải lớn hơn hoặc bằng 0"
    )
    private BigDecimal giaKham;

    @NotBlank(message = "Trưởng khoa không được để trống")
    @Size(
            max = 150,
            message = "Tên trưởng khoa không được vượt quá 150 ký tự"
    )
    private String truongKhoa;

    @Size(
            max = 300,
            message = "Mô tả ngắn không được vượt quá 300 ký tự"
    )
    private String moTaNgan;

    private String noiDungGioiThieu;

    private String trangThietBi;

    private Integer thuTu;

    /*
     * 1: Hoạt động
     * 0: Tạm ngừng
     */
    private Integer trangThai;
}