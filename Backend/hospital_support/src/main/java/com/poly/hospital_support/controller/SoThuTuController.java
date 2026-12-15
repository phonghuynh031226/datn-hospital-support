package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.SoThuTuRequest;
import com.poly.hospital_support.dto.SoThuTuResponse;
import com.poly.hospital_support.service.SoThuTuService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/so-thu-tu")
@RequiredArgsConstructor
public class SoThuTuController {

    private final SoThuTuService soThuTuService;

    @PostMapping
    public ResponseEntity<?> createSoThuTu(@RequestBody SoThuTuRequest request) {
        try {
            SoThuTuResponse response = soThuTuService.createSoThuTu(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/bac-si/{bacSiId}")
    public ResponseEntity<List<SoThuTuResponse>> getQueueByDoctorAndDate(
            @PathVariable Integer bacSiId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngayKham) {
        return ResponseEntity.ok(soThuTuService.getQueueByDoctorAndDate(bacSiId, ngayKham));
    }

    @PutMapping("/{id}/call")
    public ResponseEntity<?> callPatient(@PathVariable Integer id) {
        try {
            SoThuTuResponse response = soThuTuService.callPatient(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completeQueue(@PathVariable Integer id) {
        try {
            SoThuTuResponse response = soThuTuService.completeQueue(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getSoThuTuById(@PathVariable Integer id) {
        try {
            SoThuTuResponse response = soThuTuService.getSoThuTuById(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/bac-si/{bacSiId}/summary")
    public ResponseEntity<Map<String, Object>> getQueueSummary(
            @PathVariable Integer bacSiId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngayKham) {
        return ResponseEntity.ok(soThuTuService.getQueueSummary(bacSiId, ngayKham));
    }
}