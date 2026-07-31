package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.*;
import com.poly.hospital_support.service.DieuDuongService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dieu-duong")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DieuDuongController {

    private final DieuDuongService service;

    /**
     * Chức năng 1: Tra cứu và kiểm tra lịch hẹn đặt trước
     * GET /api/dieu-duong/lich-hen
     */
    @GetMapping("/lich-hen")
    public ResponseEntity<List<LichHenResponse>> getLichHen(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngayHen,
            @RequestParam(required = false) String phuongThucThanhToan,
            @RequestParam(required = false) String trangThaiThanhToan,
            @RequestParam(required = false) String trangThaiLichHen
    ) {
        return ResponseEntity.ok(service.getLichHen(keyword, ngayHen, phuongThucThanhToan, trangThaiThanhToan, trangThaiLichHen));
    }

    /**
     * Chức năng 2: Thu phí khám trực tiếp tại quầy
     * POST /api/dieu-duong/thu-phi/{lichHenId}
     * - Bệnh nhân đặt lịch thanh toán tại quầy: Bắt thanh toán mới cấp số & cấp phòng.
     * - Chọn bác sĩ -> Cấp sẵn phòng bác sĩ đó.
     * - Chưa chọn bác sĩ -> Cấp phòng ngẫu nhiên nếu còn trống.
     */
    @PostMapping("/thu-phi/{lichHenId}")
    public ResponseEntity<?> thuPhiTaiQuay(@PathVariable Integer lichHenId) {
        try {
            LichHenResponse response = service.thuPhiTaiQuay(lichHenId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * Chức năng 3: Xác nhận bệnh nhân có lịch hẹn trước
     * PUT /api/dieu-duong/xac-nhan-checkin/{lichHenId}
     * - Bệnh nhân đã thanh toán online -> tới quầy xác nhận check-in.
     */
    @PutMapping("/xac-nhan-checkin/{lichHenId}")
    public ResponseEntity<?> xacNhanCheckIn(@PathVariable Integer lichHenId) {
        try {
            LichHenResponse response = service.xacNhanCheckIn(lichHenId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * In phiếu số đã cấp từ trước
     * GET /api/dieu-duong/in-phieu/{lichHenId}
     */
    @GetMapping("/in-phieu/{lichHenId}")
    public ResponseEntity<?> getPhieuIn(@PathVariable Integer lichHenId) {
        try {
            PhieuKhamResponse response = service.getPhieuIn(lichHenId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * Chức năng 4: Điều phối bệnh nhân sang phòng cận lâm sàng
     * GET /api/dieu-duong/can-lam-sang
     */
    @GetMapping("/can-lam-sang")
    public ResponseEntity<List<CanLamSangResponse>> getDanhSachCanLamSang() {
        return ResponseEntity.ok(service.getDanhSachCanLamSang());
    }

    /**
     * PUT /api/dieu-duong/dieu-phoi-can-lam-sang/{yeuCauId}
     */
    @PutMapping("/dieu-phoi-can-lam-sang/{yeuCauId}")
    public ResponseEntity<?> dieuPhoiCanLamSang(
            @PathVariable Integer yeuCauId,
            @RequestBody DieuPhoiCanLamSangRequest request
    ) {
        try {
            CanLamSangResponse response = service.dieuPhoiCanLamSang(yeuCauId, request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * DELETE /api/dieu-duong/dieu-phoi-can-lam-sang/{yeuCauId}
     */
    @DeleteMapping("/dieu-phoi-can-lam-sang/{yeuCauId}")
    public ResponseEntity<?> huyDieuPhoiCanLamSang(@PathVariable Integer yeuCauId) {
        try {
            service.huyDieuPhoiCanLamSang(yeuCauId);
            return ResponseEntity.ok(Map.of("message", "Đã hủy điều phối cận lâm sàng thành công!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
