package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.HuongDan;
import com.poly.hospital_support.service.HuongDanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/huong-dan")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class HuongDanController {

    private final HuongDanService huongDanService;

    @GetMapping
    public ResponseEntity<List<HuongDan>> getGuides(
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(huongDanService.getGuides(categoryId, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getGuideById(@PathVariable Integer id) {
        try {
            HuongDan hd = huongDanService.getGuideById(id);
            return ResponseEntity.ok(hd);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<HuongDan> createGuide(@RequestBody HuongDan guide) {
        return ResponseEntity.ok(huongDanService.save(guide));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateGuide(@PathVariable Integer id, @RequestBody HuongDan guide) {
        try {
            return ResponseEntity.ok(huongDanService.update(id, guide));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGuide(@PathVariable Integer id) {
        try {
            huongDanService.delete(id);
            return ResponseEntity.ok(java.util.Map.of("message", "Xóa hướng dẫn thành công"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }
}
