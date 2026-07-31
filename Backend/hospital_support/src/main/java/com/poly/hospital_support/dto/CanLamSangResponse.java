package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanLamSangResponse {
    private Integer yeuCauId;
    private Integer benhAnId;
    private Integer benhNhanId;
    private String hoTenBenhNhan;
    private String gioiTinh;
    private String soDienThoai;
    private Integer bacSiChiDinhId;
    private String tenBacSiChiDinh;
    private String tenDichVu;
    private String ketQua;
    private String trangThai; // CHO_THUC_HIEN, DA_CO_KET_QUA
    private String phongThucHien; // Phòng cận lâm sàng được điều phối
    private String ghiChu;
    private LocalDateTime ngayTao;
}
