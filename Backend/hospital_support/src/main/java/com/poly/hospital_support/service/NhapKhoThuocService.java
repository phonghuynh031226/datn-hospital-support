package com.poly.hospital_support.service;
import com.poly.hospital_support.entity.NhapKhoThuoc;

import java.util.List;
import java.util.Optional;

public interface NhapKhoThuocService {
    List<NhapKhoThuoc> getAll();

    Optional<NhapKhoThuoc> getById(Integer id);

    NhapKhoThuoc save(NhapKhoThuoc nhapKhoThuoc);

    NhapKhoThuoc update(Integer id, NhapKhoThuoc nhapKhoThuoc);

    void delete(Integer id);
}
