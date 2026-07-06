package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.ChiTietDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.repository.ChiTietDonThuocRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/don-thuoc")
@CrossOrigin(origins = "http://localhost:5173") // Đảm bảo trùng với cổng Vue.js
public class DuocSiController {

    @Autowired
    private DonThuocRepository donThuocRepository;

    // API lấy danh sách đơn chờ phát thuốc
    @GetMapping("/pending")
    public List<DonThuoc> getPendingPrescriptions() {
        return donThuocRepository.findByTrangThai("CHO_PHAT_THUOC");
    }


    @Autowired
    private ChiTietDonThuocRepository chiTietDonThuocRepository;

    @GetMapping("/{id}/chi-tiet")
    public List<ChiTietDonThuoc> getChiTietDonThuoc(@PathVariable Integer id) {
        // 1. Dùng biến instance 'chiTietDonThuocRepository'
        // 2. Truyền tham số 'id' vào thay vì 'donThuocId' (nếu bạn đặt tên path là {id})
        return chiTietDonThuocRepository.findByDonThuocId(id);
    }



}