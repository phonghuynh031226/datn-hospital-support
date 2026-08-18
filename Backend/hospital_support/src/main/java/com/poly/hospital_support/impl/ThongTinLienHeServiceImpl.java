package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.ThongTinLienHe;
import com.poly.hospital_support.repository.ThongTinLienHeRepository;
import com.poly.hospital_support.service.ThongTinLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ThongTinLienHeServiceImpl implements ThongTinLienHeService {

    private final ThongTinLienHeRepository repository;

    @Override
    public ThongTinLienHe getThongTinLienHe() {
        return repository.findAll()
                .stream()
                .findFirst()
                .orElse(new ThongTinLienHe());
    }

    @Override
    public ThongTinLienHe updateThongTinLienHe(
            ThongTinLienHe thongTinLienHe) {

        if (thongTinLienHe == null) {
            throw new RuntimeException("Thông tin liên hệ không được để trống");
        }

        String diaChi = normalizeText(thongTinLienHe.getDiaChi());
        String phone = normalizeText(thongTinLienHe.getSoDienThoai());
        String email = normalizeText(thongTinLienHe.getEmail());
        String mapUrl = normalizeGoogleMapsEmbed(thongTinLienHe.getLinkBanDo());

        if (diaChi == null) {
            throw new RuntimeException("Địa chỉ không được để trống");
        }

        if (!diaChi.matches("^[\\p{L}\\p{N}\\s,./\\-]+$")) {
            throw new RuntimeException(
                    "Địa chỉ bệnh viện chứa ký tự không hợp lệ"
            );
        }

        if (phone == null || !phone.matches("^0[0-9]{9}$")) {
            throw new RuntimeException(
                    "Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0"
            );
        }

        if (email == null || !email.matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        )) {
            throw new RuntimeException("Email bệnh viện không đúng định dạng");
        }

        if (thongTinLienHe.getLinkBanDo() != null
                && !thongTinLienHe.getLinkBanDo().isBlank()
                && mapUrl == null) {
            throw new RuntimeException("Iframe/đường dẫn Google Maps không hợp lệ");
        }

        if (thongTinLienHe.getId() == null) {
            ThongTinLienHe old = repository.findAll()
                    .stream()
                    .findFirst()
                    .orElse(null);

            if (old != null) {
                thongTinLienHe.setId(old.getId());
            }
        }

        thongTinLienHe.setDiaChi(diaChi);
        thongTinLienHe.setSoDienThoai(phone);
        thongTinLienHe.setEmail(email.toLowerCase());
        thongTinLienHe.setGioLamViec(
                normalizeText(thongTinLienHe.getGioLamViec())
        );
        thongTinLienHe.setLinkBanDo(mapUrl == null ? "" : mapUrl);

        return repository.save(thongTinLienHe);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String result = value.trim();
        return result.isEmpty() ? null : result;
    }

    private String normalizeGoogleMapsEmbed(String value) {
        String text = normalizeText(value);
        if (text == null) {
            return null;
        }

        Pattern iframePattern = Pattern.compile(
                "<iframe[^>]*\\ssrc=[\\\"']([^\\\"']+)[\\\"'][^>]*>",
                Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = iframePattern.matcher(text);
        String urlValue = matcher.find() ? matcher.group(1) : text;

        try {
            URI uri = URI.create(urlValue);
            String host = uri.getHost();

            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null) {
                return null;
            }

            host = host.toLowerCase();
            if (host.equals("google.com")
                    || host.equals("www.google.com")
                    || host.equals("maps.google.com")
                    || host.endsWith(".google.com")) {
                return urlValue;
            }
        } catch (IllegalArgumentException ignored) {
        }

        return null;
    }

}