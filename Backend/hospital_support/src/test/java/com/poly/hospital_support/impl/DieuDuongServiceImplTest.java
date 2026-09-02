package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.LichHenResponse;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.repository.*;
import com.poly.hospital_support.service.WebSocketNotificationService;
import com.poly.hospital_support.service.SoThuTuAllocator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DieuDuongServiceImplTest {

    @Mock LichHenRepository lichHenRepository;
    @Mock ThanhToanLichHenRepository thanhToanLichHenRepository;
    @Mock SoThuTuRepository soThuTuRepository;
    @Mock CaLamViecRepository caLamViecRepository;
    @Mock BacSiKhoaRepository bacSiKhoaRepository;
    @Mock YeuCauDichVuRepository yeuCauDichVuRepository;
    @Mock NhanVienRepository nhanVienRepository;
    @Mock TaiKhoanRepository taiKhoanRepository;
    @Mock BenhNhanRepository benhNhanRepository;
    @Mock BenhAnRepository benhAnRepository;
    @Mock KhoaRepository khoaRepository;
    @Mock WebSocketNotificationService wsNotificationService;
    @Mock SoThuTuAllocator soThuTuAllocator;

    @Test
    void getPhieuInRejectsAppointmentWithoutQueueNumber() {
        LichHen appointment = LichHen.builder().id(16).ngayHen(LocalDate.of(2026, 9, 2)).build();
        when(lichHenRepository.findById(16)).thenReturn(Optional.of(appointment));
        when(soThuTuRepository.findByLichHenId(16)).thenReturn(Optional.empty());

        RuntimeException error = assertThrows(RuntimeException.class, () -> service.getPhieuIn(16));

        assertEquals("Lịch hẹn chưa được cấp số thứ tự", error.getMessage());
    }

    @InjectMocks DieuDuongServiceImpl service;

    @Test
    void getLichHenReturnsOnlyAppointmentsOnSelectedDate() {
        LocalDate tomorrow = LocalDate.of(2026, 9, 2);
        LichHen todayAppointment = LichHen.builder()
                .id(1)
                .ngayHen(LocalDate.of(2026, 9, 1))
                .trangThai("CHO_XAC_NHAN")
                .build();
        LichHen tomorrowAppointment = LichHen.builder()
                .id(2)
                .ngayHen(tomorrow)
                .trangThai("CHO_XAC_NHAN")
                .build();

        when(lichHenRepository.findByNgayHenOrderByIdDesc(tomorrow))
                .thenReturn(List.of(tomorrowAppointment));

        List<LichHenResponse> result = service.getLichHen(
                null, tomorrow, null, null, null
        );

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).getId());
        assertEquals(tomorrow, result.get(0).getNgayHen());
    }

    @Test
    void rejectsCallingPatientFromAPreviousDay() {
        LichHen oldAppointment = LichHen.builder()
                .id(3)
                .ngayHen(LocalDate.now().minusDays(1))
                .trangThai("DA_XAC_NHAN")
                .build();
        when(lichHenRepository.findById(3)).thenReturn(Optional.of(oldAppointment));

        RuntimeException error = org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> service.chuyenLanKham(3, "KHAM_MOI", "DANG_KHAM")
        );

        assertEquals("Không thể gọi khám lịch hẹn không thuộc ngày hôm nay", error.getMessage());
    }
}
