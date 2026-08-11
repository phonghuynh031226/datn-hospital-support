package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
@Table(name = "chi_tiet_don_thuoc")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CTDonThuoc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

//    @ManyToOne
//    @JoinColumn(name = "ma_don_thuoc")
//    private DonThuoc donThuoc;

    @JsonBackReference
    @ManyToOne
    @JoinColumn(name = "ma_don_thuoc")
    private DonThuoc donThuoc;

    // Đảm bảo trường này tồn tại
    @Column(name = "loai")
    private String loai;

    @ManyToOne
    @JoinColumn(name = "ma_thuoc")
    private Thuoc medicine;

    private Integer soLuong;
    private String huongDanSuDung;
}