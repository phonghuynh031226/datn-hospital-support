package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.CTDonThuoc;

import java.util.List;

public interface CTDonThuocService {

    List<CTDonThuoc> findByDonThuocId(Integer donThuocId);

    CTDonThuoc save(CTDonThuoc ctDonThuoc);

    void deleteById(Integer id);

    List<CTDonThuoc> findAll();

    CTDonThuoc findById(Integer id);
}
