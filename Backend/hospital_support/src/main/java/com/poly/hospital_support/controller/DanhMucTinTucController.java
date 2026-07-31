package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.DanhMucTinTuc;
import com.poly.hospital_support.service.DanhMucTinTucService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/danh-muc-tin-tuc")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DanhMucTinTucController {

    private final DanhMucTinTucService service;

    /**
     * Lấy toàn bộ danh mục tin tức.
     *
     * GET /api/danh-muc-tin-tuc
     */
    @GetMapping
    public ResponseEntity<List<DanhMucTinTuc>>
    getAllCategories() {

        return ResponseEntity.ok(
                service.getAll()
        );
    }

    /**
     * Lấy chi tiết một danh mục.
     *
     * GET /api/danh-muc-tin-tuc/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getCategoryById(
            @PathVariable Integer id
    ) {
        try {
            return ResponseEntity.ok(
                    service.getById(id)
            );
        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(404)
                    .body(
                            Map.of(
                                    "error",
                                    e.getMessage()
                            )
                    );
        }
    }

    /**
     * Thêm danh mục mới.
     *
     * POST /api/danh-muc-tin-tuc
     */
    @PostMapping
    public ResponseEntity<?> createCategory(
            @RequestBody DanhMucTinTuc danhMuc
    ) {
        try {
            DanhMucTinTuc saved =
                    service.create(danhMuc);

            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "error",
                                    e.getMessage()
                            )
                    );
        } catch (Exception e) {
            return ResponseEntity
                    .internalServerError()
                    .body(
                            Map.of(
                                    "error",
                                    "Không thể thêm danh mục"
                            )
                    );
        }
    }

    /**
     * Cập nhật danh mục.
     *
     * PUT /api/danh-muc-tin-tuc/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCategory(
            @PathVariable Integer id,
            @RequestBody DanhMucTinTuc danhMuc
    ) {
        try {
            DanhMucTinTuc updated =
                    service.update(id, danhMuc);

            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "error",
                                    e.getMessage()
                            )
                    );
        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(404)
                    .body(
                            Map.of(
                                    "error",
                                    e.getMessage()
                            )
                    );
        }
    }

    /**
     * Xóa danh mục.
     *
     * DELETE /api/danh-muc-tin-tuc/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategory(
            @PathVariable Integer id
    ) {
        try {
            service.delete(id);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Đã xóa danh mục thành công"
                    )
            );
        } catch (RuntimeException e) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "error",
                                    e.getMessage()
                            )
                    );
        }
    }
}