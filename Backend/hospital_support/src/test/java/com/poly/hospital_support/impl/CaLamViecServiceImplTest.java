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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaLamViecServiceImplTest {

    @Mock
    private CaLamViecRepository caLamViecRepository;

    @Mock
    private NhanVienRepository nhanVienRepository;

    @Mock
    private ViTriPhongRepository viTriPhongRepository;

    @InjectMocks
    private CaLamViecServiceImpl service;

    @Test
    void createStoresRoomRelationAndReturnsRoomDetails() {
        TaiKhoan account = TaiKhoan.builder()
                .vaiTro("BAC_SI")
                .trangThai((byte) 1)
                .build();
        NhanVien doctor = NhanVien.builder()
                .id(11)
                .hoTen("Nguyễn Minh Khôi")
                .taiKhoan(account)
                .build();
        ViTriPhong room = ViTriPhong.builder()
                .id(7)
                .soPhong("101")
                .tenPhong("Phòng khám Tim mạch")
                .build();

        CaLamViecRequest request = new CaLamViecRequest();
        request.setMaBacSi(11);
        request.setNgayLam(LocalDate.now().plusDays(1));
        request.setCaLam("SANG");
        request.setMaPhong(7);

        when(nhanVienRepository.findById(11)).thenReturn(Optional.of(doctor));
        when(viTriPhongRepository.findById(7)).thenReturn(Optional.of(room));
        when(caLamViecRepository.findByBacSi_IdAndNgayLam(11, request.getNgayLam()))
                .thenReturn(List.of());
        when(caLamViecRepository.save(any(CaLamViec.class))).thenAnswer(invocation -> {
            CaLamViec saved = invocation.getArgument(0);
            saved.setId(99);
            return saved;
        });

        CaLamViecResponse response = service.create(request);

        assertEquals(7, response.getMaPhong());
        assertEquals("101 - Phòng khám Tim mạch", response.getPhongKham());
        assertEquals(4, response.getSoLuongToiDa());
    }

    @Test
    void createRejectsUnknownRoom() {
        TaiKhoan account = TaiKhoan.builder()
                .vaiTro("BAC_SI")
                .trangThai((byte) 1)
                .build();
        NhanVien doctor = NhanVien.builder()
                .id(11)
                .taiKhoan(account)
                .build();

        CaLamViecRequest request = new CaLamViecRequest();
        request.setMaBacSi(11);
        request.setNgayLam(LocalDate.now().plusDays(1));
        request.setCaLam("SANG");
        request.setMaPhong(999);

        when(nhanVienRepository.findById(11)).thenReturn(Optional.of(doctor));
        when(viTriPhongRepository.findById(999)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.create(request)
        );

        assertEquals("Không tìm thấy phòng khám có ID: 999", exception.getMessage());
        verify(caLamViecRepository, never()).save(any());
    }

    @Test
    void getAllEndsUnconfirmedShiftAfterItsTimeHasPassed() {
        CaLamViec expiredShift = CaLamViec.builder()
                .id(25)
                .ngayLam(LocalDate.now().minusDays(1))
                .caLam("CHIEU")
                .trangThai("CHO_BAT_DAU")
                .build();

        when(caLamViecRepository.findAllByOrderByNgayLamDescIdDesc())
                .thenReturn(List.of(expiredShift));
        when(caLamViecRepository.save(any(CaLamViec.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<CaLamViecResponse> result = service.getAll(null, null);

        assertEquals("KET_THUC", result.get(0).getTrangThai());
        assertEquals("KET_THUC", expiredShift.getTrangThai());
    }
}
