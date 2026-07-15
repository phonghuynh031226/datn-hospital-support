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
public class SoThuTuResponse {

    /**
     * Mã số thứ tự
     */
    private Integer id;

    /**
     * Mã lịch hẹn
     */
    private Integer appointmentId;

    /**
     * Mã bệnh nhân
     */
    private Integer patientId;

    /**
     * Tên bệnh nhân
     */
    private String patientName;

    /**
     * Mã bác sĩ
     */
    private Integer doctorId;

    /**
     * Tên bác sĩ
     */
    private String doctorName;

    /**
     * Ngày khám
     */
    private LocalDate ngayKham;

    /**
     * Số thứ tự
     */
    private Integer soThuTu;

    /**
     * KHAM_MOI | KHAM_LAI
     */
    private String lanKham;

    /**
     * CHO_GOI | DANG_KHAM | HOAN_THANH
     */
    private String trangThai;

    /**
     * Ngày tạo
     */
    private LocalDateTime ngayTao;

}