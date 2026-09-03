package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.LichHenRequest;
import com.poly.hospital_support.dto.LichHenResponse;
import java.util.List;

public interface LichHenService {
    LichHenResponse createAppointment(LichHenRequest request);
    LichHenResponse getAppointmentById(Integer id);
    List<LichHenResponse> getAppointmentsByPatientId(Integer patientId);
    LichHenResponse cancelAppointment(Integer id);
    LichHenResponse confirmPayment(Integer id);
    LichHenResponse updateAppointment(Integer id, LichHenRequest request);
    LichHenResponse checkInAppointment(Integer id);
    List<LichHenResponse> getTodayAppointments();
    LichHenResponse updateLichHenStatus(Integer id, String status);
    java.util.Map<String, Long> getBookedSlotCounts(Integer doctorId, String ngayHen);
    void hoanThanhKham(com.poly.hospital_support.dto.HoanThanhKhamRequest request);
}
