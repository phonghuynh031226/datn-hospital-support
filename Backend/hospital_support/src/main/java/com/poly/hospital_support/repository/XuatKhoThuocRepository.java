package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.XuatKhoThuoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface XuatKhoThuocRepository extends JpaRepository<XuatKhoThuoc, Integer> {
    // Tìm các phiếu xuất theo nhân viên
    List<XuatKhoThuoc> findByNhanVienId(Integer nhanVienId);

    // Tìm các phiếu xuất theo lô thuốc
    List<XuatKhoThuoc> findByLoThuocId(Integer loThuocId);

    // Tìm theo lý do xuất
    List<XuatKhoThuoc> findByLyDo(String lyDo);

    List<XuatKhoThuoc> findByLoThuocThuocId(Integer thuocId);
}
