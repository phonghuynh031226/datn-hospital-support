package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.Thuoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ThuocRepository extends JpaRepository<Thuoc, Integer> {

    List<Thuoc> findByTenThuocContainingIgnoreCase(String tenThuoc);

    Optional<Thuoc> findByTenThuoc(String tenThuoc);

    Optional<Thuoc> findFirstByTenThuoc(String tenThuoc);
}
