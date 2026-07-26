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
@CrossOrigin(origins = "*")
public class CaiDatHeThongController {

    private final CaiDatHeThongService service;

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

            /*
             * Ảnh được lưu cố định trong backend:
             * hospital_support/uploads/images/{subFolder}
             *
             * Không lưu vào thư mục Frontend vì frontend và backend
             * có thể chạy ở hai thư mục hoặc hai máy khác nhau.
             */
            Path uploadDirectory = Paths.get(
                    System.getProperty("user.dir"),
                    "uploads",
                    "images",
                    subFolder
            ).toAbsolutePath().normalize();

            Files.createDirectories(uploadDirectory);

            String extension = getExtension(file.getOriginalFilename());
            String fileName =
                    System.currentTimeMillis()
                            + "_"
                            + UUID.randomUUID().toString().replace("-", "")
                            + extension;

            Path destination = uploadDirectory
                    .resolve(fileName)
                    .normalize();

            if (!destination.startsWith(uploadDirectory)) {
                throw new RuntimeException("Đường dẫn file không hợp lệ");
            }

            Files.copy(
                    file.getInputStream(),
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            String imageUrl =
                    "/images/"
                            + subFolder
                            + "/"
                            + fileName;

            response.put("url", imageUrl);
            response.put("path", imageUrl);
            response.put("message", "Tải ảnh lên thành công");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            e.printStackTrace();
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
