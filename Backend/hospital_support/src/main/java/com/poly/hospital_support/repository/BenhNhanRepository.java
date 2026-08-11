package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.BenhNhan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface BenhNhanRepository extends JpaRepository<BenhNhan, Integer> {

    Optional<BenhNhan> findByTaiKhoanId(Integer taiKhoanId);

    Optional<BenhNhan> findByTaiKhoan(com.poly.hospital_support.entity.TaiKhoan taiKhoan);

    @org.springframework.data.jpa.repository.Query("SELECT ba FROM BenhAn ba " +
           "WHERE ba.benhNhan.id = :patientId " +
           "AND (:search IS NULL OR LOWER(ba.chanDoan) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(ba.trieuChung) LIKE LOWER(CONCAT('%', :search, '%')))")
    java.util.List<com.poly.hospital_support.entity.BenhAn> findByPatientIdAndSearch(
            @org.springframework.data.repository.query.Param("patientId") Integer patientId,
            @org.springframework.data.repository.query.Param("search") String search);

}
