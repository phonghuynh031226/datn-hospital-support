package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.YeuCauDichVuRequest;
import com.poly.hospital_support.dto.YeuCauDichVuResponse;
import com.poly.hospital_support.service.YeuCauDichVuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/yeu-cau-dich-vu")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class YeuCauDichVuController {

    private final YeuCauDichVuService service;

    /**
     * Tạo yêu cầu dịch vụ
     */
    @PostMapping
    public ResponseEntity<?> create(@RequestBody YeuCauDichVuRequest request) {

        try {
            YeuCauDichVuResponse response = service.create(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

    }

    /**
     * Danh sách tất cả yêu cầu dịch vụ
     */
    @GetMapping
    public ResponseEntity<List<YeuCauDichVuResponse>> getAll() {

        return ResponseEntity.ok(service.getAll());

    }

    /**
     * Chi tiết yêu cầu dịch vụ
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {

        try {
            return ResponseEntity.ok(service.getById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

    }

    /**
     * Danh sách theo bệnh án
     */
    @GetMapping("/benh-an/{benhAnId}")
    public ResponseEntity<List<YeuCauDichVuResponse>> getByBenhAn(
            @PathVariable Integer benhAnId) {

        return ResponseEntity.ok(service.getByBenhAn(benhAnId));

    }

    /**
     * Cập nhật kết quả dịch vụ
     */
    @PutMapping("/{id}/ket-qua")
    public ResponseEntity<?> updateResult(
            @PathVariable Integer id,
            @RequestParam String ketQua) {

        try {
            return ResponseEntity.ok(service.updateResult(id, ketQua));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

    }

}