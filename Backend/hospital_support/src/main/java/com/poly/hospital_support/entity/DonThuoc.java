package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "don_thuoc")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonThuoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "ma_benh_an", unique = true)
    private BenhAn benhAn;

    @ManyToOne
    @JoinColumn(name = "ma_bac_si")
    private NhanVien nhanVien;

    @ManyToOne
    @JoinColumn(name = "ma_benh_nhan")
    private BenhNhan benhNhan;

    @Column(name = "trang_thai")
    private String trangThai;

    // Thêm trường lưu phương thức thanh toán để đồng bộ với Controller
    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "ngay_tao")
    private LocalDateTime ngayTao = LocalDateTime.now();

    @JsonManagedReference
    @OneToMany(mappedBy = "donThuoc", cascade = CascadeType.ALL)
    private List<CTDonThuoc> ctDonThuocList;
}