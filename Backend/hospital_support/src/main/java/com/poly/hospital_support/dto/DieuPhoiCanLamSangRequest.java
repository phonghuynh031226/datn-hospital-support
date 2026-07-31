package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DieuPhoiCanLamSangRequest {
    private String phongThucHien;
    private String ghiChu;
}
