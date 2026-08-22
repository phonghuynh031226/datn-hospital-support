package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.TinTuc;
import com.poly.hospital_support.entity.DanhMucTinTuc;
import com.poly.hospital_support.service.TinTucService;
import com.poly.hospital_support.dto.TinTucRequest;
import com.poly.hospital_support.repository.DanhMucTinTucRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/tin-tuc")
@RequiredArgsConstructor
public class TinTucController {

    private final TinTucService tinTucService;
    private final DanhMucTinTucRepository danhMucTinTucRepository;

    @GetMapping
    public ResponseEntity<Page<TinTuc>> getNews(
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("ngayTao").descending());
        Page<TinTuc> newsPage = tinTucService.getNews(categoryId, search, pageable);
        return ResponseEntity.ok(newsPage);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getNewsById(@PathVariable Integer id) {
        try {
            TinTuc news = tinTucService.getNewsById(id);
            return ResponseEntity.ok(news);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<?> getNewsBySlug(@PathVariable String slug) {
        try {
            TinTuc news = tinTucService.getNewsBySlug(slug);
            return ResponseEntity.ok(news);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> saveNews(@RequestBody TinTucRequest req) {
        try {
            validateNewsRequest(req);

            TinTuc news;
            if (req.getId() != null) {
                try {
                    news = tinTucService.getNewsById(req.getId());
                } catch (RuntimeException e) {
                    news = new TinTuc();
                }
            } else {
                news = new TinTuc();
            }

            news.setTieuDe(req.getTitle());
            news.setNoiDung(req.getContent());
            news.setAnhDaiDien(normalizeImagePath(req.getImage()));
            news.setGhim(req.getGhim() != null ? req.getGhim() : false);

            // Set slug from title
            String slug = toSlug(req.getTitle());
            if (req.getId() == null) {
                try {
                    tinTucService.getNewsBySlug(slug);
                    slug = slug + "-" + System.currentTimeMillis();
                } catch (RuntimeException e) {
                    // Slug is unique
                }
            }
            news.setSlug(slug);

            String catName = req.getCategory().trim();
            DanhMucTinTuc cat = danhMucTinTucRepository.findAll().stream()
                    .filter(c -> c.getTenDanhMuc() != null
                            && c.getTenDanhMuc().equalsIgnoreCase(catName))
                    .findFirst()
                    .orElseThrow(() ->
                            new IllegalArgumentException("Danh mục tin tức không tồn tại")
                    );
            news.setDanhMuc(cat);

            TinTuc saved = tinTucService.saveNews(news);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNews(@PathVariable Integer id) {
        try {
            tinTucService.deleteNews(id);
            return ResponseEntity.ok(Map.of("message", "Đã xóa bài viết thành công"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {
        Map<String, String> response = new HashMap<>();
        try {
            if (file.isEmpty()) {
                response.put("error", "File is empty");
                return ResponseEntity.badRequest().body(response);
            }

            String subFolder = "news";
            File targetDir = new File("d:/CODE/DU AN TOT NGHIEP/Backend/hospital_support/uploads/images/" + subFolder);

            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }

            String filename = file.getOriginalFilename();
            if (filename != null) {
                filename = filename.replaceAll("[^a-zA-Z0-9\\.\\-_]", "_");
            } else {
                filename = "upload_" + System.currentTimeMillis();
            }

            File destFile = new File(targetDir, filename);
            file.transferTo(destFile);

            response.put("url", "/images/" + subFolder + "/" + filename);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    private void validateNewsRequest(TinTucRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Dữ liệu tin tức không được để trống");
        }

        if (req.getTitle() == null || req.getTitle().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề bài viết không được để trống");
        }

        if (req.getContent() == null || req.getContent().isBlank()) {
            throw new IllegalArgumentException("Nội dung bài viết không được để trống");
        }

        if (req.getCategory() == null || req.getCategory().isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn danh mục tin tức");
        }

        String category = req.getCategory().trim();
        if (!category.matches("^[\\p{L}\\s]+$")) {
            throw new IllegalArgumentException(
                    "Tên danh mục chỉ được chứa chữ cái và khoảng trắng"
            );
        }

        String imagePath = normalizeImagePath(req.getImage());
        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("Tin tức bắt buộc phải có ảnh đại diện");
        }
    }

    private String normalizeImagePath(String imageValue) {
        if (imageValue == null || imageValue.isBlank()) {
            return null;
        }

        String value = imageValue.trim().replace('\\', '/');

        if (value.startsWith("/images/")) {
            return value;
        }

        if (value.startsWith("images/")) {
            return "/" + value;
        }

        if (value.startsWith("http://") || value.startsWith("https://")) {
            try {
                URI uri = URI.create(value);
                String path = uri.getPath();
                if (path != null && path.startsWith("/images/")) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        throw new IllegalArgumentException(
                "Ảnh tin tức phải được lưu bằng đường dẫn /images/..."
        );
    }

    private String toSlug(String input) {
        if (input == null) return "";
        String nonAccent = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return nonAccent.toLowerCase()
                .replaceAll("[đĐ]", "d")
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "")
                .trim();
    }
}