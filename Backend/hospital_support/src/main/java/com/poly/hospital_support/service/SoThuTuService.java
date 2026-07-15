package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;

import java.util.List;

public interface SoThuTuService {

    /**
     * Cấp số thứ tự
     */
    SoThuTuResponse createQueueNumber(SoThuTuRequest request);

    /**
     * Danh sách tất cả số thứ tự
     */
    List<SoThuTuResponse> getAll();

    /**
     * Chi tiết số thứ tự
     */
    SoThuTuResponse getById(Integer id);

    /**
     * Cập nhật trạng thái
     */
    SoThuTuResponse updateStatus(Integer id, String status);

    /**
     * Danh sách bệnh nhân theo bác sĩ
     */
    List<SoThuTuResponse> getByDoctor(Integer doctorId);

}