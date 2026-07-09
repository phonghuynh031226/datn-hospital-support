package com.poly.hospital_support.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateBenhAnRequest {
    private Integer benhNhanId;
    private Integer bacSiId;
    private Integer lichHenId;
    private String trieuChung;
    private String chanDoan;
    private String trangThai;
}
