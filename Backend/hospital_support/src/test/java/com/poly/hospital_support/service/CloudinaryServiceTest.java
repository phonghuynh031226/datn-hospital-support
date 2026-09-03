package com.poly.hospital_support.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.poly.hospital_support.impl.CloudinaryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @InjectMocks
    private CloudinaryServiceImpl cloudinaryService;

    @BeforeEach
    void setUp() {
        lenient().when(cloudinary.uploader()).thenReturn(uploader);
    }

    @Test
    void uploadImage_Success() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.jpg",
                "image/jpeg",
                "dummy image content".getBytes()
        );

        Map<String, Object> mockResult = Map.of(
                "public_id", "hospital_support/news/test_123",
                "secure_url", "https://res.cloudinary.com/hn9iwpgl/image/upload/v123/hospital_support/news/test_123.jpg"
        );

        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(mockResult);

        Map<String, Object> result = cloudinaryService.uploadImage(file, "hospital_support/news");

        assertNotNull(result);
        assertEquals("hospital_support/news/test_123", result.get("public_id"));
        assertEquals("https://res.cloudinary.com/hn9iwpgl/image/upload/v123/hospital_support/news/test_123.jpg", result.get("secure_url"));
        verify(uploader, times(1)).upload(any(byte[].class), anyMap());
    }

    @Test
    void uploadImage_ThrowsException_WhenFileEmpty() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.jpg",
                "image/jpeg",
                new byte[0]
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> cloudinaryService.uploadImage(emptyFile, "hospital_support/news")
        );

        assertEquals("Vui lòng chọn file hình ảnh", ex.getMessage());
    }

    @Test
    void uploadImage_ThrowsException_WhenInvalidContentType() {
        MockMultipartFile textFile = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "hello world".getBytes()
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> cloudinaryService.uploadImage(textFile, "hospital_support/news")
        );

        assertTrue(ex.getMessage().contains("không phải là định dạng hình ảnh hợp lệ"));
    }

    @Test
    void deleteImage_CallsDestroy() throws IOException {
        when(uploader.destroy(eq("hospital_support/news/sample"), anyMap())).thenReturn(Map.of("result", "ok"));

        cloudinaryService.deleteImage("hospital_support/news/sample");

        verify(uploader, times(1)).destroy(eq("hospital_support/news/sample"), anyMap());
    }
}
