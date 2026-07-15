package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.BacSiKhoaResponse;
import com.poly.hospital_support.entity.BacSiKhoa;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.service.BacSiKhoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BacSiKhoaServiceImpl implements BacSiKhoaService {

    private final BacSiKhoaRepository bacSiKhoaRepository;

    private BacSiKhoaResponse mapToResponse(BacSiKhoa bsk) {

        return BacSiKhoaResponse.builder()
                .id(bsk.getId())
                .doctorId(bsk.getNhanVien().getId())
                .doctorName(bsk.getNhanVien().getHoTen())
                .khoaId(bsk.getKhoa().getId())
                .tenKhoa(bsk.getKhoa().getTenKhoa())
                .chucVu(bsk.getChucVu())
                .build();

    }

    @Override
    public List<BacSiKhoaResponse> getAll() {

        return bacSiKhoaRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

    @Override
    public BacSiKhoaResponse getById(Integer id) {

        BacSiKhoa bacSiKhoa = bacSiKhoaRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy bác sĩ!"));

        return mapToResponse(bacSiKhoa);

    }

}