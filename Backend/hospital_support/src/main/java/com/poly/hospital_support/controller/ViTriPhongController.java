package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.ViTriPhong;
import com.poly.hospital_support.service.ViTriPhongService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/vi-tri-phong")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ViTriPhongController {

    private final ViTriPhongService viTriPhongService;

    @GetMapping
    public ResponseEntity<List<ViTriPhong>> getRooms() {
        return ResponseEntity.ok(viTriPhongService.getRooms());
    }

    @GetMapping("/sodo/{soDoId}")
    public ResponseEntity<List<ViTriPhong>> getRoomsByFloor(@PathVariable Integer soDoId) {
        return ResponseEntity.ok(viTriPhongService.getRoomsByFloor(soDoId));
    }

    @PostMapping
    public ResponseEntity<ViTriPhong> createRoom(@RequestBody ViTriPhong room) {
        return ResponseEntity.ok(viTriPhongService.save(room));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ViTriPhong> updateRoom(@PathVariable Integer id, @RequestBody ViTriPhong room) {
        return ResponseEntity.ok(viTriPhongService.update(id, room));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRoom(@PathVariable Integer id) {
        viTriPhongService.delete(id);
        return ResponseEntity.ok(java.util.Map.of("message", "Xóa phòng thành công"));
    }
}
