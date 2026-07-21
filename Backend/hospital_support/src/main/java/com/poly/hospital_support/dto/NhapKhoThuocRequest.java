package com.poly.hospital_support.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class NhapKhoThuocRequest {

    private Integer thuocId;

    private String tenThuoc;

    private String donViTinh;

    private BigDecimal donGia;

    private Integer soLuongToiThieu;

    private Integer nhanVienId;

    private String soLo;

    private Integer soLuongNhap;

    private BigDecimal donGiaNhap;

    private LocalDate hanSuDung;

    private String trangThai;
}