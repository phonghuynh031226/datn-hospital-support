package com.poly.hospital_support.service;

import com.poly.hospital_support.dto.KhoaRequest;
import com.poly.hospital_support.dto.KhoaResponse;

import java.util.List;

public interface KhoaService {

    List<KhoaResponse> getDepartments(
            String search
    );

    KhoaResponse getDepartmentById(
            Integer id
    );

    KhoaResponse getDepartmentBySlug(
            String slug
    );

    KhoaResponse createDepartment(
            KhoaRequest request
    );

    KhoaResponse updateDepartment(
            Integer id,
            KhoaRequest request
    );

    void deleteDepartment(
            Integer id
    );
}