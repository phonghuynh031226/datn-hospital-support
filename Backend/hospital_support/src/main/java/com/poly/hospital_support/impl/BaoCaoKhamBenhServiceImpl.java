package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.BaoCaoKhamBenhResponse;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.service.BaoCaoKhamBenhService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BaoCaoKhamBenhServiceImpl
                implements BaoCaoKhamBenhService {

        private final LichHenRepository lichHenRepository;

        @Override
        public Map<String, Object> getBaoCao(
                        LocalDate tuNgay,
                        LocalDate denNgay,
                        Integer maBacSi,
                        Integer maKhoa,
                        String trangThai) {
                validateDateRange(tuNgay, denNgay);

                String trangThaiLoc = normalizeTrangThai(trangThai);

                long tongLichHen = lichHenRepository.countForReport(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                trangThaiLoc);

                long choXacNhan = lichHenRepository.countForReport(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                "CHO_XAC_NHAN");

                long daXacNhan = lichHenRepository.countForReport(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                "DA_XAC_NHAN");

                long daHuy = lichHenRepository.countForReport(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                "DA_HUY");

                List<BaoCaoKhamBenhResponse> danhSach = getDanhSach(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                maKhoa,
                                trangThaiLoc);

                Map<String, Object> result = new LinkedHashMap<>();

                result.put("tongLichHen", tongLichHen);
                result.put("choXacNhan", choXacNhan);
                result.put("daXacNhan", daXacNhan);
                result.put("daHuy", daHuy);
                result.put("danhSach", danhSach);

                return result;
        }

        @Override
        public List<BaoCaoKhamBenhResponse> getDanhSach(
                        LocalDate tuNgay,
                        LocalDate denNgay,
                        Integer maBacSi,
                        Integer maKhoa,
                        String trangThai) {
                validateDateRange(tuNgay, denNgay);

                String trangThaiLoc = normalizeTrangThai(trangThai);

                List<LichHen> danhSachLichHen = lichHenRepository.findForReport(
                                tuNgay,
                                denNgay,
                                maBacSi,
                                trangThaiLoc);

                return danhSachLichHen
                                .stream()
                                .map(this::convertToResponse)
                                .toList();
        }

        private BaoCaoKhamBenhResponse convertToResponse(
                        LichHen lichHen) {
                String tenBenhNhan = null;
                String tenBacSi = null;

                if (lichHen.getBenhNhan() != null) {
                        tenBenhNhan = lichHen
                                        .getBenhNhan()
                                        .getHoTen();
                }

                if (lichHen.getBacSi() != null) {
                        tenBacSi = lichHen
                                        .getBacSi()
                                        .getHoTen();
                }

                return BaoCaoKhamBenhResponse.builder()
                                .id(lichHen.getId())
                                .tenBenhNhan(tenBenhNhan)
                                .tenBacSi(tenBacSi)

                                // Tạm thời chưa lấy khoa vì phần database khoa
                                // vẫn đang thiếu cột gia_kham và truong_khoa.
                                .tenKhoa("Chưa cập nhật")

                                .ngayHen(
                                                lichHen.getNgayHen() != null
                                                                ? lichHen.getNgayHen().toString()
                                                                : null)
                                .khungGio(lichHen.getKhungGio())
                                .trangThai(lichHen.getTrangThai())
                                .nguonTao(lichHen.getNguonTao())
                                .build();
        }

        private String normalizeTrangThai(
                        String trangThai) {
                if (trangThai == null || trangThai.isBlank()) {
                        return null;
                }

                return trangThai
                                .trim()
                                .toUpperCase();
        }

        private void validateDateRange(
                        LocalDate tuNgay,
                        LocalDate denNgay) {
                if (tuNgay != null
                                && denNgay != null
                                && tuNgay.isAfter(denNgay)) {

                        throw new IllegalArgumentException(
                                        "Từ ngày không được lớn hơn đến ngày");
                }
        }
}