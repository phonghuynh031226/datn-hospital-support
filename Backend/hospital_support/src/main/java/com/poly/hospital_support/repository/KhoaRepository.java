package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.Khoa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KhoaRepository
        extends JpaRepository<Khoa, Integer> {

    List<Khoa> findByTenKhoaContainingIgnoreCase(
            String keyword
    );

    List<Khoa> findAllByOrderByThuTuAscIdAsc();

    Optional<Khoa> findBySlug(String slug);

    Optional<Khoa> findByTenKhoaIgnoreCase(
            String tenKhoa
    );

    boolean existsByTenKhoaIgnoreCase(
            String tenKhoa
    );

    boolean existsByTenKhoaIgnoreCaseAndIdNot(
            String tenKhoa,
            Integer id
    );

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(
            String slug,
            Integer id
    );
}