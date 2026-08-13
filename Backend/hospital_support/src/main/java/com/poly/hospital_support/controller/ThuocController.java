package com.poly.hospital_support.controller;

import com.poly.hospital_support.entity.Thuoc;
import com.poly.hospital_support.service.ThuocService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/thuoc")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ThuocController {

    private final ThuocService service;

    @GetMapping
    public List<Thuoc> getAll() {
        return service.getAll();
    }

}
