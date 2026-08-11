package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.BaoCaoKhamBenhResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BaoCaoKhamBenhService {

    Map<String, Object> getBaoCao(
            LocalDate tuNgay,
            LocalDate denNgay,
            Integer maBacSi,
            Integer maKhoa,
            String trangThai
    );

    List<BaoCaoKhamBenhResponse> getDanhSach(
            LocalDate tuNgay,
            LocalDate denNgay,
            Integer maBacSi,
            Integer maKhoa,
            String trangThai
    );

    Map<String, Object> getAnalytics(String period);
}