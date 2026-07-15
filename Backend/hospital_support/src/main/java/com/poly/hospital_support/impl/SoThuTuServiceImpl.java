package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.service.SoThuTuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SoThuTuServiceImpl implements SoThuTuService {

    private final SoThuTuRepository soThuTuRepository;
    private final LichHenRepository lichHenRepository;
    private final BenhNhanRepository benhNhanRepository;
    private final NhanVienRepository nhanVienRepository;

    private SoThuTuResponse mapToResponse(SoThuTu stt) {

        return SoThuTuResponse.builder()
                .id(stt.getId())
                .appointmentId(stt.getLichHen().getId())
                .patientId(stt.getBenhNhan().getId())
                .patientName(stt.getBenhNhan().getHoTen())
                .doctorId(stt.getBacSi().getId())
                .doctorName(stt.getBacSi().getHoTen())
                .ngayKham(stt.getNgayKham())
                .soThuTu(stt.getSoThuTu())
                .lanKham(stt.getLanKham())
                .trangThai(stt.getTrangThai())
                .ngayTao(stt.getNgayTao())
                .build();
    }

    @Override
    @Transactional
    public SoThuTuResponse createQueueNumber(SoThuTuRequest request) {

        LichHen lichHen = lichHenRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));

        // Chỉ cấp số sau khi đã thanh toán
        if (!"DA_XAC_NHAN".equals(lichHen.getTrangThai())) {
            throw new RuntimeException("Bệnh nhân chưa thanh toán, không thể cấp số thứ tự!");
        }

        // Không cấp 2 số trong cùng một ngày
        if (soThuTuRepository.existsByBenhNhanIdAndNgayKham(
                request.getPatientId(),
                request.getNgayKham())) {

            throw new RuntimeException("Bệnh nhân đã được cấp số thứ tự trong ngày!");
        }

        // Lấy luôn từ lịch hẹn, không cần query lại DB
        BenhNhan benhNhan = lichHen.getBenhNhan();
        NhanVien bacSi = lichHen.getBacSi();

        Integer lastNumber = soThuTuRepository
                .findTopByBacSiIdAndNgayKhamOrderBySoThuTuDesc(
                        bacSi.getId(),
                        request.getNgayKham()
                )
                .map(SoThuTu::getSoThuTu)
                .orElse(0);

        SoThuTu soThuTu = SoThuTu.builder()
                .lichHen(lichHen)
                .benhNhan(benhNhan)
                .bacSi(bacSi)
                .ngayKham(request.getNgayKham())
                .soThuTu(lastNumber + 1)
                .lanKham(request.getLanKham())
                .trangThai("CHO_GOI")
                .build();

        soThuTu = soThuTuRepository.save(soThuTu);

        return mapToResponse(soThuTu);
    }
    @Override
    public List<SoThuTuResponse> getAll() {

        return soThuTuRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

    @Override
    public SoThuTuResponse getById(Integer id) {

        SoThuTu soThuTu = soThuTuRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy số thứ tự!"));

        return mapToResponse(soThuTu);

    }

    @Override
    @Transactional
    public SoThuTuResponse updateStatus(Integer id, String status) {

        SoThuTu soThuTu = soThuTuRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy số thứ tự!"));

        // Kiểm tra trạng thái hợp lệ
        if (!status.equals("CHO_GOI")
                && !status.equals("DANG_KHAM")
                && !status.equals("HOAN_THANH")) {

            throw new RuntimeException("Trạng thái không hợp lệ!");

        }

        soThuTu.setTrangThai(status);

        soThuTu = soThuTuRepository.save(soThuTu);

        return mapToResponse(soThuTu);

    }

    @Override
    public List<SoThuTuResponse> getByDoctor(Integer doctorId) {

        return soThuTuRepository
                .findByBacSiIdOrderByNgayKhamAscSoThuTuAsc(doctorId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

}