package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface DieuDuongService {

    /**
     * Chức năng 1: Tra cứu và kiểm tra lịch hẹn đặt trước
     */
    List<LichHenResponse> getLichHen(
            String keyword,
            LocalDate ngayHen,
            String phuongThucThanhToan,
            String trangThaiThanhToan,
            String trangThaiLichHen
    );

    /**
     * Chức năng 2: Thu phí khám trực tiếp tại quầy
     * - Bệnh nhân đặt lịch thanh toán tại quầy: Bắt thanh toán mới cấp số & cấp phòng.
     * - Nếu bệnh nhân chọn bác sĩ: cấp sẵn phòng của bác sĩ đó.
     * - Nếu bệnh nhân chưa chọn bác sĩ: cấp phòng ngẫu nhiên nếu còn trống.
     */
    LichHenResponse thuPhiTaiQuay(Integer lichHenId);

    /**
     * Chức năng 3: Xác nhận bệnh nhân có lịch hẹn trước
     * - Bệnh nhân đã thanh toán online: tới quầy xác nhận in phiếu số đã cấp từ trước.
     * - Nếu bệnh nhân chưa thanh toán viện phí: thông báo bắt buộc thu phí trước.
     */
    LichHenResponse xacNhanCheckIn(Integer lichHenId);

    /**
     * In phiếu số thứ tự đã cấp từ trước cho bệnh nhân
     */
    PhieuKhamResponse getPhieuIn(Integer lichHenId);

    /**
     * Chức năng 4: Điều phối bệnh nhân sang phòng cận lâm sàng
     */
    List<CanLamSangResponse> getDanhSachCanLamSang();

    CanLamSangResponse dieuPhoiCanLamSang(Integer yeuCauId, DieuPhoiCanLamSangRequest request);

    void huyDieuPhoiCanLamSang(Integer yeuCauId);
}
