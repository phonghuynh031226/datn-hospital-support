package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.service.CTDonThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CTDonThuocServiceImpl implements CTDonThuocService {

    private final CTDonThuocRepository ctDonThuocRepository;

    @Override
    public List<CTDonThuoc> findByDonThuocId(Integer donThuocId) {
        return ctDonThuocRepository.findByDonThuocId(donThuocId);
    }

    @Override
    public CTDonThuoc save(CTDonThuoc ctDonThuoc) {
        return ctDonThuocRepository.save(ctDonThuoc);
    }

    @Override
    public void deleteById(Integer id) {
        ctDonThuocRepository.deleteById(id);
    }

    @Override
    public List<CTDonThuoc> findAll() {
        return ctDonThuocRepository.findAll();
    }

    @Override
    public CTDonThuoc findById(Integer id) {
        return ctDonThuocRepository.findById(id).orElse(null);
    }
}