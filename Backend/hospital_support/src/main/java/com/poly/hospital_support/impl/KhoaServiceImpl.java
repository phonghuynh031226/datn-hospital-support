package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.KhoaRequest;
import com.poly.hospital_support.dto.KhoaResponse;
import com.poly.hospital_support.entity.Khoa;
import com.poly.hospital_support.repository.KhoaRepository;
import com.poly.hospital_support.service.KhoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class KhoaServiceImpl implements KhoaService {

    private final KhoaRepository khoaRepository;

    @Override
    public List<KhoaResponse> getDepartments(
            String search
    ) {
        List<Khoa> danhSach;

        if (search != null && !search.trim().isEmpty()) {
            danhSach =
                    khoaRepository
                            .findByTenKhoaContainingIgnoreCase(
                                    search.trim()
                            );
        } else {
            danhSach =
                    khoaRepository
                            .findAllByOrderByThuTuAscIdAsc();
        }

        return danhSach.stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Override
    public KhoaResponse getDepartmentById(
            Integer id
    ) {
        Khoa khoa = findById(id);

        return convertToResponse(khoa);
    }

    @Override
    public KhoaResponse getDepartmentBySlug(
            String slug
    ) {
        Khoa khoa = khoaRepository.findBySlug(slug)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy chuyên khoa"
                        )
                );

        return convertToResponse(khoa);
    }

    @Override
    @Transactional
    public KhoaResponse createDepartment(
            KhoaRequest request
    ) {
        validateRequest(request);

        String tenKhoa = request.getTenKhoa().trim();

        if (
                khoaRepository
                        .existsByTenKhoaIgnoreCase(tenKhoa)
        ) {
            throw new RuntimeException(
                    "Tên chuyên khoa đã tồn tại"
            );
        }

        String slug = generateUniqueSlug(
                tenKhoa,
                null
        );

        Khoa khoa = Khoa.builder()
                .tenKhoa(tenKhoa)
                .giaKham(
                        request.getGiaKham() == null
                                ? BigDecimal.ZERO
                                : request.getGiaKham()
                )
                .truongKhoa(
                        normalizeText(
                                request.getTruongKhoa()
                        )
                )
                .slug(slug)
                .moTaNgan(
                        normalizeText(
                                request.getMoTaNgan()
                        )
                )
                .noiDungGioiThieu(
                        normalizeText(
                                request.getNoiDungGioiThieu()
                        )
                )
                .trangThietBi(
                        normalizeText(
                                request.getTrangThietBi()
                        )
                )
                .thuTu(
                        request.getThuTu() == null
                                ? 0
                                : request.getThuTu()
                )
                .trangThai(
                        request.getTrangThai() == null
                                ? (byte) 1
                                : request.getTrangThai().byteValue()
                )
                .build();

        Khoa savedKhoa =
                khoaRepository.save(khoa);

        return convertToResponse(savedKhoa);
    }

    @Override
    @Transactional
    public KhoaResponse updateDepartment(
            Integer id,
            KhoaRequest request
    ) {
        Khoa khoa = findById(id);

        validateRequest(request);

        String tenKhoa = request.getTenKhoa().trim();

        boolean duplicateName =
                khoaRepository
                        .existsByTenKhoaIgnoreCaseAndIdNot(
                                tenKhoa,
                                id
                        );

        if (duplicateName) {
            throw new RuntimeException(
                    "Tên chuyên khoa đã tồn tại"
            );
        }

        String slug = generateUniqueSlug(
                tenKhoa,
                id
        );

        khoa.setTenKhoa(tenKhoa);
        khoa.setSlug(slug);
        khoa.setGiaKham(request.getGiaKham());

        khoa.setTruongKhoa(
                normalizeText(
                        request.getTruongKhoa()
                )
        );

        khoa.setMoTaNgan(
                normalizeText(
                        request.getMoTaNgan()
                )
        );

        khoa.setNoiDungGioiThieu(
                normalizeText(
                        request.getNoiDungGioiThieu()
                )
        );

        khoa.setTrangThietBi(
                normalizeText(
                        request.getTrangThietBi()
                )
        );

        khoa.setThuTu(
                request.getThuTu() == null
                        ? 0
                        : request.getThuTu()
        );

        khoa.setTrangThai(
                request.getTrangThai() == null
                        ? (byte) 1
                        : request.getTrangThai().byteValue()
        );

        Khoa updatedKhoa =
                khoaRepository.save(khoa);

        return convertToResponse(updatedKhoa);
    }

    @Override
    @Transactional
    public void deleteDepartment(
            Integer id
    ) {
        Khoa khoa = findById(id);

        /*
         * Trong database, bảng bac_si_khoa đang đặt:
         * FOREIGN KEY ma_khoa REFERENCES khoa(id)
         * ON DELETE CASCADE
         *
         * Vì vậy khi xóa khoa, các liên kết bác sĩ-khoa
         * cũng sẽ được xóa theo.
         */
        khoaRepository.delete(khoa);
    }

    private Khoa findById(Integer id) {
        if (id == null) {
            throw new RuntimeException(
                    "ID chuyên khoa không hợp lệ"
            );
        }

        return khoaRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy chuyên khoa có ID: "
                                        + id
                        )
                );
    }

    private void validateRequest(
            KhoaRequest request
    ) {
        if (request == null) {
            throw new RuntimeException(
                    "Dữ liệu chuyên khoa không được để trống"
            );
        }

        if (
                request.getTenKhoa() == null ||
                        request.getTenKhoa().isBlank()
        ) {
            throw new RuntimeException(
                    "Tên chuyên khoa không được để trống"
            );
        }

        if (
                request.getTenKhoa().trim().length() > 150
        ) {
            throw new RuntimeException(
                    "Tên chuyên khoa không được vượt quá 150 ký tự"
            );
        }

        if (request.getGiaKham() == null) {
            throw new RuntimeException(
                    "Giá khám không được để trống"
            );
        }

        if (
                request.getGiaKham()
                        .compareTo(BigDecimal.ZERO) < 0
        ) {
            throw new RuntimeException(
                    "Giá khám phải lớn hơn hoặc bằng 0"
            );
        }

        if (
                request.getTruongKhoa() == null ||
                        request.getTruongKhoa().isBlank()
        ) {
            throw new RuntimeException(
                    "Trưởng khoa không được để trống"
            );
        }

        if (
                request.getTrangThai() != null &&
                        request.getTrangThai() != 0 &&
                        request.getTrangThai() != 1
        ) {
            throw new RuntimeException(
                    "Trạng thái chỉ được nhận giá trị 0 hoặc 1"
            );
        }
    }

    private String generateUniqueSlug(
            String tenKhoa,
            Integer currentId
    ) {
        String baseSlug = toSlug(tenKhoa);

        if (baseSlug.isBlank()) {
            baseSlug = "chuyen-khoa";
        }

        String slug = baseSlug;
        int number = 1;

        while (
                currentId == null
                        ? khoaRepository.existsBySlug(slug)
                        : khoaRepository
                        .existsBySlugAndIdNot(
                                slug,
                                currentId
                        )
        ) {
            slug = baseSlug + "-" + number;
            number++;
        }

        return slug;
    }

    private String toSlug(String value) {
        if (value == null) {
            return "";
        }

        String normalized =
                Normalizer.normalize(
                        value,
                        Normalizer.Form.NFD
                );

        Pattern accentPattern =
                Pattern.compile(
                        "\\p{InCombiningDiacriticalMarks}+"
                );

        String result =
                accentPattern
                        .matcher(normalized)
                        .replaceAll("");

        result = result
                .replace("đ", "d")
                .replace("Đ", "D")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");

        return result;
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }

        String text = value.trim();

        return text.isEmpty()
                ? null
                : text;
    }

    private KhoaResponse convertToResponse(
            Khoa khoa
    ) {
        return KhoaResponse.builder()
                .id(khoa.getId())
                .tenKhoa(khoa.getTenKhoa())
                .giaKham(khoa.getGiaKham())
                .truongKhoa(khoa.getTruongKhoa())
                .slug(khoa.getSlug())
                .moTaNgan(khoa.getMoTaNgan())
                .noiDungGioiThieu(
                        khoa.getNoiDungGioiThieu()
                )
                .trangThietBi(
                        khoa.getTrangThietBi()
                )
                .thuTu(khoa.getThuTu())
                .trangThai(
                        khoa.getTrangThai() == null
                                ? 0
                                : khoa.getTrangThai().intValue()
                )
                .ngayTao(khoa.getNgayTao())
                .build();
    }
}