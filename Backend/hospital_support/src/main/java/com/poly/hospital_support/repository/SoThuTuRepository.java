package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.SoThuTu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SoThuTuRepository extends JpaRepository<SoThuTu, Integer> {
    boolean existsByLichHenId(Integer lichHenId);
    Optional<SoThuTu> findTopByBacSiIdAndNgayKhamOrderBySoThuTuDesc(Integer doctorId, LocalDate ngayKham);
    Optional<SoThuTu> findTopByNgayKhamOrderBySoThuTuDesc(LocalDate ngayKham);
    Optional<SoThuTu> findByLichHenId(Integer lichHenId);
    List<SoThuTu> findByNgayKham(LocalDate ngayKham);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(s) FROM SoThuTu s WHERE s.trangThai = 'HOAN_THANH' AND s.ngayKham BETWEEN :from AND :to")
    long countCompletedExams(@org.springframework.data.repository.query.Param("from") LocalDate from, @org.springframework.data.repository.query.Param("to") LocalDate to);
}
