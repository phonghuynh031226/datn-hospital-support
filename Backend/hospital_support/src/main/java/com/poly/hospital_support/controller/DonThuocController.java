package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.entity.NhapKhoThuoc;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import com.poly.hospital_support.repository.NhapKhoThuocRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.poly.hospital_support.dto.DonThuocResponse;
import com.poly.hospital_support.service.DonThuocService;
import com.poly.hospital_support.dto.AuthResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;

@RestController
@RequestMapping("/api/don-thuoc")
public class DonThuocController {

    private final DonThuocRepository donThuocRepository;
    private final CTDonThuocRepository ctDonThuocRepository;
    private final ThuocRepository thuocRepository;
    private final NhapKhoThuocRepository nhapKhoThuocRepository;
    private final DonThuocService donThuocService;
    private final com.poly.hospital_support.service.WebSocketNotificationService wsNotificationService;

    public DonThuocController(DonThuocRepository donThuocRepository,
                              CTDonThuocRepository ctDonThuocRepository,
                              ThuocRepository thuocRepository,
                              NhapKhoThuocRepository nhapKhoThuocRepository,
                              DonThuocService donThuocService,
                              com.poly.hospital_support.service.WebSocketNotificationService wsNotificationService) {
        this.donThuocRepository = donThuocRepository;
        this.ctDonThuocRepository = ctDonThuocRepository;
        this.thuocRepository = thuocRepository;
        this.nhapKhoThuocRepository = nhapKhoThuocRepository;
        this.donThuocService = donThuocService;
        this.wsNotificationService = wsNotificationService;
    }

    // ============ 1. Danh sách đơn chờ phát thuốc ============
    @GetMapping("/pending")
    public List<DonThuoc> getPendingPrescriptions() {
        return donThuocRepository.findAll();
    }

    // ============ 2. Toàn bộ danh sách đơn thuốc ============
    @GetMapping("/all")
    public List<DonThuoc> getAllPrescriptions() {
        return donThuocRepository.findAll();
    }

    // ============ 3. Chi tiết thuốc của 1 đơn ============
    @GetMapping("/{id}/chi-tiet")
    public ResponseEntity<List<CTDonThuoc>> getChiTietDonThuoc(@PathVariable Integer id) {
        List<CTDonThuoc> chiTietList = ctDonThuocRepository.findByDonThuocId(id);
        return ResponseEntity.ok(chiTietList);
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<DonThuocResponse>> getPrescriptionsByPatient(
            @PathVariable Integer patientId,
            @AuthenticationPrincipal AuthResponse account) {
        if (account != null && "BENH_NHAN".equals(account.getRole()) && !account.getId().equals(patientId)) {
            throw new AccessDeniedException("Bạn không có quyền xem đơn thuốc này");
        }
        return ResponseEntity.ok(donThuocService.getDonThuocResponseByPatientId(patientId));
    }

    // ============ 4. Cập nhật trạng thái đơn thuốc (đổi thủ công) ============
    @PutMapping("/{id}/trang-thai")
    public ResponseEntity<?> capNhatTrangThai(@PathVariable Integer id,
                                              @RequestBody Map<String, String> body) {
        Optional<DonThuoc> donThuocOpt = donThuocRepository.findById(id);
        if (donThuocOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String trangThaiMoi = body.get("trangThai");
        if (trangThaiMoi == null || trangThaiMoi.isBlank()) {
            return ResponseEntity.badRequest().body("Trạng thái không được để trống");
        }

        // Kiểm tra xem trạng thái truyền vào có khớp với ràng buộc database không
        List<String> trangThaiHopLe = List.of(
                "CHO_PHAT_THUOC",
                "DANG_CHUAN_BI",
                "CHO_THANH_TOAN",
                "YEU_CAU_SUA_DON"
        );

        if (!trangThaiHopLe.contains(trangThaiMoi)) {
            return ResponseEntity.badRequest().body("Trạng thái không hợp lệ theo quy định hệ thống!");
        }

        DonThuoc donThuoc = donThuocOpt.get();

        donThuoc.setTrangThai(trangThaiMoi);
        donThuocRepository.save(donThuoc);

        return ResponseEntity.ok(donThuoc);
    }

    // ============ 5. Xác nhận phát thuốc: trừ kho + đổi trạng thái ============
    @PostMapping("/{id}/xac-nhan")
    @Transactional
    public ResponseEntity<?> xacNhanPhatThuoc(@PathVariable Integer id,
                                              @RequestBody XacNhanRequest request) {

        Optional<DonThuoc> donThuocOpt = donThuocRepository.findByIdForUpdate(id);

        if (donThuocOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        DonThuoc donThuoc = donThuocOpt.get();

        if ("DA_PHAT_THUOC".equals(donThuoc.getTrangThai())) {
            return ResponseEntity.badRequest().body("Đơn thuốc đã được phát trước đó");
        }
        if (!List.of("CHO_PHAT_THUOC", "DANG_CHUAN_BI", "CHO_THANH_TOAN").contains(donThuoc.getTrangThai())) {
            return ResponseEntity.badRequest().body("Đơn thuốc chưa ở trạng thái có thể phát");
        }

        List<CTDonThuoc> chiTietList = ctDonThuocRepository.findByDonThuocId(id);

        if ("VNPAY".equalsIgnoreCase(request.getPaymentMethod()) || (donThuoc.getNgayThanhToan() != null && "VNPAY".equals(donThuoc.getPhuongThucThanhToan()))) {
            if (donThuoc.getNgayThanhToan() == null || !"VNPAY".equals(donThuoc.getPhuongThucThanhToan())
                    || !java.util.Objects.equals(donThuoc.getMaGiaoDich(), request.getMaGiaoDich()))
                throw new IllegalArgumentException("Đơn thuốc chưa được VNPay xác nhận thanh toán");
            java.math.BigDecimal expected = java.math.BigDecimal.ZERO;
            for (CTDonThuoc detail : chiTietList)
                expected = expected.add(detail.getMedicine().getDonGia().multiply(java.math.BigDecimal.valueOf(detail.getSoLuong())));
            if (request.getExtraMedicines() != null) for (var extra : request.getExtraMedicines()) {
                if (extra.getQty() == null || extra.getQty() <= 0) throw new IllegalArgumentException("Số lượng không hợp lệ");
                Thuoc medicine = thuocRepository.findFirstByTenThuoc(extra.getName()).orElseThrow();
                expected = expected.add(medicine.getDonGia().multiply(java.math.BigDecimal.valueOf(extra.getQty())));
            }
            if (expected.compareTo(donThuoc.getTongTien()) != 0)
                throw new IllegalArgumentException("Tổng tiền thuốc đã thay đổi so với giao dịch VNPay");
        }

        // 1. Trừ kho cho thuốc trong toa gốc theo lô (FEFO)
        for (CTDonThuoc ct : chiTietList) {
            Thuoc thuoc = ct.getMedicine();
            if (thuoc == null) continue;

            int soLuongCanTru = ct.getSoLuong() != null ? ct.getSoLuong() : 0;

            if (soLuongCanTru <= 0) throw new IllegalArgumentException("Số lượng thuốc phải lớn hơn 0");

            if (thuoc.getSoLuongTon() < soLuongCanTru) {
                return ResponseEntity.badRequest()
                        .body("Thuốc \"" + thuoc.getTenThuoc() + "\" không đủ tồn kho khả dụng (còn "
                                + thuoc.getSoLuongKhaDung() + ", cần " + soLuongCanTru + ")");
            }

            // Trừ từ các lô nhập kho (FEFO)
            List<NhapKhoThuoc> activeLots = nhapKhoThuocRepository
                    .findByThuocIdAndSoLuongConLaiGreaterThanOrderByHanSuDungAsc(thuoc.getId(), 0);

            int remainingToDeduct = soLuongCanTru;
            for (NhapKhoThuoc lot : activeLots) {
                if (remainingToDeduct <= 0) {
                    break;
                }
                int currentLotQty = lot.getSoLuongConLai();
                if (currentLotQty >= remainingToDeduct) {
                    lot.setSoLuongConLai(currentLotQty - remainingToDeduct);
                    if (lot.getSoLuongConLai() == 0) {
                        lot.setTrangThai("HET_HANG");
                    }
                    nhapKhoThuocRepository.save(lot);
                    remainingToDeduct = 0;
                } else {
                    lot.setSoLuongConLai(0);
                    lot.setTrangThai("HET_HANG");
                    nhapKhoThuocRepository.save(lot);
                    remainingToDeduct -= currentLotQty;
                }
            }

            // Cập nhật tồn kho tổng thể trong bảng Thuoc (giảm cả tồn vật lý và khả dụng)
            if (remainingToDeduct > 0) {
                throw new IllegalStateException("Tồn kho theo lô của thuốc " + thuoc.getTenThuoc() + " không đủ");
            }
            // soLuongKhaDung was already reserved when the doctor created the prescription.
            thuoc.setSoLuongTon(thuoc.getSoLuongTon() - soLuongCanTru);
            thuocRepository.save(thuoc);
        }

        // 2. Trừ kho + tạo bản ghi cho thuốc mua thêm (nếu có) theo lô (FEFO)
        if (request.getExtraMedicines() != null) {
            for (XacNhanRequest.ExtraMedicineDTO extra : request.getExtraMedicines()) {

                Optional<Thuoc> thuocOpt = thuocRepository.findFirstByTenThuoc(extra.getName());

                if (thuocOpt.isEmpty()) {
                    return ResponseEntity.badRequest().body("Không tìm thấy thuốc mua thêm: " + extra.getName());
                }
                Thuoc thuoc = thuocOpt.get();

                int qty = extra.getQty() != null ? extra.getQty() : 0;

                if (qty <= 0) throw new IllegalArgumentException("Số lượng thuốc mua thêm phải lớn hơn 0");

                if (thuoc.getSoLuongKhaDung() < qty) {
                    return ResponseEntity.badRequest()
                            .body("Thuốc mua thêm \"" + extra.getName() + "\" không đủ tồn kho khả dụng");
                }

                // Trừ từ các lô nhập kho (FEFO)
                List<NhapKhoThuoc> activeLots = nhapKhoThuocRepository
                        .findByThuocIdAndSoLuongConLaiGreaterThanOrderByHanSuDungAsc(thuoc.getId(), 0);

                int remainingToDeduct = qty;
                for (NhapKhoThuoc lot : activeLots) {
                    if (remainingToDeduct <= 0) {
                        break;
                    }
                    int currentLotQty = lot.getSoLuongConLai();
                    if (currentLotQty >= remainingToDeduct) {
                        lot.setSoLuongConLai(currentLotQty - remainingToDeduct);
                        if (lot.getSoLuongConLai() == 0) {
                            lot.setTrangThai("HET_HANG");
                        }
                        nhapKhoThuocRepository.save(lot);
                        remainingToDeduct = 0;
                    } else {
                        lot.setSoLuongConLai(0);
                        lot.setTrangThai("HET_HANG");
                        nhapKhoThuocRepository.save(lot);
                        remainingToDeduct -= currentLotQty;
                    }
                }

                if (remainingToDeduct > 0) {
                    throw new IllegalStateException("Tồn kho theo lô của thuốc " + thuoc.getTenThuoc() + " không đủ");
                }
                thuoc.setSoLuongKhaDung(thuoc.getSoLuongKhaDung() - qty);
                thuoc.setSoLuongTon(thuoc.getSoLuongTon() - qty);
                thuocRepository.save(thuoc);

                // Lưu lại thành 1 dòng chi tiết đơn thuốc với loai = "TRONG_DON"
                CTDonThuoc extraCt = new CTDonThuoc();
                extraCt.setDonThuoc(donThuoc);
                extraCt.setMedicine(thuoc);
                extraCt.setSoLuong(qty);
                extraCt.setLoai("TRONG_DON");
                ctDonThuocRepository.save(extraCt);
            }
        }

        // 3. Tính tổng tiền toàn bộ đơn thuốc và cập nhật trạng thái đơn
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        List<CTDonThuoc> allDetails = ctDonThuocRepository.findByDonThuocId(id);
        for (CTDonThuoc ct : allDetails) {
            if (ct.getMedicine() != null && ct.getMedicine().getDonGia() != null && ct.getSoLuong() != null) {
                total = total.add(ct.getMedicine().getDonGia().multiply(java.math.BigDecimal.valueOf(ct.getSoLuong())));
            }
        }
        donThuoc.setTongTien(total);
        donThuoc.setTrangThai("DA_PHAT_THUOC");
        donThuoc.setPhuongThucThanhToan(request.getPaymentMethod() != null ? request.getPaymentMethod() : "TIEN_MAT");
        if (request.getMaGiaoDich() != null) {
            donThuoc.setMaGiaoDich(request.getMaGiaoDich());
        }
        donThuoc.setNgayThanhToan(java.time.LocalDateTime.now());
        donThuocRepository.save(donThuoc);

        wsNotificationService.notifyPrescriptionChange("PRESCRIPTION_DISPENSED", id);

        return ResponseEntity.ok().body("Phát thuốc và cập nhật tồn kho thành công");
    }

    // ============ DTO nội bộ cho request xác nhận ============
    public static class XacNhanRequest {
        private String paymentMethod;
        private String maGiaoDich;
        private List<ExtraMedicineDTO> extraMedicines;

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

        public String getMaGiaoDich() { return maGiaoDich; }
        public void setMaGiaoDich(String maGiaoDich) { this.maGiaoDich = maGiaoDich; }

        public List<ExtraMedicineDTO> getExtraMedicines() { return extraMedicines; }
        public void setExtraMedicines(List<ExtraMedicineDTO> extraMedicines) { this.extraMedicines = extraMedicines; }

        public static class ExtraMedicineDTO {
            private String name;
            private Integer qty;

            public String getName() { return name; }
            public void setName(String name) { this.name = name; }

            public Integer getQty() { return qty; }
            public void setQty(Integer qty) { this.qty = qty; }
        }
    }
}
