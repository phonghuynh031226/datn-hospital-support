package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.service.DonThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class DonThuocServiceImpl implements DonThuocService {

    private final DonThuocRepository donThuocRepository;
    private final CTDonThuocRepository chiTietDonThuocRepository;

    @Override
    public DonThuoc saveDonThuoc(DonThuoc donThuoc) {
        return donThuocRepository.save(donThuoc);
    }

    @Override
    public Optional<DonThuoc> findById(Integer id) {
        return donThuocRepository.findById(id);
    }

    // Đã sửa: Trả về trực tiếp vì repository đã tự bọc Optional rồi
    @Override
    public Optional<DonThuoc> findByBenhAnId(Integer benhAnId) {
        return donThuocRepository.findByBenhAnId(benhAnId);
    }

    @Override
    public List<DonThuoc> findAll() {
        return donThuocRepository.findAll();
    }

    @Override
    public List<DonThuoc> getDonThuocByTrangThai(String trangThai) {
        return donThuocRepository.findByTrangThai(trangThai);
    }

    @Override
    public DonThuoc xacNhanDaPhat(Integer id) {
        DonThuoc donThuoc = donThuocRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn thuốc ID: " + id));
        donThuoc.setTrangThai("DA_PHAT");
        return donThuocRepository.save(donThuoc);
    }

    @Override
    public void xuLyThanhToan(Integer id, Double soTien) {
        // Logic thanh toán sẽ triển khai tại đây
    }
}