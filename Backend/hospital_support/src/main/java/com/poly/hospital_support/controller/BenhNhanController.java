package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.BenhNhanRequest;
import com.poly.hospital_support.service.BenhNhanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/benh-nhan")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BenhNhanController {

    private final BenhNhanService benhNhanService;

    @PostMapping
    public ResponseEntity<?> createPatient(@RequestBody BenhNhanRequest request) {
        try {
            Integer id = benhNhanService.createPatient(request);
            return ResponseEntity.ok(Map.of("id", id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
