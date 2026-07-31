package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.TaiKhoanResponse;

import java.util.List;

public interface TaiKhoanService {

    List<TaiKhoanResponse> getAllTaiKhoan(
            String search,
            String vaiTro,
            Integer trangThai
    );

    TaiKhoanResponse updateTrangThai(
            Integer id,
            Integer trangThai
    );
}