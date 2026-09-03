package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.repository.SoThuTuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SoThuTuAllocator {

    private final SoThuTuRepository repository;

    public SoThuTu allocate(LichHen appointment, String status) {
        if (appointment == null || appointment.getId() == null) {
            throw new IllegalArgumentException("Lịch hẹn không hợp lệ để cấp số thứ tự");
        }

        return repository.findByLichHenId(appointment.getId()).orElseGet(() -> {
            if (appointment.getBacSi() == null || appointment.getBacSi().getId() == null) {
                throw new IllegalStateException("Lịch hẹn chưa có bác sĩ để cấp số thứ tự");
            }

            String shift = resolveShift(appointment.getKhungGio());
            List<SoThuTu> allocated = repository.findForNumberAllocation(
                    appointment.getBacSi().getId(), appointment.getNgayHen(), shift);
            int nextNumber = allocated.isEmpty() ? 1 : allocated.get(0).getSoThuTu() + 1;

            SoThuTu queueNumber = SoThuTu.builder()
                    .lichHen(appointment)
                    .benhNhan(appointment.getBenhNhan())
                    .bacSi(appointment.getBacSi())
                    .ngayKham(appointment.getNgayHen())
                    .caLam(shift)
                    .soThuTu(nextNumber)
                    .lanKham("KHAM_MOI")
                    .trangThai(status)
                    .build();
            return repository.save(queueNumber);
        });
    }

    static String resolveShift(String timeSlot) {
        if (timeSlot == null || timeSlot.isBlank()) return "SANG";
        try {
            int hour = Integer.parseInt(timeSlot.trim().split(":")[0]);
            return hour >= 12 ? "CHIEU" : "SANG";
        } catch (RuntimeException ignored) {
            return "SANG";
        }
    }
}
