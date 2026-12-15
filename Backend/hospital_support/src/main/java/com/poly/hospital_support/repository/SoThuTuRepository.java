package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.SoThuTu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface SoThuTuRepository extends JpaRepository<SoThuTu, Integer> {
    boolean existsByLichHenId(Integer lichHenId);
    Optional<SoThuTu> findTopByBacSiIdAndNgayKhamOrderBySoThuTuDesc(Integer doctorId, LocalDate ngayKham);
    Optional<SoThuTu> findTopByNgayKhamOrderBySoThuTuDesc(LocalDate ngayKham);
    Optional<SoThuTu> findByLichHenId(Integer lichHenId);
    List<SoThuTu> findByNgayKham(LocalDate ngayKham);
    List<SoThuTu> findByBacSiIdAndNgayKhamOrderBySoThuTuAsc(Integer bacSiId, LocalDate ngayKham);

    @Query("SELECT COALESCE(MAX(s.soThuTu), 0) FROM SoThuTu s WHERE s.bacSi.id = :bacSiId AND s.ngayKham = :ngayKham")
    Integer findMaxSoThuTuByBacSiIdAndNgayKham(@Param("bacSiId") Integer bacSiId, @Param("ngayKham") LocalDate ngayKham);

    List<SoThuTu> findByBacSiIdAndNgayKhamAndTrangThaiOrderBySoThuTuAsc(Integer bacSiId, LocalDate ngayKham, String trangThai);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SoThuTu s WHERE s.bacSi.id = :doctorId AND s.ngayKham = :ngayKham AND s.caLam = :caLam ORDER BY s.soThuTu DESC")
    List<SoThuTu> findForNumberAllocation(@Param("doctorId") Integer doctorId,
                                          @Param("ngayKham") LocalDate ngayKham,
                                          @Param("caLam") String caLam);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(s) FROM SoThuTu s WHERE s.trangThai = 'HOAN_THANH' AND s.ngayKham BETWEEN :from AND :to")
    long countCompletedExams(@org.springframework.data.repository.query.Param("from") LocalDate from, @org.springframework.data.repository.query.Param("to") LocalDate to);
}
