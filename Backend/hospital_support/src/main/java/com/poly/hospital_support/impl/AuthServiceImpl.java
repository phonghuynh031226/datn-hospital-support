package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.AuthResponse;
import com.poly.hospital_support.dto.LoginRequest;
import com.poly.hospital_support.dto.RegisterRequest;
import com.poly.hospital_support.dto.UpdateProfileRequest;
import com.poly.hospital_support.entity.BenhNhan;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BenhNhanRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.AuthService;
import com.poly.hospital_support.service.EmailService;
import lombok.AllArgsConstructor;
import lombok.Data;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;

@Service
public class AuthServiceImpl implements AuthService {

    private final TaiKhoanRepository taiKhoanRepository;
    private final BenhNhanRepository benhNhanRepository;
    private final NhanVienRepository nhanVienRepository;
    private final EmailService emailService;

    // Cache tạm thời lưu mã OTP trong bộ nhớ
    private final Map<String, OtpData> otpCache = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    @Data
    @AllArgsConstructor
    private static class OtpData {
        private String otp;
        private long expiryTime;
        private int failedAttempts;

        private OtpData(String otp, long expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
        }
    }

    public AuthServiceImpl(TaiKhoanRepository taiKhoanRepository,
                           BenhNhanRepository benhNhanRepository,
                           NhanVienRepository nhanVienRepository,
                           EmailService emailService) {
        this.taiKhoanRepository = taiKhoanRepository;
        this.benhNhanRepository = benhNhanRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check if phone already registered
        if (taiKhoanRepository.findBySoDienThoai(request.getPhone()).isPresent()) {
            throw new RuntimeException("Số điện thoại này đã được đăng ký tài khoản!");
        }

        // Check if email already registered (if email is provided)
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()
            && taiKhoanRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email này đã được đăng ký tài khoản!");
        }

        // Hash password using BCrypt
        String hashedPw = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt());

        // Create TaiKhoan
        TaiKhoan tk = TaiKhoan.builder()
                .soDienThoai(request.getPhone())
                .email(request.getEmail() != null && !request.getEmail().trim().isEmpty() ? request.getEmail() : null)
                .matKhau(hashedPw)
                .vaiTro("BENH_NHAN")
                .trangThai((byte) 1)
                .build();
        tk = taiKhoanRepository.save(tk);

        // Create BenhNhan profile
        BenhNhan bn = BenhNhan.builder()
                .taiKhoan(tk)
                .hoTen(request.getFullName())
                .gioiTinh(request.getGender() != null ? request.getGender() : "Nam")
                .diaChi(request.getAddress())
                .ngaySinh(request.getNgaySinh())
                .build();
        benhNhanRepository.save(bn);

        return AuthResponse.builder()
                .id(tk.getId())
                .phone(tk.getSoDienThoai())
                .email(tk.getEmail())
                .role(tk.getVaiTro())
                .fullName(bn.getHoTen())
                .gender(bn.getGioiTinh())
                .address(bn.getDiaChi())
                .ngaySinh(bn.getNgaySinh())
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        // Find TaiKhoan by phone or email
        TaiKhoan tk = taiKhoanRepository.findBySoDienThoaiOrEmail(request.getUsername(), request.getUsername())
                .orElseThrow(() -> new RuntimeException("Tài khoản hoặc mật khẩu không chính xác!"));

        // Check if account is active
        if (tk.getTrangThai() != null && tk.getTrangThai() == 0) {
            throw new RuntimeException("Tài khoản này đã bị khóa!");
        }

        // Validate password
        if (!BCrypt.checkpw(request.getPassword(), tk.getMatKhau())) {
            throw new RuntimeException("Tài khoản hoặc mật khẩu không chính xác!");
        }

        // Fetch corresponding profile details
        String fullName = "";
        String gender = "";
        String address = "";
        java.time.LocalDate ngaySinh = null;

        if ("BENH_NHAN".equalsIgnoreCase(tk.getVaiTro())) {
            Optional<BenhNhan> bnOpt = benhNhanRepository.findByTaiKhoan(tk);
            if (bnOpt.isPresent()) {
                fullName = bnOpt.get().getHoTen();
                gender = bnOpt.get().getGioiTinh();
                address = bnOpt.get().getDiaChi();
                ngaySinh = bnOpt.get().getNgaySinh();
            }
        } else {
            Optional<NhanVien> nvOpt = nhanVienRepository.findByTaiKhoan(tk);
            if (nvOpt.isPresent()) {
                fullName = nvOpt.get().getHoTen();
                gender = nvOpt.get().getGioiTinh();
                address = nvOpt.get().getDiaChi();
                ngaySinh = nvOpt.get().getNgaySinh();
            }
        }

        return AuthResponse.builder()
                .id(tk.getId())
                .phone(tk.getSoDienThoai())
                .email(tk.getEmail())
                .role(tk.getVaiTro())
                .fullName(fullName)
                .gender(gender)
                .address(address)
                .ngaySinh(ngaySinh)
                .build();
    }

    @Override
    @Transactional
    public AuthResponse updateProfile(Integer id, UpdateProfileRequest request) {
        TaiKhoan tk = taiKhoanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản tương ứng!"));

        String phone = request.getPhone().trim();
        String email = request.getEmail() == null ? null : request.getEmail().trim();
        String fullName = request.getFullName().trim();
        String gender = normalizeOptionalText(request.getGender());
        String address = normalizeOptionalText(request.getAddress());

        // Check if new phone is taken by another account
        Optional<TaiKhoan> phoneCheck = taiKhoanRepository.findBySoDienThoai(phone);
        if (phoneCheck.isPresent() && !phoneCheck.get().getId().equals(id)) {
            throw new RuntimeException("Số điện thoại này đã được sử dụng bởi tài khoản khác!");
        }

        // Check if new email is taken by another account
        if (email != null) {
            Optional<TaiKhoan> emailCheck = taiKhoanRepository.findByEmail(email);
            if (emailCheck.isPresent() && !emailCheck.get().getId().equals(id)) {
                throw new RuntimeException("Email này đã được sử dụng bởi tài khoản khác!");
            }
        }

        tk.setSoDienThoai(phone);
        tk.setEmail(email);
        taiKhoanRepository.save(tk);

        java.time.LocalDate ngaySinh = request.getNgaySinh();

        if ("BENH_NHAN".equalsIgnoreCase(tk.getVaiTro())) {
            BenhNhan bn = benhNhanRepository.findByTaiKhoan(tk)
                    .orElseGet(() -> BenhNhan.builder().taiKhoan(tk).build());
            bn.setHoTen(fullName);
            bn.setGioiTinh(gender);
            bn.setDiaChi(address);
            bn.setNgaySinh(ngaySinh);
            benhNhanRepository.save(bn);
        } else {
            NhanVien nv = nhanVienRepository.findByTaiKhoan(tk)
                    .orElseGet(() -> NhanVien.builder().taiKhoan(tk).build());
            nv.setHoTen(fullName);
            nv.setGioiTinh(gender);
            nv.setDiaChi(address);
            nv.setNgaySinh(ngaySinh);
            nhanVienRepository.save(nv);
        }

        return AuthResponse.builder()
                .id(tk.getId())
                .phone(tk.getSoDienThoai())
                .email(tk.getEmail())
                .role(tk.getVaiTro())
                .fullName(fullName)
                .gender(gender)
                .address(address)
                .ngaySinh(ngaySinh)
                .build();
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    @Override
    public void forgotPassword(String username) {
        TaiKhoan tk = taiKhoanRepository.findBySoDienThoaiOrEmail(username, username)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại trên hệ thống!"));

        String email = tk.getEmail();
        if (email == null || email.trim().isEmpty()) {
            throw new RuntimeException("Tài khoản của bạn chưa được liên kết với email để nhận OTP!");
        }

        // Generate 6-digit OTP
        String otp = String.format("%06d", secureRandom.nextInt(1000000));

        // Send Email
        String subject = "Mã OTP khôi phục mật khẩu - Hospital Support";
        String body = "Chào bạn,\n\nMã OTP khôi phục mật khẩu của bạn là: " + otp + "\nMã này có hiệu lực trong vòng 5 phút.\n\nTrân trọng!";
        emailService.sendSimpleEmail(email, subject, body);
        otpCache.put(username, new OtpData(otp, System.currentTimeMillis() + 5 * 60 * 1000)); // 5 mins
    }

    @Override
    public void verifyOtp(String username, String otp) {
        validateOtp(username, otp);
    }

    private void validateOtp(String username, String otp) {
        OtpData data = otpCache.get(username);
        if (data == null) {
            throw new RuntimeException("Yêu cầu khôi phục mật khẩu không hợp lệ!");
        }

        if (System.currentTimeMillis() > data.expiryTime) {
            otpCache.remove(username);
            throw new RuntimeException("Mã OTP đã hết hạn sử dụng!");
        }

        if (!data.otp.equals(otp)) {
            data.failedAttempts++;
            if (data.failedAttempts >= 5) {
                otpCache.remove(username);
                throw new RuntimeException("Mã OTP đã bị khóa do nhập sai quá nhiều lần!");
            }
            throw new RuntimeException("Mã OTP không chính xác!");
        }
    }

    @Override
    @Transactional
    public void resetPassword(String username, String otp, String newPassword) {
        validateNewPassword(newPassword);
        validateOtp(username, otp);

        // OTP Valid
        otpCache.remove(username);

        TaiKhoan tk = taiKhoanRepository.findBySoDienThoaiOrEmail(username, username)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại!"));

        String hashedPw = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        tk.setMatKhau(hashedPw);
        taiKhoanRepository.save(tk);
    }

    @Override
    @Transactional
    public void changePassword(Integer id, String oldPassword, String newPassword) {
        validateNewPassword(newPassword);
        TaiKhoan tk = taiKhoanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản tương ứng!"));

        if (!BCrypt.checkpw(oldPassword, tk.getMatKhau())) {
            throw new RuntimeException("Mật khẩu cũ không chính xác!");
        }

        String hashedPw = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        tk.setMatKhau(hashedPw);
        taiKhoanRepository.save(tk);
    }

    private void validateNewPassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw new RuntimeException("Mật khẩu phải có từ 8 đến 72 ký tự!");
        }
    }
}
