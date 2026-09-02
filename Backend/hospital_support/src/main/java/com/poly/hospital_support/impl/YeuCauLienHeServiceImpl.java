package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.YeuCauLienHe;
import com.poly.hospital_support.repository.ThongTinLienHeRepository;
import com.poly.hospital_support.repository.YeuCauLienHeRepository;
import com.poly.hospital_support.service.EmailService;
import com.poly.hospital_support.service.YeuCauLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class YeuCauLienHeServiceImpl implements YeuCauLienHeService {

    private final YeuCauLienHeRepository yeuCauLienHeRepository;
    private final ThongTinLienHeRepository thongTinLienHeRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public YeuCauLienHe submitInquiry(YeuCauLienHe inquiry) {
        String hospitalEmail = thongTinLienHeRepository.findAll().stream()
                .map(contact -> contact.getEmail())
                .filter(email -> email != null && !email.isBlank())
                .findFirst()
                .map(String::trim)
                .orElseThrow(() -> new RuntimeException(
                        "Chưa cấu hình email tiếp nhận liên hệ của bệnh viện"));

        YeuCauLienHe saved = yeuCauLienHeRepository.save(inquiry);
        String subject = "[Liên hệ bệnh viện] " + valueOrDefault(inquiry.getChuDe(), "Không có chủ đề");
        String body = "Họ và tên: " + valueOrDefault(inquiry.getHoTen(), "Không cung cấp") + "\n"
                + "Số điện thoại: " + valueOrDefault(inquiry.getSoDienThoai(), "Không cung cấp") + "\n"
                + "Email: " + valueOrDefault(inquiry.getEmail(), "Không cung cấp") + "\n"
                + "Chủ đề: " + valueOrDefault(inquiry.getChuDe(), "Không có chủ đề") + "\n\n"
                + "Nội dung:\n" + valueOrDefault(inquiry.getNoiDung(), "");
        emailService.sendSimpleEmail(hospitalEmail, subject, body);
        return saved;
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
