package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.DanhMucHuongDan;
import com.poly.hospital_support.service.DanhMucHuongDanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/danh-muc-huong-dan")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DanhMucHuongDanController {

    private final DanhMucHuongDanService service;

    @GetMapping
    public ResponseEntity<List<DanhMucHuongDan>> getAllCategories() {
        return ResponseEntity.ok(service.getAllCategories());
    }

    @PostMapping
    public ResponseEntity<DanhMucHuongDan> createCategory(@RequestBody DanhMucHuongDan category) {
        return ResponseEntity.ok(service.save(category));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCategory(@PathVariable Integer id, @RequestBody DanhMucHuongDan category) {
        try {
            return ResponseEntity.ok(service.update(id, category));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable Integer id) {
        try {
            service.delete(id);
            return ResponseEntity.ok(java.util.Map.of("message", "Xóa danh mục hướng dẫn thành công"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }
}
