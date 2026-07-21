package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.TaiKhoanResponse;
import com.poly.hospital_support.service.TaiKhoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/giam-doc/tai-khoan")
@RequiredArgsConstructor
@CrossOrigin(
        origins = {
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175"
        }
)
public class TaiKhoanController {

    private final TaiKhoanService taiKhoanService;

    @GetMapping
    public ResponseEntity<List<TaiKhoanResponse>>
    getAllTaiKhoan(
            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            String vaiTro,

            @RequestParam(required = false)
            Integer trangThai
    ) {
        return ResponseEntity.ok(
                taiKhoanService.getAllTaiKhoan(
                        search,
                        vaiTro,
                        trangThai
                )
        );
    }

    @PutMapping("/{id}/trang-thai")
    public ResponseEntity<?> updateTrangThai(
            @PathVariable Integer id,
            @RequestBody Map<String, Integer> body
    ) {
        try {
            Integer trangThai =
                    body.get("trangThai");

            return ResponseEntity.ok(
                    taiKhoanService.updateTrangThai(
                            id,
                            trangThai
                    )
            );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    private ResponseEntity<Map<String, Object>>
    buildError(
            HttpStatus status,
            String message
    ) {
        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("success", false);
        result.put("status", status.value());
        result.put("message", message);

        return ResponseEntity
                .status(status)
                .body(result);
    }
}