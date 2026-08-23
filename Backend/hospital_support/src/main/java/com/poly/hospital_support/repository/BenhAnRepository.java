package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.BenhAn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BenhAnRepository extends JpaRepository<BenhAn, Integer> {

    boolean existsByLichHenId(Integer lichHenId);

    java.util.Optional<BenhAn> findByLichHenId(Integer lichHenId);

    @org.springframework.data.jpa.repository.Query("SELECT ba FROM BenhAn ba " +
           "WHERE (ba.benhNhan.id = :patientId OR ba.benhNhan.taiKhoan.id = :patientId) " +
           "AND (:search IS NULL OR LOWER(ba.chanDoan) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(ba.trieuChung) LIKE LOWER(CONCAT('%', :search, '%')))")
    java.util.List<BenhAn> findByPatientIdAndSearch(
            @org.springframework.data.repository.query.Param("patientId") Integer patientId,
            @org.springframework.data.repository.query.Param("search") String search);

    @org.springframework.data.jpa.repository.Query("SELECT ba FROM BenhAn ba " +
           "WHERE (ba.bacSi.id = :doctorId OR ba.bacSi.taiKhoan.id = :doctorId) " +
           "AND (:search IS NULL OR LOWER(ba.chanDoan) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(ba.trieuChung) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(ba.benhNhan.hoTen) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY ba.id DESC")
    java.util.List<BenhAn> findByDoctorIdAndSearch(
            @org.springframework.data.repository.query.Param("doctorId") Integer doctorId,
            @org.springframework.data.repository.query.Param("search") String search);

    @org.springframework.data.jpa.repository.Query("SELECT ba FROM BenhAn ba ORDER BY ba.id DESC")
    java.util.List<BenhAn> findAllOrderByNgayTaoDesc();

}
