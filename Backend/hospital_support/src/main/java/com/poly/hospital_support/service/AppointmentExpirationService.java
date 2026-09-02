package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentExpirationService {

    private static final List<String> EXPIRABLE_STATUSES = List.of("CHO_XAC_NHAN", "DA_XAC_NHAN");
    private static final Set<String> PROTECTED_QUEUE_STATUSES = Set.of("DANG_KHAM", "HOAN_THANH");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm");

    private final LichHenRepository lichHenRepository;
    private final SoThuTuRepository soThuTuRepository;
    private final BenhAnRepository benhAnRepository;
    private final ThanhToanLichHenRepository thanhToanLichHenRepository;

    @Scheduled(fixedDelayString = "${appointments.expiration-check-ms:60000}")
    @Transactional
    public void expireOverdueAppointments() {
        int expired = expireOverdueAppointments(LocalDateTime.now());
        if (expired > 0) {
            log.info("Đã tự động hủy {} lịch hẹn quá hạn", expired);
        }
    }

    int expireOverdueAppointments(LocalDateTime now) {
        int expired = 0;
        List<LichHen> candidates = lichHenRepository
                .findByNgayHenLessThanEqualAndTrangThaiIn(now.toLocalDate(), EXPIRABLE_STATUSES);

        for (LichHen appointment : candidates) {
            if (!isPastSlotEnd(appointment, now)) {
                continue;
            }

            Optional<SoThuTu> queue = soThuTuRepository.findByLichHenId(appointment.getId());
            boolean isPastDay = appointment.getNgayHen().isBefore(now.toLocalDate());
            boolean isStaleExamination = isPastDay
                    && queue.map(SoThuTu::getTrangThai).map("DANG_KHAM"::equals).orElse(false);

            if (isStaleExamination) {
                queue.get().setTrangThai("HOAN_THANH");
                soThuTuRepository.save(queue.get());
            } else if (isExaminationActiveOrCompleted(appointment.getId())) {
                continue;
            }

            appointment.setTrangThai("DA_HUY");
            lichHenRepository.save(appointment);
            thanhToanLichHenRepository.findByLichHen_Id(appointment.getId()).ifPresent(payment -> {
                if ("CHO_THANH_TOAN".equals(payment.getTrangThai())) {
                    payment.setTrangThai("THAT_BAI");
                    thanhToanLichHenRepository.save(payment);
                }
            });
            expired++;
        }
        return expired;
    }

    private boolean isPastSlotEnd(LichHen appointment, LocalDateTime now) {
        if (appointment.getNgayHen() == null || appointment.getNgayHen().isAfter(now.toLocalDate())) {
            return false;
        }
        if (appointment.getNgayHen().isBefore(now.toLocalDate())) {
            return true;
        }
        if (appointment.getKhungGio() == null || appointment.getKhungGio().isBlank()) {
            return false;
        }
        String[] parts = appointment.getKhungGio().trim().split("\\s*-\\s*");
        String endTimeText = parts.length >= 2 ? parts[parts.length - 1] : parts[0];
        try {
            LocalTime endTime = LocalTime.parse(endTimeText.trim(), TIME_FORMATTER);
            return now.toLocalTime().isAfter(endTime);
        } catch (DateTimeParseException exception) {
            log.warn("Không đọc được khung giờ '{}' của lịch hẹn ID {}",
                    appointment.getKhungGio(), appointment.getId());
            return false;
        }
    }

    private boolean isExaminationActiveOrCompleted(Integer appointmentId) {
        boolean protectedQueue = soThuTuRepository.findByLichHenId(appointmentId)
                .map(SoThuTu::getTrangThai)
                .map(PROTECTED_QUEUE_STATUSES::contains)
                .orElse(false);
        if (protectedQueue) {
            return true;
        }
        return benhAnRepository.findByLichHenId(appointmentId)
                .map(BenhAn::getTrangThai)
                .map("HOAN_THANH"::equals)
                .orElse(false);
    }
}
