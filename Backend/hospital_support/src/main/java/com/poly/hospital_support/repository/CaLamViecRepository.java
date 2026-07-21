package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.CaLamViec;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CaLamViecRepository
        extends JpaRepository<CaLamViec, Integer> {

    List<CaLamViec> findAllByOrderByNgayLamDescIdDesc();

    List<CaLamViec>
    findByBacSi_IdOrderByNgayLamDescIdDesc(
            Integer maBacSi
    );

    List<CaLamViec>
    findByNgayLamOrderByIdAsc(
            LocalDate ngayLam
    );

    List<CaLamViec>
    findByBacSi_IdAndNgayLam(
            Integer maBacSi,
            LocalDate ngayLam
    );
}