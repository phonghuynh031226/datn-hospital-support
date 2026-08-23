package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.YeuCauDichVu;
import com.poly.hospital_support.repository.YeuCauDichVuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/yeu-cau-dich-vu")
@RequiredArgsConstructor
public class YeuCauDichVuController {

    private final YeuCauDichVuRepository yeuCauDichVuRepository;
    private final com.poly.hospital_support.service.WebSocketNotificationService wsNotificationService;

    @GetMapping
    public ResponseEntity<List<YeuCauDichVu>> getAll() {
        return ResponseEntity.ok(yeuCauDichVuRepository.findAll());
    }

    @GetMapping("/benh-an/{benhAnId}")
    public ResponseEntity<List<YeuCauDichVu>> getByBenhAnId(@PathVariable Integer benhAnId) {
        return ResponseEntity.ok(yeuCauDichVuRepository.findByBenhAnId(benhAnId));
    }

    @GetMapping("/lich-hen/{lichHenId}")
    public ResponseEntity<List<YeuCauDichVu>> getByLichHenId(@PathVariable Integer lichHenId) {
        return ResponseEntity.ok(yeuCauDichVuRepository.findByBenhAnLichHenId(lichHenId));
    }

    @PutMapping("/{id}/trang-thai")
    public ResponseEntity<?> capNhatTrangThai(
            @PathVariable Integer id,
            @RequestBody(required = false) Map<String, String> body
    ) {
        YeuCauDichVu ycdv = yeuCauDichVuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy yêu cầu dịch vụ ID: " + id));

        if (body != null && body.containsKey("trangThai")) {
            ycdv.setTrangThai(body.get("trangThai"));
        } else {
            ycdv.setTrangThai("DA_CO_KET_QUA");
        }

        yeuCauDichVuRepository.save(ycdv);
        wsNotificationService.notifyLabRequestChange("LAB_REQUEST_UPDATED", ycdv);
        return ResponseEntity.ok(Map.of("message", "Cập nhật trạng thái dịch vụ thành công", "data", ycdv));
    }
}
