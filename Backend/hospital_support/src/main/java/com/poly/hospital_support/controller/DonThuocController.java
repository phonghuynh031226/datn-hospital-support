package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import com.poly.hospital_support.repository.ThuocRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/don-thuoc")
@CrossOrigin(origins = "http://localhost:5173") // Đảm bảo trùng với cổng Vue.js
public class DonThuocController {

    private final DonThuocRepository donThuocRepository;
    private final CTDonThuocRepository ctDonThuocRepository;
    private final ThuocRepository thuocRepository;

    public DonThuocController(DonThuocRepository donThuocRepository,
                              CTDonThuocRepository ctDonThuocRepository,
                              ThuocRepository thuocRepository) {
        this.donThuocRepository = donThuocRepository;
        this.ctDonThuocRepository = ctDonThuocRepository;
        this.thuocRepository = thuocRepository;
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

    // ============ 4. Cập nhật trạng thái đơn thuốc (đổi thủ công) ============
//    @PutMapping("/{id}/trang-thai")
//    public ResponseEntity<?> capNhatTrangThai(@PathVariable Integer id,
//                                              @RequestBody Map<String, String> body) {
//        Optional<DonThuoc> donThuocOpt = donThuocRepository.findById(id);
//        if (donThuocOpt.isEmpty()) {
//            return ResponseEntity.notFound().build();
//        }
//
//        String trangThaiMoi = body.get("trangThai");
//        if (trangThaiMoi == null || trangThaiMoi.isBlank()) {
//            return ResponseEntity.badRequest().body("Trạng thái không được để trống");
//        }
//
//        DonThuoc donThuoc = donThuocOpt.get();
//        donThuoc.setTrangThai(trangThaiMoi);
//        donThuocRepository.save(donThuoc);
//
//        return ResponseEntity.ok(donThuoc);
//    }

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
                "YEU_CAU_SUA_DON",
                "DA_PHAT_THUOC"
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

        Optional<DonThuoc> donThuocOpt = donThuocRepository.findById(id);

        if (donThuocOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        DonThuoc donThuoc = donThuocOpt.get();

        // Lưu phương thức thanh toán từ client truyền lên
        donThuoc.setPaymentMethod(request.getPaymentMethod());

        List<CTDonThuoc> chiTietList = ctDonThuocRepository.findByDonThuocId(id);

        // 1. Trừ kho cho thuốc trong toa gốc
        for (CTDonThuoc ct : chiTietList) {
            Thuoc thuoc = ct.getMedicine();
            if (thuoc == null) continue;

            int soLuongCanTru = ct.getSoLuong() != null ? ct.getSoLuong() : 0;

            if (thuoc.getSoLuongKhaDung() < soLuongCanTru) {
                return ResponseEntity.badRequest()
                        .body("Thuốc \"" + thuoc.getTenThuoc() + "\" không đủ tồn kho (còn "
                                + thuoc.getSoLuongKhaDung() + ", cần " + soLuongCanTru + ")");
            }
            thuoc.setSoLuongKhaDung(thuoc.getSoLuongKhaDung() - soLuongCanTru);
            thuocRepository.save(thuoc);
        }

        // 2. Trừ kho + tạo bản ghi cho thuốc mua thêm (nếu có)
        if (request.getExtraMedicines() != null) {
            for (XacNhanRequest.ExtraMedicineDTO extra : request.getExtraMedicines()) {

                // Sửa từ findByTenThuoc thành findFirstByTenThuoc để lấy bản ghi đầu tiên, tránh lỗi 2 kết quả
                Optional<Thuoc> thuocOpt = thuocRepository.findFirstByTenThuoc(extra.getName());

                if (thuocOpt.isEmpty()) {
                    return ResponseEntity.badRequest().body("Không tìm thấy thuốc mua thêm: " + extra.getName());
                }
                Thuoc thuoc = thuocOpt.get();

                int qty = extra.getQty() != null ? extra.getQty() : 0;

                if (thuoc.getSoLuongKhaDung() < qty) {
                    return ResponseEntity.badRequest()
                            .body("Thuốc mua thêm \"" + extra.getName() + "\" không đủ tồn kho");
                }
                thuoc.setSoLuongKhaDung(thuoc.getSoLuongKhaDung() - qty);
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

        // 3. Cập nhật trạng thái đơn
        donThuoc.setTrangThai("DA_PHAT_THUOC");
        donThuocRepository.save(donThuoc);

        return ResponseEntity.ok().body("Phát thuốc và cập nhật tồn kho thành công");
    }

    // ============ DTO nội bộ cho request xác nhận ============
    public static class XacNhanRequest {
        private String paymentMethod;
        private List<ExtraMedicineDTO> extraMedicines;

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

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