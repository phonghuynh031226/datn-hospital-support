package com.poly.hospital_support.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class NhanVienResponse {

    private Integer id;

    private Integer maTaiKhoan;

    private String hoTen;

    private String gioiTinh;

    private String diaChi;

    private LocalDate ngaySinh;

    private LocalDate ngayLam;

    private String soDienThoai;

    private String email;

    private String vaiTro;

    private Integer trangThai;

    private Integer maKhoa;

    private String tenKhoa;

    private String anhNhanVien;
}