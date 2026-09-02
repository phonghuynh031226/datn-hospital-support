package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.LichHen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Collection;

@Repository
public interface LichHenRepository
        extends JpaRepository<LichHen, Integer> {

    List<LichHen> findByBenhNhanId(
            Integer benhNhanId
    );

    List<LichHen> findByBenhNhanTaiKhoanId(
            Integer taiKhoanId
    );

    List<LichHen> findByNgayHenLessThanEqualAndTrangThaiIn(
            LocalDate ngayHen,
            Collection<String> trangThai
    );

    boolean existsByBenhNhanIdAndTrangThai(
            Integer benhNhanId, String trangThai
    );

    long countByNgayHen(
            LocalDate ngayHen
    );

    List<LichHen> findByNgayHenOrderByIdDesc(
            LocalDate ngayHen
    );

    long countByBacSiIdAndNgayHenAndKhungGioAndTrangThaiNot(
            Integer doctorId, LocalDate ngayHen, String khungGio, String trangThai
    );

    List<LichHen> findByBacSiIdAndNgayHenAndTrangThaiNot(
            Integer doctorId, LocalDate ngayHen, String trangThai
    );

    @Query("""
        SELECT COUNT(lh) > 0
        FROM LichHen lh
        WHERE lh.benhNhan.id = :benhNhanId
          AND lh.ngayHen = :ngayHen
          AND lh.khungGio = :khungGio
          AND lh.trangThai <> 'DA_HUY'
          AND NOT EXISTS (
              SELECT 1 FROM SoThuTu stt WHERE stt.lichHen.id = lh.id AND stt.trangThai = 'HOAN_THANH'
          )
          AND NOT EXISTS (
              SELECT 1 FROM BenhAn ba WHERE ba.lichHen.id = lh.id AND ba.trangThai = 'HOAN_THANH'
          )
          AND (:excludeId IS NULL OR lh.id <> :excludeId)
    """)
    boolean existsDuplicatePatientSlot(
            @Param("benhNhanId") Integer benhNhanId,
            @Param("ngayHen") LocalDate ngayHen,
            @Param("khungGio") String khungGio,
            @Param("excludeId") Integer excludeId
    );

    @Query("""
        SELECT COUNT(lh) > 0
        FROM LichHen lh
        WHERE lh.benhNhan.id = :benhNhanId
          AND lh.bacSi.id = :bacSiId
          AND lh.ngayHen = :ngayHen
          AND lh.khungGio = :khungGio
          AND lh.trangThai <> 'DA_HUY'
          AND NOT EXISTS (
              SELECT 1 FROM SoThuTu stt WHERE stt.lichHen.id = lh.id AND stt.trangThai = 'HOAN_THANH'
          )
          AND NOT EXISTS (
              SELECT 1 FROM BenhAn ba WHERE ba.lichHen.id = lh.id AND ba.trangThai = 'HOAN_THANH'
          )
          AND (:excludeId IS NULL OR lh.id <> :excludeId)
    """)
    boolean existsDuplicatePatientDoctorOnDate(
            @Param("benhNhanId") Integer benhNhanId,
            @Param("bacSiId") Integer bacSiId,
            @Param("ngayHen") LocalDate ngayHen,
            @Param("khungGio") String khungGio,
            @Param("excludeId") Integer excludeId
    );

    @Query("""
        SELECT lh
        FROM LichHen lh
        WHERE (:tuNgay IS NULL OR lh.ngayHen >= :tuNgay)
          AND (:denNgay IS NULL OR lh.ngayHen <= :denNgay)
          AND (:maBacSi IS NULL OR lh.bacSi.id = :maBacSi)
          AND (:trangThai IS NULL OR lh.trangThai = :trangThai)
        ORDER BY lh.ngayHen DESC, lh.id DESC
    """)
    List<LichHen> findForReport(
            @Param("tuNgay")
            LocalDate tuNgay,

            @Param("denNgay")
            LocalDate denNgay,

            @Param("maBacSi")
            Integer maBacSi,

            @Param("trangThai")
            String trangThai
    );

    @Query("""
        SELECT COUNT(lh)
        FROM LichHen lh
        WHERE (:tuNgay IS NULL OR lh.ngayHen >= :tuNgay)
          AND (:denNgay IS NULL OR lh.ngayHen <= :denNgay)
          AND (:maBacSi IS NULL OR lh.bacSi.id = :maBacSi)
          AND (:trangThai IS NULL OR lh.trangThai = :trangThai)
    """)
    long countForReport(
            @Param("tuNgay")
            LocalDate tuNgay,

            @Param("denNgay")
            LocalDate denNgay,

            @Param("maBacSi")
            Integer maBacSi,

            @Param("trangThai")
            String trangThai
    );

    @Query("""
        SELECT COUNT(lh)
        FROM LichHen lh
        WHERE (:tuNgay IS NULL OR lh.ngayHen >= :tuNgay)
          AND (:denNgay IS NULL OR lh.ngayHen <= :denNgay)
          AND (:nguonTao IS NULL OR lh.nguonTao = :nguonTao)
          AND lh.trangThai <> 'DA_HUY'
    """)
    long countByNguonTaoTheoThoiGian(
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay,
            @Param("nguonTao") String nguonTao
    );
}
