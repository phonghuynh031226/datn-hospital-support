package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.CaiDatHeThong;
import com.poly.hospital_support.repository.CaiDatHeThongRepository;
import com.poly.hospital_support.service.CaiDatHeThongService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CaiDatHeThongServiceImpl implements CaiDatHeThongService {

    private final CaiDatHeThongRepository caiDatHeThongRepository;

    @Override
    public CaiDatHeThong getCaiDat() {
        return caiDatHeThongRepository.findById(1).orElse(new CaiDatHeThong());
    }

    @Override
    public CaiDatHeThong saveCaiDat(CaiDatHeThong caiDat) {
        CaiDatHeThong existing = caiDatHeThongRepository.findById(1)
                .orElse(CaiDatHeThong.builder().id(1).build());

        if (caiDat.getTenBenhVien() != null) existing.setTenBenhVien(caiDat.getTenBenhVien());
        if (caiDat.getDuongDanLogo() != null) existing.setDuongDanLogo(caiDat.getDuongDanLogo());
        if (caiDat.getBanner1() != null) existing.setBanner1(caiDat.getBanner1());
        if (caiDat.getBanner2() != null) existing.setBanner2(caiDat.getBanner2());
        if (caiDat.getBanner3() != null) existing.setBanner3(caiDat.getBanner3());

        return caiDatHeThongRepository.save(existing);
    }
}
