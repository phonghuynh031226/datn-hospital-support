package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.BacSiKhoa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BacSiKhoaRepository
        extends JpaRepository<BacSiKhoa, Integer> {

    @EntityGraph(attributePaths = "khoa")
    Optional<BacSiKhoa>
    findFirstByNhanVien_IdOrderByIdAsc(
            Integer nhanVienId
    );

    @EntityGraph(attributePaths = "khoa")
    List<BacSiKhoa> findByNhanVien_Id(
            Integer nhanVienId
    );

    @EntityGraph(attributePaths = "khoa")
    List<BacSiKhoa> findByNhanVienId(
            Integer nhanVienId
    );


    @EntityGraph(attributePaths = {"khoa", "nhanVien", "nhanVien.taiKhoan"})
    List<BacSiKhoa> findByKhoa_Id(
            Integer khoaId
    );

    void deleteByNhanVien_Id(
            Integer nhanVienId
    );
}