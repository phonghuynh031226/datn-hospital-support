package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.CaiDatHeThong;
import com.poly.hospital_support.repository.CaiDatHeThongRepository;
import com.poly.hospital_support.service.CaiDatHeThongService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;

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
        if (caiDat == null) {
            throw new RuntimeException("Dữ liệu cấu hình không được để trống");
        }

        String tenBenhVien = caiDat.getTenBenhVien() == null
                ? ""
                : caiDat.getTenBenhVien().trim();

        if (tenBenhVien.isBlank()) {
            throw new RuntimeException("Tên bệnh viện không được để trống");
        }

        if (!tenBenhVien.matches("^[\\p{L}\\p{N}\\s.\\-–—]+$")) {
            throw new RuntimeException("Tên bệnh viện chứa ký tự không hợp lệ");
        }

        CaiDatHeThong existing = caiDatHeThongRepository.findById(1)
                .orElse(CaiDatHeThong.builder().id(1).build());

        existing.setTenBenhVien(tenBenhVien);

        if (caiDat.getDuongDanLogo() != null) {
            existing.setDuongDanLogo(
                    normalizeImagePath(caiDat.getDuongDanLogo(), "Logo")
            );
        }

        if (caiDat.getBanner1() != null) {
            existing.setBanner1(
                    normalizeImagePath(caiDat.getBanner1(), "Banner 1")
            );
        }

        if (caiDat.getBanner2() != null) {
            existing.setBanner2(
                    normalizeImagePath(caiDat.getBanner2(), "Banner 2")
            );
        }

        if (caiDat.getBanner3() != null) {
            existing.setBanner3(
                    normalizeImagePath(caiDat.getBanner3(), "Banner 3")
            );
        }

        return caiDatHeThongRepository.save(existing);
    }

    private String normalizeImagePath(String imageValue, String fieldName) {
        if (imageValue == null) {
            return null;
        }

        String value = imageValue.trim();

        if (value.isEmpty()) {
            return "";
        }

        if (value.startsWith("/images/")) {
            return value;
        }

        if (value.startsWith("images/")) {
            return "/" + value;
        }

        if (value.startsWith("http://") || value.startsWith("https://")) {
            try {
                URI uri = URI.create(value);
                String path = uri.getPath();
                if (path != null && path.startsWith("/images/")) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        throw new RuntimeException(
                fieldName + " phải được lưu bằng đường dẫn /images/..."
        );
    }

}