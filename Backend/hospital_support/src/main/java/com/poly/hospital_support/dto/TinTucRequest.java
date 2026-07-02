package com.poly.hospital_support.dto;

import lombok.Data;

@Data
public class TinTucRequest {
    private Integer id;
    private String title;
    private String content;
    private String category;
    private String image;
    private Boolean ghim;
}
