# Validation Foundation and Authentication Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Xây dựng hợp đồng lỗi validation dùng chung và áp dụng đầy đủ cho các form xác thực, với lỗi tiếng Việt hiển thị ngay dưới đúng ô nhập.

**Architecture:** Backend dùng request DTO có Jakarta Bean Validation, `@Valid` và một `@RestControllerAdvice` trả `errors` theo tên trường. Frontend dùng module JavaScript thuần cho rule, chuẩn hóa và ánh xạ lỗi API; từng form giữ state lỗi riêng và render lỗi ngay dưới control mà không thêm thư viện.

**Tech Stack:** Java 17, Spring Boot, Jakarta Bean Validation, JUnit 5, MockMvc, Vue 3 Composition API, Axios, Node.js built-in test runner, Vite.

**Spec:** `docs/superpowers/specs/2026-08-21-project-form-validation-design.md`

## Global Constraints

- Chỉ áp dụng cho form tạo, sửa hoặc gửi dữ liệu; không validation ô tìm kiếm, bộ lọc, phân trang hoặc trường chỉ đọc.
- Thông báo lỗi bằng tiếng Việt và nằm ngay dưới đúng trường nhập.
- Frontend kiểm tra trước khi gửi; backend vẫn là nguồn xác thực cuối cùng.
- Không thêm dependency frontend và không thay đổi database.
- Không tự biến trường tùy chọn thành bắt buộc.
- Giữ nguyên giao diện và các thay đổi chưa commit hiện có của người dùng.

## File Map

- Create `Backend/hospital_support/src/main/java/com/poly/hospital_support/exception/ApiValidationError.java`: kiểu response lỗi HTTP 400.
- Create `Backend/hospital_support/src/main/java/com/poly/hospital_support/exception/GlobalExceptionHandler.java`: chuyển lỗi Bean Validation thành map theo field.
- Create `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ForgotPasswordRequest.java`: payload gửi OTP.
- Create `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ResetPasswordRequest.java`: payload đặt lại mật khẩu.
- Create `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ChangePasswordRequest.java`: payload đổi mật khẩu.
- Modify `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/RegisterRequest.java`: hoàn thiện rule đăng ký.
- Modify `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/LoginRequest.java`: giới hạn tài khoản và mật khẩu.
- Modify `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/AuthController.java`: thay `Map` bằng DTO và bật `@Valid` ở mọi mutation xác thực.
- Create `Backend/hospital_support/src/test/java/com/poly/hospital_support/exception/GlobalExceptionHandlerTest.java`: test hợp đồng lỗi.
- Create `Backend/hospital_support/src/test/java/com/poly/hospital_support/dto/AuthRequestValidationTest.java`: test rule DTO độc lập.
- Create `Frontend/hospital_support/src/utils/validation.js`: rule và parser lỗi dùng chung.
- Create `Frontend/hospital_support/src/utils/validation.test.js`: test helper bằng `node:test`.
- Modify `Frontend/hospital_support/package.json`: thêm script chạy test helper.
- Modify `Frontend/hospital_support/src/views/auth/XacThucView.vue`: validation đăng nhập/đăng ký tại field.
- Modify `Frontend/hospital_support/src/views/auth/QuenMatKhauView.vue`: validation username, OTP và mật khẩu mới.
- Modify `Frontend/hospital_support/src/views/auth/DatLaiMatKhauView.vue`: validation mật khẩu mới.

---

### Task 1: Backend validation error contract

**Files:**
- Create: `Backend/hospital_support/src/main/java/com/poly/hospital_support/exception/ApiValidationError.java`
- Create: `Backend/hospital_support/src/main/java/com/poly/hospital_support/exception/GlobalExceptionHandler.java`
- Create: `Backend/hospital_support/src/test/java/com/poly/hospital_support/exception/GlobalExceptionHandlerTest.java`

**Interfaces:**
- Consumes: Spring MVC `MethodArgumentNotValidException`.
- Produces: `ApiValidationError(String message, Map<String,String> errors)` serialized as `{message, errors}`.

- [ ] **Step 1: Write the failing MVC test**

Create a test-only controller whose request has `@NotBlank(message = "Họ tên không được để trống")`. Assert an empty request returns status 400, `$.message == "Dữ liệu không hợp lệ"`, and `$.errors.fullName == "Họ tên không được để trống"`.

```java
mockMvc.perform(post("/test-validation")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"fullName\":\"\"}"))
    .andExpect(status().isBadRequest())
    .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
    .andExpect(jsonPath("$.errors.fullName").value("Họ tên không được để trống"));
```

- [ ] **Step 2: Run the test and confirm the current framework message fails the contract**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=GlobalExceptionHandlerTest test`

Expected: FAIL because no handler returns `errors.fullName`.

- [ ] **Step 3: Add the response record and advice**

```java
public record ApiValidationError(String message, Map<String, String> errors) {}
```

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiValidationError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest()
            .body(new ApiValidationError("Dữ liệu không hợp lệ", errors));
    }
}
```

- [ ] **Step 4: Run the focused test**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=GlobalExceptionHandlerTest test`

Expected: PASS.

- [ ] **Step 5: Commit the backend error contract**

```bash
git add Backend/hospital_support/src/main/java/com/poly/hospital_support/exception Backend/hospital_support/src/test/java/com/poly/hospital_support/exception
git commit -m "feat: return field validation errors"
```

### Task 2: Authentication request DTO rules

**Files:**
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/RegisterRequest.java`
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/LoginRequest.java`
- Create: `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ForgotPasswordRequest.java`
- Create: `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ResetPasswordRequest.java`
- Create: `Backend/hospital_support/src/main/java/com/poly/hospital_support/dto/ChangePasswordRequest.java`
- Create: `Backend/hospital_support/src/test/java/com/poly/hospital_support/dto/AuthRequestValidationTest.java`

**Interfaces:**
- Consumes: JSON fields currently sent by auth views: `username`, `otp`, `newPassword`, `oldPassword`, `fullName`, `phone`, `email`, `gender`, `address`, `ngaySinh`, `password`.
- Produces: DTO constraints with field names unchanged so frontend can map backend errors directly.

- [ ] **Step 1: Write failing DTO validation tests**

Use `jakarta.validation.Validator` and assert:

```java
assertViolation(registerWithPhone("123"), "phone", "Số điện thoại phải có 10 chữ số");
assertViolation(registerWithPassword("123456"), "password", "Mật khẩu phải có từ 8 đến 72 ký tự");
assertViolation(registerWithBirthDate(LocalDate.now().plusDays(1)), "ngaySinh", "Ngày sinh không được ở tương lai");
assertViolation(new ResetPasswordRequest("123", "123456"), "otp", "Mã OTP phải gồm 6 chữ số");
assertViolation(new ResetPasswordRequest("123456", "123456"), "newPassword", "Mật khẩu phải có từ 8 đến 72 ký tự");
```

Also assert a valid register request and valid reset request have no violations.

- [ ] **Step 2: Run DTO tests and verify failure**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=AuthRequestValidationTest test`

Expected: FAIL because the new DTOs/rules do not exist.

- [ ] **Step 3: Implement exact constraints**

Apply these constraints:

```java
@NotBlank @Size(min = 2, max = 100)
@Pattern(regexp = ".*[\\p{L}].*", message = "Họ tên phải chứa chữ cái")
private String fullName;

@NotBlank
@Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải có 10 chữ số")
private String phone;

@Email(message = "Email không đúng định dạng")
@Size(max = 255, message = "Email tối đa 255 ký tự")
private String email;

@Pattern(regexp = "^(Nam|Nữ|Khác)$", message = "Giới tính không hợp lệ")
private String gender;

@PastOrPresent(message = "Ngày sinh không được ở tương lai")
private LocalDate ngaySinh;
```

Keep password at 8–72. For `LoginRequest`, use `@Size(max=255)` on username and `@Size(max=72)` on password without requiring eight characters, because existing accounts may have legacy passwords. New request DTOs must use Lombok `@Data`, with `username` required, OTP matching `^\\d{6}$`, and new passwords 8–72.

- [ ] **Step 4: Run DTO tests**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=AuthRequestValidationTest test`

Expected: PASS.

- [ ] **Step 5: Commit authentication DTO validation**

```bash
git add Backend/hospital_support/src/main/java/com/poly/hospital_support/dto Backend/hospital_support/src/test/java/com/poly/hospital_support/dto/AuthRequestValidationTest.java
git commit -m "feat: validate authentication requests"
```

### Task 3: Wire authentication endpoints to validated DTOs

**Files:**
- Modify: `Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/AuthController.java`
- Modify: `Backend/hospital_support/src/test/java/com/poly/hospital_support/exception/GlobalExceptionHandlerTest.java`

**Interfaces:**
- Consumes: DTOs from Task 2.
- Produces: all authentication mutation endpoints return the field-error contract from Task 1 for invalid input.

- [ ] **Step 1: Add failing controller tests for forgot/reset/change password**

Add cases that POST blank username, five-digit OTP, and six-character new password. Assert 400 and the exact keys `username`, `otp`, and `newPassword` respectively.

```java
.andExpect(status().isBadRequest())
.andExpect(jsonPath("$.errors.newPassword")
    .value("Mật khẩu phải có từ 8 đến 72 ký tự"));
```

- [ ] **Step 2: Run focused tests**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=GlobalExceptionHandlerTest test`

Expected: FAIL because the endpoints still accept unvalidated `Map` payloads.

- [ ] **Step 3: Replace maps with request DTOs and add `@Valid`**

Use signatures:

```java
forgotPassword(@Valid @RequestBody ForgotPasswordRequest request)
resetPassword(@Valid @RequestBody ResetPasswordRequest request)
changePassword(@PathVariable Integer id,
               @Valid @RequestBody ChangePasswordRequest request,
               HttpSession session)
```

Pass `request.getUsername()`, `request.getOtp()`, `request.getNewPassword()` and `request.getOldPassword()` into existing service calls without changing endpoint paths or response bodies. Add `@Valid` to profile update only after confirming it is not a partial update; if it is partial, introduce a separate profile DTO rather than reusing required registration rules.

- [ ] **Step 4: Run focused and full backend tests**

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml -Dtest=GlobalExceptionHandlerTest,AuthRequestValidationTest test`

Expected: PASS.

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml test`

Expected: all tests PASS.

- [ ] **Step 5: Commit endpoint wiring**

```bash
git add Backend/hospital_support/src/main/java/com/poly/hospital_support/controller/AuthController.java Backend/hospital_support/src/test/java/com/poly/hospital_support/exception/GlobalExceptionHandlerTest.java
git commit -m "feat: enforce validation on auth endpoints"
```

### Task 4: Shared frontend validation helpers

**Files:**
- Create: `Frontend/hospital_support/src/utils/validation.js`
- Create: `Frontend/hospital_support/src/utils/validation.test.js`
- Modify: `Frontend/hospital_support/package.json`

**Interfaces:**
- Consumes: form values and Axios errors.
- Produces: `rules`, `validateFields(schema, values)`, `apiFieldErrors(error)`, `clearFieldError(errors, field)` and `inputErrorAttrs(errors, field)`.

- [ ] **Step 1: Add a Node test script and failing helper tests**

Add script:

```json
"test:validation": "node --test src/utils/validation.test.js"
```

Test exact behavior:

```js
assert.equal(rules.phone('0767653714'), '')
assert.equal(rules.phone('123'), 'Số điện thoại phải có 10 chữ số')
assert.equal(rules.password('123456'), 'Mật khẩu phải có từ 8 đến 72 ký tự')
assert.deepEqual(
  apiFieldErrors({ response: { data: { errors: { phone: 'Số điện thoại đã tồn tại' } } } }),
  { phone: 'Số điện thoại đã tồn tại' }
)
```

- [ ] **Step 2: Run helper tests and verify failure**

Run: `npm --prefix Frontend/hospital_support run test:validation`

Expected: FAIL because `validation.js` is missing.

- [ ] **Step 3: Implement the pure helper module**

Export rules for `required`, `fullName`, `phone`, `emailOptional`, `password`, `confirmPassword`, `pastOrToday`, `positiveInteger`, and `nonNegativeNumber`. `validateFields` returns only failed fields; `apiFieldErrors` returns `{}` when the response has no field map.

```js
export function validateFields(schema, values) {
  return Object.fromEntries(Object.entries(schema).flatMap(([field, validators]) => {
    for (const validator of validators) {
      const message = validator(values[field], values)
      if (message) return [[field, message]]
    }
    return []
  }))
}
```

- [ ] **Step 4: Run helper tests and frontend build**

Run: `npm --prefix Frontend/hospital_support run test:validation`

Expected: PASS.

Run: `npm --prefix Frontend/hospital_support run build`

Expected: PASS.

- [ ] **Step 5: Commit frontend validation foundation**

```bash
git add Frontend/hospital_support/package.json Frontend/hospital_support/src/utils/validation.js Frontend/hospital_support/src/utils/validation.test.js
git commit -m "feat: add shared form validation helpers"
```

### Task 5: Login and registration inline validation

**Files:**
- Modify: `Frontend/hospital_support/src/views/auth/XacThucView.vue`
- Test: `Frontend/hospital_support/src/utils/validation.test.js`

**Interfaces:**
- Consumes: Task 4 helpers and Task 1 backend error format.
- Produces: `loginErrors` and `registerErrors` rendered under corresponding fields.

- [ ] **Step 1: Extend helper tests for the exact registration schema**

Assert valid data yields `{}` and invalid full name, phone, email, future birth date, password and confirmation produce the matching keys. Run the test and confirm at least one new assertion fails before changing the helper/schema composition.

- [ ] **Step 2: Add form error states and schemas**

```js
const loginErrors = ref({})
const registerErrors = ref({})

const registerSchema = {
  fullName: [rules.required('Vui lòng nhập họ và tên'), rules.fullName],
  phone: [rules.required('Vui lòng nhập số điện thoại'), rules.phone],
  email: [rules.emailOptional],
  ngaySinh: [rules.pastOrToday],
  password: [rules.required('Vui lòng nhập mật khẩu'), rules.password],
  confirmPassword: [
    rules.required('Vui lòng xác nhận mật khẩu'),
    (value, values) => rules.confirmPassword(value, values.password)
  ]
}
```

Before each API request, set errors from `validateFields`; return early and focus the first invalid element. In `catch`, merge `apiFieldErrors(err)` and use toast only when no field error exists.

- [ ] **Step 3: Render accessible errors below every auth input**

For each control, bind:

```vue
:aria-invalid="Boolean(registerErrors.phone)"
aria-describedby="register-phone-error"
:class="registerErrors.phone ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
@input="delete registerErrors.phone"
```

Then render:

```vue
<p v-if="registerErrors.phone" id="register-phone-error" class="mt-1 text-sm text-red-600">
  {{ registerErrors.phone }}
</p>
```

Repeat explicitly for login username/password and registration fullName, gender if required by the current form, phone, email, ngaySinh, address only if constrained, password and confirmPassword.

- [ ] **Step 4: Run frontend tests and build**

Run: `npm --prefix Frontend/hospital_support run test:validation`

Expected: PASS.

Run: `npm --prefix Frontend/hospital_support run build`

Expected: PASS.

- [ ] **Step 5: Manually verify registration behavior**

At `/dang-ky`, submit six-character passwords and confirm:

- API request is not sent.
- `Mật khẩu phải có từ 8 đến 72 ký tự` appears below the password field.
- Editing the password clears that field error.
- A simulated backend `{errors:{phone:"Số điện thoại đã tồn tại"}}` appears below phone.
- No `Validation failed for object` text is shown.

- [ ] **Step 6: Commit login and registration integration**

```bash
git add Frontend/hospital_support/src/views/auth/XacThucView.vue Frontend/hospital_support/src/utils/validation.test.js
git commit -m "feat: validate login and registration forms"
```

### Task 6: Forgot and reset password inline validation

**Files:**
- Modify: `Frontend/hospital_support/src/views/auth/QuenMatKhauView.vue`
- Modify: `Frontend/hospital_support/src/views/auth/DatLaiMatKhauView.vue`
- Test: `Frontend/hospital_support/src/utils/validation.test.js`

**Interfaces:**
- Consumes: Task 4 helpers and backend `errors` response.
- Produces: per-step error state for `username`, `otp`, `newPassword`, `confirmPassword`, `password`.

- [ ] **Step 1: Add failing OTP and password-reset helper tests**

Add and test `rules.otp`: blank is handled by `required`; nonblank OTP must match exactly six digits. Assert confirmation mismatch returns `Mật khẩu xác nhận không khớp`.

Run: `npm --prefix Frontend/hospital_support run test:validation`

Expected: FAIL until `rules.otp` exists.

- [ ] **Step 2: Implement `rules.otp` minimally**

```js
otp: value => /^\d{6}$/.test(String(value ?? ''))
  ? ''
  : 'Mã OTP phải gồm 6 chữ số'
```

Run the validation test and expect PASS.

- [ ] **Step 3: Integrate validation into each forgot-password step**

Use one `errors` ref. Step 1 validates `username` required; step 2 validates OTP required + six digits; step 3 validates new password and confirmation. Clear only the edited field, map backend errors, and render each message immediately below its input with matching ARIA IDs.

- [ ] **Step 4: Integrate validation into standalone reset view**

Validate `password` 8–72 and matching `confirmPassword` before the existing reset action. Preserve the current navigation and success alert behavior.

- [ ] **Step 5: Run all slice checks**

Run: `npm --prefix Frontend/hospital_support run test:validation`

Expected: PASS.

Run: `npm --prefix Frontend/hospital_support run build`

Expected: PASS.

Run: `Backend\hospital_support\mvnw.cmd -f Backend\hospital_support\pom.xml test`

Expected: all tests PASS.

- [ ] **Step 6: Commit password-flow validation**

```bash
git add Frontend/hospital_support/src/views/auth/QuenMatKhauView.vue Frontend/hospital_support/src/views/auth/DatLaiMatKhauView.vue Frontend/hospital_support/src/utils/validation.test.js
git commit -m "feat: validate password recovery forms"
```

## Final Review Gate

- [ ] Run `git diff --check` and confirm no whitespace errors.
- [ ] Run the complete backend test suite.
- [ ] Run frontend validation tests and production build.
- [ ] Inspect `git status --short` and confirm commits contain only files from this plan; preserve all unrelated dirty files.
- [ ] Record follow-up plans for: personnel/rooms/schedules, appointments/clinical/prescriptions, pharmacy inventory, and content/configuration forms.
