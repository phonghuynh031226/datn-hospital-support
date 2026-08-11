package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.DanhMucHuongDan;
import com.poly.hospital_support.repository.DanhMucHuongDanRepository;
import com.poly.hospital_support.service.DanhMucHuongDanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DanhMucHuongDanServiceImpl implements DanhMucHuongDanService {

    private final DanhMucHuongDanRepository danhMucHuongDanRepository;

    @Override
    @Transactional(readOnly = true)
    public List<DanhMucHuongDan> getAllCategories() {
        return danhMucHuongDanRepository.findAll();
    }

    @Override
    public DanhMucHuongDan save(DanhMucHuongDan category) {
        return danhMucHuongDanRepository.save(category);
    }

    @Override
    public DanhMucHuongDan update(Integer id, DanhMucHuongDan category) {
        DanhMucHuongDan existing = danhMucHuongDanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Danh mục hướng dẫn không tồn tại!"));
        existing.setTenDanhMuc(category.getTenDanhMuc());
        existing.setThuTu(category.getThuTu());
        return danhMucHuongDanRepository.save(existing);
    }

    @Override
    public void delete(Integer id) {
        DanhMucHuongDan existing = danhMucHuongDanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Danh mục hướng dẫn không tồn tại!"));
        danhMucHuongDanRepository.delete(existing);
    }
}
