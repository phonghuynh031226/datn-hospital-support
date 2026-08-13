package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.BaoCaoKhamBenhResponse;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.service.BaoCaoKhamBenhService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BaoCaoKhamBenhServiceImpl
                implements BaoCaoKhamBenhService {

        private final LichHenRepository lichHenRepository;
        private final ThanhToanLichHenRepository thanhToanLichHenRepository;
        private final DonThuocRepository donThuocRepository;
        private final BacSiKhoaRepository bacSiKhoaRepository;
        private final com.poly.hospital_support.repository.SoThuTuRepository soThuTuRepository;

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
                String tenKhoa = "Chưa cập nhật";

                if (lichHen.getBenhNhan() != null) {
                        tenBenhNhan = lichHen
                                        .getBenhNhan()
                                        .getHoTen();
                }

                if (lichHen.getBacSi() != null) {
                        tenBacSi = lichHen
                                        .getBacSi()
                                        .getHoTen();
                        Optional<BacSiKhoa> bskOpt = bacSiKhoaRepository.findFirstByNhanVien_IdOrderByIdAsc(lichHen.getBacSi().getId());
                        if (bskOpt.isPresent() && bskOpt.get().getKhoa() != null) {
                                tenKhoa = bskOpt.get().getKhoa().getTenKhoa();
                        }
                }

                return BaoCaoKhamBenhResponse.builder()
                                .id(lichHen.getId())
                                .tenBenhNhan(tenBenhNhan)
                                .tenBacSi(tenBacSi)
                                .tenKhoa(tenKhoa)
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

        @Override
        public Map<String, Object> getAnalytics(String period) {
                LocalDate today = LocalDate.now();
                LocalDate from = today;
                LocalDate to = today;

                if ("week".equalsIgnoreCase(period)) {
                        from = today.minusDays(today.getDayOfWeek().getValue() - 1);
                        to = from.plusDays(6);
                } else if ("month".equalsIgnoreCase(period)) {
                        from = today.withDayOfMonth(1);
                        to = today.withDayOfMonth(today.lengthOfMonth());
                } else if ("quarter".equalsIgnoreCase(period)) {
                        int month = today.getMonthValue();
                        int startMonth = ((month - 1) / 3) * 3 + 1;
                        from = LocalDate.of(today.getYear(), startMonth, 1);
                        LocalDate temp = LocalDate.of(today.getYear(), startMonth + 2, 1);
                        to = temp.withDayOfMonth(temp.lengthOfMonth());
                } else if ("year".equalsIgnoreCase(period)) {
                        from = LocalDate.of(today.getYear(), 1, 1);
                        to = LocalDate.of(today.getYear(), 12, 31);
                }

                // 1. Lấy doanh thu khám (Thanh toán lịch hẹn)
                BigDecimal examRevenue = thanhToanLichHenRepository.tinhDoanhThuKhamTheoThoiGian(from, to);
                if (examRevenue == null) examRevenue = BigDecimal.ZERO;

                // 2. Lấy doanh thu thuốc (Đơn thuốc)
                BigDecimal medicineRevenue = donThuocRepository.tinhDoanhThuThuocTheoThoiGian(from, to);
                if (medicineRevenue == null) medicineRevenue = BigDecimal.ZERO;

                BigDecimal totalRevenue = examRevenue.add(medicineRevenue);

                // 3. Số lượt bệnh nhân (Lịch hẹn đã khám / đã xác nhận)
                long patientCount = lichHenRepository.countForReport(from, to, null, "DA_XAC_NHAN");

                // 4. Hiệu suất các khoa (Efficiency)
                // Lấy tất cả lịch hẹn trong thời gian này
                List<LichHen> appointments = lichHenRepository.findForReport(from, to, null, "DA_XAC_NHAN");
                
                // Gom nhóm số bệnh nhân theo từng khoa
                Map<String, Long> deptPatientCounts = new LinkedHashMap<>();
                for (LichHen lh : appointments) {
                        if (lh.getBacSi() != null) {
                                Optional<BacSiKhoa> bskOpt = bacSiKhoaRepository.findFirstByNhanVien_IdOrderByIdAsc(lh.getBacSi().getId());
                                if (bskOpt.isPresent() && bskOpt.get().getKhoa() != null) {
                                        String tenKhoa = bskOpt.get().getKhoa().getTenKhoa();
                                        deptPatientCounts.put(tenKhoa, deptPatientCounts.getOrDefault(tenKhoa, 0L) + 1);
                                }
                        }
                }

                List<Map<String, Object>> efficiencyList = new java.util.ArrayList<>();
                String[] colors = {"bg-indigo-600", "bg-emerald-600", "bg-amber-600", "bg-rose-600", "bg-purple-600"};
                int colorIndex = 0;
                long totalDeptPatients = deptPatientCounts.values().stream().mapToLong(Long::longValue).sum();

                for (Map.Entry<String, Long> entry : deptPatientCounts.entrySet()) {
                        Map<String, Object> deptMap = new LinkedHashMap<>();
                        deptMap.put("name", entry.getKey());
                        deptMap.put("patients", entry.getValue());
                        long rate = totalDeptPatients > 0 ? Math.round((entry.getValue() * 100.0) / totalDeptPatients) : 0;
                        deptMap.put("rate", rate);
                        deptMap.put("color", colors[colorIndex % colors.length]);
                        colorIndex++;
                        efficiencyList.add(deptMap);
                }

                // 5. Biểu đồ doanh thu (Chart labels và values)
                List<String> labels = new java.util.ArrayList<>();
                List<BigDecimal> values = new java.util.ArrayList<>();

                if ("week".equalsIgnoreCase(period)) {
                        String[] dayLabels = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
                        for (int i = 0; i < 7; i++) {
                                LocalDate date = from.plusDays(i);
                                BigDecimal dayExam = thanhToanLichHenRepository.tinhDoanhThuKhamTheoThoiGian(date, date);
                                BigDecimal dayMed = donThuocRepository.tinhDoanhThuThuocTheoThoiGian(date, date);
                                if (dayExam == null) dayExam = BigDecimal.ZERO;
                                if (dayMed == null) dayMed = BigDecimal.ZERO;
                                labels.add(dayLabels[i]);
                                values.add(dayExam.add(dayMed));
                        }
                } else if ("month".equalsIgnoreCase(period)) {
                        // Chia làm 4 tuần
                        labels.add("Tuần 1");
                        labels.add("Tuần 2");
                        labels.add("Tuần 3");
                        labels.add("Tuần 4");

                        for (int i = 0; i < 4; i++) {
                                LocalDate wFrom = from.plusDays(i * 7);
                                LocalDate wTo = (i == 3) ? to : from.plusDays((i + 1) * 7 - 1);
                                BigDecimal wExam = thanhToanLichHenRepository.tinhDoanhThuKhamTheoThoiGian(wFrom, wTo);
                                BigDecimal wMed = donThuocRepository.tinhDoanhThuThuocTheoThoiGian(wFrom, wTo);
                                if (wExam == null) wExam = BigDecimal.ZERO;
                                if (wMed == null) wMed = BigDecimal.ZERO;
                                values.add(wExam.add(wMed));
                        }
                } else if ("quarter".equalsIgnoreCase(period)) {
                        // Chia làm 3 tháng của quý
                        for (int i = 0; i < 3; i++) {
                                LocalDate mStart = from.plusMonths(i).withDayOfMonth(1);
                                LocalDate mEnd = mStart.withDayOfMonth(mStart.lengthOfMonth());
                                BigDecimal mExam = thanhToanLichHenRepository.tinhDoanhThuKhamTheoThoiGian(mStart, mEnd);
                                BigDecimal mMed = donThuocRepository.tinhDoanhThuThuocTheoThoiGian(mStart, mEnd);
                                if (mExam == null) mExam = BigDecimal.ZERO;
                                if (mMed == null) mMed = BigDecimal.ZERO;
                                labels.add("Tháng " + mStart.getMonthValue());
                                values.add(mExam.add(mMed));
                        }
                } else if ("year".equalsIgnoreCase(period)) {
                        // Chia làm 12 tháng
                        for (int i = 1; i <= 12; i++) {
                                LocalDate mStart = LocalDate.of(today.getYear(), i, 1);
                                LocalDate mEnd = mStart.withDayOfMonth(mStart.lengthOfMonth());
                                BigDecimal mExam = thanhToanLichHenRepository.tinhDoanhThuKhamTheoThoiGian(mStart, mEnd);
                                BigDecimal mMed = donThuocRepository.tinhDoanhThuThuocTheoThoiGian(mStart, mEnd);
                                if (mExam == null) mExam = BigDecimal.ZERO;
                                if (mMed == null) mMed = BigDecimal.ZERO;
                                labels.add("T" + i);
                                values.add(mExam.add(mMed));
                        }
                }

                Map<String, Object> chart = new LinkedHashMap<>();
                chart.put("labels", labels);
                chart.put("values", values);

                Map<String, Object> response = new LinkedHashMap<>();
                long dispensedPrescriptions = donThuocRepository.countPrescriptionsDispensed(from, to);
                long receptionsOnline = lichHenRepository.countByNguonTaoTheoThoiGian(from, to, "ONLINE");
                long receptionsCounter = lichHenRepository.countByNguonTaoTheoThoiGian(from, to, "QUAY_TIEP_DON");
                long receptionsTotal = receptionsOnline + receptionsCounter;
                long completedExams = soThuTuRepository.countCompletedExams(from, to);

                response.put("revenue", totalRevenue);
                response.put("tienKham", examRevenue);
                response.put("tienThuoc", medicineRevenue);
                response.put("patients", patientCount);
                response.put("efficiency", efficiencyList);
                response.put("chart", chart);
                response.put("dispensedPrescriptions", dispensedPrescriptions);
                response.put("receptionsOnline", receptionsOnline);
                response.put("receptionsCounter", receptionsCounter);
                response.put("receptionsTotal", receptionsTotal);
                response.put("completedExams", completedExams);

                return response;
        }
}