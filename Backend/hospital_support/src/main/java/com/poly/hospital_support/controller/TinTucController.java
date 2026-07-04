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
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/tin-tuc")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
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
            news.setAnhDaiDien(req.getImage());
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

            // Find or create category
            if (req.getCategory() != null && !req.getCategory().trim().isEmpty()) {
                String catName = req.getCategory().trim();
                DanhMucTinTuc cat = danhMucTinTucRepository.findAll().stream()
                        .filter(c -> c.getTenDanhMuc().equalsIgnoreCase(catName))
                        .findFirst()
                        .orElseGet(() -> {
                            DanhMucTinTuc newCat = new DanhMucTinTuc();
                            newCat.setTenDanhMuc(catName);
                            newCat.setSlug(toSlug(catName));
                            return danhMucTinTucRepository.save(newCat);
                        });
                news.setDanhMuc(cat);
            }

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
            
            // Resolve the path to Frontend public folder by checking parent directory presence
            File parentDir = new File(System.getProperty("user.dir"), "../../Frontend/hospital_support/public/images");
            File targetDir;
            if (parentDir.exists()) {
                targetDir = new File(parentDir, subFolder);
            } else {
                parentDir = new File(System.getProperty("user.dir"), "Frontend/hospital_support/public/images");
                if (parentDir.exists()) {
                    targetDir = new File(parentDir, subFolder);
                } else {
                    targetDir = new File(System.getProperty("user.dir"), "images/" + subFolder);
                }
            }
            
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
