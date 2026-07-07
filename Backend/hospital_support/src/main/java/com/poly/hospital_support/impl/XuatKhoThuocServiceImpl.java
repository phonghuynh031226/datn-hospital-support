package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.XuatKhoThuoc;
import com.poly.hospital_support.repository.XuatKhoThuocRepository;
import com.poly.hospital_support.service.XuatKhoThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class XuatKhoThuocServiceImpl implements XuatKhoThuocService {

    private final XuatKhoThuocRepository repository;

    @Override
    public List<XuatKhoThuoc> getAll() {
        return repository.findAll();
    }

    @Override
    public Optional<XuatKhoThuoc> getById(Integer id) {
        return repository.findById(id);
    }

    @Override
    public XuatKhoThuoc save(XuatKhoThuoc xuatKhoThuoc) {
        return repository.save(xuatKhoThuoc);
    }

    @Override
    public XuatKhoThuoc update(Integer id, XuatKhoThuoc xuatKhoThuoc) {

        XuatKhoThuoc old = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu xuất"));

        old.setLoThuoc(xuatKhoThuoc.getLoThuoc());
        old.setNhanVien(xuatKhoThuoc.getNhanVien());
        old.setSoLuongXuat(xuatKhoThuoc.getSoLuongXuat());
        old.setLyDo(xuatKhoThuoc.getLyDo());
        old.setGhiChu(xuatKhoThuoc.getGhiChu());

        return repository.save(old);
    }

    @Override
    public void delete(Integer id) {
        repository.deleteById(id);
    }
}