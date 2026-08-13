package com.poly.hospital_support.security;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.poly.hospital_support.entity.TaiKhoan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JwtService {
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long expirationSeconds;

    public JwtService(ObjectMapper objectMapper,
                      @Value("${security.jwt.secret}") String secret,
                      @Value("${security.jwt.expiration-seconds:3600}") long expirationSeconds) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
    }

    public String createToken(TaiKhoan account) {
        try {
            Instant now = Instant.now();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", account.getId().toString());
            claims.put("username", account.getEmail() != null ? account.getEmail() : account.getSoDienThoai());
            claims.put("role", normalizeRole(account.getVaiTro()));
            claims.put("iat", now.getEpochSecond());
            claims.put("exp", now.plusSeconds(expirationSeconds).getEpochSecond());
            String content = encode(header) + "." + encode(claims);
            return content + "." + B64.encodeToString(sign(content));
        } catch (Exception e) {
            throw new IllegalStateException("Could not create access token", e);
        }
    }

    public AuthenticatedAccount parseToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) throw new IllegalArgumentException("Malformed token");
            byte[] supplied = B64_DECODER.decode(parts[2]);
            byte[] expected = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(supplied, expected)) throw new IllegalArgumentException("Invalid signature");
            Map<String, Object> claims = objectMapper.readValue(B64_DECODER.decode(parts[1]), MAP_TYPE);
            long expiresAt = ((Number) claims.get("exp")).longValue();
            if (Instant.now().getEpochSecond() >= expiresAt) throw new IllegalArgumentException("Expired token");
            return new AuthenticatedAccount(
                    Integer.valueOf((String) claims.get("sub")),
                    (String) claims.get("username"),
                    (String) claims.get("role"));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid access token", e);
        }
    }

    private String encode(Object value) throws Exception {
        return B64.encodeToString(objectMapper.writeValueAsBytes(value));
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    public static String normalizeRole(String role) {
        return role == null ? "" : role.trim().toUpperCase().replace('-', '_').replace(' ', '_');
    }
}
