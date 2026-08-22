package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.KhoaRequest;
import com.poly.hospital_support.dto.KhoaResponse;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.entity.Khoa;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.repository.KhoaRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.service.KhoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class KhoaServiceImpl implements KhoaService {

    private final KhoaRepository khoaRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;
    private final NhanVienRepository nhanVienRepository;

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
                            .findAllByOrderByIdAsc();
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
                .trangThai(
                        request.getTrangThai() == null
                                ? (byte) 1
                                : request.getTrangThai().byteValue()
                )
                .build();

        Khoa savedKhoa =
                khoaRepository.save(khoa);

        syncDepartmentDoctors(
                savedKhoa,
                request.getTruongKhoaId(),
                request.getBacSiDieuTriIds()
        );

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

        khoa.setTrangThai(
                request.getTrangThai() == null
                        ? (byte) 1
                        : request.getTrangThai().byteValue()
        );

        Khoa updatedKhoa =
                khoaRepository.save(khoa);

        syncDepartmentDoctors(
                updatedKhoa,
                request.getTruongKhoaId(),
                request.getBacSiDieuTriIds()
        );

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



        String tenKhoa = request.getTenKhoa().trim();

        if (!tenKhoa.matches("^[\\p{L}\\s]+$")) {
            throw new RuntimeException(
                    "Tên chuyên khoa chỉ được chứa chữ cái và khoảng trắng"
            );
        }

        validateContentText(
                request.getMoTaNgan(),
                "Mô tả chuyên khoa"
        );

        validateContentText(
                request.getNoiDungGioiThieu(),
                "Giới thiệu chuyên khoa"
        );

        if (request.getTruongKhoaId() == null) {
            throw new RuntimeException(
                    "Vui lòng chọn trưởng khoa"
            );
        }

        validateDoctor(
                request.getTruongKhoaId()
        );

        if (request.getBacSiDieuTriIds() != null) {
            Set<Integer> doctorIds =
                    new HashSet<>(
                            request.getBacSiDieuTriIds()
                    );

            if (
                    doctorIds.contains(
                            request.getTruongKhoaId()
                    )
            ) {
                throw new RuntimeException(
                        "Trưởng khoa không thể đồng thời là bác sĩ điều trị"
                );
            }

            for (Integer doctorId : doctorIds) {
                if (doctorId != null) {
                    validateDoctor(doctorId);
                }
            }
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

    private NhanVien validateDoctor(
            Integer nhanVienId
    ) {
        NhanVien doctor = nhanVienRepository
                .findById(nhanVienId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy bác sĩ được chọn"
                        )
                );

        if (
                doctor.getTaiKhoan() == null
                        || !"BAC_SI".equalsIgnoreCase(
                        doctor.getTaiKhoan().getVaiTro()
                )
        ) {
            throw new RuntimeException(
                    "Nhân viên được chọn không phải bác sĩ"
            );
        }

        if (
                doctor.getTaiKhoan().getTrangThai() != null
                        && doctor.getTaiKhoan()
                        .getTrangThai()
                        .intValue() != 1
        ) {
            throw new RuntimeException(
                    "Bác sĩ được chọn đang không hoạt động"
            );
        }

        return doctor;
    }

    private void ensureDoctorBelongsToOnlyOneDepartment(
            Integer doctorId,
            Integer currentKhoaId
    ) {
        List<BacSiKhoa> currentAssignments =
                bacSiKhoaRepository
                        .findByNhanVien_Id(doctorId);

        for (BacSiKhoa assignment : currentAssignments) {
            if (
                    assignment.getKhoa() != null
                            && !assignment.getKhoa()
                            .getId()
                            .equals(currentKhoaId)
            ) {
                throw new RuntimeException(
                        "Bác sĩ "
                                + assignment.getNhanVien().getHoTen()
                                + " đã thuộc chuyên khoa "
                                + assignment.getKhoa().getTenKhoa()
                                + ". Mỗi bác sĩ chỉ được thuộc một chuyên khoa."
                );
            }
        }
    }

    private void syncDepartmentDoctors(
            Khoa khoa,
            Integer truongKhoaId,
            List<Integer> bacSiDieuTriIds
    ) {
        NhanVien headDoctor =
                validateDoctor(truongKhoaId);

        ensureDoctorBelongsToOnlyOneDepartment(
                truongKhoaId,
                khoa.getId()
        );

        Set<Integer> treatingIds =
                bacSiDieuTriIds == null
                        ? new HashSet<>()
                        : new HashSet<>(
                        bacSiDieuTriIds
                );

        treatingIds.remove(null);
        treatingIds.remove(truongKhoaId);

        for (Integer doctorId : treatingIds) {
            validateDoctor(doctorId);

            ensureDoctorBelongsToOnlyOneDepartment(
                    doctorId,
                    khoa.getId()
            );
        }

        List<BacSiKhoa> existingLinks =
                bacSiKhoaRepository
                        .findByKhoa_Id(khoa.getId());

        for (BacSiKhoa link : existingLinks) {
            bacSiKhoaRepository.delete(link);
        }

        // Quan trọng: đẩy các lệnh DELETE xuống database trước khi INSERT lại.
        // Bảng bac_si_khoa có unique key (ma_nhan_vien, ma_khoa),
        // nếu không flush thì Hibernate có thể INSERT trước DELETE và gây Duplicate entry.
        bacSiKhoaRepository.flush();

        BacSiKhoa headLink =
                BacSiKhoa.builder()
                        .nhanVien(headDoctor)
                        .khoa(khoa)
                        .chucVu("Trưởng khoa")
                        .build();

        bacSiKhoaRepository.save(headLink);

        for (Integer doctorId : treatingIds) {
            NhanVien doctor =
                    validateDoctor(doctorId);

            BacSiKhoa treatingLink =
                    BacSiKhoa.builder()
                            .nhanVien(doctor)
                            .khoa(khoa)
                            .chucVu("Bác sĩ điều trị")
                            .build();

            bacSiKhoaRepository.save(treatingLink);
        }
    }

    private String normalizeRoleText(String value) {
        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }

    private void validateContentText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            return;
        }

        String text = value.trim();

        if (
                !text.matches(
                        "^[\\p{L}\\p{N}\\s.,;:!?()/-]*$"
                )
        ) {
            throw new RuntimeException(
                    fieldName
                            + " chứa ký tự không hợp lệ"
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
        List<BacSiKhoa> links =
                bacSiKhoaRepository
                        .findByKhoa_Id(khoa.getId());

        Integer truongKhoaId = null;
        String truongKhoa = null;
        java.util.List<Integer> bacSiDieuTriIds =
                new java.util.ArrayList<>();
        java.util.List<String> bacSiDieuTri =
                new java.util.ArrayList<>();

        for (BacSiKhoa link : links) {
            if (
                    link.getNhanVien() == null
                            || link.getNhanVien().getHoTen() == null
            ) {
                continue;
            }

            String chucVu =
                    normalizeRoleText(link.getChucVu());

            if ("TRƯỞNG KHOA".equals(chucVu)) {
                truongKhoaId =
                        link.getNhanVien().getId();
                truongKhoa =
                        link.getNhanVien().getHoTen();
            } else {
                bacSiDieuTriIds.add(
                        link.getNhanVien().getId()
                );
                bacSiDieuTri.add(
                        link.getNhanVien().getHoTen()
                );
            }
        }

        return KhoaResponse.builder()
                .id(khoa.getId())
                .tenKhoa(khoa.getTenKhoa())
                .giaKham(khoa.getGiaKham())
                .truongKhoaId(truongKhoaId)
                .truongKhoa(truongKhoa)
                .bacSiDieuTriIds(bacSiDieuTriIds)
                .bacSiDieuTri(bacSiDieuTri)
                .slug(khoa.getSlug())
                .moTaNgan(khoa.getMoTaNgan())
                .noiDungGioiThieu(
                        khoa.getNoiDungGioiThieu()
                )
                .trangThai(
                        khoa.getTrangThai() == null
                                ? 0
                                : khoa.getTrangThai().intValue()
                )
                .ngayTao(khoa.getNgayTao())
                .build();
    }
}