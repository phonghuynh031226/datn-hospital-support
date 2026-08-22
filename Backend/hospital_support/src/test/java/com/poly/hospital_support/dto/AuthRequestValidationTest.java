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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRequestValidationTest {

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
    void rejectsRegisterPhoneThatIsNotTenDigits() {
        assertViolation(registerWithPhone("123"), "phone", "Số điện thoại phải có 10 chữ số");
    }

    @Test
    void rejectsRegisterPasswordOutsideNewPasswordRange() {
        assertViolation(registerWithPassword("123456"), "password", "Mật khẩu phải có từ 8 đến 72 ký tự");
    }

    @Test
    void rejectsRegisterBirthDateInTheFuture() {
        assertViolation(registerWithBirthDate(LocalDate.now().plusDays(1)), "ngaySinh", "Ngày sinh không được ở tương lai");
    }

    @Test
    void rejectsResetOtpThatIsNotSixDigits() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername("user");
        request.setOtp("123");
        request.setNewPassword("matkhau8");

        assertViolation(request, "otp", "Mã OTP phải gồm 6 chữ số");
    }

    @Test
    void rejectsResetNewPasswordOutsideAllowedRange() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername("user");
        request.setOtp("123456");
        request.setNewPassword("123456");

        assertViolation(request, "newPassword", "Mật khẩu phải có từ 8 đến 72 ký tự");
    }

    @Test
    void acceptsCompleteValidRegisterRequest() {
        assertTrue(validator.validate(validRegisterRequest()).isEmpty());
    }

    @Test
    void acceptsValidResetPasswordRequest() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername("user");
        request.setOtp("123456");
        request.setNewPassword("matkhau8");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsBlankUsernameForResetPasswordRequest() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername(" ");
        request.setOtp("123456");
        request.setNewPassword("matkhau8");

        assertViolation(request, "username", "Tài khoản không được để trống");
    }

    @Test
    void rejectsResetUsernameLongerThan255Characters() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setUsername("u".repeat(256));
        request.setOtp("123456");
        request.setNewPassword("matkhau8");

        assertViolation(request, "username", "Tài khoản tối đa 255 ký tự");
    }

    @Test
    void acceptsMissingOrBlankRegisterEmail() {
        RegisterRequest missingEmail = validRegisterRequest();
        missingEmail.setEmail(null);
        RegisterRequest blankEmail = validRegisterRequest();
        blankEmail.setEmail(" ");

        assertTrue(validator.validate(missingEmail).isEmpty());
        assertTrue(validator.validate(blankEmail).isEmpty());
    }

    @Test
    void rejectsMalformedRegisterEmailWhenProvided() {
        RegisterRequest request = validRegisterRequest();
        request.setEmail("not-an-email");

        assertViolation(request, "email", "Email không đúng định dạng");
    }

    @Test
    void rejectsRegisterFullNameWithoutLetters() {
        RegisterRequest request = validRegisterRequest();
        request.setFullName("12345");

        assertViolation(request, "fullName", "Họ tên phải chứa chữ cái");
    }

    @Test
    void rejectsInvalidRegisterGenderWhenProvided() {
        RegisterRequest request = validRegisterRequest();
        request.setGender("Nu");

        assertViolation(request, "gender", "Giới tính không hợp lệ");
    }

    @Test
    void limitsLoginFieldsWithoutApplyingNewPasswordMinimum() {
        LoginRequest legacyPassword = new LoginRequest();
        legacyPassword.setUsername("user");
        legacyPassword.setPassword("123456");
        LoginRequest longUsername = new LoginRequest();
        longUsername.setUsername("u".repeat(256));
        longUsername.setPassword("123456");
        LoginRequest longPassword = new LoginRequest();
        longPassword.setUsername("user");
        longPassword.setPassword("p".repeat(73));

        assertTrue(validator.validate(legacyPassword).isEmpty());
        assertViolation(longUsername, "username", "Tài khoản tối đa 255 ký tự");
        assertViolation(longPassword, "password", "Mật khẩu tối đa 72 ký tự");
    }

    @Test
    void requiresUsernameForForgotPasswordRequest() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setUsername(" ");

        assertViolation(request, "username", "Tài khoản không được để trống");
    }

    @Test
    void validatesChangePasswordRequest() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("123456");

        assertViolation(request, "newPassword", "Mật khẩu phải có từ 8 đến 72 ký tự");
    }

    private RegisterRequest registerWithPhone(String phone) {
        RegisterRequest request = validRegisterRequest();
        request.setPhone(phone);
        return request;
    }

    private RegisterRequest registerWithPassword(String password) {
        RegisterRequest request = validRegisterRequest();
        request.setPassword(password);
        return request;
    }

    private RegisterRequest registerWithBirthDate(LocalDate birthDate) {
        RegisterRequest request = validRegisterRequest();
        request.setNgaySinh(birthDate);
        return request;
    }

    private RegisterRequest validRegisterRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Nguyễn Văn An");
        request.setPhone("0912345678");
        request.setEmail("an@example.com");
        request.setGender("Nam");
        request.setPassword("matkhau8");
        request.setAddress("Hồ Chí Minh");
        request.setNgaySinh(LocalDate.of(2000, 1, 1));
        return request;
    }

    private void assertViolation(Object request, String property, String message) {
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Expected a validation violation");
        assertTrue(violations.stream().anyMatch(violation ->
                        violation.getPropertyPath().toString().equals(property)
                                && violation.getMessage().equals(message)),
                () -> "Expected violation for " + property + " with message '" + message + "' but got " + violations);
    }
}
