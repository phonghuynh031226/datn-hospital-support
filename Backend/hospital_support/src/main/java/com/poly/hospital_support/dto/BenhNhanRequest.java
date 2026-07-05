package com.poly.hospital_support.dto;

import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenhNhanRequest {
    private String fullName;
    private String phone;
    private String gender;
    private String address;
    private LocalDate ngaySinh;
}
