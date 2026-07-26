package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.Thuoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.poly.hospital_support.entity.Thuoc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

@Repository



public interface ThuocRepository extends JpaRepository<Thuoc, Integer> {
    //Optional<Thuoc> findFirstByTenThuoc(String tenThuoc);

     Optional<Thuoc> findByTenThuoc(String tenThuoc);
    Optional<Thuoc> findFirstByTenThuoc(String tenThuoc);
   // List<Thuoc> findByTenThuoc(String tenThuoc);

    //mới

}


