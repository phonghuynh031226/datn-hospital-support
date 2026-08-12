package com.poly.hospital_support.security;

public record AuthenticatedAccount(Integer id, String username, String role) {
}
