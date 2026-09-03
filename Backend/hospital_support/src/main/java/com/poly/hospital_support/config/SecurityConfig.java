package com.poly.hospital_support.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository()))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"Bạn cần đăng nhập để thực hiện thao tác này\"}");
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"Bạn không có quyền thực hiện thao tác này\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/images/**", "/error", "/ws/**", "/ws").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register",
                                "/api/auth/forgot-password", "/api/auth/verify-otp", "/api/auth/reset-password").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/tin-tuc/**", "/api/danh-muc-tin-tuc/**",
                                "/api/gioi-thieu/**", "/api/huong-dan/**", "/api/danh-muc-huong-dan/**",
                                "/api/bac-si", "/api/bac-si/*", "/api/khoa/**", "/api/ca-lam-viec/**",
                                "/api/so-do-benh-vien/**", "/api/vi-tri-phong/**",
                                "/api/thong-tin-lien-he/**", "/api/cai-dat/**",
                                "/api/vnpay/return", "/api/vnpay/ipn", "/api/vnpay/status/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/lien-he").permitAll()
                        .requestMatchers("/api/giam-doc/**", "/api/v1/giam-doc/**").hasRole("GIAM_DOC")
                        .requestMatchers(HttpMethod.POST, "/api/tin-tuc/**", "/api/cai-dat/**").hasRole("GIAM_DOC")
                        .requestMatchers(HttpMethod.PUT, "/api/tin-tuc/**", "/api/cai-dat/**").hasRole("GIAM_DOC")
                        .requestMatchers(HttpMethod.DELETE, "/api/tin-tuc/**", "/api/cai-dat/**").hasRole("GIAM_DOC")
                        .requestMatchers("/api/nhap-kho/**", "/api/xuat-kho/**", "/api/kho-duoc/**")
                                .hasAnyRole("THU_KHO", "DUOC_SI", "GIAM_DOC")
                        .requestMatchers(HttpMethod.GET, "/api/benh-an/patient/*", "/api/don-thuoc/patient/*")
                                .hasAnyRole("BENH_NHAN", "BAC_SI", "DUOC_SI", "GIAM_DOC")
                        .requestMatchers("/api/benh-an/**", "/api/don-thuoc/**", "/api/chi-tiet-don-thuoc/**", "/api/yeu-cau-dich-vu/**")
                                .hasAnyRole("BAC_SI", "DIEU_DUONG", "DUOC_SI", "GIAM_DOC")
                        .requestMatchers(HttpMethod.PUT, "/api/lich-hen/*/checkin")
                                .hasAnyRole("DIEU_DUONG", "GIAM_DOC")
                        .requestMatchers(HttpMethod.PUT, "/api/lich-hen/*/pay")
                                .hasAnyRole("DIEU_DUONG", "GIAM_DOC")
                        .requestMatchers(HttpMethod.POST, "/api/lich-hen/hoan-thanh-kham")
                                .hasAnyRole("BAC_SI", "GIAM_DOC")
                        .requestMatchers("/api/dieu-duong/**", "/api/so-thu-tu/**")
                                .hasAnyRole("DIEU_DUONG", "BAC_SI", "GIAM_DOC")
                        .anyRequest().authenticated())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            response.setStatus(HttpServletResponse.SC_OK);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"Đăng xuất thành công\"}");
                        }));
        return http.build();
    }
}
