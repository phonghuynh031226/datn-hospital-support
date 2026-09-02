package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentExpirationServiceTest {

    @Mock private LichHenRepository lichHenRepository;
    @Mock private SoThuTuRepository soThuTuRepository;
    @Mock private BenhAnRepository benhAnRepository;
    @Mock private ThanhToanLichHenRepository thanhToanLichHenRepository;

    @InjectMocks
    private AppointmentExpirationService service;

    @Test
    void expiresAppointmentAfterSlotEndWhenExaminationNeverStarted() {
        LocalDate today = LocalDate.of(2026, 9, 1);
        LichHen appointment = LichHen.builder()
                .id(10)
                .ngayHen(today)
                .khungGio("08:00 - 08:30")
                .trangThai("CHO_XAC_NHAN")
                .build();
        ThanhToanLichHen payment = ThanhToanLichHen.builder()
                .lichHen(appointment)
                .soTien(new BigDecimal("350000"))
                .trangThai("CHO_THANH_TOAN")
                .build();
        when(lichHenRepository.findByNgayHenLessThanEqualAndTrangThaiIn(any(), any()))
                .thenReturn(List.of(appointment));
        when(soThuTuRepository.findByLichHenId(10)).thenReturn(Optional.empty());
        when(benhAnRepository.findByLichHenId(10)).thenReturn(Optional.empty());
        when(thanhToanLichHenRepository.findByLichHen_Id(10)).thenReturn(Optional.of(payment));

        int expired = service.expireOverdueAppointments(LocalDateTime.of(2026, 9, 1, 8, 31));

        assertEquals(1, expired);
        assertEquals("DA_HUY", appointment.getTrangThai());
        assertEquals("THAT_BAI", payment.getTrangThai());
        verify(lichHenRepository).save(appointment);
    }

    @Test
    void keepsAppointmentWhenExaminationIsInProgress() {
        LocalDate today = LocalDate.of(2026, 9, 1);
        LichHen appointment = LichHen.builder()
                .id(11)
                .ngayHen(today)
                .khungGio("08:00 - 08:30")
                .trangThai("DA_XAC_NHAN")
                .build();
        SoThuTu queue = SoThuTu.builder().trangThai("DANG_KHAM").build();
        when(lichHenRepository.findByNgayHenLessThanEqualAndTrangThaiIn(any(), any()))
                .thenReturn(List.of(appointment));
        when(soThuTuRepository.findByLichHenId(11)).thenReturn(Optional.of(queue));

        int expired = service.expireOverdueAppointments(LocalDateTime.of(2026, 9, 1, 8, 31));

        assertEquals(0, expired);
        assertEquals("DA_XAC_NHAN", appointment.getTrangThai());
        verify(lichHenRepository, never()).save(any());
    }

    @Test
    void cancelsPastDayAppointmentAndReleasesRoomWhenExaminationIsStillInProgress() {
        LichHen appointment = LichHen.builder()
                .id(12)
                .ngayHen(LocalDate.of(2026, 8, 31))
                .khungGio("16:30 - 17:30")
                .trangThai("DA_XAC_NHAN")
                .build();
        SoThuTu queue = SoThuTu.builder().trangThai("DANG_KHAM").build();
        when(lichHenRepository.findByNgayHenLessThanEqualAndTrangThaiIn(any(), any()))
                .thenReturn(List.of(appointment));
        when(soThuTuRepository.findByLichHenId(12)).thenReturn(Optional.of(queue));
        when(thanhToanLichHenRepository.findByLichHen_Id(12)).thenReturn(Optional.empty());

        int expired = service.expireOverdueAppointments(LocalDateTime.of(2026, 9, 1, 7, 0));

        assertEquals(1, expired);
        assertEquals("DA_HUY", appointment.getTrangThai());
        assertEquals("HOAN_THANH", queue.getTrangThai());
        verify(lichHenRepository).save(appointment);
        verify(soThuTuRepository).save(queue);
    }
}
