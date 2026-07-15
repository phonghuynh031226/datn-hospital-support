package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SoThuTuRequest {

    /**
     * Mã lịch hẹn
     */
    private Integer appointmentId;

    /**
     * Mã bệnh nhân
     */
    private Integer patientId;

    /**
     * Mã bác sĩ
     */
    private Integer doctorId;

    /**
     * Ngày khám
     */
    private LocalDate ngayKham;

    /**
     * KHAM_MOI | KHAM_LAI
     */
    @Builder.Default
    private String lanKham = "KHAM_MOI";

}