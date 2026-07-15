package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;
import com.poly.hospital_support.service.SoThuTuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/so-thu-tu")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SoThuTuController {

    private final SoThuTuService service;

    /**
     * Cấp số thứ tự
     */
    @PostMapping
    public ResponseEntity<?> createQueueNumber(@RequestBody SoThuTuRequest request) {
        try {
            SoThuTuResponse response = service.createQueueNumber(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * Danh sách tất cả số thứ tự
     */
    @GetMapping
    public ResponseEntity<List<SoThuTuResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    /**
     * Chi tiết số thứ tự
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        try {
            SoThuTuResponse response = service.getById(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * Danh sách bệnh nhân theo bác sĩ
     */
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<SoThuTuResponse>> getByDoctor(
            @PathVariable Integer doctorId) {

        return ResponseEntity.ok(service.getByDoctor(doctorId));
    }

    /**
     * Cập nhật trạng thái
     * CHO_GOI
     * DANG_KHAM
     * HOAN_THANH
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Integer id,
            @RequestParam String status) {

        try {
            SoThuTuResponse response = service.updateStatus(id, status);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }
}