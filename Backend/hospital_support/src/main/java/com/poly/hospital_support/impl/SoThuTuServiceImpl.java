package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;
import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.service.SoThuTuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SoThuTuServiceImpl implements SoThuTuService {

    private final SoThuTuRepository soThuTuRepository;
    private final LichHenRepository lichHenRepository;
    private final BenhAnRepository benhAnRepository;

    private String getCaLamFromKhungGio(String khungGio) {
        if (khungGio == null) return "SANG";
        String startHour = khungGio.split(":")[0];
        try {
            int hour = Integer.parseInt(startHour.trim());
            if (hour >= 12) {
                return "CHIEU";
            }
        } catch (Exception e) {
            // Ignore
        }
        return "SANG";
    }

    private SoThuTuResponse mapToResponse(SoThuTu stt) {
        return SoThuTuResponse.builder()
                .id(stt.getId())
                .soThuTu(stt.getSoThuTu())
                .lanKham(stt.getLanKham())
                .trangThai(stt.getTrangThai())
                .lichHenId(stt.getLichHen().getId())
                .patientId(stt.getBenhNhan().getId())
                .patientName(stt.getBenhNhan().getHoTen())
                .doctorId(stt.getBacSi().getId())
                .doctorName(stt.getBacSi().getHoTen())
                .ngayKham(stt.getNgayKham())
                .ngayTao(stt.getNgayTao())
                .build();
    }

    @Override
    @Transactional
    public SoThuTuResponse createSoThuTu(SoThuTuRequest request) {
        LichHen lh = lichHenRepository.findById(request.getLichHenId())
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));

        if (!"DA_XAC_NHAN".equals(lh.getTrangThai())) {
            throw new RuntimeException("Lịch hẹn chưa được xác nhận thanh toán!");
        }

        soThuTuRepository.findByLichHenId(request.getLichHenId()).ifPresent(s -> {
            throw new RuntimeException("Số thứ tự đã được tạo cho lịch hẹn này!");
        });

        LocalDate today = lh.getNgayHen() != null ? lh.getNgayHen() : LocalDate.now();
        Integer maxStt = soThuTuRepository.findMaxSoThuTuByBacSiIdAndNgayKham(lh.getBacSi().getId(), today);
        int nextStt = (maxStt == null ? 0 : maxStt) + 1;

        SoThuTu stt = SoThuTu.builder()
                .lichHen(lh)
                .benhNhan(lh.getBenhNhan())
                .bacSi(lh.getBacSi())
                .ngayKham(today)
                .caLam(getCaLamFromKhungGio(lh.getKhungGio()))
                .soThuTu(nextStt)
                .lanKham("KHAM_MOI")
                .trangThai("CHO_GOI")
                .build();
        stt = soThuTuRepository.save(stt);

        if (!benhAnRepository.existsByLichHenId(lh.getId())) {
            BenhAn ba = BenhAn.builder()
                    .lichHen(lh)
                    .benhNhan(lh.getBenhNhan())
                    .bacSi(lh.getBacSi())
                    .trieuChung(lh.getTrieuChung())
                    .trangThai("CHO_KHAM")
                    .build();
            benhAnRepository.save(ba);
        }

        return mapToResponse(stt);
    }

    @Override
    public List<SoThuTuResponse> getQueueByDoctorAndDate(Integer bacSiId, LocalDate ngayKham) {
        if (ngayKham == null) {
            ngayKham = LocalDate.now();
        }
        return soThuTuRepository.findByBacSiIdAndNgayKhamOrderBySoThuTuAsc(bacSiId, ngayKham)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SoThuTuResponse callPatient(Integer id) {
        SoThuTu stt = soThuTuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Số thứ tự không tồn tại!"));
        if (!"CHO_GOI".equals(stt.getTrangThai())) {
            throw new RuntimeException("Bệnh nhân đã được gọi hoặc đã hoàn thành!");
        }
        stt.setTrangThai("DANG_KHAM");
        stt = soThuTuRepository.save(stt);
        return mapToResponse(stt);
    }

    @Override
    @Transactional
    public SoThuTuResponse completeQueue(Integer id) {
        SoThuTu stt = soThuTuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Số thứ tự không tồn tại!"));
        stt.setTrangThai("HOAN_THANH");
        stt = soThuTuRepository.save(stt);
        return mapToResponse(stt);
    }

    @Override
    public SoThuTuResponse getSoThuTuById(Integer id) {
        SoThuTu stt = soThuTuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Số thứ tự không tồn tại!"));
        return mapToResponse(stt);
    }

    @Override
    public Map<String, Object> getQueueSummary(Integer bacSiId, LocalDate ngayKham) {
        if (ngayKham == null) {
            ngayKham = LocalDate.now();
        }
        List<SoThuTu> queue = soThuTuRepository.findByBacSiIdAndNgayKhamOrderBySoThuTuAsc(bacSiId, ngayKham);
        int choGoi = 0, dangKham = 0, hoanThanh = 0;
        for (SoThuTu stt : queue) {
            switch (stt.getTrangThai()) {
                case "CHO_GOI": choGoi++; break;
                case "DANG_KHAM": dangKham++; break;
                case "HOAN_THANH": hoanThanh++; break;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("doctorId", bacSiId);
        result.put("ngayKham", ngayKham);
        result.put("soBenhNhanCho", choGoi);
        result.put("soBenhNhanDangKham", dangKham);
        result.put("soBenhNhanHoanThanh", hoanThanh);
        result.put("tongBenhNhan", queue.size());
        return result;
    }
}