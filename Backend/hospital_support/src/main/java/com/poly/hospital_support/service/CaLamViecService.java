package com.poly.hospital_support.service;


import com.poly.hospital_support.dto.CaLamViecRequest;
import com.poly.hospital_support.dto.CaLamViecResponse;


import java.time.LocalDate;
import java.util.List;

public interface CaLamViecService {


    List<CaLamViecResponse> getAll(
            Integer maBacSi,
            LocalDate ngayLam
    );

    CaLamViecResponse getById(
            Integer id
    );

    CaLamViecResponse create(
            CaLamViecRequest request
    );

    CaLamViecResponse update(
            Integer id,
            CaLamViecRequest request
    );

    void delete(
            Integer id
    );
}

