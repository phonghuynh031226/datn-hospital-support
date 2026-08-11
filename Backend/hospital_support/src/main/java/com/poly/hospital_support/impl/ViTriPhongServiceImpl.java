package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.ViTriPhong;
import com.poly.hospital_support.repository.ViTriPhongRepository;
import com.poly.hospital_support.service.ViTriPhongService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ViTriPhongServiceImpl implements ViTriPhongService {

    private final ViTriPhongRepository viTriPhongRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ViTriPhong> getRooms() {
        return viTriPhongRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ViTriPhong> getRoomsByFloor(Integer soDoId) {
        return viTriPhongRepository.findBySoDoId(soDoId);
    }

    @Override
    public ViTriPhong save(ViTriPhong room) {
        return viTriPhongRepository.save(room);
    }

    @Override
    public ViTriPhong update(Integer id, ViTriPhong room) {
        ViTriPhong existing = viTriPhongRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy vị trí phòng ID: " + id));
        existing.setSoPhong(room.getSoPhong());
        existing.setTenPhong(room.getTenPhong());
        existing.setMoTa(room.getMoTa());
        if (room.getSoDo() != null) {
            existing.setSoDo(room.getSoDo());
        }
        return viTriPhongRepository.save(existing);
    }

    @Override
    public void delete(Integer id) {
        ViTriPhong existing = viTriPhongRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy vị trí phòng ID: " + id));
        viTriPhongRepository.delete(existing);
    }
}
