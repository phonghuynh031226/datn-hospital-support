package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.BacSiKhoaResponse;

import java.util.List;

public interface BacSiKhoaService {

    List<BacSiKhoaResponse> getAll();

    BacSiKhoaResponse getById(Integer id);

}