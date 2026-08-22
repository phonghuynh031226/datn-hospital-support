package com.poly.hospital_support.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KhoaResponse {

    private Integer id;

    private String tenKhoa;

    private BigDecimal giaKham;

    private Integer truongKhoaId;

    private String truongKhoa;

    private List<Integer> bacSiDieuTriIds;

    private List<String> bacSiDieuTri;

    private String slug;

    private String moTaNgan;

    private String noiDungGioiThieu;

    private Integer trangThai;

    private LocalDateTime ngayTao;
}