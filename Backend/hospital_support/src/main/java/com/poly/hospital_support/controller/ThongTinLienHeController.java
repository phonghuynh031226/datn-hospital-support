package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.ThongTinLienHe;
import com.poly.hospital_support.service.ThongTinLienHeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/thong-tin-lien-he")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ThongTinLienHeController {

    private final ThongTinLienHeService service;

    @GetMapping
    public ResponseEntity<ThongTinLienHe> getThongTinLienHe() {

        return ResponseEntity.ok(
                service.getThongTinLienHe()
        );
    }

    @PutMapping
    public ResponseEntity<ThongTinLienHe> updateThongTinLienHe(
            @RequestBody ThongTinLienHe thongTinLienHe) {

        return ResponseEntity.ok(
                service.updateThongTinLienHe(thongTinLienHe)
        );
    }
}