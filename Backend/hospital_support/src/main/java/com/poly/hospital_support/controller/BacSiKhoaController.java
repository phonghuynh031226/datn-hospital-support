package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.BacSiKhoaResponse;
import com.poly.hospital_support.service.BacSiKhoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bac-si-khoa")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BacSiKhoaController {

    private final BacSiKhoaService service;

    /**
     * Danh sách bác sĩ
     */
    @GetMapping
    public ResponseEntity<List<BacSiKhoaResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    /**
     * Thông tin bác sĩ
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {

        try {
            BacSiKhoaResponse response = service.getById(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }

    }

}