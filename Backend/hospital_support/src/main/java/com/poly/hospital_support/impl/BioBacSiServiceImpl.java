package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.BioBacSiRequest;
import com.poly.hospital_support.dto.BioBacSiResponse;
import com.poly.hospital_support.entity.BioBacSi;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BioBacSiRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.BioBacSiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BioBacSiServiceImpl
        implements BioBacSiService {

    private final BioBacSiRepository bioBacSiRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final NhanVienRepository nhanVienRepository;

    @Override
    public List<BioBacSiResponse> getAll() {
        return bioBacSiRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Override
    public BioBacSiResponse getById(Integer id) {
        return convertToResponse(
                findBioById(id)
        );
    }

    @Override
    public BioBacSiResponse getByTaiKhoanId(
            Integer maTaiKhoan
    ) {
        BioBacSi bio = bioBacSiRepository
                .findByTaiKhoanId(maTaiKhoan)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Bác sĩ chưa có Bio"
                        )
                );

        return convertToResponse(bio);
    }

    @Override
    @Transactional
    public BioBacSiResponse create(
            BioBacSiRequest request
    ) {
        validateRequest(request);

        if (
                bioBacSiRepository.existsByTaiKhoanId(
                        request.getMaTaiKhoan()
                )
        ) {
            throw new RuntimeException(
                    "Bác sĩ này đã có Bio"
            );
        }

        TaiKhoan taiKhoan =
                findDoctorAccount(
                        request.getMaTaiKhoan()
                );

        BioBacSi bio = BioBacSi.builder()
                .taiKhoan(taiKhoan)
                .noiDung(
                        request.getNoiDung().trim()
                )
                .build();

        return convertToResponse(
                bioBacSiRepository.save(bio)
        );
    }

    @Override
    @Transactional
    public BioBacSiResponse update(
            Integer id,
            BioBacSiRequest request
    ) {
        validateRequest(request);

        BioBacSi bio = findBioById(id);

        TaiKhoan taiKhoan =
                findDoctorAccount(
                        request.getMaTaiKhoan()
                );

        bioBacSiRepository
                .findByTaiKhoanId(
                        request.getMaTaiKhoan()
                )
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new RuntimeException(
                                "Bác sĩ này đã có Bio khác"
                        );
                    }
                });

        bio.setTaiKhoan(taiKhoan);
        bio.setNoiDung(
                request.getNoiDung().trim()
        );

        return convertToResponse(
                bioBacSiRepository.save(bio)
        );
    }

    @Override
    @Transactional
    public BioBacSiResponse saveByTaiKhoan(
            BioBacSiRequest request
    ) {
        validateRequest(request);

        TaiKhoan taiKhoan =
                findDoctorAccount(
                        request.getMaTaiKhoan()
                );

        BioBacSi bio = bioBacSiRepository
                .findByTaiKhoanId(
                        request.getMaTaiKhoan()
                )
                .orElseGet(() ->
                        BioBacSi.builder()
                                .taiKhoan(taiKhoan)
                                .build()
                );

        bio.setTaiKhoan(taiKhoan);
        bio.setNoiDung(
                request.getNoiDung().trim()
        );

        return convertToResponse(
                bioBacSiRepository.save(bio)
        );
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        BioBacSi bio = findBioById(id);
        bioBacSiRepository.delete(bio);
    }

    private BioBacSi findBioById(Integer id) {
        return bioBacSiRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy Bio có ID: "
                                        + id
                        )
                );
    }

    private TaiKhoan findDoctorAccount(
            Integer maTaiKhoan
    ) {
        TaiKhoan taiKhoan =
                taiKhoanRepository
                        .findById(maTaiKhoan)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy tài khoản"
                                )
                        );

        if (
                taiKhoan.getVaiTro() == null ||
                        !taiKhoan.getVaiTro()
                                .equalsIgnoreCase("BAC_SI")
        ) {
            throw new RuntimeException(
                    "Tài khoản được chọn không phải bác sĩ"
            );
        }

        return taiKhoan;
    }

    private void validateRequest(
            BioBacSiRequest request
    ) {
        if (request == null) {
            throw new RuntimeException(
                    "Dữ liệu Bio không được để trống"
            );
        }

        if (request.getMaTaiKhoan() == null) {
            throw new RuntimeException(
                    "Mã tài khoản bác sĩ không được để trống"
            );
        }

        if (
                request.getNoiDung() == null ||
                        request.getNoiDung().isBlank()
        ) {
            throw new RuntimeException(
                    "Nội dung Bio không được để trống"
            );
        }
    }

    private BioBacSiResponse convertToResponse(
            BioBacSi bio
    ) {
        TaiKhoan taiKhoan = bio.getTaiKhoan();

        NhanVien nhanVien = nhanVienRepository
                .findByTaiKhoanId(
                        taiKhoan.getId()
                )
                .orElse(null);

        return BioBacSiResponse.builder()
                .id(bio.getId())
                .maTaiKhoan(taiKhoan.getId())
                .hoTen(
                        nhanVien != null
                                ? nhanVien.getHoTen()
                                : "Chưa cập nhật"
                )
                .email(taiKhoan.getEmail())
                .soDienThoai(
                        taiKhoan.getSoDienThoai()
                )
                .noiDung(bio.getNoiDung())
                .build();
    }
}