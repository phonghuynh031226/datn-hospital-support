package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.YeuCauDichVuRequest;
import com.poly.hospital_support.dto.YeuCauDichVuResponse;
import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.YeuCauDichVu;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.YeuCauDichVuRepository;
import com.poly.hospital_support.service.YeuCauDichVuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class YeuCauDichVuServiceImpl implements YeuCauDichVuService {

    private final YeuCauDichVuRepository yeuCauDichVuRepository;
    private final BenhAnRepository benhAnRepository;
    private final NhanVienRepository nhanVienRepository;

    private YeuCauDichVuResponse mapToResponse(YeuCauDichVu ycdv) {

        return YeuCauDichVuResponse.builder()
                .id(ycdv.getId())
                .benhAnId(ycdv.getBenhAn().getId())
                .doctorId(ycdv.getBacSi().getId())
                .doctorName(ycdv.getBacSi().getHoTen())
                .tenDichVu(ycdv.getTenDichVu())
                .ketQua(ycdv.getKetQua())
                .trangThai(ycdv.getTrangThai())
                .build();
    }

    @Override
    @Transactional
    public YeuCauDichVuResponse create(YeuCauDichVuRequest request) {

        BenhAn benhAn = benhAnRepository.findById(request.getBenhAnId())
                .orElseThrow(() -> new RuntimeException("Bệnh án không tồn tại!"));

        NhanVien bacSi = nhanVienRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new RuntimeException("Bác sĩ không tồn tại!"));

        YeuCauDichVu ycdv = YeuCauDichVu.builder()
                .benhAn(benhAn)
                .bacSi(bacSi)
                .tenDichVu(request.getTenDichVu())
                .trangThai("CHO_THUC_HIEN")
                .build();

        ycdv = yeuCauDichVuRepository.save(ycdv);

        return mapToResponse(ycdv);
    }

    @Override
    public List<YeuCauDichVuResponse> getAll() {

        return yeuCauDichVuRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

    @Override
    public YeuCauDichVuResponse getById(Integer id) {

        YeuCauDichVu ycdv = yeuCauDichVuRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Yêu cầu dịch vụ không tồn tại!"));

        return mapToResponse(ycdv);

    }

    @Override
    public List<YeuCauDichVuResponse> getByBenhAn(Integer benhAnId) {

        return yeuCauDichVuRepository.findByBenhAnId(benhAnId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

    @Override
    @Transactional
    public YeuCauDichVuResponse updateResult(Integer id, String ketQua) {

        YeuCauDichVu ycdv = yeuCauDichVuRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Yêu cầu dịch vụ không tồn tại!"));

        ycdv.setKetQua(ketQua);
        ycdv.setTrangThai("DA_CO_KET_QUA");

        ycdv = yeuCauDichVuRepository.save(ycdv);

        return mapToResponse(ycdv);

    }

}