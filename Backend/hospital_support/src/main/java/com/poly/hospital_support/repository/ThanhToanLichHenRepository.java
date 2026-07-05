package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.ThanhToanLichHen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ThanhToanLichHenRepository extends JpaRepository<ThanhToanLichHen, Integer> {
    Optional<ThanhToanLichHen> findByMomoOrderId(String momoOrderId);
    Optional<ThanhToanLichHen> findByLichHen_Id(Integer lichHenId);
}
