package com.poly.hospital_support.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateProfileRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void acceptsRoleAgnosticProfileWithoutRegistrationOnlyFields() {
        UpdateProfileRequest request = validProfile();
        request.setEmail(" ");

        assertTrue(validator.validate(request).isEmpty());
        assertNull(request.getEmail());
    }

    @Test
    void rejectsBlankNameAndMalformedPhone() {
        UpdateProfileRequest blankName = validProfile();
        blankName.setFullName(" ");
        UpdateProfileRequest malformedPhone = validProfile();
        malformedPhone.setPhone("123");

        assertViolation(blankName, "fullName", "Họ tên không được để trống");
        assertViolation(malformedPhone, "phone", "Số điện thoại phải có 10 chữ số");
    }

    @Test
    void rejectsInvalidCanonicalGenderAndFutureBirthDate() {
        UpdateProfileRequest localizedGender = validProfile();
        localizedGender.setGender("Nữ");
        UpdateProfileRequest futureBirthDate = validProfile();
        futureBirthDate.setNgaySinh(LocalDate.now().plusDays(1));

        assertViolation(localizedGender, "gender", "Giới tính không hợp lệ");
        assertViolation(futureBirthDate, "ngaySinh", "Ngày sinh không được ở tương lai");
    }

    @Test
    void trimsProfileTextAndNormalizesOptionalBlanks() {
        UpdateProfileRequest request = validProfile();
        request.setFullName("  Nguyễn Văn An  ");
        request.setPhone(" 0912345678 ");
        request.setEmail("  AN@EXAMPLE.COM  ");
        request.setGender(" ");
        request.setAddress(" ");

        assertEquals("Nguyễn Văn An", request.getFullName());
        assertEquals("0912345678", request.getPhone());
        assertEquals("AN@EXAMPLE.COM", request.getEmail());
        assertNull(request.getGender());
        assertNull(request.getAddress());
    }

    private UpdateProfileRequest validProfile() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFullName("Nguyễn Văn An");
        request.setPhone("0912345678");
        request.setEmail("an@example.com");
        request.setGender("Nam");
        request.setAddress("Hà Nội");
        request.setNgaySinh(LocalDate.of(1990, 1, 1));
        return request;
    }

    private void assertViolation(Object bean, String field, String message) {
        Set<ConstraintViolation<Object>> violations = validator.validate(bean);
        assertFalse(violations.isEmpty(), "Expected a validation violation");
        assertTrue(violations.stream().anyMatch(violation ->
                        violation.getPropertyPath().toString().equals(field)
                                && violation.getMessage().equals(message)),
                () -> "Expected violation for " + field + " with message '" + message + "' but got " + violations);
    }
}
