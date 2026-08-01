//package com.poly.hospital_support.repository;
//
//import com.poly.hospital_support.entity.ChiTietDonThuoc;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.stereotype.Repository;
//import java.util.List;
//
//@Repository
//public interface ChiTietDonThuocRepository extends JpaRepository<ChiTietDonThuoc, Integer> {
//    List<ChiTietDonThuoc> findByDonThuocId(Integer donThuocId);
//
//
//    // 2. Tìm tất cả các dòng chi tiết liên quan đến một loại thuốc (Cần cho việc thống kê tồn kho)
//    List<ChiTietDonThuoc> findByThuocId(Integer thuocId);
//
//    // 3. Tìm chi tiết thuốc theo trạng thái "loại" (Cần nếu bạn muốn tách đơn trong đơn/ngoài đơn)
//    List<ChiTietDonThuoc> findByLoai(String loai);
//
//    // 4. Xóa toàn bộ chi tiết khi đơn thuốc bị hủy (Hữu ích khi gọi từ Service)
//    void deleteByDonThuocId(Integer donThuocId);
//}
