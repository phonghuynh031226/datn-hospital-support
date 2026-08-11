package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.BaoCaoKhamBenhResponse;
import com.poly.hospital_support.service.BaoCaoKhamBenhService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/giam-doc/bao-cao-kham-benh")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BaoCaoKhamBenhController {

    private final BaoCaoKhamBenhService baoCaoKhamBenhService;

    /**
     * Lấy toàn bộ báo cáo và danh sách lịch khám.
     *
     * Ví dụ:
     * GET /api/giam-doc/bao-cao-kham-benh
     *
     * GET /api/giam-doc/bao-cao-kham-benh
     *     ?tuNgay=2026-07-01
     *     &denNgay=2026-07-31
     *     &maBacSi=1
     *     &trangThai=DA_XAC_NHAN
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getBaoCao(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate tuNgay,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate denNgay,

            @RequestParam(required = false)
            Integer maBacSi,

            @RequestParam(required = false)
            Integer maKhoa,

            @RequestParam(required = false)
            String trangThai
    ) {
        Map<String, Object> response =
                baoCaoKhamBenhService.getBaoCao(
                        tuNgay,
                        denNgay,
                        maBacSi,
                        maKhoa,
                        trangThai
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Chỉ lấy danh sách chi tiết lịch khám.
     */
    @GetMapping("/danh-sach")
    public ResponseEntity<List<BaoCaoKhamBenhResponse>> getDanhSach(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate tuNgay,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate denNgay,

            @RequestParam(required = false)
            Integer maBacSi,

            @RequestParam(required = false)
            Integer maKhoa,

            @RequestParam(required = false)
            String trangThai
    ) {
        List<BaoCaoKhamBenhResponse> response =
                baoCaoKhamBenhService.getDanhSach(
                        tuNgay,
                        denNgay,
                        maBacSi,
                        maKhoa,
                        trangThai
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics(
            @RequestParam(required = false, defaultValue = "month") String period
    ) {
        return ResponseEntity.ok(baoCaoKhamBenhService.getAnalytics(period));
    }
}