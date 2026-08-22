import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { baseParse } from '@vue/compiler-dom'
import { parse as parseSfc } from '@vue/compiler-sfc'

import * as validation from './validation.js'
import {
  apiFieldErrors,
  clearFieldError,
  inputErrorAttrs,
  rules,
  validateFields,
} from './validation.js'

test('phone accepts a Vietnamese ten-digit number', () => {
  assert.equal(rules.phone('0767653714'), '')
})

test('phone rejects values that are not ten digits starting with zero', () => {
  assert.equal(rules.phone('123'), 'Số điện thoại phải có 10 chữ số')
})

test('phone rejects trailing whitespace instead of trimming it away', () => {
  assert.equal(rules.phone('0767653714 '), 'Số điện thoại phải có 10 chữ số')
})

test('password enforces the backend eight-to-seventy-two character range', () => {
  assert.equal(rules.password('123456'), 'Mật khẩu phải có từ 8 đến 72 ký tự')
})

test('password counts trailing whitespace like the backend size constraint', () => {
  assert.equal(rules.password(`${'p'.repeat(72)} `), 'Mật khẩu phải có từ 8 đến 72 ký tự')
})

test('apiFieldErrors extracts backend field errors', () => {
  assert.deepEqual(
    apiFieldErrors({ response: { data: { errors: { phone: 'Số điện thoại đã tồn tại' } } } }),
    { phone: 'Số điện thoại đã tồn tại' },
  )
})

test('apiFieldErrors returns an empty object without a field map', () => {
  assert.deepEqual(apiFieldErrors({ response: { data: { message: 'Dữ liệu không hợp lệ' } } }), {})
  assert.deepEqual(apiFieldErrors(new Error('network error')), {})
})

test('validateFields keeps only the first failed validator per field', () => {
  const schema = {
    name: [rules.required('Tên bắt buộc'), rules.fullName],
    phone: [rules.phone],
  }

  assert.deepEqual(validateFields(schema, { name: ' ', phone: '0767653714' }), {
    name: 'Tên bắt buộc',
  })
})

test('production login schema rejects values beyond backend size limits', () => {
  assert.deepEqual(validateFields(validation.authSchemas.login, {
    username: 'u'.repeat(256),
    password: 'p'.repeat(73),
  }), {
    username: 'Tài khoản tối đa 255 ký tự',
    password: 'Mật khẩu tối đa 72 ký tự',
  })
})

test('emailOptional accepts null and blank values but validates provided email', () => {
  assert.equal(rules.emailOptional(null), '')
  assert.equal(rules.emailOptional('   '), '')
  assert.equal(rules.emailOptional('not-an-email'), 'Email không đúng định dạng')
  assert.equal(rules.emailOptional('a'.repeat(256) + '@example.com'), 'Email tối đa 255 ký tự')
})

test('fullName requires a letter and the backend length range', () => {
  assert.equal(rules.fullName('12345'), 'Họ tên phải chứa chữ cái')
  assert.equal(rules.fullName('a'.repeat(101)), 'Họ tên phải từ 2 đến 100 ký tự')
  assert.equal(rules.fullName('Nguyễn Văn An'), '')
})

test('password confirmation compares against the supplied password', () => {
  assert.equal(rules.confirmPassword('different', 'secret123'), 'Mật khẩu xác nhận không khớp')
  assert.equal(rules.confirmPassword('secret123', 'secret123'), '')
})

test('otp requires exactly six digits after required handles blanks', () => {
  assert.equal(rules.otp?.('123456'), '')
  assert.equal(rules.otp?.('12345'), 'Mã OTP phải gồm 6 chữ số')
  assert.equal(rules.otp?.('1234567'), 'Mã OTP phải gồm 6 chữ số')
  assert.equal(rules.otp?.('12a456'), 'Mã OTP phải gồm 6 chữ số')
  assert.deepEqual(validateFields({ otp: [rules.required('Mã OTP không được để trống'), rules.otp] }, { otp: '' }), {
    otp: 'Mã OTP không được để trống',
  })
})

test('production registration schema passes the password value to confirmPassword', () => {
  const validValues = {
    fullName: 'Nguyễn Văn An',
    phone: '0767653714',
    email: 'an@example.com',
    ngaySinh: '2000-01-01',
    password: 'secret123',
    confirmPassword: 'secret123',
  }

  assert.deepEqual(validateFields(validation.authSchemas.registration, validValues), {})
  assert.deepEqual(validateFields(validation.authSchemas.registration, {
    ...validValues,
    fullName: '12',
    phone: '123',
    email: 'not-an-email',
    ngaySinh: '2999-01-01',
    password: 'short',
    confirmPassword: 'different',
  }), {
    fullName: 'Họ tên phải chứa chữ cái',
    phone: 'Số điện thoại phải có 10 chữ số',
    email: 'Email không đúng định dạng',
    ngaySinh: 'Ngày sinh không được ở tương lai',
    password: 'Mật khẩu phải có từ 8 đến 72 ký tự',
    confirmPassword: 'Mật khẩu xác nhận không khớp',
  })
})

test('pastOrToday compares date-only values using the local calendar', () => {
  const today = new Date()
  const todayString = [today.getFullYear(), String(today.getMonth() + 1).padStart(2, '0'), String(today.getDate()).padStart(2, '0')].join('-')
  assert.equal(rules.pastOrToday(todayString), '')
  assert.equal(rules.pastOrToday('2999-01-01'), 'Ngày sinh không được ở tương lai')
})

test('numeric rules reject non-finite values', () => {
  assert.notEqual(rules.positiveInteger(NaN), '')
  assert.notEqual(rules.positiveInteger(Infinity), '')
  assert.notEqual(rules.nonNegativeNumber(-1), '')
  assert.notEqual(rules.nonNegativeNumber(-Infinity), '')
  assert.equal(rules.positiveInteger('2'), '')
  assert.equal(rules.nonNegativeNumber(0), '')
})

test('clearFieldError returns a copy without the selected field', () => {
  const errors = { phone: 'Sai', email: 'Sai email' }
  assert.deepEqual(clearFieldError(errors, 'phone'), { email: 'Sai email' })
  assert.deepEqual(errors, { phone: 'Sai', email: 'Sai email' })
})

test('inputErrorAttrs exposes accessible state for a field error', () => {
  assert.deepEqual(inputErrorAttrs({ phone: 'Sai' }, 'phone'), {
    'aria-invalid': true,
    'aria-describedby': 'phone-error',
  })
  assert.deepEqual(inputErrorAttrs({}, 'phone'), {
    'aria-invalid': false,
    'aria-describedby': undefined,
  })
})

test('login submission trims the identifier while preserving the raw password', () => {
  assert.equal(typeof validation.prepareLoginSubmission, 'function')

  const submission = validation.prepareLoginSubmission({
    username: '  benhnhan@example.com  ',
    password: '  mat khau raw  ',
  })

  assert.deepEqual(submission, {
    values: {
      username: 'benhnhan@example.com',
      password: '  mat khau raw  ',
    },
    payload: {
      username: 'benhnhan@example.com',
      password: '  mat khau raw  ',
    },
  })
  assert.deepEqual(validation.validateFields(validation.authSchemas.login, submission.values), {})
})

test('registration validates and sends the same normalized text values', () => {
  assert.equal(typeof validation.prepareRegistrationSubmission, 'function')

  const submission = validation.prepareRegistrationSubmission({
    fullName: '  Nguyễn Văn An  ',
    gender: ' Nam ',
    phone: ' 0912345678 ',
    email: ' an@example.com ',
    address: ' Hà Nội ',
    password: '  matkhau8  ',
    confirmPassword: '  matkhau8  ',
    ngaySinh: ' 2000-01-01 ',
  })

  assert.deepEqual(submission.values, {
    fullName: 'Nguyễn Văn An',
    gender: 'Nam',
    phone: '0912345678',
    email: 'an@example.com',
    address: 'Hà Nội',
    password: '  matkhau8  ',
    confirmPassword: '  matkhau8  ',
    ngaySinh: '2000-01-01',
  })
  assert.deepEqual(submission.payload, {
    fullName: 'Nguyễn Văn An',
    gender: 'Nam',
    phone: '0912345678',
    email: 'an@example.com',
    address: 'Hà Nội',
    password: '  matkhau8  ',
    ngaySinh: '2000-01-01',
  })
  assert.deepEqual(validation.validateFields(validation.authSchemas.registration, submission.values), {})
})

test('registration converts normalized optional blanks to null payload fields', () => {
  const submission = validation.prepareRegistrationSubmission({
    fullName: ' Nguyễn Văn An ',
    gender: 'Nam',
    phone: '0912345678',
    email: '   ',
    address: '   ',
    password: 'matkhau8',
    confirmPassword: 'matkhau8',
    ngaySinh: '   ',
  })

  assert.equal(submission.values.email, '')
  assert.equal(submission.values.address, '')
  assert.equal(submission.payload.email, null)
  assert.equal(submission.payload.address, null)
  assert.equal(submission.payload.ngaySinh, null)
})

test('forgot and reset submissions trim username but preserve raw OTP and passwords', () => {
  assert.equal(typeof validation.prepareForgotPasswordSubmission, 'function')
  assert.equal(typeof validation.preparePasswordResetSubmission, 'function')

  const forgot = validation.prepareForgotPasswordSubmission({ username: '  0912345678  ' })
  assert.deepEqual(forgot, {
    values: { username: '0912345678' },
    payload: { username: '0912345678' },
  })
  assert.deepEqual(validation.validateFields(validation.authSchemas.forgotPassword, forgot.values), {})

  const reset = validation.preparePasswordResetSubmission({
    username: '  0912345678  ',
    otp: ' 123456 ',
    newPassword: '  matkhau8  ',
    confirmPassword: '  matkhau8  ',
  })
  assert.deepEqual(reset.values, {
    username: '0912345678',
    otp: ' 123456 ',
    newPassword: '  matkhau8  ',
    confirmPassword: '  matkhau8  ',
  })
  assert.deepEqual(reset.payload, {
    username: '0912345678',
    otp: ' 123456 ',
    newPassword: '  matkhau8  ',
  })
  assert.deepEqual(validation.validateFields(validation.authSchemas.otp, reset.values), {
    otp: 'Mã OTP phải gồm 6 chữ số',
  })
})

test('forgot-password forms leave submission to Vue validation and accept a generic identifier', () => {
  const componentSource = readFileSync(
    new URL('../views/auth/QuenMatKhauView.vue', import.meta.url),
    'utf8',
  )
  const { descriptor } = parseSfc(componentSource)
  const ast = baseParse(descriptor.template.content)
  const elements = []

  function visit(node) {
    if (node.type === 1) elements.push(node)
    for (const child of node.children ?? []) visit(child)
  }

  function staticAttribute(element, name) {
    return element.props.find((prop) => prop.type === 6 && prop.name === name)
  }

  visit(ast)
  const forms = elements.filter((element) => element.tag === 'form')
  const identifierInput = elements.find((element) =>
    element.tag === 'input' && staticAttribute(element, 'id')?.value?.content === 'recovery-info')

  assert.equal(forms.length, 3)
  assert.ok(forms.every((form) => staticAttribute(form, 'novalidate')))
  assert.equal(staticAttribute(identifierInput, 'type')?.value?.content, 'text')
  assert.match(staticAttribute(identifierInput, 'placeholder')?.value?.content ?? '', /email.*số điện thoại.*tài khoản/i)
})

const validStaff = {
  hoTen: 'Nguyễn Văn An',
  gioiTinh: 'Nam',
  diaChi: 'Hà Nội',
  ngaySinh: '2000-01-01',
  ngayLam: '2020-01-01',
  soDienThoai: '0912345678',
  email: 'an@example.com',
  matKhau: 'matkhau8',
  vaiTro: 'BAC_SI',
  trangThai: '1',
  anhNhanVien: '/images/staff/an.jpg',
}

test('staff schema accepts a valid create payload and keeps update passwords optional', () => {
  assert.deepEqual(validateFields(validation.staffSchemas.create, validStaff), {})
  assert.deepEqual(validateFields(validation.staffSchemas.update, {
    ...validStaff,
    matKhau: '   ',
  }), {})
})

test('staff rules reject unsupported enums, overlong email, invalid image paths, and future dates', () => {
  assert.deepEqual(validateFields(validation.staffSchemas.create, {
    ...validStaff,
    gioiTinh: 'Nữ',
    vaiTro: 'GIAM_DOC',
    trangThai: '2',
    email: `${'a'.repeat(90)}@example.com`,
    anhNhanVien: 'https://example.com/a.jpg',
    ngayLam: '2999-01-01',
  }), {
    gioiTinh: 'Giới tính không hợp lệ',
    ngayLam: 'Ngày vào làm không được ở tương lai',
    email: 'Email tối đa 100 ký tự',
    vaiTro: 'Vai trò nhân viên không hợp lệ',
    trangThai: 'Trạng thái chỉ được nhận giá trị 0 hoặc 1',
    anhNhanVien: 'Ảnh nhân viên phải dùng đường dẫn /images/...',
  })
})

test('new reusable rules enforce declared boundaries', () => {
  assert.equal(validation.rules.oneOf(['Nam', 'Nu', 'Khac'], 'Giới tính không hợp lệ')('Nữ'), 'Giới tính không hợp lệ')
  assert.equal(validation.rules.maxLength(20, 'Số phòng tối đa 20 ký tự')('P'.repeat(21)), 'Số phòng tối đa 20 ký tự')
  assert.equal(validation.rules.pattern(/^A$/, 'Sai')('B'), 'Sai')
  assert.equal(validation.rules.positiveId('ID sai')(Infinity), 'ID sai')
  assert.equal(validation.rules.positiveId('ID sai')(1.5), 'ID sai')
  assert.equal(validation.rules.positiveId('ID sai')('2'), '')
  assert.equal(validation.rules.imagePath('https://example.com/a.jpg'), 'Ảnh nhân viên phải dùng đường dẫn /images/...')
  assert.equal(validation.rules.imagePath('/images/a.jpg'), '')
})

test('futureOrToday uses local date parts and rejects invalid or past dates', () => {
  const today = new Date()
  const todayString = [today.getFullYear(), String(today.getMonth() + 1).padStart(2, '0'), String(today.getDate()).padStart(2, '0')].join('-')
  assert.equal(validation.rules.futureOrToday(todayString), '')
  assert.equal(validation.rules.futureOrToday('2000-01-01'), 'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ')
  assert.equal(validation.rules.futureOrToday('2026-02-30'), 'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ')
})

test('profile and password schemas honor optional profile email and raw password comparisons', () => {
  assert.deepEqual(validateFields(validation.profileSchema, {
    fullName: 'Nguyễn Văn An',
    phone: '0912345678',
    email: '',
    gender: 'Khac',
    ngaySinh: '2000-01-01',
  }), {})
  assert.deepEqual(validateFields(validation.changePasswordSchema, {
    oldPassword: 'x'.repeat(73),
    newPassword: 'matkhau8',
    confirmPassword: 'khacmatkhau',
  }), {
    oldPassword: 'Mật khẩu cũ tối đa 72 ký tự',
    confirmPassword: 'Mật khẩu xác nhận không khớp',
  })
})

test('bio, floor, room, and schedule schemas validate their required boundaries', () => {
  assert.deepEqual(validateFields(validation.bioSchema, { maTaiKhoan: Infinity, noiDung: ' ' }), {
    maTaiKhoan: 'Mã tài khoản bác sĩ phải là số dương',
    noiDung: 'Nội dung Bio không được để trống',
  })
  assert.deepEqual(validateFields(validation.floorSchema, { tenTang: 'T'.repeat(101) }), {
    tenTang: 'Tên tầng tối đa 100 ký tự',
  })
  assert.deepEqual(validateFields(validation.roomSchema, {
    maSoDo: 2,
    soPhong: '',
    tenPhong: 'Phòng khám',
    moTa: '',
  }), {})
  assert.deepEqual(validateFields(validation.scheduleSchema, {
    maBacSi: NaN,
    maPhong: Infinity,
    ngayLam: '2000-01-01',
    caLam: 'TOI',
    trangThai: 'SAI',
  }), {
    maBacSi: 'Mã bác sĩ phải là số dương',
    ngayLam: 'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ',
    caLam: 'Ca làm chỉ gồm SANG, CHIEU hoặc CA_NGAY',
    maPhong: 'Mã phòng phải là số dương',
    trangThai: 'Trạng thái lịch làm việc không hợp lệ',
  })
})

test('department schema validates matrix boundaries', () => {
  assert.deepEqual(validateFields(validation.departmentSchema, {
    tenKhoa: 'Khoa 1',
    giaKham: NaN,
    truongKhoaId: 0,
    bacSiDieuTriIds: [1, 0],
    moTaNgan: 'M'.repeat(301),
    noiDungGioiThieu: '<b>HTML</b>',
    trangThai: 2,
  }), {
    tenKhoa: 'Tên chuyên khoa chỉ được chứa chữ cái và khoảng trắng',
    giaKham: 'Giá khám phải lớn hơn hoặc bằng 0',
    truongKhoaId: 'Mã trưởng khoa phải là số dương',
    bacSiDieuTriIds: 'Mã bác sĩ điều trị phải là số dương',
    moTaNgan: 'Mô tả ngắn không được vượt quá 300 ký tự',
    noiDungGioiThieu: 'Giới thiệu chuyên khoa chứa ký tự không hợp lệ',
    trangThai: 'Trạng thái chỉ được nhận giá trị 0 hoặc 1',
  })
})

test('staff preparer preserves create password bytes but clears blank update password', () => {
  const create = validation.prepareStaffSubmission({ ...validStaff, matKhau: '   ' }, true)
  const update = validation.prepareStaffSubmission({ ...validStaff, matKhau: '   ' }, false)
  assert.equal(create.payload.matKhau, '   ')
  assert.equal(update.payload.matKhau, null)
  assert.deepEqual(update.payload, {
    hoTen: 'Nguyễn Văn An', gioiTinh: 'Nam', diaChi: 'Hà Nội', ngaySinh: '2000-01-01', ngayLam: '2020-01-01',
    soDienThoai: '0912345678', email: 'an@example.com', matKhau: null, vaiTro: 'BAC_SI', trangThai: 1, anhNhanVien: '/images/staff/an.jpg',
  })
})

test('preparers normalize only their contract payload keys without mutating forms', () => {
  const roomForm = { soDo: { id: '3' }, soPhong: ' P-01 ', tenPhong: ' Khám 1 ', moTa: ' ' }
  assert.deepEqual(validation.prepareRoomSubmission(roomForm).payload, {
    maSoDo: 3, soPhong: 'P-01', tenPhong: 'Khám 1', moTa: null,
  })
  assert.deepEqual(roomForm, { soDo: { id: '3' }, soPhong: ' P-01 ', tenPhong: ' Khám 1 ', moTa: ' ' })

  assert.deepEqual(validation.prepareScheduleSubmission({
    maBacSi: '4', maPhong: '7', ngayLam: '2026-08-22', caLam: 'SANG', trangThai: 'CHO_BAT_DAU', ignored: 'x',
  }).payload, {
    maBacSi: 4, maPhong: 7, ngayLam: '2026-08-22', caLam: 'SANG', trangThai: 'CHO_BAT_DAU',
  })
  assert.deepEqual(validation.prepareProfileSubmission({
    fullName: ' Nguyễn Văn An ', phone: ' 0912345678 ', email: ' ', gender: ' Nam ', address: ' Hà Nội ', ngaySinh: ' ', vaiTro: 'BAC_SI',
  }).payload, {
    fullName: 'Nguyễn Văn An', phone: '0912345678', email: null, gender: 'Nam', address: 'Hà Nội', ngaySinh: null,
  })
  assert.deepEqual(validation.prepareBioSubmission({ maTaiKhoan: '4', noiDung: ' Bio ', name: 'An' }).payload, {
    maTaiKhoan: 4, noiDung: 'Bio',
  })
  assert.deepEqual(validation.prepareFloorSubmission({ tenTang: ' Tầng 1 ', id: 1 }).payload, { tenTang: 'Tầng 1' })
})

test('department preparer converts finite price, de-duplicates valid doctors, and excludes the head', () => {
  const form = {
    name: ' Khoa Nội ', price: '150000', headDoctorId: '2', treatingDoctorIds: ['2', '3', 3, 0, 'bad', Infinity],
    description: ' Mô tả ', introduction: ' ', status: 'HOAT_DONG', ignored: true,
  }
  assert.deepEqual(validation.prepareDepartmentSubmission(form).payload, {
    tenKhoa: 'Khoa Nội', giaKham: 150000, truongKhoaId: 2, bacSiDieuTriIds: [3],
    moTaNgan: 'Mô tả', noiDungGioiThieu: null, trangThai: 1,
  })
  assert.deepEqual(form.treatingDoctorIds, ['2', '3', 3, 0, 'bad', Infinity])
})

test('focusFirstInvalid focuses the first mapped error only', () => {
  const focused = []
  const root = { getElementById: id => ({ focus: () => focused.push(id) }) }
  validation.focusFirstInvalid({ email: 'Sai', phone: 'Sai' }, { email: 'staff-email' }, root)
  validation.focusFirstInvalid({ phone: 'Sai' }, {}, root)
  assert.deepEqual(focused, ['staff-email'])
})
