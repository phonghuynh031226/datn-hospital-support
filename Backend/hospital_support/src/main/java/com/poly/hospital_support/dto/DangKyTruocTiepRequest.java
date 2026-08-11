package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DangKyTruocTiepRequest {
    private String hoTen;
    private String gioiTinh;
    private String soDienThoai;
    private String diaChi;
    private String tenKhoa;
    private String tenBacSi;
    private String ngayHen;
    private String khungGio;
    private String trieuChung;
    private String phuongThucThanhToan;
}
