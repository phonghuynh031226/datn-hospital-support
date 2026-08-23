package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.TaiKhoanResponse;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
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
    private final BenhNhanRepository benhNhanRepository;
    private final NhanVienRepository nhanVienRepository;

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
                    String displayName =
                            resolveDisplayName(taiKhoan);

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
                                    || containsIgnoreCase(
                                    displayName,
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

        // Không cho phép khóa tài khoản Giám đốc.
        // Nếu dữ liệu cũ đang khóa thì vẫn cho phép mở lại bằng trạng thái = 1.
        if (
                "GIAM_DOC".equalsIgnoreCase(
                        taiKhoan.getVaiTro()
                )
                        && trangThai == 0
        ) {
            throw new RuntimeException(
                    "Không thể khóa tài khoản Giám đốc"
            );
        }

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

    private String resolveDisplayName(
            TaiKhoan taiKhoan
    ) {
        if (taiKhoan == null || taiKhoan.getId() == null) {
            return "";
        }

        String role = taiKhoan.getVaiTro();

        if ("BENH_NHAN".equalsIgnoreCase(role)) {
            return benhNhanRepository
                    .findByTaiKhoanId(taiKhoan.getId())
                    .map(benhNhan -> benhNhan.getHoTen())
                    .filter(name ->
                            name != null && !name.isBlank()
                    )
                    .orElseGet(() ->
                            fallbackDisplayName(taiKhoan)
                    );
        }

        return nhanVienRepository
                .findByTaiKhoanId(taiKhoan.getId())
                .map(nhanVien -> nhanVien.getHoTen())
                .filter(name ->
                        name != null && !name.isBlank()
                )
                .orElseGet(() ->
                        fallbackDisplayName(taiKhoan)
                );
    }

    private String fallbackDisplayName(
            TaiKhoan taiKhoan
    ) {
        if (
                taiKhoan.getEmail() != null
                        && !taiKhoan.getEmail().isBlank()
        ) {
            return taiKhoan.getEmail();
        }

        if (
                taiKhoan.getSoDienThoai() != null
                        && !taiKhoan.getSoDienThoai().isBlank()
        ) {
            return taiKhoan.getSoDienThoai();
        }

        return "Tài khoản #" + taiKhoan.getId();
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
                .hoTen(resolveDisplayName(taiKhoan))
                .build();
    }
}