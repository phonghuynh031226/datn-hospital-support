package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.NhanVienRequest;
import com.poly.hospital_support.dto.NhanVienResponse;
import com.poly.hospital_support.entity.NhanVien;

import java.util.List;

public interface NhanVienService {

    List<NhanVien> getAllDoctors(
            Integer departmentId,
            String search
    );

    NhanVien getDoctorById(Integer id);

    List<NhanVienResponse> getAllNhanVien();

    NhanVienResponse getNhanVienById(Integer id);

    NhanVienResponse createNhanVien(
            NhanVienRequest request
    );

    NhanVienResponse updateNhanVien(
            Integer id,
            NhanVienRequest request
    );

    NhanVienResponse getGiamDocProfile(Integer taiKhoanId);

    NhanVienResponse updateGiamDocProfile(
            Integer taiKhoanId,
            NhanVienRequest request
    );

    void deleteNhanVien(Integer id);
}
