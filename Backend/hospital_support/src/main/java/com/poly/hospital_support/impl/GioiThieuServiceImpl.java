package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.GioiThieu;
import com.poly.hospital_support.repository.GioiThieuRepository;
import com.poly.hospital_support.service.GioiThieuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GioiThieuServiceImpl implements GioiThieuService {

    private final GioiThieuRepository gioiThieuRepository;

    @Override
    public GioiThieu getIntroduction() {
        return gioiThieuRepository.findById(1)
                .orElseGet(() -> {
                    GioiThieu gt = GioiThieu.builder()
                            .id(1)
                            .tieuDe("HỆ THỐNG Y TẾ BỆNH VIỆN ĐA KHOA QUỐC TẾ")
                            .noiDung("<h2 style=\"text-align: center; color: #1e3a8a;\"><strong>HỆ THỐNG Y TẾ BỆNH VIỆN ĐA KHOA QUỐC TẾ</strong></h2>" +
                                    "<p style=\"text-align: center; font-style: italic; color: #4b5563;\">Hệ thống y tế hiện đại, uy tín hàng đầu — Nơi sức khỏe của bạn là ưu tiên số một</p>" +
                                    "<hr />" +
                                    "<p>Bệnh viện Đa khoa Quốc tế tự hào là một trong những cơ sở y tế hàng đầu Việt Nam cung cấp dịch vụ khám chữa bệnh chất lượng cao theo tiêu chuẩn quốc tế. Với triết lý <strong>\"Tận tâm vì sức khỏe người bệnh\"</strong>, chúng tôi không ngừng cải tiến quy trình, đầu tư trang thiết bị công nghệ hiện đại và quy tụ đội ngũ chuyên gia, y bác sĩ đầu ngành nhằm đem lại trải nghiệm y tế hoàn hảo nhất.</p>" +
                                    "<p>Bệnh viện được thiết kế theo mô hình bệnh viện thông minh, tối ưu hóa quy trình thủ tục qua cổng thông tin trực tuyến, kết hợp hệ thống khám đa khoa toàn diện và quản lý chuyên nghiệp.</p>")
                            .build();
                    return gioiThieuRepository.save(gt);
                });
    }
    @Override
    public GioiThieu updateIntroduction(
            GioiThieu gioiThieu) {

        if (gioiThieu == null) {
            throw new RuntimeException("Dữ liệu giới thiệu không được để trống");
        }

        String title = gioiThieu.getTieuDe() == null
                ? ""
                : gioiThieu.getTieuDe().trim();

        if (title.isBlank()) {
            throw new RuntimeException("Tiêu đề giới thiệu không được để trống");
        }

        if (!title.matches("^[\\p{L}\\p{N}\\s.,()\\-–—:]+$")) {
            throw new RuntimeException("Tiêu đề giới thiệu chứa ký tự không hợp lệ");
        }

        gioiThieu.setId(1);
        gioiThieu.setTieuDe(title);

        return gioiThieuRepository.save(gioiThieu);
    }

}