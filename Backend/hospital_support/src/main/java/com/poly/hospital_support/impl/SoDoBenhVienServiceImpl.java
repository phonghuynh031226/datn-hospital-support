package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.SoDoBenhVien;
import com.poly.hospital_support.repository.SoDoBenhVienRepository;
import com.poly.hospital_support.service.SoDoBenhVienService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SoDoBenhVienServiceImpl implements SoDoBenhVienService {

    private final SoDoBenhVienRepository soDoBenhVienRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SoDoBenhVien> getHospitalMaps() {
        return soDoBenhVienRepository.findAll();
    }

    @Override
    public SoDoBenhVien save(SoDoBenhVien map) {
        return soDoBenhVienRepository.save(map);
    }

    @Override
    public SoDoBenhVien update(Integer id, SoDoBenhVien map) {
        SoDoBenhVien existing = soDoBenhVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sơ đồ tầng ID: " + id));
        existing.setTenTang(map.getTenTang());
        return soDoBenhVienRepository.save(existing);
    }

    @Override
    public void delete(Integer id) {
        SoDoBenhVien existing = soDoBenhVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sơ đồ tầng ID: " + id));
        soDoBenhVienRepository.delete(existing);
    }
}
