package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.ThongTinLienHe;
import com.poly.hospital_support.repository.ThongTinLienHeRepository;
import com.poly.hospital_support.service.ThongTinLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ThongTinLienHeServiceImpl implements ThongTinLienHeService {

    private final ThongTinLienHeRepository thongTinLienHeRepository;

    @Override
    public ThongTinLienHe getThongTinLienHe() {
        return thongTinLienHeRepository.findById(1).orElse(new ThongTinLienHe());
    }
}
