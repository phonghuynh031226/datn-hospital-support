package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.YeuCauLienHe;
import com.poly.hospital_support.repository.YeuCauLienHeRepository;
import com.poly.hospital_support.service.YeuCauLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class YeuCauLienHeServiceImpl implements YeuCauLienHeService {

    private final YeuCauLienHeRepository yeuCauLienHeRepository;

    @Override
    @Transactional
    public YeuCauLienHe submitInquiry(YeuCauLienHe inquiry) {
        return yeuCauLienHeRepository.save(inquiry);
    }
}
