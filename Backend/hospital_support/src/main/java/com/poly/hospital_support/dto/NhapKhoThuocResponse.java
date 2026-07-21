package com.poly.hospital_support.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class NhapKhoThuocResponse {

    private Integer id;

    private Integer thuocId;

    private String tenThuoc;

    private String donViTinh;

    private String soLo;

    private Integer soLuongNhap;

    private Integer soLuongConLai;

    private BigDecimal donGiaNhap;

    private LocalDate hanSuDung;

    private LocalDateTime ngayNhap;

    private String trangThai;
}