package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.CaLamViecResponse;
import com.poly.hospital_support.entity.CaLamViec;
import com.poly.hospital_support.service.CaLamViecService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ca-lam-viec")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CaLamViecController {

    private final CaLamViecService caLamViecService;

    private CaLamViecResponse mapToResponse(CaLamViec clv) {
        return CaLamViecResponse.builder()
                .id(clv.getId())
                .doctorId(clv.getBacSi().getId())
                .doctorName(clv.getBacSi().getHoTen())
                .ngayLam(clv.getNgayLam())
                .caLam(clv.getCaLam())
                .phongKham(clv.getPhongKham())
                .trangThai(clv.getTrangThai())
                .build();
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<CaLamViecResponse>> getShiftsByDoctor(@PathVariable Integer doctorId) {
        List<CaLamViec> list = caLamViecService.getShiftsByDoctor(doctorId);
        return ResponseEntity.ok(list.stream().map(this::mapToResponse).collect(Collectors.toList()));
    }

    @GetMapping("/today")
    public ResponseEntity<List<CaLamViecResponse>> getTodayShifts() {
        List<CaLamViec> list = caLamViecService.getShiftsByDate(LocalDate.now());
        return ResponseEntity.ok(list.stream().map(this::mapToResponse).collect(Collectors.toList()));
    }
}
