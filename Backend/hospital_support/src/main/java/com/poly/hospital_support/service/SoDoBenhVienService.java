package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.SoDoBenhVien;
import java.util.List;

public interface SoDoBenhVienService {
    List<SoDoBenhVien> getHospitalMaps();
    SoDoBenhVien save(SoDoBenhVien map);
    SoDoBenhVien update(Integer id, SoDoBenhVien map);
    void delete(Integer id);
}
