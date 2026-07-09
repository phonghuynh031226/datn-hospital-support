package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.CreateBenhAnRequest;
import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.service.BenhAnService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BenhAnServiceImpl implements BenhAnService {

    private final BenhAnRepository benhAnRepository;
    private final BenhNhanRepository benhNhanRepository;
    private final NhanVienRepository nhanVienRepository;
    private final LichHenRepository lichHenRepository;

    @Override
    public List<BenhAn> getPatientMedicalHistory(Integer patientId, String search) {
        String keyword = search != null ? search.trim() : null;
        return benhAnRepository.findByPatientIdAndSearch(patientId, keyword);
    }

    @Override
    public BenhAn getMedicalRecordById(Integer id) {
        return benhAnRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bệnh án không tồn tại!"));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public BenhAn createBenhAn(CreateBenhAnRequest request) {
        BenhNhan bn = benhNhanRepository.findById(request.getBenhNhanId())
                .orElseThrow(() -> new RuntimeException("Bệnh nhân không tồn tại!"));
        NhanVien bs = nhanVienRepository.findById(request.getBacSiId())
                .orElseThrow(() -> new RuntimeException("Bác sĩ không tồn tại!"));

        BenhAn.BenhAnBuilder builder = BenhAn.builder()
                .benhNhan(bn)
                .bacSi(bs)
                .trieuChung(request.getTrieuChung())
                .chanDoan(request.getChanDoan())
                .trangThai(request.getTrangThai() != null ? request.getTrangThai() : "HOAN_THANH");

        if (request.getLichHenId() != null) {
            LichHen lh = lichHenRepository.findById(request.getLichHenId()).orElse(null);
            builder.lichHen(lh);
        }

        return benhAnRepository.save(builder.build());
    }
}
