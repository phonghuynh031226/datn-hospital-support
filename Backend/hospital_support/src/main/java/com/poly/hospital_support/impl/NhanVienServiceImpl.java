package com.poly.hospital_support.impl;

import com.poly.hospital_support.dto.NhanVienRequest;
import com.poly.hospital_support.dto.NhanVienResponse;
import com.poly.hospital_support.entity.NhanVien;
import com.poly.hospital_support.entity.TaiKhoan;
import com.poly.hospital_support.repository.BacSiKhoaRepository;
import com.poly.hospital_support.repository.NhanVienRepository;
import com.poly.hospital_support.repository.TaiKhoanRepository;
import com.poly.hospital_support.service.NhanVienService;
import lombok.RequiredArgsConstructor;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class NhanVienServiceImpl implements NhanVienService {

    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final BacSiKhoaRepository bacSiKhoaRepository;

    private static final Set<String> VAI_TRO_NHAN_VIEN = Set.of(
            "BAC_SI",
            "DIEU_DUONG",
            "DUOC_SI",
            "THU_KHO"
    );

    // =========================================================
    // LẤY DANH SÁCH NHÂN VIÊN
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<NhanVienResponse> getAllNhanVien() {
        return nhanVienRepository.findAll()
                .stream()
                .filter(nhanVien ->
                        nhanVien.getTaiKhoan() != null
                                && nhanVien.getTaiKhoan().getVaiTro() != null
                                && VAI_TRO_NHAN_VIEN.contains(
                                nhanVien.getTaiKhoan().getVaiTro()
                        )
                )
                .map(this::convertToResponse)
                .toList();
    }

    // =========================================================
    // LẤY DANH SÁCH BÁC SĨ
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<NhanVien> getAllDoctors(
            Integer departmentId,
            String search
    ) {
        final String keyword =
                search == null || search.isBlank()
                        ? null
                        : search.trim().toLowerCase();

        return nhanVienRepository.findAll()
                .stream()
                .filter(nhanVien ->
                        nhanVien.getTaiKhoan() != null
                                && "BAC_SI".equalsIgnoreCase(
                                nhanVien.getTaiKhoan().getVaiTro()
                        )
                )
                .filter(nhanVien ->
                        keyword == null
                                || (
                                nhanVien.getHoTen() != null
                                        && nhanVien.getHoTen()
                                        .toLowerCase()
                                        .contains(keyword)
                        )
                )
                .toList();
    }

    // =========================================================
    // LẤY BÁC SĨ THEO ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public NhanVien getDoctorById(Integer id) {
        NhanVien nhanVien = nhanVienRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy bác sĩ có ID: " + id
                        )
                );

        if (
                nhanVien.getTaiKhoan() == null
                        || !"BAC_SI".equalsIgnoreCase(
                        nhanVien.getTaiKhoan().getVaiTro()
                )
        ) {
            throw new RuntimeException(
                    "Nhân viên được chọn không phải bác sĩ"
            );
        }

        return nhanVien;
    }

    // =========================================================
    // LẤY NHÂN VIÊN THEO ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public NhanVienResponse getNhanVienById(Integer id) {
        NhanVien nhanVien = findNhanVienById(id);
        return convertToResponse(nhanVien);
    }

    // =========================================================
    // THÊM NHÂN VIÊN
    // =========================================================

    @Override
    @Transactional
    public NhanVienResponse createNhanVien(
            NhanVienRequest request
    ) {
        validateRequest(request, true, null);

        String email =
                normalizeEmail(request.getEmail());

        String soDienThoai =
                normalizePhone(request.getSoDienThoai());

        String vaiTro =
                normalizeRole(request.getVaiTro());

        TaiKhoan taiKhoan = TaiKhoan.builder()
                .soDienThoai(soDienThoai)
                .email(email)
                .matKhau(
                        BCrypt.hashpw(
                                request.getMatKhau(),
                                BCrypt.gensalt()
                        )
                )
                .vaiTro(vaiTro)
                .trangThai(
                        request.getTrangThai() == null
                                ? (byte) 1
                                : request.getTrangThai().byteValue()
                )
                .build();

        TaiKhoan savedTaiKhoan =
                taiKhoanRepository.save(taiKhoan);

        NhanVien nhanVien = NhanVien.builder()
                .taiKhoan(savedTaiKhoan)
                .hoTen(request.getHoTen().trim())
                .gioiTinh(
                        normalizeText(
                                request.getGioiTinh()
                        )
                )
                .diaChi(
                        normalizeText(
                                request.getDiaChi()
                        )
                )
                .ngaySinh(request.getNgaySinh())
                .ngayLam(request.getNgayLam())
                .anhNhanVien(normalizeStaffImagePath(request.getAnhNhanVien()))
                .build();

        NhanVien savedNhanVien =
                nhanVienRepository.save(nhanVien);

        return convertToResponse(savedNhanVien);
    }

    // =========================================================
    // CẬP NHẬT NHÂN VIÊN
    // =========================================================

    @Override
    @Transactional
    public NhanVienResponse updateNhanVien(
            Integer id,
            NhanVienRequest request
    ) {
        NhanVien nhanVien =
                findNhanVienById(id);

        TaiKhoan taiKhoan =
                nhanVien.getTaiKhoan();

        if (taiKhoan == null) {
            throw new RuntimeException(
                    "Nhân viên chưa có tài khoản"
            );
        }

        validateRequest(
                request,
                false,
                taiKhoan.getId()
        );

        String email =
                normalizeEmail(request.getEmail());

        String soDienThoai =
                normalizePhone(request.getSoDienThoai());

        String vaiTro =
                normalizeRole(request.getVaiTro());

        taiKhoan.setEmail(email);
        taiKhoan.setSoDienThoai(soDienThoai);
        taiKhoan.setVaiTro(vaiTro);

        if (request.getTrangThai() != null) {
            taiKhoan.setTrangThai(
                    request.getTrangThai().byteValue()
            );
        }

        if (
                request.getMatKhau() != null
                        && !request.getMatKhau().isBlank()
        ) {
            if (request.getMatKhau().length() < 6) {
                throw new RuntimeException(
                        "Mật khẩu phải có ít nhất 6 ký tự"
                );
            }

            taiKhoan.setMatKhau(
                    BCrypt.hashpw(
                            request.getMatKhau(),
                            BCrypt.gensalt()
                    )
            );
        }

        taiKhoanRepository.save(taiKhoan);

        nhanVien.setHoTen(
                request.getHoTen().trim()
        );

        nhanVien.setGioiTinh(
                normalizeText(
                        request.getGioiTinh()
                )
        );

        nhanVien.setDiaChi(
                normalizeText(
                        request.getDiaChi()
                )
        );

        nhanVien.setNgaySinh(
                request.getNgaySinh()
        );

        nhanVien.setNgayLam(
                request.getNgayLam()
        );

        nhanVien.setAnhNhanVien(
                normalizeStaffImagePath(request.getAnhNhanVien())
        );

        NhanVien savedNhanVien =
                nhanVienRepository.save(nhanVien);

        return convertToResponse(savedNhanVien);
    }


    @Override
    @Transactional(readOnly = true)
    public NhanVienResponse getGiamDocProfile(Integer taiKhoanId) {
        NhanVien nhanVien = findGiamDocByTaiKhoanId(taiKhoanId);
        return convertToResponse(nhanVien);
    }

    @Override
    @Transactional
    public NhanVienResponse updateGiamDocProfile(
            Integer taiKhoanId,
            NhanVienRequest request
    ) {
        NhanVien nhanVien = findGiamDocByTaiKhoanId(taiKhoanId);
        TaiKhoan taiKhoan = nhanVien.getTaiKhoan();

        validateGiamDocProfile(request, taiKhoan.getId());

        taiKhoan.setEmail(normalizeEmail(request.getEmail()));
        taiKhoan.setSoDienThoai(normalizePhone(request.getSoDienThoai()));

        if (request.getMatKhau() != null && !request.getMatKhau().isBlank()) {
            if (request.getMatKhau().length() < 6) {
                throw new RuntimeException("Mật khẩu phải có ít nhất 6 ký tự");
            }
            taiKhoan.setMatKhau(BCrypt.hashpw(request.getMatKhau(), BCrypt.gensalt()));
        }

        taiKhoanRepository.save(taiKhoan);

        nhanVien.setHoTen(request.getHoTen().trim());
        nhanVien.setGioiTinh(normalizeText(request.getGioiTinh()));
        nhanVien.setDiaChi(normalizeText(request.getDiaChi()));
        nhanVien.setNgaySinh(request.getNgaySinh());
        nhanVien.setNgayLam(request.getNgayLam());
        nhanVien.setAnhNhanVien(normalizeDirectorImagePath(request.getAnhNhanVien()));

        return convertToResponse(nhanVienRepository.save(nhanVien));
    }


    /**
     * Ảnh giám đốc trong database chỉ lưu đường dẫn /images/...
     * Nếu frontend gửi URL đầy đủ do interceptor của api.js,
     * backend sẽ lấy lại phần path trước khi lưu.
     */
    private String normalizeDirectorImagePath(String imageValue) {
        String value = normalizeText(imageValue);

        if (value == null) {
            return null;
        }

        if (value.startsWith("/images/")) {
            return value;
        }

        if (value.startsWith("images/")) {
            return "/" + value;
        }

        if (value.startsWith("http://") || value.startsWith("https://")) {
            try {
                URI uri = URI.create(value);
                String path = uri.getPath();

                if (path != null && path.startsWith("/images/")) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
                // Sẽ báo lỗi bên dưới.
            }
        }

        throw new RuntimeException(
                "Ảnh giám đốc phải được lưu bằng đường dẫn /images/..."
        );
    }

    private NhanVien findGiamDocByTaiKhoanId(Integer taiKhoanId) {
        if (taiKhoanId == null) {
            throw new RuntimeException("ID tài khoản giám đốc không hợp lệ");
        }

        NhanVien nhanVien = nhanVienRepository.findByTaiKhoanId(taiKhoanId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin giám đốc"));

        if (nhanVien.getTaiKhoan() == null
                || !"GIAM_DOC".equalsIgnoreCase(nhanVien.getTaiKhoan().getVaiTro())) {
            throw new RuntimeException("Tài khoản này không phải giám đốc");
        }

        return nhanVien;
    }

    private void validateGiamDocProfile(NhanVienRequest request, Integer currentAccountId) {
        if (request == null) {
            throw new RuntimeException("Dữ liệu giám đốc không được để trống");
        }

        String hoTen = request.getHoTen() == null ? "" : request.getHoTen().trim();
        if (hoTen.isBlank()) {
            throw new RuntimeException("Họ tên không được để trống");
        }
        if (!hoTen.matches("^[\\p{L}\\s]+$")) {
            throw new RuntimeException("Họ tên chỉ được chứa chữ cái và khoảng trắng");
        }

        LocalDate today = LocalDate.now();
        if (request.getNgaySinh() != null && request.getNgaySinh().isAfter(today)) {
            throw new RuntimeException("Ngày sinh không được lớn hơn ngày hiện tại");
        }
        if (request.getNgayLam() != null && request.getNgayLam().isAfter(today)) {
            throw new RuntimeException("Ngày làm không được lớn hơn ngày hiện tại");
        }

        String phone = normalizePhone(request.getSoDienThoai());
        if (phone == null || !phone.matches("^0[0-9]{9}$")) {
            throw new RuntimeException("Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0");
        }

        String email = normalizeEmail(request.getEmail());
        if (email == null || !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new RuntimeException("Email không đúng định dạng");
        }

        String diaChi = normalizeText(request.getDiaChi());
        if (diaChi != null && !diaChi.matches("^[\\p{L}\\p{N}\\s]+$")) {
            throw new RuntimeException("Địa chỉ không được chứa ký tự đặc biệt");
        }

        taiKhoanRepository.findBySoDienThoai(phone).ifPresent(account -> {
            if (!account.getId().equals(currentAccountId)) {
                throw new RuntimeException("Số điện thoại đã được sử dụng");
            }
        });

        taiKhoanRepository.findByEmail(email).ifPresent(account -> {
            if (!account.getId().equals(currentAccountId)) {
                throw new RuntimeException("Email đã được sử dụng");
            }
        });
    }

    // =========================================================
    // XÓA NHÂN VIÊN
    // =========================================================

    @Override
    @Transactional
    public void deleteNhanVien(Integer id) {
        NhanVien nhanVien =
                findNhanVienById(id);

        TaiKhoan taiKhoan =
                nhanVien.getTaiKhoan();

        /*
         * Xóa liên kết bác sĩ - khoa trước.
         * Câu lệnh xóa này không cần tải entity Khoa.
         */
        bacSiKhoaRepository.deleteByNhanVien_Id(
                nhanVien.getId()
        );

        bacSiKhoaRepository.flush();

        nhanVienRepository.delete(nhanVien);
        nhanVienRepository.flush();

        if (taiKhoan != null) {
            taiKhoanRepository.delete(taiKhoan);
        }
    }

    // =========================================================
    // TÌM NHÂN VIÊN
    // =========================================================

    private NhanVien findNhanVienById(Integer id) {
        if (id == null) {
            throw new RuntimeException(
                    "ID nhân viên không hợp lệ"
            );
        }

        return nhanVienRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy nhân viên có ID: "
                                        + id
                        )
                );
    }

    // =========================================================
    // KIỂM TRA DỮ LIỆU
    // =========================================================

    private void validateRequest(
            NhanVienRequest request,
            boolean isCreate,
            Integer currentAccountId
    ) {
        if (request == null) {
            throw new RuntimeException(
                    "Dữ liệu nhân viên không được để trống"
            );
        }

        String hoTen =
                request.getHoTen() == null
                        ? ""
                        : request.getHoTen().trim();

        if (hoTen.isBlank()) {
            throw new RuntimeException(
                    "Họ tên không được để trống"
            );
        }

        if (!hoTen.matches("^[\\p{L}\\s]+$")) {
            throw new RuntimeException(
                    "Họ tên nhân viên chỉ được chứa chữ cái và khoảng trắng"
            );
        }

        String phone =
                normalizePhone(
                        request.getSoDienThoai()
                );

        if (phone == null || !phone.matches("^0[0-9]{9}$")) {
            throw new RuntimeException(
                    "Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0"
            );
        }

        String email =
                normalizeEmail(request.getEmail());

        if (
                email == null
                        || !email.matches(
                        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
                )
        ) {
            throw new RuntimeException(
                    "Email không đúng định dạng"
            );
        }

        LocalDate today = LocalDate.now();

        if (
                request.getNgaySinh() != null
                        && request.getNgaySinh().isAfter(today)
        ) {
            throw new RuntimeException(
                    "Ngày sinh nhân viên không được lớn hơn ngày hiện tại"
            );
        }

        if (
                request.getNgayLam() != null
                        && request.getNgayLam().isAfter(today)
        ) {
            throw new RuntimeException(
                    "Ngày vào làm không được lớn hơn ngày hiện tại"
            );
        }

        String diaChi = normalizeText(request.getDiaChi());

        if (
                diaChi != null
                        && !diaChi.matches("^[\\p{L}\\p{N}\\s]+$")
        ) {
            throw new RuntimeException(
                    "Địa chỉ nhân viên không được chứa ký tự đặc biệt"
            );
        }

        // Kiểm tra và chuẩn hóa ảnh ngay cả khi không dùng giá trị trả về.
        // Hàm sẽ ném lỗi nếu client gửi URL/path không hợp lệ.
        normalizeStaffImagePath(request.getAnhNhanVien());

        if (
                isCreate
                        && (
                        request.getMatKhau() == null
                                || request.getMatKhau().isBlank()
                )
        ) {
            throw new RuntimeException(
                    "Mật khẩu không được để trống"
            );
        }

        if (
                request.getMatKhau() != null
                        && !request.getMatKhau().isBlank()
                        && request.getMatKhau().length() < 6
        ) {
            throw new RuntimeException(
                    "Mật khẩu phải có ít nhất 6 ký tự"
            );
        }

        String role =
                normalizeRole(request.getVaiTro());

        if (!VAI_TRO_NHAN_VIEN.contains(role)) {
            throw new RuntimeException(
                    "Vai trò nhân viên không hợp lệ"
            );
        }

        if (
                request.getTrangThai() != null
                        && request.getTrangThai() != 0
                        && request.getTrangThai() != 1
        ) {
            throw new RuntimeException(
                    "Trạng thái chỉ được nhận giá trị 0 hoặc 1"
            );
        }

        Optional<TaiKhoan> accountByPhone =
                taiKhoanRepository.findBySoDienThoai(
                        phone
                );

        if (
                accountByPhone.isPresent()
                        && !accountByPhone
                        .get()
                        .getId()
                        .equals(currentAccountId)
        ) {
            throw new RuntimeException(
                    "Số điện thoại đã được sử dụng"
            );
        }

        Optional<TaiKhoan> accountByEmail =
                taiKhoanRepository.findByEmail(
                        email
                );

        if (
                accountByEmail.isPresent()
                        && !accountByEmail
                        .get()
                        .getId()
                        .equals(currentAccountId)
        ) {
            throw new RuntimeException(
                    "Email đã được sử dụng"
            );
        }
    }


    private String normalizeStaffImagePath(String imageValue) {
        String value = normalizeText(imageValue);

        if (value == null) {
            return null;
        }

        if (value.startsWith("/images/")) {
            return value;
        }

        if (value.startsWith("images/")) {
            return "/" + value;
        }

        if (value.startsWith("http://") || value.startsWith("https://")) {
            try {
                URI uri = URI.create(value);
                String path = uri.getPath();

                if (path != null && path.startsWith("/images/")) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        throw new RuntimeException(
                "Ảnh nhân viên phải được lưu bằng đường dẫn /images/..."
        );
    }

    // =========================================================
    // CHUẨN HÓA DỮ LIỆU
    // =========================================================

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        return email
                .trim()
                .toLowerCase();
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return null;
        }

        return phone
                .trim()
                .replaceAll("\\s+", "");
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "BAC_SI";
        }

        return role
                .trim()
                .toUpperCase();
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }

        String result = value.trim();

        return result.isEmpty()
                ? null
                : result;
    }

    // =========================================================
    // CHUYỂN ENTITY SANG RESPONSE
    // =========================================================

    private NhanVienResponse convertToResponse(
            NhanVien nhanVien
    ) {
        TaiKhoan taiKhoan =
                nhanVien.getTaiKhoan();

        Integer maKhoa = null;
        String tenKhoa = null;
        java.util.List<com.poly.hospital_support.entity.BacSiKhoa> bskList = bacSiKhoaRepository.findByNhanVien_Id(nhanVien.getId());
        if (bskList != null && !bskList.isEmpty()) {
            maKhoa = bskList.get(0).getKhoa().getId();
            tenKhoa = bskList.get(0).getKhoa().getTenKhoa();
        }

        return NhanVienResponse.builder()
                .id(nhanVien.getId())
                .maTaiKhoan(
                        taiKhoan != null
                                ? taiKhoan.getId()
                                : null
                )
                .hoTen(nhanVien.getHoTen())
                .gioiTinh(nhanVien.getGioiTinh())
                .diaChi(nhanVien.getDiaChi())
                .ngaySinh(nhanVien.getNgaySinh())
                .ngayLam(nhanVien.getNgayLam())
                .soDienThoai(
                        taiKhoan != null
                                ? taiKhoan.getSoDienThoai()
                                : null
                )
                .email(
                        taiKhoan != null
                                ? taiKhoan.getEmail()
                                : null
                )
                .vaiTro(
                        taiKhoan != null
                                ? taiKhoan.getVaiTro()
                                : null
                )
                .trangThai(
                        taiKhoan != null
                                && taiKhoan.getTrangThai() != null
                                ? taiKhoan
                                .getTrangThai()
                                .intValue()
                                : 0
                )
                .maKhoa(maKhoa)
                .tenKhoa(tenKhoa)
                .anhNhanVien(
                        nhanVien.getAnhNhanVien()
                )
                .build();
    }
}
