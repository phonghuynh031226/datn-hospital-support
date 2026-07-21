package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.KhoaRequest;
import com.poly.hospital_support.dto.KhoaResponse;
import com.poly.hospital_support.service.KhoaService;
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
@RequestMapping("/api/khoa")
@RequiredArgsConstructor
@CrossOrigin(
        origins = {
                "http://localhost:5173",
                "http://localhost:5174",
                "http://localhost:5175"
        }
)
public class KhoaController {

    private final KhoaService khoaService;

    /*
     * GET /api/khoa
     * GET /api/khoa?search=tim
     */
    @GetMapping
    public ResponseEntity<List<KhoaResponse>>
    getDepartments(
            @RequestParam(
                    required = false
            ) String search
    ) {
        return ResponseEntity.ok(
                khoaService.getDepartments(search)
        );
    }

    /*
     * GET /api/khoa/1
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getDepartmentById(
            @PathVariable Integer id
    ) {
        try {
            return ResponseEntity.ok(
                    khoaService.getDepartmentById(id)
            );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }
    }

    /*
     * GET /api/khoa/slug/tim-mach
     */
    @GetMapping("/slug/{slug}")
    public ResponseEntity<?> getDepartmentBySlug(
            @PathVariable String slug
    ) {
        try {
            return ResponseEntity.ok(
                    khoaService.getDepartmentBySlug(slug)
            );
        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        }
    }

    /*
     * POST /api/khoa
     */
    @PostMapping
    public ResponseEntity<?> createDepartment(
            @Valid
            @RequestBody KhoaRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return buildValidationError(
                    bindingResult
            );
        }

        try {
            KhoaResponse response =
                    khoaService.createDepartment(
                            request
                    );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (RuntimeException e) {
            return buildError(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    /*
     * PUT /api/khoa/1
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateDepartment(
            @PathVariable Integer id,
            @Valid
            @RequestBody KhoaRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return buildValidationError(
                    bindingResult
            );
        }

        try {
            return ResponseEntity.ok(
                    khoaService.updateDepartment(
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

    /*
     * DELETE /api/khoa/1
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDepartment(
            @PathVariable Integer id
    ) {
        try {
            khoaService.deleteDepartment(id);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Xóa chuyên khoa thành công"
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
        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("success", false);
        response.put("status", status.value());
        response.put("message", message);

        return ResponseEntity
                .status(status)
                .body(response);
    }

    private ResponseEntity<Map<String, Object>>
    buildValidationError(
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
}