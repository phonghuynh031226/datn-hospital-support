package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.CaiDatHeThong;
import com.poly.hospital_support.service.CaiDatHeThongService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/cai-dat")
@RequiredArgsConstructor
public class CaiDatHeThongController {

    private final CaiDatHeThongService service;
    private final com.poly.hospital_support.service.CloudinaryService cloudinaryService;

    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;

    @GetMapping
    public ResponseEntity<CaiDatHeThong> getCaiDat() {
        return ResponseEntity.ok(service.getCaiDat());
    }

    @PutMapping
    public ResponseEntity<CaiDatHeThong> updateCaiDat(
            @RequestBody CaiDatHeThong caiDat
    ) {
        return ResponseEntity.ok(service.saveCaiDat(caiDat));
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type
    ) {
        Map<String, String> response = new HashMap<>();

        try {
            validateImage(file);

            String subFolder = resolveSubFolder(type);
            Map<String, Object> uploadResult = cloudinaryService.uploadImage(file, "hospital_support/" + subFolder);
            String imageUrl = (String) uploadResult.get("secure_url");

            response.put("url", imageUrl);
            response.put("path", imageUrl);
            response.put("public_id", (String) uploadResult.get("public_id"));
            response.put("message", "Tải ảnh lên Cloudinary thành công");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            response.put(
                    "error",
                    e.getMessage() == null
                            ? "Không thể tải ảnh lên"
                            : e.getMessage()
            );

            return ResponseEntity
                    .status(500)
                    .body(response);
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vui lòng chọn file ảnh"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Ảnh không được vượt quá 5MB"
            );
        }

        String contentType = file.getContentType();

        if (
                contentType == null
                        || !contentType.startsWith("image/")
        ) {
            throw new IllegalArgumentException(
                    "File được chọn không phải ảnh"
            );
        }

        String extension = getExtension(
                file.getOriginalFilename()
        ).toLowerCase();

        if (
                !extension.equals(".jpg")
                        && !extension.equals(".jpeg")
                        && !extension.equals(".png")
                        && !extension.equals(".webp")
                        && !extension.equals(".gif")
        ) {
            throw new IllegalArgumentException(
                    "Chỉ chấp nhận JPG, JPEG, PNG, WEBP hoặc GIF"
            );
        }
    }

    private String resolveSubFolder(String type) {
        if (type == null) {
            return "uploads";
        }

        return switch (type.trim().toLowerCase()) {
            case "logo" -> "logo";
            case "banner" -> "banners";
            case "doctor", "staff" -> "doctors";
            case "news" -> "news";
            default -> "uploads";
        };
    }

    private String getExtension(String originalFileName) {
        if (
                originalFileName == null
                        || originalFileName.isBlank()
        ) {
            return ".jpg";
        }

        String cleanName =
                new File(originalFileName).getName();

        int dotIndex = cleanName.lastIndexOf('.');

        if (
                dotIndex < 0
                        || dotIndex == cleanName.length() - 1
        ) {
            return ".jpg";
        }

        return cleanName.substring(dotIndex);
    }
}