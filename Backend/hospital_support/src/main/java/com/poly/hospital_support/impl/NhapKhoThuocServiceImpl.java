package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.NhapKhoThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.NhapKhoThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.service.NhapKhoThuocService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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
        if (nhapKhoThuoc.getHanSuDung() != null && !nhapKhoThuoc.getHanSuDung().isAfter(LocalDate.now())) {
            throw new RuntimeException("Hạn sử dụng thuốc phải lớn hơn ngày hiện tại!");
        }

        Thuoc thuoc;

        if (nhapKhoThuoc.getThuoc().getId() != null) {

            thuoc = thuocRepository.findById(
                            nhapKhoThuoc.getThuoc().getId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc"));

        } else {

            thuoc = Thuoc.builder()
                    .tenThuoc(nhapKhoThuoc.getThuoc().getTenThuoc())
                    .donViTinh(nhapKhoThuoc.getThuoc().getDonViTinh())
                    .donGia(nhapKhoThuoc.getThuoc().getDonGia())
                    .soLuongTon(0)
                    .soLuongKhaDung(0)
                    .soLuongToiThieu(
                            nhapKhoThuoc.getThuoc().getSoLuongToiThieu()
                    )
                    .build();

            thuoc = thuocRepository.save(thuoc);
        }
        // Cập nhật tổng tồn
        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() + nhapKhoThuoc.getSoLuongNhap());

        // Cập nhật tồn khả dụng
        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() + nhapKhoThuoc.getSoLuongNhap());

        nhapKhoThuoc.setThuoc(thuoc);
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

    @Transactional
    @Override
    public NhapKhoThuoc update(Integer id, NhapKhoThuoc dto) {

        NhapKhoThuoc old = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu nhập"));

        Thuoc thuoc = thuocRepository.findById(old.getThuoc().getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc"));

        int diff = dto.getSoLuongNhap() - old.getSoLuongNhap();

        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() + diff);

        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() + diff);

        thuocRepository.save(thuoc);

        old.setSoLo(dto.getSoLo());
        old.setNhanVien(dto.getNhanVien());
        old.setDonGiaNhap(dto.getDonGiaNhap());
        old.setHanSuDung(dto.getHanSuDung());
        old.setTrangThai(dto.getTrangThai());

        old.setSoLuongNhap(dto.getSoLuongNhap());

        old.setSoLuongConLai(
                old.getSoLuongConLai() + diff
        );

        return repository.save(old);
    }

    @Transactional
    @Override
    public void delete(Integer id) {

        NhapKhoThuoc lo = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lô thuốc"));

        Thuoc thuoc = lo.getThuoc();

        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() - lo.getSoLuongConLai());

        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() - lo.getSoLuongConLai());

        thuocRepository.save(thuoc);

        repository.delete(lo);
    }
}
