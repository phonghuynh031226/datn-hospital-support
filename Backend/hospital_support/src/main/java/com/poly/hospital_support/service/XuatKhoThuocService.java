package com.poly.hospital_support.service;
import com.poly.hospital_support.entity.XuatKhoThuoc;

import java.util.List;
import java.util.Optional;
public interface XuatKhoThuocService {
    List<XuatKhoThuoc> getAll();

    Optional<XuatKhoThuoc> getById(Integer id);

    XuatKhoThuoc save(XuatKhoThuoc xuatKhoThuoc);

    XuatKhoThuoc update(Integer id, XuatKhoThuoc xuatKhoThuoc);

    void delete(Integer id);
}
