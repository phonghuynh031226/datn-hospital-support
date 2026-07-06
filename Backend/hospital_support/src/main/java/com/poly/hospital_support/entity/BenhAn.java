package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "benh_an")
<<<<<<< HEAD
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenhAn {

=======
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BenhAn {
>>>>>>> 96e81fd1824d8efb85956deeea61bb51c9389bfc
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

<<<<<<< HEAD
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_lich_hen", unique = true)
    private LichHen lichHen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_benh_nhan", nullable = false)
    private BenhNhan benhNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_bac_si", nullable = false)
    private NhanVien bacSi;

    @Column(name = "trieu_chung", columnDefinition = "TEXT")
    private String trieuChung;

    @Column(name = "chan_doan", columnDefinition = "TEXT")
    private String chanDoan;

    @Column(name = "ket_luan", columnDefinition = "TEXT")
    private String ketLuan;

    /**
     * 'CHO_KHAM' | 'DANG_KHAM' | 'CHO_XET_NGHIEM' | 'CHO_KE_DON' | 'HOAN_THANH'
     */
    @Column(name = "trang_thai", length = 30, columnDefinition = "VARCHAR(30) DEFAULT 'CHO_KHAM'")
    private String trangThai;

    @Column(name = "ngay_tao", insertable = false, updatable = false,
            columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime ngayTao;
}
=======
    // Liên kết với LichHen (nếu cần)
  //  @OneToOne
   // @JoinColumn(name = "ma_lich_hen")
  //  private LichHen lichHen;

    @ManyToOne
    @JoinColumn(name = "ma_benh_nhan")
    private BenhNhan benhNhan;

    @ManyToOne
    @JoinColumn(name = "ma_bac_si")
    private NhanVien nhanVien;

    private String trieuChung;
    private String chanDoan;
    private String ketLuan;
    private String trangThai;

    @Column(name = "ngay_tao")
    private LocalDateTime ngayTao = LocalDateTime.now();

    @OneToOne(mappedBy = "benhAn", cascade = CascadeType.ALL)
    private DonThuoc donThuoc;
}
>>>>>>> 96e81fd1824d8efb85956deeea61bb51c9389bfc
