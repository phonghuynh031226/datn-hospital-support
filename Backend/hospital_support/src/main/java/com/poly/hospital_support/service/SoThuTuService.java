package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface SoThuTuService {
    SoThuTuResponse createSoThuTu(SoThuTuRequest request);
    List<SoThuTuResponse> getQueueByDoctorAndDate(Integer bacSiId, LocalDate ngayKham);
    SoThuTuResponse callPatient(Integer id);
    SoThuTuResponse completeQueue(Integer id);
    SoThuTuResponse getSoThuTuById(Integer id);
    Map<String, Object> getQueueSummary(Integer bacSiId, LocalDate ngayKham);
}