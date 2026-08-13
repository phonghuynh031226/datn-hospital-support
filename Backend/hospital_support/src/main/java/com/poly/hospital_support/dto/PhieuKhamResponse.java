package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhieuKhamResponse {
    private Integer lichHenId;
    private String maPhieu; // e.g., "BV-30015"
    private Integer soThuTu;
    private String hoTenBenhNhan;
    private String gioiTinh;
    private String soDienThoai;
    private String diaChi;
    private String tenKhoa;
    private String tenBacSi;
    private String phongKham;
    private LocalDate ngayHen;
    private String khungGio;
    private String trieuChung;
    private String phuongThucThanhToan;
    private String trangThaiThanhToan;
    private String trangThaiLichHen;
    private LocalDateTime ngayIn;
}
