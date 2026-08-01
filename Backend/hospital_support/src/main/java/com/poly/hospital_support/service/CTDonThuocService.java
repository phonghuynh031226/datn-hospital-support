package com.poly.hospital_support.service;



import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.repository.CTDonThuocRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
//public interface CTDonThuocService {
//    @Autowired
//    private CTDonThuocRepository ctDonThucRepo;
//
//    // Lấy chi tiết thuốc theo ID của đơn thuốc
//    public List<CTDonThuoc> findByDonThuocId(Integer donThuocId) {
//        return ctDonThucRepo.findByDonThuocId(donThuocId);
//    }
//
//    public CTDonThuoc save(CTDonThuoc ctDonThuoc) {
//        return ctDonThucRepo.save(ctDonThuoc);
//    }
//
//    public void deleteById(Integer id) {
//        ctDonThucRepo.deleteById(id);
//    }
//}

public interface CTDonThuocService {

    List<CTDonThuoc> findByDonThuocId(Integer donThuocId);

    CTDonThuoc save(CTDonThuoc ctDonThuoc);

    void deleteById(Integer id);

    List<CTDonThuoc> findAll();

    CTDonThuoc findById(Integer id);
}