package com.poly.hospital_support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaLamViecResponse {
    private Integer id;
    private Integer doctorId;
    private String doctorName;
    private LocalDate ngayLam;
    private String caLam;
    private String phongKham;
    private String trangThai;
}
