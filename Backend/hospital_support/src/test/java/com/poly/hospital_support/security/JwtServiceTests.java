package com.poly.hospital_support.security;

import com.poly.hospital_support.entity.TaiKhoan;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTests {
    private static final String SECRET = "test-secret-with-at-least-thirty-two-bytes";

    @Test
    void createsAndParsesSignedToken() {
        JwtService service = new JwtService(new ObjectMapper(), SECRET, 3600);
        TaiKhoan account = TaiKhoan.builder()
                .id(42).email("doctor@example.com").vaiTro("BAC_SI").build();

        AuthenticatedAccount parsed = service.parseToken(service.createToken(account));

        assertEquals(42, parsed.id());
        assertEquals("doctor@example.com", parsed.username());
        assertEquals("BAC_SI", parsed.role());
    }

    @Test
    void rejectsTamperedToken() {
        JwtService service = new JwtService(new ObjectMapper(), SECRET, 3600);
        TaiKhoan account = TaiKhoan.builder().id(1).soDienThoai("0900000000").vaiTro("BENH_NHAN").build();
        String token = service.createToken(account);
        String[] parts = token.split("\\.");
        char replacement = parts[1].charAt(0) == 'a' ? 'b' : 'a';
        String tampered = parts[0] + "." + replacement + parts[1].substring(1) + "." + parts[2];

        assertThrows(IllegalArgumentException.class, () -> service.parseToken(tampered));
    }

    @Test
    void rejectsShortSigningSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService(new ObjectMapper(), "short", 3600));
    }
}
