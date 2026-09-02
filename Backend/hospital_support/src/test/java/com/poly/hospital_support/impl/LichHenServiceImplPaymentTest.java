package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.LichHenRequest;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.Khoa;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.*;
import com.poly.hospital_support.service.WebSocketNotificationService;
import com.poly.hospital_support.service.SoThuTuAllocator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LichHenServiceImplPaymentTest {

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

    @Test
    void createAppointmentStoresSelectedDepartmentFee() throws Exception {
        BenhNhan patient = BenhNhan.builder().id(8).hoTen("Nguyễn An").build();
        Khoa department = Khoa.builder()
                .id(4)
                .tenKhoa("Khoa Tim mạch")
                .giaKham(new BigDecimal("350000.00"))
                .build();
        LichHenRequest request = LichHenRequest.builder()
                .patientId(8)
                .ngayHen(LocalDate.now().plusDays(1))
                .khungGio("08:00 - 08:30")
                .phuongThucThanhToan("ONLINE")
                .build();
        request.setDepartmentId(4);

        when(benhNhanRepository.findById(8)).thenReturn(Optional.of(patient));
        when(lichHenRepository.existsByBenhNhanIdAndTrangThai(8, "CHO_XAC_NHAN")).thenReturn(false);
        when(lichHenRepository.existsDuplicatePatientSlot(any(), any(), any(), any())).thenReturn(false);
        when(khoaRepository.findById(4)).thenReturn(Optional.of(department));
        when(lichHenRepository.save(any(LichHen.class))).thenAnswer(invocation -> {
            LichHen saved = invocation.getArgument(0);
            saved.setId(21);
            return saved;
        });
        when(thanhToanLichHenRepository.save(any(ThanhToanLichHen.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhToanLichHenRepository.findByLichHen_Id(21)).thenReturn(Optional.empty());
        when(soThuTuRepository.findByLichHenId(21)).thenReturn(Optional.empty());

        service.createAppointment(request);

        ArgumentCaptor<ThanhToanLichHen> paymentCaptor = ArgumentCaptor.forClass(ThanhToanLichHen.class);
        org.mockito.Mockito.verify(thanhToanLichHenRepository).save(paymentCaptor.capture());
        assertEquals(new BigDecimal("350000.00"), paymentCaptor.getValue().getSoTien());
    }
}
