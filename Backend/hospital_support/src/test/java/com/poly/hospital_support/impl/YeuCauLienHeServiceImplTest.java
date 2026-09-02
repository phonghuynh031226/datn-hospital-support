package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.ThongTinLienHe;
import com.poly.hospital_support.entity.YeuCauLienHe;
import com.poly.hospital_support.repository.ThongTinLienHeRepository;
import com.poly.hospital_support.repository.YeuCauLienHeRepository;
import com.poly.hospital_support.service.EmailService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class YeuCauLienHeServiceImplTest {

    @Test
    void savesInquiryAndEmailsConfiguredHospitalAddress() {
        YeuCauLienHeRepository inquiryRepository = mock(YeuCauLienHeRepository.class);
        ThongTinLienHeRepository contactRepository = mock(ThongTinLienHeRepository.class);
        EmailService emailService = mock(EmailService.class);
        YeuCauLienHeServiceImpl service = new YeuCauLienHeServiceImpl(
                inquiryRepository, contactRepository, emailService);
        YeuCauLienHe inquiry = YeuCauLienHe.builder()
                .hoTen("Nguyễn Văn A")
                .soDienThoai("0912345678")
                .email("a@example.com")
                .chuDe("BHYT")
                .noiDung("Tôi cần được hỗ trợ")
                .build();
        when(contactRepository.findAll()).thenReturn(List.of(
                ThongTinLienHe.builder().email("lienhe@hospital.vn").build()));
        when(inquiryRepository.save(inquiry)).thenReturn(inquiry);

        YeuCauLienHe result = service.submitInquiry(inquiry);

        assertEquals(inquiry, result);
        verify(emailService).sendSimpleEmail(
                "lienhe@hospital.vn",
                "[Liên hệ bệnh viện] BHYT",
                "Họ và tên: Nguyễn Văn A\n"
                        + "Số điện thoại: 0912345678\n"
                        + "Email: a@example.com\n"
                        + "Chủ đề: BHYT\n\n"
                        + "Nội dung:\nTôi cần được hỗ trợ"
        );
    }

    @Test
    void rejectsInquiryWhenHospitalEmailIsNotConfigured() {
        YeuCauLienHeRepository inquiryRepository = mock(YeuCauLienHeRepository.class);
        ThongTinLienHeRepository contactRepository = mock(ThongTinLienHeRepository.class);
        EmailService emailService = mock(EmailService.class);
        YeuCauLienHeServiceImpl service = new YeuCauLienHeServiceImpl(
                inquiryRepository, contactRepository, emailService);
        when(contactRepository.findAll()).thenReturn(List.of(
                ThongTinLienHe.builder().email(" ").build()));

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> service.submitInquiry(YeuCauLienHe.builder().noiDung("Hỗ trợ").build()));

        assertEquals("Chưa cấu hình email tiếp nhận liên hệ của bệnh viện", error.getMessage());
        verify(inquiryRepository, never()).save(any());
        verify(emailService, never()).sendSimpleEmail(any(), any(), any());
    }
}
