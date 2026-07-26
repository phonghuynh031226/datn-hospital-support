package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.CTDonThuoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CTDonThuocRepository extends JpaRepository<CTDonThuoc, Integer> {
    List<CTDonThuoc> findByDonThuocId(Integer donThuocId);
    // Trong CTDonThuocRepository.java
    @Query("SELECT c FROM CTDonThuoc c WHERE c.loai = :loai")




    // 2. Tìm tất cả các dòng chi tiết liên quan đến một loại thuốc (Cần cho việc thống kê tồn kho)
    List<CTDonThuoc> findByThuocId(Integer thuocId);

    // 3. Tìm chi tiết thuốc theo trạng thái "loại" (Cần nếu bạn muốn tách đơn trong đơn/ngoài đơn)
    List<CTDonThuoc> findByLoai(String loai);

    // 4. Xóa toàn bộ chi tiết khi đơn thuốc bị hủy (Hữu ích khi gọi từ Service)
    void deleteByDonThuocId(Integer donThuocId);
}
