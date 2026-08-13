package com.poly.hospital_support.dto;


import com.poly.hospital_support.entity.CTDonThuoc;
import com.poly.hospital_support.entity.DonThuoc;
import java.util.List;

public class DonThuocChiTietDTO {
    private DonThuoc donThuoc;
    private List<CTDonThuoc> chiTietList;

    public DonThuocChiTietDTO(DonThuoc donThuoc, List<CTDonThuoc> chiTietList) {
        this.donThuoc = donThuoc;
        this.chiTietList = chiTietList;
    }

    public DonThuoc getDonThuoc() { return donThuoc; }
    public void setDonThuoc(DonThuoc donThuoc) { this.donThuoc = donThuoc; }

    public List<CTDonThuoc> getChiTietList() { return chiTietList; }
    public void setChiTietList(List<CTDonThuoc> chiTietList) { this.chiTietList = chiTietList; }
}