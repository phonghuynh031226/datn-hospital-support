package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.LichHenRequest;
import com.poly.hospital_support.dto.LichHenResponse;
import com.poly.hospital_support.dto.HoanThanhKhamRequest;
import com.poly.hospital_support.service.LichHenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/lich-hen")
@RequiredArgsConstructor
public class LichHenController {

    private final LichHenService service;

    @PostMapping
    public ResponseEntity<?> createAppointment(@RequestBody LichHenRequest request) {
        try {
            LichHenResponse response = service.createAppointment(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getAppointmentById(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(service.getAppointmentById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<LichHenResponse>> getAppointmentsByPatientId(@PathVariable Integer patientId) {
        return ResponseEntity.ok(service.getAppointmentsByPatientId(patientId));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelAppointment(@PathVariable Integer id) {
        try {
            LichHenResponse response = service.cancelAppointment(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}/pay")
    public ResponseEntity<?> confirmPayment(@PathVariable Integer id) {
        try {
            LichHenResponse response = service.confirmPayment(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}/checkin")
    public ResponseEntity<?> checkInAppointment(@PathVariable Integer id) {
        try {
            LichHenResponse response = service.checkInAppointment(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/today")
    public ResponseEntity<List<LichHenResponse>> getTodayAppointments() {
        return ResponseEntity.ok(service.getTodayAppointments());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateAppointment(@PathVariable Integer id, @RequestBody LichHenRequest request) {
        try {
            LichHenResponse response = service.updateAppointment(id, request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateLichHenStatus(@PathVariable Integer id, @RequestParam String status) {
        try {
            LichHenResponse response = service.updateLichHenStatus(id, status);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/booked-slots")
    public ResponseEntity<?> getBookedSlotCounts(
            @RequestParam Integer doctorId,
            @RequestParam String ngayHen
    ) {
        return ResponseEntity.ok(service.getBookedSlotCounts(doctorId, ngayHen));
    }

    @PostMapping("/hoan-thanh-kham")
    public ResponseEntity<?> hoanThanhKham(@RequestBody HoanThanhKhamRequest request) {
        try {
            service.hoanThanhKham(request);
            return ResponseEntity.ok(java.util.Map.of("message", "Khám bệnh thành công!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }
}
