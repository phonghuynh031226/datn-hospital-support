package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "khoa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Khoa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(
            name = "ten_khoa",
            nullable = false,
            length = 150
    )
    private String tenKhoa;

    @Column(
            name = "gia_kham",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal giaKham;

    @Column(
            name = "truong_khoa",
            length = 150
    )
    private String truongKhoa;

    @Column(
            name = "slug",
            unique = true,
            nullable = false,
            length = 170
    )
    private String slug;

    @Column(
            name = "mo_ta_ngan",
            length = 300
    )
    private String moTaNgan;

    @Column(
            name = "noi_dung_gioi_thieu",
            columnDefinition = "LONGTEXT"
    )
    private String noiDungGioiThieu;

    @Column(
            name = "trang_thiet_bi",
            columnDefinition = "LONGTEXT"
    )
    private String trangThietBi;

    @Column(name = "thu_tu")
    private Integer thuTu;

    @Column(name = "trang_thai")
    private Byte trangThai;

    @Column(
            name = "ngay_tao",
            insertable = false,
            updatable = false
    )
    private LocalDateTime ngayTao;
}