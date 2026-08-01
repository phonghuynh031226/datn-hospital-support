package com.poly.hospital_support.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class TaiKhoanResponse {

    private Integer id;

    private String soDienThoai;

    private String email;

    private String vaiTro;

    private Integer trangThai;

    private LocalDateTime ngayTao;

    private String hoTen;
}
