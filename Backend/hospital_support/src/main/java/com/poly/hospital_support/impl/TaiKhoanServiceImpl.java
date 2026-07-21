package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.TaiKhoanResponse;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.TaiKhoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TaiKhoanServiceImpl
        implements TaiKhoanService {

    private final TaiKhoanRepository taiKhoanRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TaiKhoanResponse> getAllTaiKhoan(
            String search,
            String vaiTro,
            Integer trangThai
    ) {
        String keyword = search == null
                ? ""
                : search.trim().toLowerCase(Locale.ROOT);

        String role = vaiTro == null
                ? ""
                : vaiTro.trim().toUpperCase(Locale.ROOT);

        return taiKhoanRepository.findAll()
                .stream()
                .filter(taiKhoan -> {
                    boolean matchSearch =
                            keyword.isBlank()
                                    || containsIgnoreCase(
                                    taiKhoan.getEmail(),
                                    keyword
                            )
                                    || containsIgnoreCase(
                                    taiKhoan.getSoDienThoai(),
                                    keyword
                            )
                                    || String.valueOf(
                                    taiKhoan.getId()
                            ).contains(keyword);

                    boolean matchRole =
                            role.isBlank()
                                    || role.equalsIgnoreCase(
                                    taiKhoan.getVaiTro()
                            );

                    boolean matchStatus =
                            trangThai == null
                                    || (
                                    taiKhoan.getTrangThai() != null
                                            && taiKhoan
                                            .getTrangThai()
                                            .intValue()
                                            == trangThai
                            );

                    return matchSearch
                            && matchRole
                            && matchStatus;
                })
                .map(this::convertToResponse)
                .toList();
    }

    @Override
    @Transactional
    public TaiKhoanResponse updateTrangThai(
            Integer id,
            Integer trangThai
    ) {
        if (id == null) {
            throw new RuntimeException(
                    "ID tài khoản không hợp lệ"
            );
        }

        if (
                trangThai == null
                        || (
                        trangThai != 0
                                && trangThai != 1
                )
        ) {
            throw new RuntimeException(
                    "Trạng thái chỉ được nhận giá trị 0 hoặc 1"
            );
        }

        TaiKhoan taiKhoan =
                taiKhoanRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy tài khoản có ID: "
                                                + id
                                )
                        );

        taiKhoan.setTrangThai(
                trangThai.byteValue()
        );

        TaiKhoan updated =
                taiKhoanRepository.save(taiKhoan);

        return convertToResponse(updated);
    }

    private boolean containsIgnoreCase(
            String value,
            String keyword
    ) {
        return value != null
                && value
                .toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    private TaiKhoanResponse convertToResponse(
            TaiKhoan taiKhoan
    ) {
        return TaiKhoanResponse.builder()
                .id(taiKhoan.getId())
                .soDienThoai(
                        taiKhoan.getSoDienThoai()
                )
                .email(taiKhoan.getEmail())
                .vaiTro(taiKhoan.getVaiTro())
                .trangThai(
                        taiKhoan.getTrangThai() == null
                                ? 0
                                : taiKhoan
                                .getTrangThai()
                                .intValue()
                )
                .ngayTao(taiKhoan.getNgayTao())
                .build();
    }
}