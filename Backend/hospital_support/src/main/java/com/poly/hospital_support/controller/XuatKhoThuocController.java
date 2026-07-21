package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.XuatKhoThuoc;
import com.poly.hospital_support.service.XuatKhoThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/xuat-kho")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class XuatKhoThuocController {

    private final XuatKhoThuocService service;

    // Lấy danh sách phiếu xuất
    @GetMapping
    public List<XuatKhoThuoc> getAll() {
        return service.getAll();
    }

    // Lấy phiếu xuất theo id
    @GetMapping("/{id}")
    public XuatKhoThuoc getById(@PathVariable Integer id) {
        return service.getById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu xuất"));
    }

    // Tạo phiếu xuất
    @PostMapping
    public XuatKhoThuoc create(@RequestBody XuatKhoThuoc xuatKhoThuoc) {
        return service.save(xuatKhoThuoc);
    }

    // Cập nhật phiếu xuất
    @PutMapping("/{id}")
    public XuatKhoThuoc update(@PathVariable Integer id,
                               @RequestBody XuatKhoThuoc xuatKhoThuoc) {
        return service.update(id, xuatKhoThuoc);
    }

    // Xóa phiếu xuất
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}