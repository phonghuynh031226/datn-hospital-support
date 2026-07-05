package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.BenhNhanRequest;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.BenhNhanService;
import lombok.RequiredArgsConstructor;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BenhNhanServiceImpl implements BenhNhanService {

    private final TaiKhoanRepository taiKhoanRepository;
    private final BenhNhanRepository benhNhanRepository;

    @Override
    @Transactional
    public Integer createPatient(BenhNhanRequest request) {
        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            if (taiKhoanRepository.findBySoDienThoai(request.getPhone()).isPresent()) {
                TaiKhoan existingTk = taiKhoanRepository.findBySoDienThoai(request.getPhone()).get();
                return benhNhanRepository.findByTaiKhoan(existingTk)
                        .map(BenhNhan::getId)
                        .orElseGet(() -> {
                            BenhNhan bn = BenhNhan.builder()
                                    .taiKhoan(existingTk)
                                    .hoTen(request.getFullName())
                                    .gioiTinh(request.getGender())
                                    .diaChi(request.getAddress())
                                    .ngaySinh(request.getNgaySinh())
                                    .build();
                            return benhNhanRepository.save(bn).getId();
                        });
            }
        }

        TaiKhoan tk = TaiKhoan.builder()
                .soDienThoai(request.getPhone())
                .matKhau(BCrypt.hashpw("123456", BCrypt.gensalt()))
                .vaiTro("BENH_NHAN")
                .trangThai((byte) 1)
                .build();
        tk = taiKhoanRepository.save(tk);

        BenhNhan bn = BenhNhan.builder()
                .taiKhoan(tk)
                .hoTen(request.getFullName())
                .gioiTinh(request.getGender() != null ? request.getGender() : "Nam")
                .diaChi(request.getAddress())
                .ngaySinh(request.getNgaySinh())
                .build();
        return benhNhanRepository.save(bn).getId();
    }
}
