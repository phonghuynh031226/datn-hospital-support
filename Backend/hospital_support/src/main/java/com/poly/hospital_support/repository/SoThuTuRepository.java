package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.SoThuTu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SoThuTuRepository extends JpaRepository<SoThuTu, Integer> {

    /**
     * Danh sách số thứ tự của bệnh nhân
     */
    List<SoThuTu> findByBenhNhanId(Integer patientId);

    /**
     * Danh sách số thứ tự của bác sĩ
     */
    List<SoThuTu> findByBacSiId(Integer doctorId);

    /**
     * Danh sách theo ngày khám
     */
    List<SoThuTu> findByNgayKham(LocalDate ngayKham);

    /**
     * Danh sách theo bác sĩ và ngày khám
     */
    List<SoThuTu> findByBacSiIdAndNgayKhamOrderBySoThuTuAsc(
            Integer doctorId,
            LocalDate ngayKham
    );

    /**
     * STT lớn nhất của bác sĩ trong ngày
     */
    Optional<SoThuTu> findTopByBacSiIdAndNgayKhamOrderBySoThuTuDesc(
            Integer doctorId,
            LocalDate ngayKham
    );

    /**
     * Danh sách bệnh nhân của bác sĩ
     */
    List<SoThuTu> findByBacSiIdOrderByNgayKhamAscSoThuTuAsc(
            Integer doctorId
    );

    /**
     * Kiểm tra bệnh nhân đã được cấp số trong ngày chưa
     */
    boolean existsByBenhNhanIdAndNgayKham(
            Integer patientId,
            LocalDate ngayKham
    );

}