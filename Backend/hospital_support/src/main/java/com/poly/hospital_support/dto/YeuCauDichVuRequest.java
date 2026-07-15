package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YeuCauDichVuRequest {

    /**
     * Mã bệnh án
     */
    private Integer benhAnId;

    /**
     * Mã bác sĩ
     */
    private Integer doctorId;

    /**
     * Tên dịch vụ
     */
    private String tenDichVu;

}