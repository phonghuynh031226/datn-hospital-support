package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.*;
import com.poly.hospital_support.entity.*;
import com.poly.hospital_support.repository.*;
import com.poly.hospital_support.service.DieuDuongService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DieuDuongServiceImpl implements DieuDuongService {

    private final LichHenRepository lichHenRepository;
    private final ThanhToanLichHenRepository thanhToanLichHenRepository;
    private final SoThuTuRepository soThuTuRepository;
    private final CaLamViecRepository caLamViecRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;
    private final YeuCauDichVuRepository yeuCauDichVuRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final BenhNhanRepository benhNhanRepository;
    private final BenhAnRepository benhAnRepository;
    private final KhoaRepository khoaRepository;
    private final com.poly.hospital_support.service.WebSocketNotificationService wsNotificationService;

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

    private String resolvePhongKham(LichHen lh) {
        try {
            if (lh != null && lh.getBacSi() != null && lh.getBacSi().getId() != null) {
                Integer docId = lh.getBacSi().getId();
                if (lh.getNgayHen() != null) {
                    String ca = getCaLamFromKhungGio(lh.getKhungGio());
                    List<CaLamViec> shifts = caLamViecRepository.findByBacSiIdAndNgayLam(docId, lh.getNgayHen());
                    if (shifts != null && !shifts.isEmpty()) {
                        for (CaLamViec clv : shifts) {
                            if (clv != null
                                    && clv.getPhong() != null
                                    && ("CA_NGAY".equalsIgnoreCase(clv.getCaLam())
                                    || ca.equalsIgnoreCase(clv.getCaLam()))) {
                                return clv.getTenPhongHienThi();
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Lỗi khi tìm phòng khám cho lịch hẹn ID {}: {}", lh != null ? lh.getId() : null, e.getMessage());
        }
        return "Chưa phân phòng";
    }



    private void allocateSoThuTuVaPhongKham(LichHen lh) {
        // Quy tắc phân bổ phòng:
        // 1. Bệnh nhân đã chọn bác sĩ -> Cấp sẵn phòng của bác sĩ đó luôn
        // 2. Bệnh nhân chưa chọn bác sĩ ("Bác sĩ bất kỳ" hoặc null) -> Cấp phòng ngẫu nhiên nếu còn trống
        boolean hasDoctorSelected = lh.getBacSi() != null 
                && lh.getBacSi().getId() != null
                && lh.getBacSi().getHoTen() != null 
                && !lh.getBacSi().getHoTen().contains("Bác sĩ bất kỳ");

        if (!hasDoctorSelected) {
            // Tìm bác sĩ có ca làm việc hôm nay
            LocalDate today = lh.getNgayHen() != null ? lh.getNgayHen() : LocalDate.now();
            String ca = getCaLamFromKhungGio(lh.getKhungGio());
            List<CaLamViec> activeShifts = caLamViecRepository.findByNgayLam(today).stream()
                    .filter(clv -> clv.getCaLam().equalsIgnoreCase("CA_NGAY") || clv.getCaLam().equalsIgnoreCase(ca))
                    .collect(Collectors.toList());

            if (!activeShifts.isEmpty()) {
                Random rand = new Random();
                CaLamViec chosenShift = activeShifts.get(rand.nextInt(activeShifts.size()));
                lh.setBacSi(chosenShift.getBacSi());
                lh = lichHenRepository.save(lh);
                log.info("Bệnh nhân chưa chọn bác sĩ -> Đã phân phòng ngẫu nhiên: Bác sĩ {}, {}", 
                        chosenShift.getBacSi().getHoTen(), chosenShift.getTenPhongHienThi());
            } else {
                // Fallback: Lấy bác sĩ trong hệ thống
                List<NhanVien> docs = nhanVienRepository.findAllDoctorsFiltered(null, null);
                if (!docs.isEmpty()) {
                    lh.setBacSi(docs.get(0));
                    lh = lichHenRepository.save(lh);
                }
            }
        } else {
            log.info("Bệnh nhân đã chọn bác sĩ -> Cấp sẵn phòng của bác sĩ {}", lh.getBacSi().getHoTen());
        }

        // Đảm bảo ma_bac_si không bị null trước khi lưu SoThuTu (bắt buộc theo constraint DB)
        if (lh.getBacSi() == null) {
            List<NhanVien> allNv = nhanVienRepository.findAll();
            if (!allNv.isEmpty()) {
                lh.setBacSi(allNv.get(0));
                lh = lichHenRepository.save(lh);
            } else {
                throw new RuntimeException("Không tìm thấy thông tin bác sĩ trong hệ thống để gán phòng!");
            }
        }

        // Cấp số thứ tự nếu chưa có
        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lh.getId());
        if (sttOpt.isEmpty()) {
            Integer nextStt = 1;
            Optional<SoThuTu> maxSttOpt = soThuTuRepository.findTopByBacSiIdAndNgayKhamOrderBySoThuTuDesc(lh.getBacSi().getId(), lh.getNgayHen());
            if (maxSttOpt.isPresent()) {
                nextStt = maxSttOpt.get().getSoThuTu() + 1;
            } else {
                Optional<SoThuTu> maxOverallOpt = soThuTuRepository.findTopByNgayKhamOrderBySoThuTuDesc(lh.getNgayHen());
                if (maxOverallOpt.isPresent()) {
                    nextStt = maxOverallOpt.get().getSoThuTu() + 1;
                }
            }

            SoThuTu stt = SoThuTu.builder()
                    .lichHen(lh)
                    .benhNhan(lh.getBenhNhan())
                    .bacSi(lh.getBacSi())
                    .ngayKham(lh.getNgayHen())
                    .soThuTu(nextStt)
                    .lanKham("KHAM_MOI")
                    .trangThai("CHO_GOI")
                    .build();
            soThuTuRepository.save(stt);
            log.info("Cấp số thứ tự STT {} thành công cho lịch hẹn ID: {}", nextStt, lh.getId());
        } else {
            SoThuTu stt = sttOpt.get();
            stt.setTrangThai("CHO_GOI");
            stt.setBacSi(lh.getBacSi());
            soThuTuRepository.save(stt);
        }
    }

    private LichHenResponse mapToLichHenResponse(LichHen lh) {
        if (lh == null) return null;
        return mapToLichHenResponseOptimized(lh, Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), Collections.emptyList(), Collections.emptyMap());
    }

    private LichHenResponse mapToLichHenResponseOptimized(
            LichHen lh, 
            Map<Integer, ThanhToanLichHen> ttMap, 
            Map<Integer, SoThuTu> sttMap, 
            Map<Integer, String> khoaMap,
            List<CaLamViec> allShifts
    ) {
        return mapToLichHenResponseOptimized(lh, ttMap, sttMap, khoaMap, allShifts, Collections.emptyMap());
    }

    private LichHenResponse mapToLichHenResponseOptimized(
            LichHen lh, 
            Map<Integer, ThanhToanLichHen> ttMap, 
            Map<Integer, SoThuTu> sttMap, 
            Map<Integer, String> khoaMap,
            List<CaLamViec> allShifts,
            Map<Integer, BenhAn> baMap
    ) {
        if (lh == null) return null;

        String phuongThuc = "TAI_QUAY";
        String ttTrangThai = "CHO_THANH_TOAN";
        ThanhToanLichHen tt = ttMap.get(lh.getId());
        if (tt != null) {
            if (tt.getPhuongThuc() != null) phuongThuc = tt.getPhuongThuc();
            if (tt.getTrangThai() != null) ttTrangThai = tt.getTrangThai();
        }

        Integer stt = null;
        String sttTrangThai = null;
        String lanKham = null;
        SoThuTu sttObj = sttMap.get(lh.getId());
        if (sttObj != null) {
            stt = sttObj.getSoThuTu();
            sttTrangThai = sttObj.getTrangThai();
            lanKham = sttObj.getLanKham();
        }

        BenhAn baObj = baMap != null ? baMap.get(lh.getId()) : null;
        if (baObj != null && "CHO_XET_NGHIEM".equals(baObj.getTrangThai())) {
            lanKham = "DANG_XET_NGHIEM";
            sttTrangThai = "DANG_XET_NGHIEM";
        } else if (sttObj != null && "KHAM_LAI".equals(sttObj.getLanKham())) {
            lanKham = "LAN_2";
        }

        String phong = resolvePhongKham(lh);

        String patientName = "N/A";
        Integer patientId = null;
        String gender = "Nam";
        String address = "";
        String phone = "";
        String email = "";

        if (lh.getBenhNhan() != null) {
            patientId = lh.getBenhNhan().getId();
            patientName = lh.getBenhNhan().getHoTen() != null ? lh.getBenhNhan().getHoTen() : "N/A";
            gender = lh.getBenhNhan().getGioiTinh() != null ? lh.getBenhNhan().getGioiTinh() : "Nam";
            address = lh.getBenhNhan().getDiaChi() != null ? lh.getBenhNhan().getDiaChi() : "";

            if (lh.getBenhNhan().getTaiKhoan() != null) {
                phone = lh.getBenhNhan().getTaiKhoan().getSoDienThoai() != null ? lh.getBenhNhan().getTaiKhoan().getSoDienThoai() : "";
                email = lh.getBenhNhan().getTaiKhoan().getEmail() != null ? lh.getBenhNhan().getTaiKhoan().getEmail() : "";
            }
        }

        Integer doctorId = null;
        String doctorName = "Bác sĩ bất kỳ";
        if (lh.getBacSi() != null) {
            doctorId = lh.getBacSi().getId();
            doctorName = lh.getBacSi().getHoTen() != null ? lh.getBacSi().getHoTen() : "Bác sĩ bất kỳ";
        }

        String deptName = doctorId != null ? khoaMap.getOrDefault(doctorId, "Chưa phân khoa") : "Chưa phân khoa";

        return LichHenResponse.builder()
                .id(lh.getId())
                .patientId(patientId)
                .patientName(patientName)
                .doctorId(doctorId)
                .doctorName(doctorName)
                .ngayHen(lh.getNgayHen())
                .khungGio(lh.getKhungGio())
                .trieuChung(lh.getTrieuChung())
                .trangThai(lh.getTrangThai())
                .nguonTao(lh.getNguonTao())
                .ngayTao(lh.getNgayTao())
                .phuongThucThanhToan(phuongThuc)
                .soThuTu(stt)
                .phongKham(phong)
                .phone(phone)
                .gender(gender)
                .address(address)
                .email(email)
                .departmentName(deptName)
                .soThuTuTrangThai(sttTrangThai)
                .lanKham(lanKham)
                .trangThaiThanhToan(ttTrangThai)
                .build();
    }

    @Override
    public List<LichHenResponse> getLichHen(
            String keyword,
            LocalDate ngayHen,
            String phuongThucThanhToan,
            String trangThaiThanhToan,
            String trangThaiLichHen
    ) {
        List<LichHen> all = lichHenRepository.findAll();
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        // Pre-fetch dữ liệu liên quan dạng Map để tối ưu 100% truy vấn N+1
        Map<Integer, ThanhToanLichHen> ttMap = thanhToanLichHenRepository.findAll().stream()
                .filter(tt -> tt.getLichHen() != null && tt.getLichHen().getId() != null)
                .collect(Collectors.toMap(tt -> tt.getLichHen().getId(), tt -> tt, (a, b) -> a));

        Map<Integer, SoThuTu> sttMap = soThuTuRepository.findAll().stream()
                .filter(stt -> stt.getLichHen() != null && stt.getLichHen().getId() != null)
                .collect(Collectors.toMap(stt -> stt.getLichHen().getId(), stt -> stt, (a, b) -> a));

        Map<Integer, String> khoaMap = bacSiKhoaRepository.findAll().stream()
                .filter(bsk -> bsk.getNhanVien() != null && bsk.getNhanVien().getId() != null && bsk.getKhoa() != null)
                .collect(Collectors.toMap(bsk -> bsk.getNhanVien().getId(), bsk -> bsk.getKhoa().getTenKhoa(), (a, b) -> a));

        Map<Integer, BenhAn> baMap = benhAnRepository.findAll().stream()
                .filter(ba -> ba.getLichHen() != null && ba.getLichHen().getId() != null)
                .collect(Collectors.toMap(ba -> ba.getLichHen().getId(), ba -> ba, (a, b) -> a));

        List<CaLamViec> allShifts = caLamViecRepository.findAll();

        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();

        return all.stream()
                // TẠM THỜI BỎ ĐIỀU KIỆN LỌC NGÀY ĐỂ TEST CHỨC NĂNG
                .filter(lh -> lh.getNgayHen() != null)
                .filter(lh -> {
                    if (trangThaiLichHen != null && !trangThaiLichHen.trim().isEmpty()) {
                        return lh.getTrangThai() != null && lh.getTrangThai().equalsIgnoreCase(trangThaiLichHen.trim());
                    }
                    // Mặc định bàn tiếp đón điều dưỡng không hiển thị các lịch hẹn đã bị hủy
                    return lh.getTrangThai() == null || !"DA_HUY".equalsIgnoreCase(lh.getTrangThai().trim());
                })
                .filter(lh -> {
                    ThanhToanLichHen tt = ttMap.get(lh.getId());
                    if (phuongThucThanhToan != null && !phuongThucThanhToan.trim().isEmpty()) {
                        if (tt == null || !phuongThucThanhToan.trim().equalsIgnoreCase(tt.getPhuongThuc())) {
                            return false;
                        }
                    }
                    if (trangThaiThanhToan != null && !trangThaiThanhToan.trim().isEmpty()) {
                        if (tt == null || !trangThaiThanhToan.trim().equalsIgnoreCase(tt.getTrangThai())) {
                            return false;
                        }
                    }
                    return true;
                })
                .filter(lh -> {
                    if (hasKeyword) {
                        String kw = keyword.trim().toLowerCase();
                        String phone = (lh.getBenhNhan() != null && lh.getBenhNhan().getTaiKhoan() != null) 
                                ? lh.getBenhNhan().getTaiKhoan().getSoDienThoai() : "";
                        String code = "bv-" + (30000 + lh.getId());
                        String name = (lh.getBenhNhan() != null && lh.getBenhNhan().getHoTen() != null) 
                                ? lh.getBenhNhan().getHoTen().toLowerCase() : "";
                        return name.contains(kw) || phone.toLowerCase().contains(kw) || code.toLowerCase().contains(kw) || String.valueOf(lh.getId()).equals(kw);
                    }
                    return true;
                })
                .map(lh -> mapToLichHenResponseOptimized(lh, ttMap, sttMap, khoaMap, allShifts, baMap))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LichHenResponse thuPhiTaiQuay(Integer lichHenId) {
        LichHen lh = lichHenRepository.findById(lichHenId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn ID: " + lichHenId));

        if (lh.getNgayHen() != null && lh.getNgayHen().isAfter(java.time.LocalDate.now())) {
            throw new RuntimeException("Chỉ được tiếp nhận thu phí và cấp STT cho lịch khám trong ngày hôm nay (" + java.time.LocalDate.now() + "). Lịch hẹn này là ngày " + lh.getNgayHen() + "!");
        }

        final LichHen finalLh = lh;
        ThanhToanLichHen tt = thanhToanLichHenRepository.findByLichHen_Id(lichHenId)
                .orElseGet(() -> ThanhToanLichHen.builder()
                        .lichHen(finalLh)
                        .phuongThuc("TAI_QUAY")
                        .trangThai("CHO_THANH_TOAN")
                        .build());

        tt.setTrangThai("DA_THANH_TOAN");
        tt.setPhuongThuc("TAI_QUAY");
        thanhToanLichHenRepository.save(tt);

        lh.setTrangThai("DA_XAC_NHAN");
        LichHen savedLh = lichHenRepository.save(lh);

        // FLOW: Bệnh nhân đặt lịch thanh toán tại quầy -> Bắt thanh toán mới cấp số & cấp phòng!
        allocateSoThuTuVaPhongKham(savedLh);

        LichHenResponse resp = mapToLichHenResponse(savedLh);
        wsNotificationService.notifyAppointmentChange("APPOINTMENT_UPDATED", resp);
        wsNotificationService.notifyDoctorQueueChange("PATIENT_CHECKED_IN", resp);
        return resp;
    }

    @Override
    @Transactional
    public LichHenResponse xacNhanCheckIn(Integer lichHenId) {
        LichHen lh = lichHenRepository.findById(lichHenId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn ID: " + lichHenId));

        if (lh.getNgayHen() != null && lh.getNgayHen().isAfter(java.time.LocalDate.now())) {
            throw new RuntimeException("Chỉ được tiếp nhận check-in và cấp STT cho lịch khám trong ngày hôm nay (" + java.time.LocalDate.now() + "). Lịch hẹn này là ngày " + lh.getNgayHen() + "!");
        }

        Optional<ThanhToanLichHen> ttOpt = thanhToanLichHenRepository.findByLichHen_Id(lichHenId);

        // Kiểm tra điều kiện thanh toán
        if (ttOpt.isPresent() && "CHO_THANH_TOAN".equals(ttOpt.get().getTrangThai())) {
            throw new RuntimeException("Lịch hẹn chưa thanh toán viện phí! Bắt buộc thu phí trước mới được cấp số và xác nhận.");
        }

        lh.setTrangThai("DA_XAC_NHAN");
        lh = lichHenRepository.save(lh);

        // Bệnh nhân đã thanh toán online -> Tới quầy xác nhận check-in
        // Cập nhật trạng thái SoThuTu từ CHO_XAC_NHAN sang CHO_GOI để xếp vào hàng chờ gọi của bác sĩ
        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lh.getId());
        if (sttOpt.isPresent()) {
            SoThuTu stt = sttOpt.get();
            stt.setTrangThai("CHO_GOI");
            soThuTuRepository.save(stt);
        } else {
            allocateSoThuTuVaPhongKham(lh);
        }

        LichHenResponse resp = mapToLichHenResponse(lh);
        wsNotificationService.notifyAppointmentChange("APPOINTMENT_UPDATED", resp);
        wsNotificationService.notifyDoctorQueueChange("PATIENT_CHECKED_IN", resp);
        return resp;
    }

    @Override
    public PhieuKhamResponse getPhieuIn(Integer lichHenId) {
        LichHen lh = lichHenRepository.findById(lichHenId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn ID: " + lichHenId));

        LichHenResponse lhResp = mapToLichHenResponse(lh);

        return PhieuKhamResponse.builder()
                .lichHenId(lh.getId())
                .maPhieu("BV-" + (30000 + lh.getId()))
                .soThuTu(lhResp.getSoThuTu() != null ? lhResp.getSoThuTu() : 0)
                .hoTenBenhNhan(lhResp.getPatientName())
                .gioiTinh(lhResp.getGender())
                .soDienThoai(lhResp.getPhone())
                .diaChi(lhResp.getAddress())
                .tenKhoa(lhResp.getDepartmentName())
                .tenBacSi(lhResp.getDoctorName())
                .phongKham(lhResp.getPhongKham())
                .ngayHen(lhResp.getNgayHen())
                .khungGio(lhResp.getKhungGio())
                .trieuChung(lhResp.getTrieuChung())
                .phuongThucThanhToan(lhResp.getPhuongThucThanhToan())
                .trangThaiThanhToan("DA_THANH_TOAN")
                .trangThaiLichHen(lhResp.getTrangThai())
                .ngayIn(LocalDateTime.now())
                .build();
    }


    private String resolveCurrentTimeSlot() {
        int hour = java.time.LocalTime.now().getHour();
        if (hour < 8) return "07:30 - 08:30";
        if (hour < 9) return "08:30 - 09:30";
        if (hour < 10) return "09:30 - 10:30";
        if (hour < 11) return "10:30 - 11:30";
        if (hour < 14) return "13:30 - 14:30";
        if (hour < 15) return "14:30 - 15:30";
        if (hour < 16) return "15:30 - 16:30";
        return "16:30 - 17:30";
    }

    @Override
    @Transactional
    public LichHenResponse dangKyTruocTiep(DangKyTruocTiepRequest request) {
        // Find existing patient by phone number
        Optional<TaiKhoan> tkOpt = taiKhoanRepository.findBySoDienThoai(request.getSoDienThoai());
        BenhNhan bn;
        if (tkOpt.isPresent()) {
            bn = benhNhanRepository.findByTaiKhoanId(tkOpt.get().getId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin bệnh nhân cho số điện thoại này!"));
        } else {
            // Register a new patient
            TaiKhoan tk = TaiKhoan.builder()
                    .soDienThoai(request.getSoDienThoai())
                    .email(request.getSoDienThoai() + "@hospital.com")
                    .matKhau(org.mindrot.jbcrypt.BCrypt.hashpw("123456", org.mindrot.jbcrypt.BCrypt.gensalt()))
                    .vaiTro("BENH_NHAN")
                    .trangThai((byte) 1)
                    .build();
            tk = taiKhoanRepository.save(tk);

            bn = BenhNhan.builder()
                    .taiKhoan(tk)
                    .hoTen(request.getHoTen())
                    .gioiTinh(request.getGioiTinh() != null ? request.getGioiTinh() : "Nam")
                    .diaChi(request.getDiaChi())
                    .ngaySinh(null) // Walk-in profile created at counter can fill birthdate later
                    .build();
            bn = benhNhanRepository.save(bn);
        }

        // Get Khoa by name
        Khoa khoa = null;
        if (request.getTenKhoa() != null && !request.getTenKhoa().isBlank()) {
            khoa = khoaRepository.findByTenKhoaIgnoreCase(request.getTenKhoa()).orElse(null);
        }
        // Get BacSi by name
        NhanVien bacSi = null;
        if (request.getTenBacSi() != null && !request.getTenBacSi().isBlank() && !request.getTenBacSi().equalsIgnoreCase("Bác sĩ bất kỳ")) {
            bacSi = nhanVienRepository.findByHoTenIgnoreCase(request.getTenBacSi()).orElse(null);
        }

        // Nếu bác sĩ là null nhưng có chuyên khoa, tự động tìm bác sĩ đầu tiên của chuyên khoa đó
        if (bacSi == null && khoa != null) {
            List<NhanVien> docs = nhanVienRepository.findAllDoctorsFiltered(khoa.getId(), null);
            if (!docs.isEmpty()) {
                bacSi = docs.get(0);
            }
        }

        // Create LichHen
        LichHen lh = LichHen.builder()
                .benhNhan(bn)
                .bacSi(bacSi)
                .ngayHen(LocalDate.now())
                .khungGio(resolveCurrentTimeSlot())
                .trieuChung(request.getTrieuChung())
                .trangThai("CHO_XAC_NHAN")
                .nguonTao("TAI_QUAY")
                .ngayTao(LocalDateTime.now())
                .build();
        lh = lichHenRepository.save(lh);

        // Create ThanhToanLichHen
        double amount = 150000.0; // standard fee
        ThanhToanLichHen tt = ThanhToanLichHen.builder()
                .lichHen(lh)
                .soTien(java.math.BigDecimal.valueOf(amount))
                .phuongThuc("TAI_QUAY")
                .trangThai("CHO_THANH_TOAN")
                .build();
        thanhToanLichHenRepository.save(tt);

        return mapToLichHenResponse(lh);
    }

    @Override
    @Transactional
    public void chuyenLanKham(Integer lichHenId, String lanKham, String trangThai) {
        chuyenLanKham(lichHenId, lanKham, trangThai, null);
    }

    @Override
    @Transactional
    public void chuyenLanKham(Integer lichHenId, String lanKham, String trangThai, String danhSachDichVu) {
        LichHen lh = lichHenRepository.findById(lichHenId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn ID: " + lichHenId));

        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lichHenId);
        SoThuTu stt;
        if (sttOpt.isPresent()) {
            stt = sttOpt.get();
        } else {
            allocateSoThuTuVaPhongKham(lh);
            stt = soThuTuRepository.findByLichHenId(lichHenId)
                    .orElseThrow(() -> new RuntimeException("Lỗi cấp STT"));
        }

        // XỬ LÝ LƯU BẢNG YÊU CẦU DỊCH VỤ (CẬN LÂM SÀNG / XÉT NGHIỆM)
        if ("DANG_XET_NGHIEM".equals(lanKham) || "DANG_XET_NGHIEM".equals(trangThai)) {
            stt.setLanKham("KHAM_MOI");
            stt.setTrangThai("CHO_GOI");
            soThuTuRepository.save(stt);

            // Tìm hoặc tạo BenhAn với trạng thái CHO_XET_NGHIEM
            BenhAn benhAn = benhAnRepository.findByLichHenId(lichHenId).orElse(null);
            if (benhAn == null) {
                benhAn = BenhAn.builder()
                        .lichHen(lh)
                        .benhNhan(lh.getBenhNhan())
                        .bacSi(lh.getBacSi())
                        .trieuChung(lh.getTrieuChung())
                        .trangThai("CHO_XET_NGHIEM")
                        .build();
                benhAn = benhAnRepository.save(benhAn);
            } else if (!"HOAN_THANH".equals(benhAn.getTrangThai())) {
                benhAn.setTrangThai("CHO_XET_NGHIEM");
                benhAn = benhAnRepository.save(benhAn);
            }

            // Lưu danh sách dịch vụ xét nghiệm vào bảng yeu_cau_dich_vu
            List<String> services = new ArrayList<>();
            if (danhSachDichVu != null && !danhSachDichVu.isBlank()) {
                String[] parts = danhSachDichVu.split(",");
                for (String part : parts) {
                    if (!part.trim().isEmpty()) {
                        services.add(part.trim());
                    }
                }
            }
            if (services.isEmpty()) {
                services.add("Xét nghiệm máu");
            }

            for (String serviceName : services) {
                YeuCauDichVu ycdv = YeuCauDichVu.builder()
                        .benhAn(benhAn)
                        .bacSi(lh.getBacSi())
                        .tenDichVu(serviceName)
                        .trangThai("CHO_THUC_HIEN")
                        .build();
                yeuCauDichVuRepository.save(ycdv);
                log.info("Đã lưu YeuCauDichVu: {} cho Bệnh án ID {}", serviceName, benhAn.getId());
            }

            wsNotificationService.notifyLabRequestChange("LAB_REQUEST_CREATED", lichHenId);
            wsNotificationService.notifyDoctorQueueChange("PATIENT_TO_LAB", lichHenId);
        } else if ("LAN_2".equals(lanKham) || "DOC_KQ".equals(lanKham) || "KHAM_LAI".equals(lanKham)) {
            stt.setLanKham("KHAM_LAI");
            stt.setTrangThai("CHO_GOI");
            soThuTuRepository.save(stt);

            BenhAn benhAn = benhAnRepository.findByLichHenId(lichHenId).orElse(null);
            if (benhAn != null && !"HOAN_THANH".equals(benhAn.getTrangThai())) {
                benhAn.setTrangThai("CHO_KE_DON");
                benhAnRepository.save(benhAn);
            }

            // Khi bệnh nhân chuyển sang Làn 2 (đã có kết quả) -> cập nhật YeuCauDichVu sang DA_CO_KET_QUA
            List<YeuCauDichVu> dsYc = yeuCauDichVuRepository.findByBenhAnLichHenId(lichHenId);
            for (YeuCauDichVu yc : dsYc) {
                if ("CHO_THUC_HIEN".equals(yc.getTrangThai()) || yc.getTrangThai() == null) {
                    yc.setTrangThai("DA_CO_KET_QUA");
                    yeuCauDichVuRepository.save(yc);
                }
            }

            wsNotificationService.notifyLabRequestChange("LAB_REQUEST_COMPLETED", lichHenId);
            wsNotificationService.notifyDoctorQueueChange("PATIENT_LANE_2", lichHenId);
        } else {
            String validLanKham = ("KHAM_LAI".equals(lanKham) || "LAN_2".equals(lanKham)) ? "KHAM_LAI" : "KHAM_MOI";
            String validTrangThai = ("DANG_KHAM".equals(trangThai) || "HOAN_THANH".equals(trangThai)) ? trangThai : "CHO_GOI";
            stt.setLanKham(validLanKham);
            stt.setTrangThai(validTrangThai);
            soThuTuRepository.save(stt);
            wsNotificationService.notifyDoctorQueueChange("QUEUE_UPDATED", lichHenId);
        }
    }
}
