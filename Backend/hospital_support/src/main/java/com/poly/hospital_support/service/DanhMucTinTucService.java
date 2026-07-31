package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.DanhMucTinTuc;

import java.util.List;

public interface DanhMucTinTucService {

    List<DanhMucTinTuc> getAll();

    DanhMucTinTuc getById(Integer id);

    DanhMucTinTuc create(DanhMucTinTuc danhMuc);

    DanhMucTinTuc update(
            Integer id,
            DanhMucTinTuc danhMuc
    );

    void delete(Integer id);
}