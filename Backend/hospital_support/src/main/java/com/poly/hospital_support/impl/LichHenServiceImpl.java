package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.LichHenRequest;
import com.poly.hospital_support.dto.LichHenResponse;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.LichHen;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.entity.SoThuTu;
import com.poly.hospital_support.entity.CaLamViec;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.entity.Khoa;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.LichHenRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.dto.HoanThanhKhamRequest;
import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.BenhAnRepository;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.repository.SoThuTuRepository;
import com.poly.hospital_support.repository.CaLamViecRepository;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.repository.KhoaRepository;
import com.poly.hospital_support.service.LichHenService;
import com.poly.hospital_support.service.SoThuTuAllocator;
import com.poly.hospital_support.dto.AuthResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

import static com.poly.hospital_support.config.BookingConstants.MAX_PATIENTS_PER_SLOT;

@Slf4j
@Service
@RequiredArgsConstructor
public class LichHenServiceImpl implements LichHenService {

    private final LichHenRepository lichHenRepository;
    private final BenhNhanRepository benhNhanRepository;
    private final NhanVienRepository nhanVienRepository;
    private final ThanhToanLichHenRepository thanhToanLichHenRepository;
    private final SoThuTuRepository soThuTuRepository;
    private final CaLamViecRepository caLamViecRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;
    private final KhoaRepository khoaRepository;
    private final BenhAnRepository benhAnRepository;
    private final DonThuocRepository donThuocRepository;
    private final CTDonThuocRepository ctDonThuocRepository;
    private final ThuocRepository thuocRepository;
    private final com.poly.hospital_support.service.WebSocketNotificationService wsNotificationService;
    private final SoThuTuAllocator soThuTuAllocator;

    private AuthResponse currentAccount() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthResponse account
                ? account : null;
    }

    private boolean isPatient(AuthResponse account) {
        return account != null && "BENH_NHAN".equalsIgnoreCase(account.getRole());
    }

    private void assertPatientOwns(LichHen appointment) {
        AuthResponse account = currentAccount();
        if (isPatient(account) && (appointment.getBenhNhan().getTaiKhoan() == null
                || !account.getId().equals(appointment.getBenhNhan().getTaiKhoan().getId()))) {
            throw new AccessDeniedException("Bạn không có quyền thao tác lịch hẹn này");
        }
    }

    private BenhNhan resolvePatient(Integer requestedPatientId) {
        AuthResponse account = currentAccount();
        if (isPatient(account)) {
            return benhNhanRepository.findByTaiKhoanId(account.getId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy hồ sơ bệnh nhân của tài khoản"));
        }
        if (requestedPatientId == null) throw new RuntimeException("Thiếu mã bệnh nhân");
        return benhNhanRepository.findById(requestedPatientId)
                .orElseGet(() -> benhNhanRepository.findByTaiKhoanId(requestedPatientId)
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin bệnh nhân")));
    }

    private void validateSlotCapacity(Integer doctorId, LocalDate date, String time, Integer currentAppointmentId) {
        if (doctorId == null || date == null || time == null || time.isBlank()) return;
        long booked = lichHenRepository.countByBacSiIdAndNgayHenAndKhungGioAndTrangThaiNot(
                doctorId, date, time, "DA_HUY");
        if (currentAppointmentId != null) {
            LichHen current = lichHenRepository.findById(currentAppointmentId).orElse(null);
            if (current != null && current.getBacSi() != null
                    && doctorId.equals(current.getBacSi().getId()) && date.equals(current.getNgayHen())
                    && time.equals(current.getKhungGio()) && !"DA_HUY".equals(current.getTrangThai())) booked--;
        }
        if (booked >= MAX_PATIENTS_PER_SLOT) {
            throw new RuntimeException("Khung giờ đã đủ " + MAX_PATIENTS_PER_SLOT + " bệnh nhân");
        }
    }

    private LichHenResponse mapToResponse(LichHen lh) {
        String phuongThuc = "TAI_QUAY";
        String ttTrangThai = "CHO_THANH_TOAN";
        Optional<ThanhToanLichHen> ttOpt = thanhToanLichHenRepository.findByLichHen_Id(lh.getId());
        if (ttOpt.isPresent()) {
            phuongThuc = ttOpt.get().getPhuongThuc() != null ? ttOpt.get().getPhuongThuc() : "TAI_QUAY";
            ttTrangThai = ttOpt.get().getTrangThai() != null ? ttOpt.get().getTrangThai() : "CHO_THANH_TOAN";
        }

        Integer stt = null;
        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lh.getId());
        if (sttOpt.isPresent()) {
            stt = sttOpt.get().getSoThuTu();
        }

        // Tự động tìm phòng trực của bác sĩ hôm nay từ CaLamViec
        String phong = "Chờ xếp phòng";
        if (lh.getBacSi() != null) {
            String ca = getCaLamFromKhungGio(lh.getKhungGio());
            List<CaLamViec> shifts = caLamViecRepository.findByBacSiIdAndNgayLam(lh.getBacSi().getId(), lh.getNgayHen());
            for (CaLamViec clv : shifts) {
                if (clv.getCaLam().equalsIgnoreCase("CA_NGAY") || clv.getCaLam().equalsIgnoreCase(ca)) {
                     phong = clv.getTenPhongHienThi();
                     break;
                }
            }
        }

        String phone = "";
        String email = "";
        if (lh.getBenhNhan().getTaiKhoan() != null) {
            phone = lh.getBenhNhan().getTaiKhoan().getSoDienThoai();
            email = lh.getBenhNhan().getTaiKhoan().getEmail();
        }

        String deptName = "Chưa phân khoa";
        if (lh.getBacSi() != null && lh.getBacSi().getId() != null) {
            try {
                List<BacSiKhoa> bsk = bacSiKhoaRepository.findByNhanVienId(lh.getBacSi().getId());
                if (bsk != null && !bsk.isEmpty() && bsk.get(0).getKhoa() != null) {
                    deptName = bsk.get(0).getKhoa().getTenKhoa();
                }
            } catch (Exception e) {
                log.warn("Không lấy được chuyên khoa của bác sĩ ID {}: {}", lh.getBacSi().getId(), e.getMessage());
            }
        }

        String sttTrangThai = null;
        if (sttOpt.isPresent()) {
            sttTrangThai = sttOpt.get().getTrangThai();
        }

        return LichHenResponse.builder()
                .id(lh.getId())
                .patientId(lh.getBenhNhan().getId())
                .patientName(lh.getBenhNhan().getHoTen())
                .doctorId(lh.getBacSi() != null ? lh.getBacSi().getId() : null)
                .doctorName(lh.getBacSi() != null ? lh.getBacSi().getHoTen() : "Bác sĩ bất kỳ")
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
                .gender(lh.getBenhNhan().getGioiTinh())
                .address(lh.getBenhNhan().getDiaChi())
                .email(email)
                .departmentName(deptName)
                .soThuTuTrangThai(sttTrangThai)
                .trangThaiThanhToan(ttTrangThai)
                .build();
    }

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

    @Override
    @Transactional
    public LichHenResponse createAppointment(LichHenRequest request) {
        AuthResponse account = currentAccount();
        if (isPatient(account)) request.setPatientId(account.getId());
        BenhNhan bn = benhNhanRepository.findById(request.getPatientId())
                .orElseGet(() -> benhNhanRepository.findByTaiKhoanId(request.getPatientId())
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin bệnh nhân!")));

        if (lichHenRepository.existsByBenhNhanIdAndTrangThai(bn.getId(), "CHO_XAC_NHAN")) {
            throw new RuntimeException("Bạn đang có lịch hẹn đang chờ xác nhận. Vui lòng hoàn tất thanh toán hoặc hủy lịch hẹn cũ trước khi đặt lịch mới!");
        }

        NhanVien nv = null;
        if (request.getDoctorId() != null && request.getDoctorId() > 0) {
            nv = nhanVienRepository.findById(request.getDoctorId())
                    .orElseGet(() -> nhanVienRepository.findByTaiKhoanId(request.getDoctorId()).orElse(null));
        }

        if (request.getDepartmentId() == null) {
            throw new RuntimeException("Vui lòng chọn khoa khám!");
        }
        Khoa khoa = khoaRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khoa khám với ID: " + request.getDepartmentId()));
        if (khoa.getGiaKham() == null || khoa.getGiaKham().signum() < 0) {
            throw new RuntimeException("Khoa khám chưa được cấu hình giá hợp lệ!");
        }
        if (nv != null) {
            boolean doctorBelongsToDepartment = bacSiKhoaRepository.findByNhanVienId(nv.getId()).stream()
                    .anyMatch(item -> item.getKhoa() != null
                            && request.getDepartmentId().equals(item.getKhoa().getId()));
            if (!doctorBelongsToDepartment) {
                throw new RuntimeException("Bác sĩ đã chọn không thuộc khoa khám!");
            }
        }

        if (nv != null) {
            validateSlotCapacity(nv.getId(), request.getNgayHen(), request.getKhungGio(), null);
            if (lichHenRepository.existsDuplicatePatientDoctorOnDate(bn.getId(), nv.getId(), request.getNgayHen(), request.getKhungGio(), null)) {
                throw new RuntimeException("Bạn đã có lịch khám chưa hoàn tất với bác sĩ " + nv.getHoTen() + " vào khung giờ " + request.getKhungGio() + " ngày " + request.getNgayHen() + "!");
            }
        }

        if (lichHenRepository.existsDuplicatePatientSlot(bn.getId(), request.getNgayHen(), request.getKhungGio(), null)) {
            throw new RuntimeException("Bạn đã có một lịch khám vào khung giờ " + request.getKhungGio() + " ngày " + request.getNgayHen() + "!");
        }

        LichHen lh = LichHen.builder()
                .benhNhan(bn)
                .bacSi(nv)
                .ngayHen(request.getNgayHen())
                .khungGio(request.getKhungGio())
                .trieuChung(request.getTrieuChung())
                .trangThai("CHO_XAC_NHAN")
                .nguonTao("ONLINE")
                .build();

        lh = lichHenRepository.save(lh);

        // Tạo ThanhToanLichHen cho lịch hẹn mới
        String method = "TAI_QUAY";
        if ("ONLINE".equalsIgnoreCase(request.getPhuongThucThanhToan())) {
            method = "ONLINE";
        }
        ThanhToanLichHen tt = ThanhToanLichHen.builder()
                .lichHen(lh)
                .soTien(khoa.getGiaKham())
                .phuongThuc(method)
                .trangThai("CHO_THANH_TOAN")
                .build();
        thanhToanLichHenRepository.save(tt);

        LichHenResponse resp = mapToResponse(lh);
        wsNotificationService.notifyAppointmentChange("APPOINTMENT_CREATED", resp);
        return resp;
    }

    @Override
    public LichHenResponse getAppointmentById(Integer id) {
        LichHen appointment = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn"));
        assertPatientOwns(appointment);
        return mapToResponse(appointment);
    }

    @Override
    public List<LichHenResponse> getAppointmentsByPatientId(Integer patientId) {
        AuthResponse account = currentAccount();
        if (isPatient(account)) patientId = account.getId();
        List<LichHen> list = lichHenRepository.findByBenhNhanId(patientId);
        if (list.isEmpty()) {
            list = lichHenRepository.findByBenhNhanTaiKhoanId(patientId);
        }
        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LichHenResponse cancelAppointment(Integer id) {
        LichHen lh = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));
        assertPatientOwns(lh);
        if ("DA_HUY".equals(lh.getTrangThai())) throw new RuntimeException("Lịch hẹn đã được hủy trước đó");
        if (soThuTuRepository.findByLichHenId(id)
                .filter(stt -> "DANG_KHAM".equals(stt.getTrangThai()) || "HOAN_THANH".equals(stt.getTrangThai()))
                .isPresent()) throw new RuntimeException("Không thể hủy lịch đã bắt đầu khám");
        lh.setTrangThai("DA_HUY");
        lh = lichHenRepository.save(lh);
        LichHenResponse resp = mapToResponse(lh);
        wsNotificationService.notifyAppointmentChange("APPOINTMENT_CANCELLED", resp);
        wsNotificationService.notifyDoctorQueueChange("PATIENT_CANCELLED", resp);
        return resp;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public LichHenResponse confirmPayment(Integer id) {
        LichHen lh = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));
        if ("DA_HUY".equals(lh.getTrangThai())) throw new RuntimeException("Không thể thanh toán lịch đã hủy");
        lh.setTrangThai("DA_XAC_NHAN");
        lh = lichHenRepository.save(lh);

        // Cập nhật ThanhToanLichHen
        thanhToanLichHenRepository.findByLichHen_Id(id).ifPresent(tt -> {
            tt.setTrangThai("DA_THANH_TOAN");
            thanhToanLichHenRepository.save(tt);
        });

        // Cấp số thứ tự khám ở trạng thái CHO_XAC_NHAN
        soThuTuAllocator.allocate(lh, "CHO_XAC_NHAN");

        return mapToResponse(lh);
    }

    @Override
    @Transactional
    public LichHenResponse updateAppointment(Integer id, LichHenRequest request) {
        LichHen lh = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));

        assertPatientOwns(lh);
        if (!"CHO_XAC_NHAN".equals(lh.getTrangThai())) throw new RuntimeException("Chỉ được đổi lịch đang chờ xác nhận");
        NhanVien nv = nhanVienRepository.findById(request.getDoctorId())
                .orElseGet(() -> nhanVienRepository.findByTaiKhoanId(request.getDoctorId())
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin bác sĩ!")));

        if (nv != null) {
            validateSlotCapacity(nv.getId(), request.getNgayHen(), request.getKhungGio(), id);
            if (lichHenRepository.existsDuplicatePatientDoctorOnDate(lh.getBenhNhan().getId(), nv.getId(), request.getNgayHen(), request.getKhungGio(), id)) {
                throw new RuntimeException("Bạn đã có lịch khám chưa hoàn tất với bác sĩ " + nv.getHoTen() + " vào khung giờ " + request.getKhungGio() + " ngày " + request.getNgayHen() + "!");
            }
        }

        if (lichHenRepository.existsDuplicatePatientSlot(lh.getBenhNhan().getId(), request.getNgayHen(), request.getKhungGio(), id)) {
            throw new RuntimeException("Bạn đã có một lịch khám vào khung giờ " + request.getKhungGio() + " ngày " + request.getNgayHen() + "!");
        }

        lh.setBacSi(nv);
        lh.setNgayHen(request.getNgayHen());
        lh.setKhungGio(request.getKhungGio());

        lh = lichHenRepository.save(lh);
        return mapToResponse(lh);
    }

    @Override
    @Transactional
    public LichHenResponse checkInAppointment(Integer id) {
        // Business validation is repeated here because check-in also records counter payment.
        LichHen lh = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));

        // 1. Kiểm tra/Cập nhật thanh toán nếu phương thức thanh toán là tại quầy và chưa thanh toán
        if ("DA_HUY".equals(lh.getTrangThai())) throw new RuntimeException("Không thể check-in lịch đã hủy");
        if (!LocalDate.now().equals(lh.getNgayHen())) throw new RuntimeException("Chỉ được check-in đúng ngày hẹn");
        Optional<ThanhToanLichHen> ttOpt = thanhToanLichHenRepository.findByLichHen_Id(id);
        if (ttOpt.isPresent()) {
            ThanhToanLichHen tt = ttOpt.get();
            if (!"DA_THANH_TOAN".equals(tt.getTrangThai())) {
                if (!"TAI_QUAY".equalsIgnoreCase(tt.getPhuongThuc())) {
                    throw new RuntimeException("Lịch thanh toán online chưa được VNPay xác nhận");
                }
                // Nếu thanh toán tại quầy: xác nhận thanh toán luôn khi tiếp đón
                tt.setTrangThai("DA_THANH_TOAN");
                thanhToanLichHenRepository.save(tt);
                
                lh.setTrangThai("DA_XAC_NHAN");
                lh = lichHenRepository.save(lh);
                
                log.info("Thu phí tại quầy thành công cho lịch hẹn ID: {}", id);
            }
        }

        // 2. Xử lý "Bác sĩ bất kỳ"
        boolean isAutoAssign = lh.getTrieuChung() != null && lh.getTrieuChung().contains("Bác sĩ bất kỳ");
        if (isAutoAssign) {
            // Lấy chuyên khoa từ bác sĩ placeholder hiện tại
            List<BacSiKhoa> bskList = bacSiKhoaRepository.findByNhanVienId(lh.getBacSi().getId());
            if (bskList != null && !bskList.isEmpty()) {
                Integer khoaId = bskList.get(0).getKhoa().getId();
                LocalDate today = LocalDate.now();
                String ca = getCaLamFromKhungGio(lh.getKhungGio());

                // Tìm tất cả ca làm việc hôm nay
                List<CaLamViec> todayShifts = caLamViecRepository.findByNgayLam(today);
                List<CaLamViec> activeShifts = todayShifts.stream().filter(clv -> {
                    // Check ca trực
                    boolean caKhop = clv.getCaLam().equalsIgnoreCase("CA_NGAY") || clv.getCaLam().equalsIgnoreCase(ca);
                    if (!caKhop) return false;
                    // Check khoa của bác sĩ
                    List<BacSiKhoa> bskDoc = bacSiKhoaRepository.findByNhanVienId(clv.getBacSi().getId());
                    return bskDoc != null && bskDoc.stream().anyMatch(bk -> bk.getKhoa().getId().equals(khoaId));
                }).collect(Collectors.toList());

                // Phân ngẫu nhiên bác sĩ đang trực ca này thuộc khoa đã chọn
                if (!activeShifts.isEmpty()) {
                    Random rand = new Random();
                    CaLamViec chosenShift = activeShifts.get(rand.nextInt(activeShifts.size()));
                    lh.setBacSi(chosenShift.getBacSi());
                    lh = lichHenRepository.save(lh);
                    log.info("Phân bổ ngẫu nhiên bác sĩ {} thuộc phòng {}", chosenShift.getBacSi().getHoTen(), chosenShift.getTenPhongHienThi());
                }
            }
        }

        // Cập nhật trạng thái lịch hẹn thành đã xác nhận
        lh.setTrangThai("DA_XAC_NHAN");
        lh = lichHenRepository.save(lh);

        // 3. Cập nhật Số thứ tự sang trạng thái CHO_GOI (lên làn trực tiếp phòng bác sĩ trực hôm nay)
        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lh.getId());
        if (sttOpt.isPresent()) {
            SoThuTu stt = sttOpt.get();
            stt.setTrangThai("CHO_GOI");
            stt.setBacSi(lh.getBacSi()); // Cập nhật bác sĩ thực tế nếu phân ngẫu nhiên
            soThuTuRepository.save(stt);
        } else {
            soThuTuAllocator.allocate(lh, "CHO_GOI");
        }

        return mapToResponse(lh);
    }

    @Override
    public List<LichHenResponse> getTodayAppointments() {
        List<LichHen> all = lichHenRepository.findAll();
        LocalDate today = LocalDate.now();
        // Lọc các lịch hẹn ngày hôm nay
        List<LichHen> todayList = all.stream().filter(lh -> lh.getNgayHen().equals(today)).collect(Collectors.toList());
        return todayList.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LichHenResponse updateLichHenStatus(Integer id, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        List<String> allowed = List.of("DA_HUY", "DA_XAC_NHAN", "CHO_GOI", "DANG_KHAM", "DANG_DOC_KQ", "DA_KHAM", "HOAN_THANH", "CHO_KHAM", "LAN_1", "LAN_2");
        if (!allowed.contains(normalized)) throw new RuntimeException("Trạng thái lịch hẹn không hợp lệ");
        LichHen lh = lichHenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Lịch hẹn không tồn tại!"));
        
        if ("DA_HUY".equals(lh.getTrangThai()) && !"DA_HUY".equals(normalized)) {
            throw new RuntimeException("Lịch đã hủy không thể chuyển trạng thái");
        }
        if ("DA_HUY".equals(normalized)) {
            lh.setTrangThai("DA_HUY");
        } else {
            lh.setTrangThai("DA_XAC_NHAN");
        }
        lh = lichHenRepository.save(lh);

        // Cập nhật trạng thái SoThuTu
        Optional<SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(id);
        if (sttOpt.isPresent()) {
            SoThuTu stt = sttOpt.get();
            if ("DANG_KHAM".equalsIgnoreCase(status) || "DANG_DOC_KQ".equalsIgnoreCase(status)) {
                stt.setTrangThai("DANG_KHAM");
            } else if ("DA_KHAM".equalsIgnoreCase(status) || "HOAN_THANH".equalsIgnoreCase(status)) {
                stt.setTrangThai("HOAN_THANH");
            } else if ("CHO_GOI".equalsIgnoreCase(status) || "LAN_1".equalsIgnoreCase(status) || "LAN_2".equalsIgnoreCase(status) || "CHO_KHAM".equalsIgnoreCase(status)) {
                stt.setTrangThai("CHO_GOI");
            }
            soThuTuRepository.save(stt);
        }

        return mapToResponse(lh);
    }

    @Override
    public java.util.Map<String, Long> getBookedSlotCounts(Integer doctorId, String ngayHenStr) {
        java.util.Map<String, Long> map = new java.util.HashMap<>();
        if (doctorId == null || ngayHenStr == null || ngayHenStr.trim().isEmpty()) {
            return map;
        }
        try {
            LocalDate ngayHen = LocalDate.parse(ngayHenStr);
            List<LichHen> list = lichHenRepository.findByBacSiIdAndNgayHenAndTrangThaiNot(doctorId, ngayHen, "DA_HUY");
            for (LichHen lh : list) {
                if (lh.getKhungGio() != null) {
                    map.put(lh.getKhungGio(), map.getOrDefault(lh.getKhungGio(), 0L) + 1);
                }
            }
        } catch (Exception e) {
            log.error("Lỗi khi đếm lượt đặt lịch: {}", e.getMessage());
        }
        return map;
    }

    @Override
    @Transactional
    public void hoanThanhKham(HoanThanhKhamRequest request) {
        LichHen lichHen = lichHenRepository.findById(request.getLichHenId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn"));

        if ("DA_HUY".equals(lichHen.getTrangThai())) throw new RuntimeException("Không thể hoàn thành lịch đã hủy");
        
        BenhAn benhAn = benhAnRepository.findByLichHenId(lichHen.getId()).orElse(null);
        if (benhAn != null && "HOAN_THANH".equals(benhAn.getTrangThai())) {
            throw new RuntimeException("Lịch hẹn đã được hoàn thành trước đó");
        }
        
        // lichHen.setTrangThai("HOAN_THANH"); // Removed: LichHen only accepts CHO_XAC_NHAN, DA_XAC_NHAN, DA_HUY
        java.util.Optional<com.poly.hospital_support.entity.SoThuTu> sttOpt = soThuTuRepository.findByLichHenId(lichHen.getId());
        if (sttOpt.isPresent()) {
            com.poly.hospital_support.entity.SoThuTu stt = sttOpt.get();
            stt.setTrangThai("HOAN_THANH");
            soThuTuRepository.save(stt);
        }
        lichHenRepository.save(lichHen);

        if (benhAn == null) {
            benhAn = new BenhAn();
            benhAn.setLichHen(lichHen);
            benhAn.setBenhNhan(lichHen.getBenhNhan());
            benhAn.setBacSi(lichHen.getBacSi());
            benhAn.setTrieuChung(lichHen.getTrieuChung());
        }
        benhAn.setChanDoan(request.getChanDoan());
        benhAn.setKetLuan(request.getGhiChu());
        benhAn.setTrangThai("HOAN_THANH");
        benhAnRepository.save(benhAn);

        if (request.getDanhSachThuoc() != null && !request.getDanhSachThuoc().isEmpty()) {
            DonThuoc donThuoc = new DonThuoc();
            donThuoc.setBenhAn(benhAn);
            donThuoc.setBacSi(lichHen.getBacSi());
            donThuoc.setBenhNhan(lichHen.getBenhNhan());
            donThuoc.setTrangThai("CHO_PHAT_THUOC");
            donThuoc.setTongTien(BigDecimal.ZERO);
            donThuoc = donThuocRepository.save(donThuoc);

            BigDecimal tongTien = BigDecimal.ZERO;

            for (HoanThanhKhamRequest.ThuocKeDon tkd : request.getDanhSachThuoc()) {
                Thuoc thuoc = thuocRepository.findFirstByTenThuoc(tkd.getName())
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc: " + tkd.getName()));

                if (thuoc.getSoLuongKhaDung() < tkd.getQty()) {
                    throw new RuntimeException("Thuốc '" + tkd.getName() + "' không đủ tồn kho khả dụng!");
                }

                thuoc.setSoLuongKhaDung(thuoc.getSoLuongKhaDung() - tkd.getQty());
                thuocRepository.save(thuoc);

                BigDecimal donGia = thuoc.getDonGia() != null ? thuoc.getDonGia() : BigDecimal.ZERO;
                BigDecimal thanhTien = donGia.multiply(BigDecimal.valueOf(tkd.getQty()));
                tongTien = tongTien.add(thanhTien);

                CTDonThuoc ct = new CTDonThuoc();
                ct.setDonThuoc(donThuoc);
                ct.setMedicine(thuoc);
                ct.setSoLuong(tkd.getQty());
                ct.setHuongDanSuDung(tkd.getUse());
                ct.setLoai("TRONG_DON");
                ctDonThuocRepository.save(ct);
            }

            donThuoc.setTongTien(tongTien);
            donThuocRepository.save(donThuoc);
            wsNotificationService.notifyPrescriptionChange("PRESCRIPTION_CREATED", donThuoc.getId());
        }

        wsNotificationService.notifyDoctorQueueChange("PATIENT_EXAMINED", benhAn.getId());
    }
}
