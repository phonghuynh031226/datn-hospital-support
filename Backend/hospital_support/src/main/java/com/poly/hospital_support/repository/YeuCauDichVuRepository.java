package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.YeuCauDichVu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YeuCauDichVuRepository extends JpaRepository<YeuCauDichVu, Integer> {

    /**
     * Danh sách yêu cầu dịch vụ theo bệnh án
     */
    List<YeuCauDichVu> findByBenhAnId(Integer benhAnId);

    /**
     * Danh sách yêu cầu dịch vụ theo bác sĩ
     */
    List<YeuCauDichVu> findByBacSiId(Integer doctorId);

}