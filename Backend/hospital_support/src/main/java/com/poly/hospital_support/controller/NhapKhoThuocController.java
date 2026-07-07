package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.NhapKhoThuoc;
import com.poly.hospital_support.service.NhapKhoThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nhap-kho")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class NhapKhoThuocController {

    private final NhapKhoThuocService service;

    @GetMapping
    public List<NhapKhoThuoc> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public NhapKhoThuoc getById(@PathVariable Integer id) {
        return service.getById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu nhập"));
    }

    @PostMapping
    public NhapKhoThuoc save(@RequestBody NhapKhoThuoc nhapKhoThuoc) {
        return service.save(nhapKhoThuoc);
    }

    @PutMapping("/{id}")
    public NhapKhoThuoc update(@PathVariable Integer id,
                               @RequestBody NhapKhoThuoc nhapKhoThuoc) {
        return service.update(id, nhapKhoThuoc);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}