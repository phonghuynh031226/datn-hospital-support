package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.BioBacSiRequest;
import com.poly.hospital_support.dto.BioBacSiResponse;

import java.util.List;

public interface BioBacSiService {

    List<BioBacSiResponse> getAll();

    BioBacSiResponse getById(
            Integer id
    );

    BioBacSiResponse getByTaiKhoanId(
            Integer maTaiKhoan
    );

    BioBacSiResponse create(
            BioBacSiRequest request
    );

    BioBacSiResponse update(
            Integer id,
            BioBacSiRequest request
    );

    BioBacSiResponse saveByTaiKhoan(
            BioBacSiRequest request
    );

    void delete(
            Integer id
    );
}