package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.GioiThieu;
import com.poly.hospital_support.repository.GioiThieuRepository;
import com.poly.hospital_support.service.GioiThieuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GioiThieuServiceImpl implements GioiThieuService {

    private final GioiThieuRepository gioiThieuRepository;

    @Override
    public GioiThieu getIntroduction() {
        return gioiThieuRepository.findById(1)
                .orElse(null);
    }
    @Override
    public GioiThieu updateIntroduction(
            GioiThieu gioiThieu) {

        if (gioiThieu == null) {
            throw new RuntimeException("Dữ liệu giới thiệu không được để trống");
        }

        String title = gioiThieu.getTieuDe() == null
                ? ""
                : gioiThieu.getTieuDe().trim();

        if (title.isBlank()) {
            throw new RuntimeException("Tiêu đề giới thiệu không được để trống");
        }

        if (!title.matches("^[\\p{L}\\p{N}\\s.,()\\-–—:]+$")) {
            throw new RuntimeException("Tiêu đề giới thiệu chứa ký tự không hợp lệ");
        }

        gioiThieu.setId(1);
        gioiThieu.setTieuDe(title);

        return gioiThieuRepository.save(gioiThieu);
    }

}
