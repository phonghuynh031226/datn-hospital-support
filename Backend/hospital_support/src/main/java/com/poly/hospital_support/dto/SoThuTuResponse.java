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
    private Integer id;
    private Integer soThuTu;
    private String lanKham;
    private String trangThai;
    private Integer lichHenId;
    private Integer patientId;
    private String patientName;
    private Integer doctorId;
    private String doctorName;
    private LocalDate ngayKham;
    private LocalDateTime ngayTao;
}