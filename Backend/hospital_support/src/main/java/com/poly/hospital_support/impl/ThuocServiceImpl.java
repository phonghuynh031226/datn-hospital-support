package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.service.ThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ThuocServiceImpl implements ThuocService {

    private final ThuocRepository repository;

    @Override
    public List<Thuoc> getAll() {
        return repository.findAll();
    }

    @Override
    public Optional<Thuoc> getById(Integer id) {
        return repository.findById(id);
    }

    @Override
    public Thuoc save(Thuoc thuoc) {
        return repository.save(thuoc);
    }

    @Override
    public Thuoc update(Integer id, Thuoc thuoc) {

        Thuoc old = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc"));

        old.setTenThuoc(thuoc.getTenThuoc());
        old.setDonViTinh(thuoc.getDonViTinh());
        old.setDonGia(thuoc.getDonGia());
        old.setSoLuongTon(thuoc.getSoLuongTon());
        old.setSoLuongKhaDung(thuoc.getSoLuongKhaDung());
        old.setSoLuongToiThieu(thuoc.getSoLuongToiThieu());

        return repository.save(old);
    }

    @Override
    public void delete(Integer id) {

        Thuoc thuoc = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc"));

        if (thuoc.getSoLuongTon() > 0) {
            throw new RuntimeException("Không thể xóa thuốc đang còn tồn kho.");
        }

        repository.delete(thuoc);
    }
}