package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.repository.SoThuTuRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SoThuTuAllocatorTest {

    @Mock
    private SoThuTuRepository repository;

    @Test
    void allocatesNextNumberWithinDoctorDateAndShift() {
        SoThuTuAllocator allocator = new SoThuTuAllocator(repository);
        NhanVien doctor = NhanVien.builder().id(2).build();
        LichHen appointment = appointment(16, doctor, "13:30 - 14:30");
        SoThuTu existing = SoThuTu.builder().soThuTu(1).caLam("CHIEU").build();

        when(repository.findByLichHenId(16)).thenReturn(Optional.empty());
        when(repository.findForNumberAllocation(2, appointment.getNgayHen(), "CHIEU"))
                .thenReturn(List.of(existing));
        when(repository.save(any(SoThuTu.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SoThuTu result = allocator.allocate(appointment, "CHO_XAC_NHAN");

        assertEquals(2, result.getSoThuTu());
        assertEquals("CHIEU", result.getCaLam());
        assertEquals("CHO_XAC_NHAN", result.getTrangThai());
    }

    @Test
    void morningAndAfternoonHaveIndependentNumberSequences() {
        SoThuTuAllocator allocator = new SoThuTuAllocator(repository);
        NhanVien doctor = NhanVien.builder().id(2).build();
        LichHen afternoon = appointment(17, doctor, "13:30 - 14:30");

        when(repository.findByLichHenId(17)).thenReturn(Optional.empty());
        when(repository.findForNumberAllocation(2, afternoon.getNgayHen(), "CHIEU"))
                .thenReturn(List.of());
        when(repository.save(any(SoThuTu.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(1, allocator.allocate(afternoon, "CHO_XAC_NHAN").getSoThuTu());
    }

    @Test
    void repeatedPaymentCallbackReturnsExistingNumberWithoutCreatingDuplicate() {
        SoThuTuAllocator allocator = new SoThuTuAllocator(repository);
        LichHen appointment = appointment(16, NhanVien.builder().id(2).build(), "07:30 - 08:30");
        SoThuTu existing = SoThuTu.builder().id(9).lichHen(appointment).soThuTu(1).build();

        when(repository.findByLichHenId(16)).thenReturn(Optional.of(existing));

        assertSame(existing, allocator.allocate(appointment, "CHO_XAC_NHAN"));
        verify(repository, never()).save(any());
    }

    @Test
    void allocationFailureIsPropagatedSoPaymentCannotSilentlySucceed() {
        SoThuTuAllocator allocator = new SoThuTuAllocator(repository);
        LichHen appointment = appointment(16, NhanVien.builder().id(2).build(), "07:30 - 08:30");

        when(repository.findByLichHenId(16)).thenReturn(Optional.empty());
        when(repository.findForNumberAllocation(2, appointment.getNgayHen(), "SANG"))
                .thenThrow(new IllegalStateException("database unavailable"));

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> allocator.allocate(appointment, "CHO_XAC_NHAN")
        );
    }

    @Test
    void continuesQueueNumberAfterFirstFourPatientsInTheShift() {
        SoThuTuAllocator allocator = new SoThuTuAllocator(repository);
        LichHen appointment = appointment(20, NhanVien.builder().id(2).build(), "07:30 - 08:30");
        SoThuTu fourth = SoThuTu.builder().soThuTu(4).caLam("SANG").build();

        when(repository.findByLichHenId(20)).thenReturn(Optional.empty());
        when(repository.findForNumberAllocation(2, appointment.getNgayHen(), "SANG"))
                .thenReturn(List.of(fourth));

        when(repository.save(any(SoThuTu.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SoThuTu result = allocator.allocate(appointment, "CHO_XAC_NHAN");

        assertEquals(5, result.getSoThuTu());
    }

    private LichHen appointment(Integer id, NhanVien doctor, String time) {
        return LichHen.builder()
                .id(id)
                .benhNhan(BenhNhan.builder().id(id).build())
                .bacSi(doctor)
                .ngayHen(LocalDate.of(2026, 9, 2))
                .khungGio(time)
                .build();
    }
}
