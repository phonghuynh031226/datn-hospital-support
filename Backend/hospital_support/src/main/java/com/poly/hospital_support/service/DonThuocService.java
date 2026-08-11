package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.DonThuoc;
import java.util.List;
import java.util.Optional;
import com.poly.hospital_support.dto.DonThuocResponse;

public interface DonThuocService {
    DonThuoc saveDonThuoc(DonThuoc donThuoc);
    Optional<DonThuoc> findById(Integer id);
    Optional<DonThuoc> findByBenhAnId(Integer benhAnId);
    List<DonThuoc> findAll();
    List<DonThuoc> getDonThuocByTrangThai(String trangThai);
    DonThuoc xacNhanDaPhat(Integer id);
    void xuLyThanhToan(Integer id, Double soTien);
    List<DonThuocResponse> getDonThuocResponseByPatientId(Integer patientId);
}