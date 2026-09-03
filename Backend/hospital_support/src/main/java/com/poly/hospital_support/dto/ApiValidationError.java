package com.poly.hospital_support.dto;

import java.util.Map;

public record ApiValidationError(String message, Map<String, String> errors) {
}
