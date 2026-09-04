package com.poly.hospital_support.impl;


import com.poly.hospital_support.dto.CaLamViecRequest;
import com.poly.hospital_support.dto.CaLamViecResponse;
import com.poly.hospital_support.entity.CaLamViec;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.entity.ViTriPhong;
import com.poly.hospital_support.repository.CaLamViecRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.ViTriPhongRepository;

import com.poly.hospital_support.service.CaLamViecService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Optional;

import static com.poly.hospital_support.config.BookingConstants.MAX_PATIENTS_PER_SLOT;

@Slf4j
@Service
@RequiredArgsConstructor

public class CaLamViecServiceImpl
        implements CaLamViecService {

    private final CaLamViecRepository caLamViecRepository;
    private final NhanVienRepository nhanVienRepository;
    private final ViTriPhongRepository viTriPhongRepository;

    private static final Set<String> CAC_CA_HOP_LE =
            Set.of(
                    "SANG",
                    "CHIEU",
                    "CA_NGAY"
            );

    private static final Set<String> CAC_TRANG_THAI_HOP_LE =
            Set.of(
                    "CHO_BAT_DAU",
                    "DANG_KHAM",
                    "KET_THUC"
            );

    // =====================================================
    // XEM DANH SÁCH
    // =====================================================

    @Override
    @Transactional
    public List<CaLamViecResponse> getAll(
            Integer maBacSi,
            LocalDate ngayLam
    ) {
        List<CaLamViec> danhSach;

        if (maBacSi != null && ngayLam != null) {
            danhSach =
                    caLamViecRepository
                            .findByBacSi_IdAndNgayLam(
                                    maBacSi,
                                    ngayLam
                            );
        } else if (maBacSi != null) {
            danhSach =
                    caLamViecRepository
                            .findByBacSi_IdOrderByNgayLamDescIdDesc(
                                    maBacSi
                            );
        } else if (ngayLam != null) {
            danhSach =
                    caLamViecRepository
                            .findByNgayLamOrderByIdAsc(
                                    ngayLam
                            );
        } else {
            danhSach =
                    caLamViecRepository
                            .findAllByOrderByNgayLamDescIdDesc();
        }

        endExpiredShifts(danhSach, LocalDateTime.now());

        return danhSach
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // =====================================================
    // XEM CHI TIẾT
    // =====================================================

    @Override
    @Transactional
    public CaLamViecResponse getById(
            Integer id
    ) {
        CaLamViec caLamViec = findCaLamViecById(id);
        endExpiredShifts(List.of(caLamViec), LocalDateTime.now());
        return convertToResponse(caLamViec);
    }

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void endExpiredShifts() {
        endExpiredShifts(
                caLamViecRepository.findAllByOrderByNgayLamDescIdDesc(),
                LocalDateTime.now()
        );
    }

    // =====================================================
    // THÊM LỊCH
    // =====================================================

    @Override
    @Transactional
    public CaLamViecResponse create(
            CaLamViecRequest request
    ) {
        validateRequest(request);

        NhanVien bacSi =
                findDoctorById(
                        request.getMaBacSi()
                );

        ViTriPhong phong = findRoomById(request.getMaPhong());

        String caLam =
                normalizeCaLam(
                        request.getCaLam()
                );

        validateScheduleConflict(
                bacSi.getId(),
                request.getNgayLam(),
                caLam,
                null
        );

        CaLamViec caLamViec =
                CaLamViec.builder()
                        .bacSi(bacSi)
                        .ngayLam(request.getNgayLam())
                        .caLam(caLam)
                        .phong(phong)
                        .trangThai("CHO_BAT_DAU")
                        .build();

        CaLamViec saved =
                caLamViecRepository.save(
                        caLamViec
                );

        return convertToResponse(saved);
    }

    // =====================================================
    // CẬP NHẬT LỊCH
    // =====================================================

    @Override
    @Transactional
    public CaLamViecResponse update(
            Integer id,
            CaLamViecRequest request
    ) {
        validateRequest(request);

        CaLamViec caLamViec =
                findCaLamViecById(id);

        NhanVien bacSi =
                findDoctorById(
                        request.getMaBacSi()
                );

        ViTriPhong phong = findRoomById(request.getMaPhong());

        String caLam =
                normalizeCaLam(
                        request.getCaLam()
                );

        validateScheduleConflict(
                bacSi.getId(),
                request.getNgayLam(),
                caLam,
                id
        );

        String trangThaiMoi =
                normalizeTrangThai(
                        request.getTrangThai()
                );

        if (isExpired(request.getNgayLam(), caLam, LocalDateTime.now())) {
            caLamViec.setTrangThai("KET_THUC");
            caLamViecRepository.save(caLamViec);
            if (!"KET_THUC".equals(trangThaiMoi)) {
                throw new RuntimeException(
                        "Ca làm đã quá giờ kết thúc và không thể xác nhận lại"
                );
            }
        }

        validateStatusTransition(
                caLamViec,
                request.getNgayLam(),
                trangThaiMoi
        );

        if ("DANG_KHAM".equals(trangThaiMoi)) {
            validateShiftStart(request.getNgayLam(), caLam,
                    LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
        }

        caLamViec.setBacSi(bacSi);
        caLamViec.setNgayLam(
                request.getNgayLam()
        );
        caLamViec.setCaLam(caLam);
        caLamViec.setPhong(phong);
        caLamViec.setTrangThai(
                trangThaiMoi
        );

        CaLamViec updated =
                caLamViecRepository.save(
                        caLamViec
                );

        return convertToResponse(updated);
    }

    // =====================================================
    // XÓA LỊCH
    // =====================================================

    @Override
    @Transactional
    public void delete(Integer id) {
        CaLamViec caLamViec =
                findCaLamViecById(id);

        caLamViecRepository.delete(
                caLamViec
        );
    }

    // =====================================================
    // KIỂM TRA TRÙNG LỊCH
    // =====================================================

    void validateShiftStart(LocalDate date, String shift, LocalDateTime now) {
        LocalTime start = "CHIEU".equals(shift) ? LocalTime.of(13, 0) : LocalTime.of(7, 0);
        LocalTime end = "SANG".equals(shift) ? LocalTime.of(11, 30) : LocalTime.of(17, 0);
        if (!date.equals(now.toLocalDate()) || now.toLocalTime().isBefore(start)) {
            throw new IllegalArgumentException("Chưa đến giờ bắt đầu ca làm (" + start + ")");
        }
        if (!now.toLocalTime().isBefore(end)) {
            throw new IllegalArgumentException("Ca làm đã kết thúc");
        }
    }

    private void validateScheduleConflict(
            Integer maBacSi,
            LocalDate ngayLam,
            String caLamMoi,
            Integer currentId
    ) {
        List<CaLamViec> lichTrongNgay =
                caLamViecRepository
                        .findByBacSi_IdAndNgayLam(
                                maBacSi,
                                ngayLam
                        );

        for (CaLamViec lichCu : lichTrongNgay) {
            if (
                    currentId != null
                            && currentId.equals(
                            lichCu.getId()
                    )
            ) {
                continue;
            }

            String caCu =
                    normalizeCaLam(
                            lichCu.getCaLam()
                    );

            // Không được tạo trùng đúng ca
            if (caCu.equals(caLamMoi)) {
                throw new RuntimeException(
                        "Bác sĩ đã có lịch trong ca này"
                );
            }

            /*
             * CA_NGAY chiếm cả sáng và chiều.
             * Không được xếp CA_NGAY cùng SANG hoặc CHIEU.
             */
            if (
                    "CA_NGAY".equals(caCu)
                            || "CA_NGAY".equals(
                            caLamMoi
                    )
            ) {
                throw new RuntimeException(
                        "Ca nguyên ngày không thể xếp cùng ca sáng hoặc ca chiều"
                );
            }
        }
    }

    // =====================================================
    // TÌM BÁC SĨ
    // =====================================================

    private NhanVien findDoctorById(
            Integer id
    ) {
        NhanVien nhanVien =
                nhanVienRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy bác sĩ có ID: "
                                                + id
                                )
                        );

        TaiKhoan taiKhoan =
                nhanVien.getTaiKhoan();

        if (
                taiKhoan == null
                        || taiKhoan.getVaiTro() == null
                        || !"BAC_SI".equalsIgnoreCase(
                        taiKhoan.getVaiTro()
                )
        ) {
            throw new RuntimeException(
                    "Nhân viên được chọn không phải bác sĩ"
            );
        }

        if (
                taiKhoan.getTrangThai() != null
                        && taiKhoan
                        .getTrangThai()
                        .intValue() != 1
        ) {
            throw new RuntimeException(
                    "Tài khoản bác sĩ đang bị khóa"
            );
        }

        return nhanVien;
    }

    // =====================================================
    // TÌM CA LÀM VIỆC
    // =====================================================

    private CaLamViec findCaLamViecById(
            Integer id
    ) {
        if (id == null) {
            throw new RuntimeException(
                    "ID ca làm việc không hợp lệ"
            );
        }

        return caLamViecRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy lịch làm việc có ID: "
                                        + id
                        )
                );
    }

    private ViTriPhong findRoomById(Integer id) {
        if (id == null) {
            throw new RuntimeException("Vui lòng chọn phòng khám");
        }

        return viTriPhongRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy phòng khám có ID: " + id
                        )
                );
    }

    // =====================================================
    // VALIDATE REQUEST
    // =====================================================

    private void validateRequest(
            CaLamViecRequest request
    ) {
        if (request == null) {
            throw new RuntimeException(
                    "Dữ liệu lịch làm việc không được để trống"
            );
        }

        if (request.getMaBacSi() == null) {
            throw new RuntimeException(
                    "Vui lòng chọn bác sĩ"
            );
        }

        if (request.getNgayLam() == null) {
            throw new RuntimeException(
                    "Ngày làm không được để trống"
            );
        }

        if (request.getNgayLam().isBefore(LocalDate.now())) {
            throw new RuntimeException(
                    "Không được tạo hoặc cập nhật lịch làm việc trong quá khứ"
            );
        }

        if (
                request.getCaLam() == null
                        || request.getCaLam().isBlank()
        ) {
            throw new RuntimeException(
                    "Ca làm không được để trống"
            );
        }

        String caLam =
                normalizeCaLam(
                        request.getCaLam()
                );

        if (!CAC_CA_HOP_LE.contains(caLam)) {
            throw new RuntimeException(
                    "Ca làm chỉ gồm SANG, CHIEU hoặc CA_NGAY"
            );
        }

        if (request.getMaPhong() == null) {
            throw new RuntimeException(
                    "Vui lòng chọn phòng khám"
            );
        }

        String trangThai =
                normalizeTrangThai(
                        request.getTrangThai()
                );

        if (
                !CAC_TRANG_THAI_HOP_LE.contains(
                        trangThai
                )
        ) {
            throw new RuntimeException(
                    "Trạng thái lịch làm việc không hợp lệ"
            );
        }
    }

    private void validateStatusTransition(
            CaLamViec currentSchedule,
            LocalDate newDate,
            String newStatus
    ) {
        if (!CAC_TRANG_THAI_HOP_LE.contains(newStatus)) {
            throw new RuntimeException(
                    "Trạng thái lịch làm việc không hợp lệ"
            );
        }

        LocalDate today = LocalDate.now();

        if (
                newDate.isAfter(today)
                        && !"CHO_BAT_DAU".equals(newStatus)
        ) {
            throw new RuntimeException(
                    "Lịch trong tương lai chỉ được ở trạng thái Chờ bắt đầu"
            );
        }

        String oldStatus =
                normalizeTrangThai(
                        currentSchedule.getTrangThai()
                );

        if (
                "KET_THUC".equals(oldStatus)
                        && !"KET_THUC".equals(newStatus)
        ) {
            throw new RuntimeException(
                    "Lịch đã kết thúc không thể chuyển về trạng thái trước đó"
            );
        }

        if (
                "DANG_KHAM".equals(oldStatus)
                        && "CHO_BAT_DAU".equals(newStatus)
        ) {
            throw new RuntimeException(
                    "Lịch đang khám không thể chuyển về Chờ bắt đầu"
            );
        }
    }

    private String normalizeCaLam(
            String caLam
    ) {
        if (caLam == null) {
            return null;
        }

        return caLam
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private String normalizeTrangThai(
            String trangThai
    ) {
        if (
                trangThai == null
                        || trangThai.isBlank()
        ) {
            return "CHO_BAT_DAU";
        }

        return trangThai
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private void endExpiredShifts(
            List<CaLamViec> shifts,
            LocalDateTime now
    ) {
        shifts.stream()
                .filter(shift -> !"KET_THUC".equals(normalizeTrangThai(shift.getTrangThai())))
                .filter(shift -> isExpired(shift.getNgayLam(), shift.getCaLam(), now))
                .forEach(shift -> {
                    shift.setTrangThai("KET_THUC");
                    caLamViecRepository.save(shift);
                });
    }

    private boolean isExpired(
            LocalDate date,
            String shift,
            LocalDateTime now
    ) {
        if (date == null || shift == null) {
            return false;
        }

        LocalTime endTime = switch (normalizeCaLam(shift)) {
            case "SANG" -> LocalTime.of(11, 30);
            case "CHIEU", "CA_NGAY" -> LocalTime.of(17, 0);
            default -> null;
        };

        if (endTime == null) {
            return false;
        }
        if (date.isBefore(now.toLocalDate())) {
            return true;
        }
        return date.isEqual(now.toLocalDate())
                && !now.toLocalTime().isBefore(endTime);
    }

    // =====================================================
    // ENTITY -> RESPONSE
    // =====================================================

    private CaLamViecResponse convertToResponse(
            CaLamViec caLamViec
    ) {
        String caLam =
                normalizeCaLam(
                        caLamViec.getCaLam()
                );

        String tenCa;
        String gioBatDau;
        String gioKetThuc;
        int soLuongToiDa;

        switch (caLam) {
            case "SANG" -> {
                tenCa = "Ca sáng";
                gioBatDau = "07:00";
                gioKetThuc = "11:30";
                soLuongToiDa = MAX_PATIENTS_PER_SLOT;
            }

            case "CHIEU" -> {
                tenCa = "Ca chiều";
                gioBatDau = "13:00";
                gioKetThuc = "17:00";
                soLuongToiDa = MAX_PATIENTS_PER_SLOT;
            }

            case "CA_NGAY" -> {
                tenCa = "Ca nguyên ngày";
                gioBatDau = "07:00";
                gioKetThuc = "17:00";
                soLuongToiDa = MAX_PATIENTS_PER_SLOT;
            }

            default -> {
                tenCa = caLam;
                gioBatDau = "";
                gioKetThuc = "";
                soLuongToiDa = 0;
            }
        }

        NhanVien bacSi =
                caLamViec.getBacSi();
        ViTriPhong phong = caLamViec.getPhong();

        return CaLamViecResponse.builder()
                .id(caLamViec.getId())
                .maBacSi(
                        bacSi != null
                                ? bacSi.getId()
                                : null
                )
                .tenBacSi(
                        bacSi != null
                                ? bacSi.getHoTen()
                                : "Không xác định"
                )
                .ngayLam(
                        caLamViec.getNgayLam()
                )
                .caLam(caLam)
                .tenCa(tenCa)
                .gioBatDau(gioBatDau)
                .gioKetThuc(gioKetThuc)
                .soLuongToiDa(
                        soLuongToiDa
                )
                .maPhong(
                        phong != null
                                ? phong.getId()
                                : null
                )
                .phongKham(
                        caLamViec.getTenPhongHienThi()
                )
                .trangThai(
                        caLamViec.getTrangThai()
                )
                .build();
    }
}
