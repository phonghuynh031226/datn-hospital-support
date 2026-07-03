package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.NhanVienRequest;
import com.poly.hospital_support.dto.NhanVienResponse;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.NhanVienService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NhanVienServiceImpl implements NhanVienService {

    @Autowired
    private NhanVienRepository nhanVienRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Override
    public List<NhanVienResponse> getAllNhanVien() {
        return nhanVienRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Override
    public List<NhanVien> getAllDoctors(Integer departmentId, String search) {
        return nhanVienRepository.findAllDoctorsFiltered(departmentId, search);
    }

    @Override
    public NhanVien getDoctorById(Integer id) {
        return nhanVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bác sĩ có ID: " + id));
    }

    @Override
    public NhanVienResponse getNhanVienById(Integer id) {
        NhanVien nhanVien = nhanVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy nhân viên có ID: " + id));

        return convertToResponse(nhanVien);
    }

    @Override
    @Transactional
    public NhanVienResponse createNhanVien(NhanVienRequest request) {
        TaiKhoan taiKhoan = new TaiKhoan();

        taiKhoan.setSoDienThoai(request.getSoDienThoai());
        taiKhoan.setEmail(request.getEmail());
        taiKhoan.setMatKhau(
                request.getMatKhau() != null && !request.getMatKhau().isBlank()
                        ? request.getMatKhau()
                        : "123456"
        );
        taiKhoan.setVaiTro(
                request.getVaiTro() != null && !request.getVaiTro().isBlank()
                        ? request.getVaiTro()
                        : "BAC_SI"
        );
        taiKhoan.setTrangThai(
                request.getTrangThai() != null
                        ? request.getTrangThai().byteValue()
                        : (byte) 1
        );

        TaiKhoan savedTaiKhoan = taiKhoanRepository.save(taiKhoan);

        NhanVien nhanVien = new NhanVien();
        nhanVien.setTaiKhoan(savedTaiKhoan);
        nhanVien.setHoTen(request.getHoTen());
        nhanVien.setGioiTinh(request.getGioiTinh());
        nhanVien.setDiaChi(request.getDiaChi());
        nhanVien.setNgaySinh(request.getNgaySinh());
        nhanVien.setNgayLam(request.getNgayLam());

        return convertToResponse(nhanVienRepository.save(nhanVien));
    }

    @Override
    @Transactional
    public NhanVienResponse updateNhanVien(Integer id, NhanVienRequest request) {
        NhanVien nhanVien = nhanVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy nhân viên có ID: " + id));

        TaiKhoan taiKhoan = nhanVien.getTaiKhoan();

        if (taiKhoan != null) {
            taiKhoan.setSoDienThoai(request.getSoDienThoai());
            taiKhoan.setEmail(request.getEmail());

            if (request.getMatKhau() != null && !request.getMatKhau().isBlank()) {
                taiKhoan.setMatKhau(request.getMatKhau());
            }

            if (request.getVaiTro() != null && !request.getVaiTro().isBlank()) {
                taiKhoan.setVaiTro(request.getVaiTro());
            }

            if (request.getTrangThai() != null) {
                taiKhoan.setTrangThai(request.getTrangThai().byteValue());
            }

            taiKhoanRepository.save(taiKhoan);
        }

        nhanVien.setHoTen(request.getHoTen());
        nhanVien.setGioiTinh(request.getGioiTinh());
        nhanVien.setDiaChi(request.getDiaChi());
        nhanVien.setNgaySinh(request.getNgaySinh());
        nhanVien.setNgayLam(request.getNgayLam());

        return convertToResponse(nhanVienRepository.save(nhanVien));
    }

    @Override
    @Transactional
    public void deleteNhanVien(Integer id) {
        NhanVien nhanVien = nhanVienRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy nhân viên có ID: " + id));

        TaiKhoan taiKhoan = nhanVien.getTaiKhoan();

        nhanVienRepository.delete(nhanVien);

        if (taiKhoan != null) {
            taiKhoanRepository.delete(taiKhoan);
        }
    }

    private NhanVienResponse convertToResponse(NhanVien nhanVien) {
        TaiKhoan taiKhoan = nhanVien.getTaiKhoan();

        return NhanVienResponse.builder()
                .id(nhanVien.getId())
                .maTaiKhoan(taiKhoan != null ? taiKhoan.getId() : null)
                .hoTen(nhanVien.getHoTen())
                .gioiTinh(nhanVien.getGioiTinh())
                .diaChi(nhanVien.getDiaChi())
                .ngaySinh(nhanVien.getNgaySinh())
                .ngayLam(nhanVien.getNgayLam())
                .soDienThoai(taiKhoan != null ? taiKhoan.getSoDienThoai() : null)
                .email(taiKhoan != null ? taiKhoan.getEmail() : null)
                .vaiTro(taiKhoan != null ? taiKhoan.getVaiTro() : null)
                .trangThai(taiKhoan != null && taiKhoan.getTrangThai() != null
                        ? taiKhoan.getTrangThai().intValue()
                        : null)
                .build();
    }
}