package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.DanhMucTinTuc;
import com.poly.hospital_support.repository.DanhMucTinTucRepository;
import com.poly.hospital_support.service.DanhMucTinTucService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DanhMucTinTucServiceImpl
        implements DanhMucTinTucService {

    private final DanhMucTinTucRepository repository;

    @Override
    @Transactional(readOnly = true)
    public List<DanhMucTinTuc> getAll() {
        return repository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public DanhMucTinTuc getById(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "Mã danh mục không được để trống"
            );
        }

        return repository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Danh mục tin tức không tồn tại"
                        )
                );
    }

    @Override
    public DanhMucTinTuc create(
            DanhMucTinTuc danhMuc
    ) {
        validateDanhMuc(danhMuc);

        String tenDanhMuc =
                danhMuc.getTenDanhMuc().trim();

        boolean tenDaTonTai = repository.findAll()
                .stream()
                .anyMatch(item ->
                        item.getTenDanhMuc() != null
                                && item.getTenDanhMuc()
                                .equalsIgnoreCase(tenDanhMuc)
                );

        if (tenDaTonTai) {
            throw new IllegalArgumentException(
                    "Tên danh mục đã tồn tại"
            );
        }

        String slugTam = toSlug(tenDanhMuc);

        if (slugTam.isBlank()) {
            throw new IllegalArgumentException(
                    "Không thể tạo slug từ tên danh mục"
            );
        }

        final String slugCanKiemTra = slugTam;

        boolean slugDaTonTai = repository.findAll()
                .stream()
                .anyMatch(item ->
                        item.getSlug() != null
                                && item.getSlug()
                                .equalsIgnoreCase(slugCanKiemTra)
                );

        if (slugDaTonTai) {
            slugTam =
                    slugTam
                            + "-"
                            + System.currentTimeMillis();
        }

        DanhMucTinTuc entity =
                new DanhMucTinTuc();

        entity.setTenDanhMuc(tenDanhMuc);
        entity.setSlug(slugTam);

        return repository.save(entity);
    }

    @Override
    public DanhMucTinTuc update(
            Integer id,
            DanhMucTinTuc danhMuc
    ) {
        validateDanhMuc(danhMuc);

        DanhMucTinTuc current = getById(id);

        String tenDanhMuc =
                danhMuc.getTenDanhMuc().trim();

        boolean tenDaTonTai = repository.findAll()
                .stream()
                .anyMatch(item ->
                        !item.getId().equals(id)
                                && item.getTenDanhMuc() != null
                                && item.getTenDanhMuc()
                                .equalsIgnoreCase(tenDanhMuc)
                );

        if (tenDaTonTai) {
            throw new IllegalArgumentException(
                    "Tên danh mục đã tồn tại"
            );
        }

        String slugTam = toSlug(tenDanhMuc);

        if (slugTam.isBlank()) {
            throw new IllegalArgumentException(
                    "Không thể tạo slug từ tên danh mục"
            );
        }

        final String slugCanKiemTra = slugTam;

        boolean slugDaTonTai = repository.findAll()
                .stream()
                .anyMatch(item ->
                        !item.getId().equals(id)
                                && item.getSlug() != null
                                && item.getSlug()
                                .equalsIgnoreCase(slugCanKiemTra)
                );

        if (slugDaTonTai) {
            slugTam =
                    slugTam
                            + "-"
                            + System.currentTimeMillis();
        }

        current.setTenDanhMuc(tenDanhMuc);
        current.setSlug(slugTam);

        return repository.save(current);
    }

    @Override
    public void delete(Integer id) {
        DanhMucTinTuc danhMuc = getById(id);

        try {
            repository.delete(danhMuc);
            repository.flush();
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Không thể xóa danh mục vì đang có bài viết sử dụng"
            );
        }
    }

    private void validateDanhMuc(
            DanhMucTinTuc danhMuc
    ) {
        if (danhMuc == null) {
            throw new IllegalArgumentException(
                    "Dữ liệu danh mục không được để trống"
            );
        }

        if (danhMuc.getTenDanhMuc() == null
                || danhMuc.getTenDanhMuc().isBlank()) {

            throw new IllegalArgumentException(
                    "Tên danh mục không được để trống"
            );
        }

        String tenDanhMuc =
                danhMuc.getTenDanhMuc().trim();

        if (tenDanhMuc.length() > 100) {
            throw new IllegalArgumentException(
                    "Tên danh mục không được vượt quá 100 ký tự"
            );
        }


        if (!tenDanhMuc.matches("^[\\p{L}\\s]+$")) {
            throw new IllegalArgumentException(
                    "Tên danh mục chỉ được chứa chữ cái và khoảng trắng"
            );
        }
    }

    private String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(
                input,
                Normalizer.Form.NFD
        );

        return normalized
                .replaceAll(
                        "\\p{InCombiningDiacriticalMarks}+",
                        ""
                )
                .replace("đ", "d")
                .replace("Đ", "D")
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "")
                .trim();
    }
}