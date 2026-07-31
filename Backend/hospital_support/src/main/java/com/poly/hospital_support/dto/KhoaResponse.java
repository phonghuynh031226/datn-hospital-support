package com.poly.hospital_support.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KhoaResponse {

    private Integer id;

    private String tenKhoa;

    private BigDecimal giaKham;

    private String truongKhoa;

    private String slug;

    private String moTaNgan;

    private String noiDungGioiThieu;

    private String trangThietBi;

    private Integer thuTu;

    private Integer trangThai;

    private LocalDateTime ngayTao;
}