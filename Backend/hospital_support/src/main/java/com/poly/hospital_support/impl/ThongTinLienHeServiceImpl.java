package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.ThongTinLienHe;
import com.poly.hospital_support.repository.ThongTinLienHeRepository;
import com.poly.hospital_support.service.ThongTinLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ThongTinLienHeServiceImpl implements ThongTinLienHeService {

    private final ThongTinLienHeRepository repository;

    @Override
    public ThongTinLienHe getThongTinLienHe() {
        return repository.findAll()
                .stream()
                .findFirst()
                .orElse(new ThongTinLienHe());
    }

    @Override
    public ThongTinLienHe updateThongTinLienHe(
            ThongTinLienHe thongTinLienHe) {

        if (thongTinLienHe.getId() == null) {

            ThongTinLienHe old =
                    repository.findAll()
                            .stream()
                            .findFirst()
                            .orElse(null);

            if (old != null) {
                thongTinLienHe.setId(old.getId());
            }
        }

        return repository.save(thongTinLienHe);
    }
}