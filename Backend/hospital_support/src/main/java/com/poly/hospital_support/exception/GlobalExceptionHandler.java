package com.poly.hospital_support.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiValidationError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparing(FieldError::getField)
                        .thenComparingInt(this::validationPriority)
                        .thenComparing(error -> String.valueOf(error.getCode()))
                        .thenComparing(error -> String.valueOf(error.getDefaultMessage())))
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new ApiValidationError("Dữ liệu không hợp lệ", errors));
    }

    private int validationPriority(FieldError error) {
        return switch (String.valueOf(error.getCode())) {
            case "NotBlank", "NotNull", "NotEmpty" -> 0;
            case "Pattern", "Email", "Digits" -> 1;
            case "Size", "Length", "Min", "Max", "DecimalMin", "DecimalMax" -> 2;
            default -> 3;
        };
    }
}
