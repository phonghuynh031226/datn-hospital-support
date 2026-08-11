package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.SoDoBenhVien;
import com.poly.hospital_support.service.SoDoBenhVienService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/so-do-benh-vien")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SoDoBenhVienController {

    private final SoDoBenhVienService soDoBenhVienService;

    @GetMapping
    public ResponseEntity<List<SoDoBenhVien>> getHospitalMaps() {
        return ResponseEntity.ok(soDoBenhVienService.getHospitalMaps());
    }

    @PostMapping
    public ResponseEntity<SoDoBenhVien> createHospitalMap(@RequestBody SoDoBenhVien map) {
        return ResponseEntity.ok(soDoBenhVienService.save(map));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SoDoBenhVien> updateHospitalMap(@PathVariable Integer id, @RequestBody SoDoBenhVien map) {
        return ResponseEntity.ok(soDoBenhVienService.update(id, map));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteHospitalMap(@PathVariable Integer id) {
        soDoBenhVienService.delete(id);
        return ResponseEntity.ok(java.util.Map.of("message", "Xóa sơ đồ tầng thành công"));
    }
}
