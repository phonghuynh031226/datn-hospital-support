package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.ViTriPhong;
import java.util.List;

public interface ViTriPhongService {
    List<ViTriPhong> getRooms();
    List<ViTriPhong> getRoomsByFloor(Integer soDoId);
    ViTriPhong save(ViTriPhong room);
    ViTriPhong update(Integer id, ViTriPhong room);
    void delete(Integer id);
}
