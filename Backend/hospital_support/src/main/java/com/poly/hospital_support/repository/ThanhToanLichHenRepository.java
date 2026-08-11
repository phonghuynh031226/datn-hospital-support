package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.ThanhToanLichHen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ThanhToanLichHenRepository extends JpaRepository<ThanhToanLichHen, Integer> {

    Optional<ThanhToanLichHen> findByMaGiaoDich(String maGiaoDich);

    Optional<ThanhToanLichHen> findByLichHen_Id(Integer lichHenId);

    @Query(value = "SELECT SUM(so_tien) FROM thanh_toan_lich_hen WHERE trang_thai = 'DA_THANH_TOAN' AND DATE(ngay_tao) BETWEEN :from AND :to", nativeQuery = true)
    BigDecimal tinhDoanhThuKhamTheoThoiGian(@Param("from") LocalDate from, @Param("to") LocalDate to);
}