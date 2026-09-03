package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.dto.LichHenResponse;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.repository.CaLamViecRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.KhoaRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.service.SoThuTuAllocator;
import com.poly.hospital_support.service.WebSocketNotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LichHenServiceImplGetByIdTest {

    @Mock private LichHenRepository lichHenRepository;
    @Mock private BenhNhanRepository benhNhanRepository;
    @Mock private NhanVienRepository nhanVienRepository;
    @Mock private ThanhToanLichHenRepository thanhToanLichHenRepository;
    @Mock private SoThuTuRepository soThuTuRepository;
    @Mock private CaLamViecRepository caLamViecRepository;
    @Mock private BacSiKhoaRepository bacSiKhoaRepository;
    @Mock private KhoaRepository khoaRepository;
    @Mock private BenhAnRepository benhAnRepository;
    @Mock private DonThuocRepository donThuocRepository;
    @Mock private CTDonThuocRepository ctDonThuocRepository;
    @Mock private ThuocRepository thuocRepository;
    @Mock private WebSocketNotificationService wsNotificationService;
    @Mock private SoThuTuAllocator soThuTuAllocator;

    @InjectMocks
    private LichHenServiceImpl service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAppointmentByIdReturnsAppointmentOwnedByCurrentPatient() {
        authenticatePatient(7);
        LichHen appointment = appointment(15, 7);
        when(lichHenRepository.findById(15)).thenReturn(Optional.of(appointment));
        when(thanhToanLichHenRepository.findByLichHen_Id(15)).thenReturn(Optional.empty());
        when(soThuTuRepository.findByLichHenId(15)).thenReturn(Optional.empty());

        LichHenResponse response = service.getAppointmentById(15);

        assertEquals(15, response.getId());
        assertEquals(3, response.getPatientId());
        assertEquals("Nguyễn An", response.getPatientName());
    }

    @Test
    void getAppointmentByIdRejectsAppointmentOwnedByAnotherPatient() {
        authenticatePatient(7);
        when(lichHenRepository.findById(15)).thenReturn(Optional.of(appointment(15, 8)));

        assertThrows(AccessDeniedException.class, () -> service.getAppointmentById(15));
    }

    private void authenticatePatient(Integer accountId) {
        AuthResponse account = AuthResponse.builder()
                .id(accountId)
                .role("BENH_NHAN")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(account, null)
        );
    }

    private LichHen appointment(Integer appointmentId, Integer accountId) {
        TaiKhoan account = TaiKhoan.builder().id(accountId).build();
        BenhNhan patient = BenhNhan.builder()
                .id(3)
                .taiKhoan(account)
                .hoTen("Nguyễn An")
                .build();
        return LichHen.builder()
                .id(appointmentId)
                .benhNhan(patient)
                .ngayHen(LocalDate.of(2026, 9, 3))
                .khungGio("08:30 - 09:30")
                .trangThai("DA_XAC_NHAN")
                .build();
    }
}
