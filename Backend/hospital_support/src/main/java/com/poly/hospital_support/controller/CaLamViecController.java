package com.poly.hospital_support.controller;


import com.poly.hospital_support.dto.CaLamViecRequest;
import com.poly.hospital_support.dto.CaLamViecResponse;

import com.poly.hospital_support.service.CaLamViecService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/ca-lam-viec")
@RequiredArgsConstructor
@CrossOrigin(
        origins = {
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175"
        }
)
public class CaLamViecController {

    private final CaLamViecService caLamViecService;


    // Xem danh sách
    @GetMapping
    public ResponseEntity<List<CaLamViecResponse>>
    getAll(
            @RequestParam(required = false)
            Integer maBacSi,

            @RequestParam(required = false)
            LocalDate ngayLam
    ) {
        return ResponseEntity.ok(
                caLamViecService.getAll(
                        maBacSi,
                        ngayLam
                )
        );
    }

    // Xem danh sách ca làm việc theo bác sĩ
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<CaLamViecResponse>> getByDoctorId(@PathVariable Integer doctorId) {
        return ResponseEntity.ok(caLamViecService.getAll(doctorId, null));
    }

    // Xem chi tiết
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(
            @PathVariable Integer id
    ) {
        try {
            return ResponseEntity.ok(
                    caLamViecService.getById(id)
            );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }
    }

    // Thêm
    @PostMapping
    public ResponseEntity<?> create(
            @Valid
            @RequestBody CaLamViecRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return validationError(
                    bindingResult
            );
        }

        try {
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(
                            caLamViecService.create(
                                    request
                            )
                    );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Sửa
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,

            @Valid
            @RequestBody CaLamViecRequest request,

            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return validationError(
                    bindingResult
            );
        }

        try {
            return ResponseEntity.ok(
                    caLamViecService.update(
                            id,
                            request
                    )
            );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Xóa
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Integer id
    ) {
        try {
            caLamViecService.delete(id);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Xóa lịch làm việc thành công"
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
    validationError(
            BindingResult bindingResult
    ) {
        String message =
                bindingResult
                        .getFieldErrors()
                        .stream()
                        .findFirst()
                        .map(error ->
                                error.getDefaultMessage()
                        )
                        .orElse(
                                "Dữ liệu không hợp lệ"
                        );

        return buildError(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private ResponseEntity<Map<String, Object>>
    buildError(
            HttpStatus status,
            String message
    ) {
        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("success", false);
        result.put(
                "status",
                status.value()
        );
        result.put("message", message);

        return ResponseEntity
                .status(status)
                .body(result);
    }
}

