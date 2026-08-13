package com.poly.hospital_support.dto;

import lombok.Data;
import java.util.List;

@Data
public class HoanThanhKhamRequest {
    private Integer lichHenId;
    private String chanDoan;
    private String ghiChu;
    private List<ThuocKeDon> danhSachThuoc;

    @Data
    public static class ThuocKeDon {
        private String name;
        private Integer qty;
        private String unit;
        private String use;
    }
}
