package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.YeuCauDichVuRequest;
import com.poly.hospital_support.dto.YeuCauDichVuResponse;

import java.util.List;

public interface YeuCauDichVuService {

    /**
     * Tạo yêu cầu dịch vụ
     */
    YeuCauDichVuResponse create(YeuCauDichVuRequest request);

    /**
     * Danh sách tất cả yêu cầu dịch vụ
     */
    List<YeuCauDichVuResponse> getAll();

    /**
     * Chi tiết yêu cầu dịch vụ
     */
    YeuCauDichVuResponse getById(Integer id);

    /**
     * Danh sách theo bệnh án
     */
    List<YeuCauDichVuResponse> getByBenhAn(Integer benhAnId);

    /**
     * Cập nhật kết quả
     */
    YeuCauDichVuResponse updateResult(Integer id, String ketQua);

}