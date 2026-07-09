package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.NhapKhoThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.NhapKhoThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.service.NhapKhoThuocService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NhapKhoThuocServiceImpl implements NhapKhoThuocService {
    private final NhapKhoThuocRepository repository;
    private final ThuocRepository thuocRepository;
    @Override
    public List<NhapKhoThuoc> getAll() {
        return repository.findAll();
    }

    @Override
    public Optional<NhapKhoThuoc> getById(Integer id) {
        return repository.findById(id);
    }
    @Transactional
    @Override
    public NhapKhoThuoc save(NhapKhoThuoc nhapKhoThuoc) {

        Thuoc thuoc = thuocRepository.findById(
                        nhapKhoThuoc.getThuoc().getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc"));

        // Cập nhật tổng tồn
        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() + nhapKhoThuoc.getSoLuongNhap());

        // Cập nhật tồn khả dụng
        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() + nhapKhoThuoc.getSoLuongNhap());

        thuocRepository.save(thuoc);

        // Lô mới sẽ còn nguyên số lượng vừa nhập
        nhapKhoThuoc.setSoLuongConLai(
                nhapKhoThuoc.getSoLuongNhap());

        // Nếu chưa có trạng thái
        if (nhapKhoThuoc.getTrangThai() == null) {
            nhapKhoThuoc.setTrangThai("HOAT_DONG");
        }

        // Luôn tạo bản ghi mới
        return repository.save(nhapKhoThuoc);
    }

    @Override
    public NhapKhoThuoc update(Integer id, NhapKhoThuoc nhapKhoThuoc) {

        NhapKhoThuoc old = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu nhập"));

        old.setThuoc(nhapKhoThuoc.getThuoc());
        old.setNhanVien(nhapKhoThuoc.getNhanVien());
        old.setSoLo(nhapKhoThuoc.getSoLo());
        old.setSoLuongNhap(nhapKhoThuoc.getSoLuongNhap());
        old.setSoLuongConLai(nhapKhoThuoc.getSoLuongConLai());
        old.setDonGiaNhap(nhapKhoThuoc.getDonGiaNhap());
        old.setHanSuDung(nhapKhoThuoc.getHanSuDung());
        old.setTrangThai(nhapKhoThuoc.getTrangThai());

        return repository.save(old);
    }

    @Override
    public void delete(Integer id) {
        repository.deleteById(id);
    }
}
