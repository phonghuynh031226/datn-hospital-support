package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.CaLamViec;
import java.time.LocalDate;
import java.util.List;

public interface CaLamViecService {
    List<CaLamViec> getShiftsByDoctor(Integer doctorId);
    List<CaLamViec> getShiftsByDate(LocalDate date);
    List<CaLamViec> getShiftsByDoctorAndDate(Integer doctorId, LocalDate date);
    void generateMockShiftsIfNeeded();
}
