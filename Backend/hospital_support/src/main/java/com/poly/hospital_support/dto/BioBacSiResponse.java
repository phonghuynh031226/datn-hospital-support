package com.poly.hospital_support.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BioBacSiResponse {

    private Integer id;

    private Integer maTaiKhoan;

    private String hoTen;

    private String email;

    private String soDienThoai;

    private String noiDung;
}