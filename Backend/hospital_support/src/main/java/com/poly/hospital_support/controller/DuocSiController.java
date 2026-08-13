package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.CapNhatTrangThaiRequest;
import com.poly.hospital_support.dto.DonThuocChiTietDTO;
import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import com.poly.hospital_support.repository.DonThuocRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/don-thuoc")
@CrossOrigin(origins = "http://localhost:5173") // Đảm bảo trùng với cổng Vue.js
public class DuocSiController {

}

