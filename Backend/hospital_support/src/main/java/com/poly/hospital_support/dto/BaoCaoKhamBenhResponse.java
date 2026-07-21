package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaoCaoKhamBenhResponse {

    private Integer id;

    private String tenBenhNhan;

    private String tenBacSi;

    private String tenKhoa;

    private String ngayHen;

    private String khungGio;

    private String trangThai;

    private String nguonTao;
}