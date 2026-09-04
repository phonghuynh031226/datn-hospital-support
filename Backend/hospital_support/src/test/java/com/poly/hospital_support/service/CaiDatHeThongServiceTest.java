package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.CaiDatHeThong;
import com.poly.hospital_support.impl.CaiDatHeThongServiceImpl;
import com.poly.hospital_support.repository.CaiDatHeThongRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CaiDatHeThongServiceTest {
    @Mock private CaiDatHeThongRepository repository;
    private CaiDatHeThongServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CaiDatHeThongServiceImpl(repository);
        when(repository.findById(1)).thenReturn(Optional.of(CaiDatHeThong.builder().id(1).build()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://res.cloudinary.com/hn9iwpgl/image/upload/v123/hospital_support/logo/test.png",
            "https://cdn.example.com/images/banner.png?version=2",
            "http://cdn.example.com/banner.png"
    })
    void savesExternalUrlsForLogoAndAllBanners(String url) {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CaiDatHeThong input = CaiDatHeThong.builder().tenBenhVien("Bệnh viện FPOLY")
                .duongDanLogo(" " + url + " ").banner1(url).banner2(url).banner3(url).build();
        CaiDatHeThong result = service.saveCaiDat(input);
        assertEquals(url, result.getDuongDanLogo());
        assertEquals(url, result.getBanner1());
        assertEquals(url, result.getBanner2());
        assertEquals(url, result.getBanner3());
    }

    @Test
    void preservesLegacyPathsAndAllowsRemovingImage() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CaiDatHeThong result = service.saveCaiDat(CaiDatHeThong.builder().tenBenhVien("FPOLY")
                .duongDanLogo("/images/logo/test.png").banner1("images/banner.png").banner2("").build());
        assertEquals("/images/logo/test.png", result.getDuongDanLogo());
        assertEquals("/images/banner.png", result.getBanner1());
        assertEquals("", result.getBanner2());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://", "https:///test.png", "https://bad host/test.png", "javascript:alert(1)", "file:///tmp/image.png"})
    void rejectsInvalidUrlsAsValidationErrors(String url) {
        assertThrows(IllegalArgumentException.class, () -> service.saveCaiDat(
                CaiDatHeThong.builder().tenBenhVien("FPOLY").duongDanLogo(url).build()));
        verify(repository, never()).save(any());
    }
}
