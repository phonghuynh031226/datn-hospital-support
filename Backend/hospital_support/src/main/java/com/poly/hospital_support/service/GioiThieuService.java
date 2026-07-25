package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.GioiThieu;

public interface GioiThieuService {

    GioiThieu getIntroduction();

    GioiThieu updateIntroduction(
            GioiThieu gioiThieu
    );
}