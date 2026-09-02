package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.ThanhToanLichHen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

@Repository
public interface ThanhToanLichHenRepository extends JpaRepository<ThanhToanLichHen, Integer> {

    Optional<ThanhToanLichHen> findByMaGiaoDich(String maGiaoDich);

    Optional<ThanhToanLichHen> findByLichHen_Id(Integer lichHenId);

    @Query("""
        SELECT tt FROM ThanhToanLichHen tt
        WHERE tt.trangThai = 'DA_THANH_TOAN'
          AND tt.phuongThuc = 'ONLINE'
          AND tt.lichHen.trangThai <> 'DA_HUY'
          AND NOT EXISTS (SELECT 1 FROM SoThuTu stt WHERE stt.lichHen.id = tt.lichHen.id)
        ORDER BY tt.id
    """)
    List<ThanhToanLichHen> findPaidOnlineWithoutQueueNumber();

    @Query(value = "SELECT SUM(so_tien) FROM thanh_toan_lich_hen WHERE trang_thai = 'DA_THANH_TOAN' AND DATE(ngay_tao) BETWEEN :from AND :to", nativeQuery = true)
    BigDecimal tinhDoanhThuKhamTheoThoiGian(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
