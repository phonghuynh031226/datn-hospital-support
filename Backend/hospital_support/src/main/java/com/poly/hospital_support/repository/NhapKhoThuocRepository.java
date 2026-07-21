package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.NhapKhoThuoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface NhapKhoThuocRepository extends JpaRepository<NhapKhoThuoc, Integer> {
    // Tìm các lô theo thuốc
    List<NhapKhoThuoc> findByThuocId(Integer thuocId);

    // Lấy các lô còn hoạt động
    List<NhapKhoThuoc> findByTrangThai(String trangThai);

    // Tìm các lô sắp hết hạn (FEFO)
    List<NhapKhoThuoc> findByThuocIdOrderByHanSuDungAsc(Integer thuocId);

    // Tìm các lô đã hết hạn
    List<NhapKhoThuoc> findByHanSuDungBefore(LocalDate ngay);

    List<NhapKhoThuoc> findByThuocIdAndSoLuongConLaiGreaterThanOrderByHanSuDungAsc(
            Integer thuocId,
            Integer soLuongConLai
    );
    List<NhapKhoThuoc> findByTrangThaiAndSoLuongConLaiGreaterThan(
            String trangThai,
            Integer soLuongConLai
    );
    // Các lô còn tồn
}
