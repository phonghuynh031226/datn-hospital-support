package com.poly.hospital_support.service;

import com.poly.hospital_support.entity.Thuoc;

import java.util.List;
import java.util.Optional;

public interface ThuocService {

    List<Thuoc> getAll();

    Optional<Thuoc> getById(Integer id);

    Thuoc save(Thuoc thuoc);

    Thuoc update(Integer id, Thuoc thuoc);

    void delete(Integer id);
}