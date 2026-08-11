package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.DanhMucHuongDan;
import java.util.List;

public interface DanhMucHuongDanService {
    List<DanhMucHuongDan> getAllCategories();
    DanhMucHuongDan save(DanhMucHuongDan category);
    DanhMucHuongDan update(Integer id, DanhMucHuongDan category);
    void delete(Integer id);
}
