package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.CaiDatHeThong;
import com.poly.hospital_support.service.CaiDatHeThongService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/cai-dat")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CaiDatHeThongController {

    private final CaiDatHeThongService service;

    @GetMapping
    public ResponseEntity<CaiDatHeThong> getCaiDat() {
        return ResponseEntity.ok(service.getCaiDat());
    }

    @PutMapping
    public ResponseEntity<CaiDatHeThong> updateCaiDat(@RequestBody CaiDatHeThong caiDat) {
        return ResponseEntity.ok(service.saveCaiDat(caiDat));
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type) {
        
        Map<String, String> response = new HashMap<>();
        try {
            if (file.isEmpty()) {
                response.put("error", "File is empty");
                return ResponseEntity.badRequest().body(response);
            }

            String subFolder;

            switch (type) {
                case "logo":
                    subFolder = "logo";
                    break;

                case "banner":
                    subFolder = "banners";
                    break;

                case "doctor":
                case "staff":
                    subFolder = "doctors";
                    break;

                case "news":
                    subFolder = "news";
                    break;

                default:
                    subFolder = "uploads";
            }
            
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
}
