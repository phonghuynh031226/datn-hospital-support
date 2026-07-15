package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YeuCauDichVuResponse {

    private Integer id;

    private Integer benhAnId;

    private Integer doctorId;

    private String doctorName;

    private String tenDichVu;

    private String ketQua;

    private String trangThai;

}