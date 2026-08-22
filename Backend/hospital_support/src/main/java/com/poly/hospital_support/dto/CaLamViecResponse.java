package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter

@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaLamViecResponse {


    private Integer id;

    private Integer maBacSi;

    private String tenBacSi;

    private LocalDate ngayLam;

    private String caLam;

    private String tenCa;

    private String gioBatDau;

    private String gioKetThuc;

    private Integer soLuongToiDa;

    private Integer maPhong;

    private String phongKham;

    private String trangThai;
}

