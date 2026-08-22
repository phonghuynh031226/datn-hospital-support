package com.poly.hospital_support.exception;

import java.util.Map;

public record ApiValidationError(String message, Map<String, String> errors) {
}
