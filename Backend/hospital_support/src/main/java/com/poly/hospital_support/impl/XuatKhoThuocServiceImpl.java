package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.NhapKhoThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.entity.XuatKhoThuoc;
import com.poly.hospital_support.repository.NhapKhoThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.repository.XuatKhoThuocRepository;
import com.poly.hospital_support.service.XuatKhoThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class XuatKhoThuocServiceImpl implements XuatKhoThuocService {

    private final XuatKhoThuocRepository repository;
    private final NhapKhoThuocRepository nhapKhoThuocRepository;
    private final ThuocRepository thuocRepository;

    @Override
    public List<XuatKhoThuoc> getAll() {
        return repository.findAll();
    }

    @Override
    public Optional<XuatKhoThuoc> getById(Integer id) {
        return repository.findById(id);
    }

    @Transactional
    @Override
    public XuatKhoThuoc save(XuatKhoThuoc xuatKhoThuoc) {

        NhapKhoThuoc lo = nhapKhoThuocRepository.findById(
                        xuatKhoThuoc.getLoThuoc().getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lô thuốc"));

        if (xuatKhoThuoc.getSoLuongXuat() > lo.getSoLuongConLai()) {
            throw new RuntimeException("Số lượng xuất lớn hơn số lượng còn lại.");
        }

        Thuoc thuoc = lo.getThuoc();

        // giảm tồn của lô
        lo.setSoLuongConLai(
                lo.getSoLuongConLai() - xuatKhoThuoc.getSoLuongXuat());

        if (lo.getSoLuongConLai() == 0) {
            lo.setTrangThai("HET_HANG");
        }

        nhapKhoThuocRepository.save(lo);

        // giảm tồn tổng
        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() - xuatKhoThuoc.getSoLuongXuat());

        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() - xuatKhoThuoc.getSoLuongXuat());

        thuocRepository.save(thuoc);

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

    @Transactional
    @Override
    public void delete(Integer id) {

        XuatKhoThuoc phieu = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu xuất"));

        NhapKhoThuoc lo = phieu.getLoThuoc();

        Thuoc thuoc = lo.getThuoc();

        lo.setSoLuongConLai(
                lo.getSoLuongConLai() + phieu.getSoLuongXuat());

        lo.setTrangThai("HOAT_DONG");

        nhapKhoThuocRepository.save(lo);

        if(lo.getSoLuongConLai()<lo.getSoLuongNhap()){
            throw new RuntimeException("Lô đã phát thuốc, không thể xóa.");
        }

        thuoc.setSoLuongTon(
                thuoc.getSoLuongTon() + phieu.getSoLuongXuat());

        thuoc.setSoLuongKhaDung(
                thuoc.getSoLuongKhaDung() + phieu.getSoLuongXuat());

        thuocRepository.save(thuoc);

        repository.delete(phieu);
    }
}