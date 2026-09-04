package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.NhanVienRequest;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.impl.NhanVienServiceImpl;
import com.poly.hospital_support.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class StaffProfileImageTest {
    private NhanVienRepository repository;
    private NhanVienServiceImpl service;
    private NhanVienRequest request;

    @BeforeEach
    void setup() {
        repository = mock(NhanVienRepository.class);
        service = new NhanVienServiceImpl(repository, mock(TaiKhoanRepository.class), mock(BacSiKhoaRepository.class));
        TaiKhoan account = new TaiKhoan();
        account.setId(1);
        account.setVaiTro("BAC_SI");
        NhanVien director = new NhanVien();
        director.setId(1);
        director.setTaiKhoan(account);
        when(repository.findById(1)).thenReturn(Optional.of(director));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        request = new NhanVienRequest();
        request.setVaiTro("BAC_SI");
        request.setHoTen("Nguyễn Văn An");
        request.setSoDienThoai("0987654321");
        request.setEmail("director@example.com");
    }

    @ParameterizedTest
    @CsvSource({
        "https://res.cloudinary.com/demo/image/upload/v123/director.jpg,https://res.cloudinary.com/demo/image/upload/v123/director.jpg",
        "/images/director.jpg,/images/director.jpg",
        "images/director.jpg,/images/director.jpg",
        "http://localhost:8080/images/director.jpg,/images/director.jpg",
        "'',"
    })
    void savesAndReturnsSupportedImage(String image, String expected) {
        request.setAnhNhanVien(image);
        assertEquals(expected, service.updateNhanVien(1, request).getAnhNhanVien());
        verify(repository).save(argThat(value -> java.util.Objects.equals(expected, value.getAnhNhanVien())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://", "https:///avatar.jpg", "https://bad host/avatar.jpg", "javascript:alert(1)", "file:///avatar.jpg"})
    void rejectsInvalidImage(String image) {
        request.setAnhNhanVien(image);
        assertThrows(RuntimeException.class, () -> service.updateNhanVien(1, request));
        verify(repository, never()).save(any());
    }
}
