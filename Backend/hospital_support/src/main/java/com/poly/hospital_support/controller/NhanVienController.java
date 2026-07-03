package com.poly.hospital_support.controller;

import com.poly.hospital_support.dto.NhanVienRequest;
import com.poly.hospital_support.dto.NhanVienResponse;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.entity.BioBacSi;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.repository.BioBacSiRepository;
import com.poly.hospital_support.service.NhanVienService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/bac-si")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class NhanVienController {

    private final NhanVienService nhanVienService;
    private final BioBacSiRepository bioBacSiRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;

    @GetMapping
    public ResponseEntity<?> getAllDoctors(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) String search
    ) {
        List<NhanVien> nhanViens = nhanVienService.getAllDoctors(departmentId, search);
        List<Map<String, Object>> result = new ArrayList<>();

        for (NhanVien nv : nhanViens) {
            result.add(buildDoctorMap(nv));
        }

        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getDoctorById(@PathVariable Integer id) {
        try {
            NhanVien nv = nhanVienService.getDoctorById(id);
            String bioContent = getBioContent(nv);

            return ResponseEntity.ok(Map.of(
                    "nhanVien", buildDoctorMap(nv),
                    "bio", bioContent
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // ================= API GIÁM ĐỐC - QUẢN LÝ NHÂN VIÊN =================

    @GetMapping("/giam-doc/nhan-vien")
    public ResponseEntity<List<NhanVienResponse>> getAllNhanVienForDirector() {
        return ResponseEntity.ok(nhanVienService.getAllNhanVien());
    }

    @GetMapping("/giam-doc/nhan-vien/{id}")
    public ResponseEntity<NhanVienResponse> getNhanVienByIdForDirector(@PathVariable Integer id) {
        return ResponseEntity.ok(nhanVienService.getNhanVienById(id));
    }

    @PostMapping("/giam-doc/nhan-vien")
    public ResponseEntity<NhanVienResponse> createNhanVienForDirector(@RequestBody NhanVienRequest request) {
        return ResponseEntity.ok(nhanVienService.createNhanVien(request));
    }

    @PutMapping("/giam-doc/nhan-vien/{id}")
    public ResponseEntity<NhanVienResponse> updateNhanVienForDirector(
            @PathVariable Integer id,
            @RequestBody NhanVienRequest request
    ) {
        return ResponseEntity.ok(nhanVienService.updateNhanVien(id, request));
    }

    @DeleteMapping("/giam-doc/nhan-vien/{id}")
    public ResponseEntity<String> deleteNhanVienForDirector(@PathVariable Integer id) {
        nhanVienService.deleteNhanVien(id);
        return ResponseEntity.ok("Xóa nhân viên thành công!");
    }

    // ================= HÀM PHỤ =================

    private Map<String, Object> buildDoctorMap(NhanVien nv) {
        Map<String, Object> map = new HashMap<>();

        map.put("id", nv.getId());
        map.put("hoTen", nv.getHoTen());
        map.put("gioiTinh", nv.getGioiTinh());
        map.put("diaChi", nv.getDiaChi());
        map.put("ngaySinh", nv.getNgaySinh());
        map.put("ngayLam", nv.getNgayLam());
        map.put("taiKhoan", nv.getTaiKhoan());

        List<BacSiKhoa> bskList = bacSiKhoaRepository.findByNhanVienId(nv.getId());

        String primaryDept = "Khoa khám";
        String position = "Bác sĩ điều trị";
        List<Map<String, Object>> depts = new ArrayList<>();

        if (bskList != null && !bskList.isEmpty()) {
            BacSiKhoa first = bskList.get(0);

            if (first.getKhoa() != null) {
                primaryDept = first.getKhoa().getTenKhoa();
            }

            if (first.getChucVu() != null) {
                position = first.getChucVu();
            }

            for (BacSiKhoa bsk : bskList) {
                if (bsk.getKhoa() == null) {
                    continue;
                }

                Map<String, Object> dMap = new HashMap<>();
                dMap.put("id", bsk.getKhoa().getId());
                dMap.put("tenKhoa", bsk.getKhoa().getTenKhoa());
                dMap.put("slug", bsk.getKhoa().getSlug());
                dMap.put("chucVu", bsk.getChucVu() != null ? bsk.getChucVu() : "Bác sĩ điều trị");

                depts.add(dMap);
            }
        }

        map.put("chuyenKhoa", primaryDept);
        map.put("chucVu", position);
        map.put("khoaList", depts);
        map.put("bio", getBioContent(nv));

        return map;
    }

    private String getBioContent(NhanVien nv) {
        if (nv.getTaiKhoan() == null) {
            return "";
        }

        Optional<BioBacSi> bioOpt = bioBacSiRepository.findByTaiKhoanId(nv.getTaiKhoan().getId());

        return bioOpt.map(BioBacSi::getNoiDung).orElse("");
    }
}