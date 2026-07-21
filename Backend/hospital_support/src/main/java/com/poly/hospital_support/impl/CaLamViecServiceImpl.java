package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.CaLamViec;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.repository.CaLamViecRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.service.CaLamViecService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaLamViecServiceImpl implements CaLamViecService {

    private final CaLamViecRepository caLamViecRepository;
    private final NhanVienRepository nhanVienRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;

    @Override
    public List<CaLamViec> getShiftsByDoctor(Integer doctorId) {
        generateMockShiftsIfNeeded();
        return caLamViecRepository.findByBacSiId(doctorId);
    }

    @Override
    public List<CaLamViec> getShiftsByDate(LocalDate date) {
        generateMockShiftsIfNeeded();
        return caLamViecRepository.findByNgayLam(date);
    }

    @Override
    public List<CaLamViec> getShiftsByDoctorAndDate(Integer doctorId, LocalDate date) {
        generateMockShiftsIfNeeded();
        return caLamViecRepository.findByBacSiIdAndNgayLam(doctorId, date);
    }

    @Override
    @Transactional
    public void generateMockShiftsIfNeeded() {
        if (caLamViecRepository.count() > 0) {
            return;
        }

        log.info("Bắt đầu tạo dữ liệu mẫu CaLamViec...");
        List<NhanVien> allStaff = nhanVienRepository.findAll();
        // Lọc ra các bác sĩ (bác sĩ có bản ghi trong bac_si_khoa hoặc có role bác sĩ)
        LocalDate today = LocalDate.now();

        for (NhanVien nv : allStaff) {
            List<BacSiKhoa> bskList = bacSiKhoaRepository.findByNhanVienId(nv.getId());
            if (bskList == null || bskList.isEmpty()) {
                continue; // Không phải bác sĩ
            }

            String khoaTen = bskList.get(0).getKhoa().getTenKhoa();
            String defaultRoom = getRoomByDeptName(khoaTen);

            // Tạo ca trực cho 14 ngày tiếp theo
            for (int i = 0; i < 14; i++) {
                LocalDate date = today.plusDays(i);
                // Bác sĩ trực cách ngày
                if ((nv.getId() + i) % 2 == 0) {
                    String ca = (i % 3 == 0) ? "CA_NGAY" : ((i % 3 == 1) ? "SANG" : "CHIEU");
                    CaLamViec clv = CaLamViec.builder()
                            .bacSi(nv)
                            .ngayLam(date)
                            .caLam(ca)
                            .phongKham(defaultRoom)
                            .trangThai("CHO_BAT_DAU")
                            .build();
                    try {
                        caLamViecRepository.save(clv);
                    } catch (Exception e) {
                        // Tránh duplicate unique constraint
                        log.warn("Lỗi khi lưu ca làm việc mẫu: {}", e.getMessage());
                    }
                }
            }
        }
        log.info("Hoàn thành tạo dữ liệu mẫu CaLamViec.");
    }

    private String getRoomByDeptName(String deptName) {
        if (deptName == null) return "Phòng 101";
        if (deptName.contains("Tim mạch")) return "Phòng 101";
        if (deptName.contains("Nội tổng quát") || deptName.contains("Nội tổng hợp")) return "Phòng 201";
        if (deptName.contains("Ngoại khoa") || deptName.contains("Ngoại tổng hợp")) return "Phòng 202";
        if (deptName.contains("Sản phụ khoa")) return "Phòng 203";
        if (deptName.contains("Nhi khoa")) return "Phòng 204";
        if (deptName.contains("Mắt")) return "Phòng 205";
        return "Phòng 101";
    }
}
