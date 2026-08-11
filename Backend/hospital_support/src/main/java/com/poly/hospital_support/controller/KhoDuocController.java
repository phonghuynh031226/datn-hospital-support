package com.poly.hospital_support.controller;


import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.repository.ThuocRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/kho-duoc")
@CrossOrigin(origins = "http://localhost:5173")
public class KhoDuocController {

    @Autowired
    private ThuocRepository thuocRepository; // Inject repository vào

    @GetMapping("/ton-kho")
    public List<Thuoc> getTonKho() {
        return thuocRepository.findAll(); // Lấy toàn bộ thuốc từ bảng 'thuoc'
    }
}