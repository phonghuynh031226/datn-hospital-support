package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.BioBacSiRequest;
import com.poly.hospital_support.dto.BioBacSiResponse;
import com.poly.hospital_support.service.BioBacSiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bio-bac-si")
@RequiredArgsConstructor
@CrossOrigin(
        origins = {
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175"
        }
)
public class BioBacSiController {

    private final BioBacSiService bioBacSiService;

    @GetMapping
    public ResponseEntity<List<BioBacSiResponse>>
    getAll() {
        return ResponseEntity.ok(
                bioBacSiService.getAll()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(
            @PathVariable Integer id
    ) {
        try {
            return ResponseEntity.ok(
                    bioBacSiService.getById(id)
            );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }
    }

    @GetMapping("/tai-khoan/{maTaiKhoan}")
    public ResponseEntity<?> getByTaiKhoan(
            @PathVariable Integer maTaiKhoan
    ) {
        try {
            return ResponseEntity.ok(
                    bioBacSiService
                            .getByTaiKhoanId(
                                    maTaiKhoan
                            )
            );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }
    }

    @PostMapping
    public ResponseEntity<?> create(
            @Valid
            @RequestBody BioBacSiRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return validationError(bindingResult);
        }

        try {
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(
                            bioBacSiService.create(
                                    request
                            )
                    );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @Valid
            @RequestBody BioBacSiRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return validationError(bindingResult);
        }

        try {
            return ResponseEntity.ok(
                    bioBacSiService.update(
                            id,
                            request
                    )
            );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    @PutMapping("/tai-khoan/{maTaiKhoan}")
    public ResponseEntity<?> saveByTaiKhoan(
            @PathVariable Integer maTaiKhoan,
            @RequestBody BioBacSiRequest request
    ) {
        try {
            request.setMaTaiKhoan(maTaiKhoan);

            return ResponseEntity.ok(
                    bioBacSiService
                            .saveByTaiKhoan(request)
            );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Integer id
    ) {
        try {
            bioBacSiService.delete(id);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Xóa Bio bác sĩ thành công"
                    )
            );
        } catch (RuntimeException e) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    private ResponseEntity<Map<String, Object>>
    error(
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

    private ResponseEntity<Map<String, Object>>
    validationError(
            BindingResult bindingResult
    ) {
        String message = bindingResult
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error ->
                        error.getDefaultMessage()
                )
                .orElse("Dữ liệu không hợp lệ");

        return error(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}