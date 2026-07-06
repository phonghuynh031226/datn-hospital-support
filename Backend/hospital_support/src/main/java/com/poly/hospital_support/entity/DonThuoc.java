package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
<<<<<<< HEAD
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "don_thuoc")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonThuoc {

=======
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "don_thuoc")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DonThuoc {
>>>>>>> 96e81fd1824d8efb85956deeea61bb51c9389bfc
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

<<<<<<< HEAD
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_benh_an", nullable = false, unique = true)
    private BenhAn benhAn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bac_si", nullable = false)
    private NhanVien bacSi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_benh_nhan", nullable = false)
    private BenhNhan benhNhan;

    /**
     * 'CHO_PHAT_THUOC' | 'DANG_CHUAN_BI' | 'CHO_THANH_TOAN'
     * | 'YEU_CAU_SUA_DON' | 'DA_PHAT_THUOC'
     */
    @Column(name = "trang_thai", nullable = false, length = 30,
            columnDefinition = "VARCHAR(30) DEFAULT 'CHO_PHAT_THUOC'")
    private String trangThai;

    @Column(name = "tong_tien", columnDefinition = "DECIMAL(12,2) DEFAULT 0")
    private BigDecimal tongTien;

    @Column(name = "ngay_tao", insertable = false, updatable = false,
            columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime ngayTao;
}
=======
    @OneToOne
    @JoinColumn(name = "ma_benh_an", unique = true)
    private BenhAn benhAn;

    @ManyToOne
    @JoinColumn(name = "ma_bac_si")
    private NhanVien nhanVien;

    @ManyToOne
    @JoinColumn(name = "ma_benh_nhan")
    private BenhNhan benhNhan;

    private String trangThai;

    @Column(name = "ngay_tao")
    private LocalDateTime ngayTao = LocalDateTime.now();

    @OneToMany(mappedBy = "donThuoc", cascade = CascadeType.ALL)
    private List<CTDonThuoc> ctDonThuocList;
}
>>>>>>> 96e81fd1824d8efb85956deeea61bb51c9389bfc
