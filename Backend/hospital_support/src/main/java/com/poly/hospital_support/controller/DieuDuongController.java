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

    @PostMapping("/dang-ky-truoc-tiep")
    public ResponseEntity<?> dangKyTruocTiep(@RequestBody DangKyTruocTiepRequest request) {
        try {
            LichHenResponse response = service.dangKyTruocTiep(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/chuyen-lan-kham/{lichHenId}")
    public ResponseEntity<?> chuyenLanKham(
            @PathVariable Integer lichHenId,
            @RequestParam(required = false) String lanKham,
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String danhSachDichVu
    ) {
        try {
            service.chuyenLanKham(lichHenId, lanKham, trangThai, danhSachDichVu);
            return ResponseEntity.ok(Map.of("message", "Cập nhật làn khám thành công"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
