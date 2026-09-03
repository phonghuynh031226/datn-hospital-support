package com.poly.hospital_support.service;

import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

public interface CloudinaryService {

    /**
     * Tải ảnh lên Cloudinary và trả về thông tin chi tiết (secure_url, public_id, ...)
     * @param file File ảnh được upload
     * @param folder Thư mục lưu trữ trên Cloudinary (vd: hospital/news, hospital/staff)
     * @return Map chứa kết quả upload từ Cloudinary
     */
    Map<String, Object> uploadImage(MultipartFile file, String folder);

    /**
     * Xóa ảnh trên Cloudinary theo publicId
     * @param publicId Public ID của ảnh trên Cloudinary
     */
    void deleteImage(String publicId);
}
