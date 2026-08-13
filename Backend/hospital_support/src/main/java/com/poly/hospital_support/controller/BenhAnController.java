package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.BenhAn;
import com.poly.hospital_support.service.BenhAnService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.poly.hospital_support.security.AuthenticatedAccount;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

@RestController
@RequestMapping("/api/benh-an")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BenhAnController {

    private final BenhAnService benhAnService;

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<BenhAn>> getPatientMedicalHistory(
            @PathVariable Integer patientId,
            @RequestParam(required = false) String search,
            @AuthenticationPrincipal AuthenticatedAccount account
    ) {
        if (account != null && "BENH_NHAN".equals(account.role()) && !account.id().equals(patientId)) {
            throw new AccessDeniedException("Bạn không có quyền xem bệnh án này");
        }
        return ResponseEntity.ok(benhAnService.getPatientMedicalHistory(patientId, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getMedicalRecordById(@PathVariable Integer id) {
        try {
            BenhAn benhAn = benhAnService.getMedicalRecordById(id);
            return ResponseEntity.ok(benhAn);
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", exception.getMessage()));
        }
    }
}
