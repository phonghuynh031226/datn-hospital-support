package com.poly.hospital_support.controller;

import com.poly.hospital_support.service.QueueSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/queue-sync")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class QueueSyncController {

    private final QueueSyncService queueSyncService;

    @GetMapping("/{queueKey}")
    public ResponseEntity<?> getQueueData(@PathVariable String queueKey) {
        String data = queueSyncService.getQueueData(queueKey);
        if (data == null) {
            return ResponseEntity.ok(Map.of("data", "[]"));
        }
        return ResponseEntity.ok(Map.of("data", data));
    }

    @PutMapping("/{queueKey}")
    public ResponseEntity<?> saveQueueData(@PathVariable String queueKey, @RequestBody Map<String, String> body) {
        String data = body.get("data");
        if (data == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Thiếu dữ liệu!"));
        }
        queueSyncService.saveQueueData(queueKey, data);
        return ResponseEntity.ok(Map.of("message", "Đã đồng bộ dữ liệu thành công!"));
    }
}
