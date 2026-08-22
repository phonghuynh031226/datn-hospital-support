package com.poly.hospital_support.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @NotBlank(message = "Họ tên không được để trống")
    @Size(min = 2, max = 100, message = "Họ tên phải từ 2 đến 100 ký tự")
    @Pattern(regexp = ".*[\\p{L}].*", message = "Họ tên phải chứa chữ cái")
    private String fullName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải có 10 chữ số")
    private String phone;

    @Email(message = "Email không đúng định dạng")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Pattern(regexp = "^(Nam|Nu|Khac)$", message = "Giới tính không hợp lệ")
    private String gender;

    private String address;

    @PastOrPresent(message = "Ngày sinh không được ở tương lai")
    private LocalDate ngaySinh;

    public void setFullName(String fullName) {
        this.fullName = trim(fullName);
    }

    public void setPhone(String phone) {
        this.phone = trim(phone);
    }

    public void setEmail(String email) {
        this.email = trimToNull(email);
    }

    public void setGender(String gender) {
        this.gender = trimToNull(gender);
    }

    public void setAddress(String address) {
        this.address = trimToNull(address);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        String trimmed = trim(value);
        return trimmed == null || trimmed.isEmpty() ? null : trimmed;
    }
}
