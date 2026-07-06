package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cai_dat_he_thong")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaiDatHeThong {

    @Id
    private Integer id;

    @Column(name = "ten_benh_vien")
    private String tenBenhVien;

    @Column(name = "duong_dan_logo")
    private String duongDanLogo;

    @Lob
    @Column(name = "banner1", columnDefinition = "LONGTEXT")
    private String banner1;

    @Lob
    @Column(name = "banner2", columnDefinition = "LONGTEXT")
    private String banner2;

    @Lob
    @Column(name = "banner3", columnDefinition = "LONGTEXT")
    private String banner3;

    @Column(name = "ngay_cap_nhat")
    private LocalDateTime ngayCapNhat;
}
