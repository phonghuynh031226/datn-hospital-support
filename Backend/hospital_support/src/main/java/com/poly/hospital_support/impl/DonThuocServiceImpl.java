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
import java.util.stream.Collectors;
import com.poly.hospital_support.dto.DonThuocResponse;
import com.poly.hospital_support.dto.ChiTietDonThuocResponse;
import com.poly.hospital_support.entity.CTDonThuoc;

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

    @Override
    public List<DonThuocResponse> getDonThuocResponseByPatientId(Integer patientId) {
        List<DonThuoc> donThuocs = donThuocRepository.findByBenhNhanId(patientId);
        if (donThuocs.isEmpty()) {
            donThuocs = donThuocRepository.findByBenhNhanTaiKhoanId(patientId);
        }
        
        return donThuocs.stream().map(dt -> {
            List<CTDonThuoc> chiTiets = chiTietDonThuocRepository.findByDonThuocId(dt.getId());
            List<ChiTietDonThuocResponse> details = chiTiets.stream().map(ct -> 
                ChiTietDonThuocResponse.builder()
                    .id(ct.getId())
                    .thuocId(ct.getMedicine() != null ? ct.getMedicine().getId() : null)
                    .tenThuoc(ct.getMedicine() != null ? ct.getMedicine().getTenThuoc() : "")
                    .donViTinh(ct.getMedicine() != null ? ct.getMedicine().getDonViTinh() : "")
                    .donGia(ct.getMedicine() != null ? ct.getMedicine().getDonGia() : null)
                    .soLuong(ct.getSoLuong())
                    .soLuongThucPhat(ct.getSoLuong()) // Dùng soLuong vì entity chưa có soLuongThucPhat
                    .huongDanSuDung(ct.getHuongDanSuDung())
                    .loai(ct.getLoai())
                    .build()
            ).collect(Collectors.toList());

            return DonThuocResponse.builder()
                .id(dt.getId())
                .benhAnId(dt.getBenhAn() != null ? dt.getBenhAn().getId() : null)
                .bacSiName(dt.getBacSi() != null ? dt.getBacSi().getHoTen() : "")
                .benhNhanName(dt.getBenhNhan() != null ? dt.getBenhNhan().getHoTen() : "")
                .trangThai(dt.getTrangThai())
                .tongTien(dt.getTongTien())
                .ngayTao(dt.getNgayTao())
                .details(details)
                .build();
        }).collect(Collectors.toList());
    }
}