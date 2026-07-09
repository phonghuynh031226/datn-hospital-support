package com.poly.hospital_support.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuickLoginRequest {
    private Integer nhanVienId;
    private Integer khoaId;
}
