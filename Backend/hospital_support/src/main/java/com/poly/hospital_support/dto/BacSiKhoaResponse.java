package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BacSiKhoaResponse {

    private Integer id;

    private Integer doctorId;

    private String doctorName;

    private Integer khoaId;

    private String tenKhoa;

    private String chucVu;

}