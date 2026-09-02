package com.poly.hospital_support.impl;

import com.poly.hospital_support.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Override
    public void sendSimpleEmail(String toEmail, String subject, String body) {
        if (mailUsername == null || mailUsername.isBlank()
                || mailPassword == null || mailPassword.isBlank()) {
            throw new IllegalStateException("SMTP chưa được cấu hình MAIL_USERNAME và MAIL_PASSWORD");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Đã gửi email tới {}", maskEmail(toEmail));
        } catch (Exception e) {
            log.error("Không thể gửi email tới {}: {}", maskEmail(toEmail), e.getMessage());
            throw new IllegalStateException("Không thể gửi email qua SMTP", e);
        }
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String maskedLocal = local.length() <= 2
                ? "***"
                : local.substring(0, 2) + "***";
        return maskedLocal + email.substring(at);
    }
}
