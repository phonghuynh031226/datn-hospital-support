const EMAIL_MAX_LENGTH = 255
const PASSWORD_MIN_LENGTH = 8
const PASSWORD_MAX_LENGTH = 72

function isBlank(value) {
  return value === null || value === undefined || (typeof value === 'string' && value.trim() === '')
}

function asTrimmedString(value) {
  return typeof value === 'string' ? value.trim() : String(value ?? '').trim()
}

function asString(value) {
  return typeof value === 'string' ? value : String(value ?? '')
}

function dateParts(value) {
  if (value instanceof Date) {
    if (Number.isNaN(value.getTime())) return null
    return [value.getFullYear(), value.getMonth() + 1, value.getDate()]
  }

  if (typeof value !== 'string') return null
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value.trim())
  if (!match) return null

  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  const date = new Date(year, month - 1, day)
  if (
    date.getFullYear() !== year
    || date.getMonth() !== month - 1
    || date.getDate() !== day
  ) return null

  return [year, month, day]
}

function compareCalendarDates(left, right) {
  for (let index = 0; index < 3; index += 1) {
    if (left[index] !== right[index]) return left[index] - right[index]
  }
  return 0
}

function finiteNumber(value) {
  if (isBlank(value)) return null
  const number = typeof value === 'number' ? value : Number(asTrimmedString(value))
  return Number.isFinite(number) ? number : null
}

export const rules = {
  required(message = 'Trường này không được để trống') {
    return (value) => (isBlank(value) ? message : '')
  },

  fullName(value) {
    if (isBlank(value)) return ''
    const name = asTrimmedString(value)
    if (name.length < 2 || name.length > 100) return 'Họ tên phải từ 2 đến 100 ký tự'
    return /\p{L}/u.test(name) ? '' : 'Họ tên phải chứa chữ cái'
  },

  phone(value) {
    if (isBlank(value)) return ''
    return /^0\d{9}$/.test(asString(value)) ? '' : 'Số điện thoại phải có 10 chữ số'
  },

  emailOptional(value) {
    if (isBlank(value)) return ''
    const email = asTrimmedString(value)
    if (email.length > EMAIL_MAX_LENGTH) return 'Email tối đa 255 ký tự'
    return /^[^@\s]+@[^@\s]+$/.test(email) ? '' : 'Email không đúng định dạng'
  },

  password(value) {
    if (isBlank(value)) return ''
    const password = asString(value)
    return password.length >= PASSWORD_MIN_LENGTH && password.length <= PASSWORD_MAX_LENGTH
      ? ''
      : 'Mật khẩu phải có từ 8 đến 72 ký tự'
  },

  otp: value => /^\d{6}$/.test(String(value ?? ''))
    ? ''
    : 'Mã OTP phải gồm 6 chữ số',

  confirmPassword(value, password) {
    if (isBlank(value) || isBlank(password)) return ''
    return value === password ? '' : 'Mật khẩu xác nhận không khớp'
  },

  pastOrToday(value) {
    if (isBlank(value)) return ''
    const date = dateParts(value)
    if (!date) return 'Ngày sinh không được ở tương lai'
    const today = new Date()
    const todayParts = [today.getFullYear(), today.getMonth() + 1, today.getDate()]
    return compareCalendarDates(date, todayParts) <= 0 ? '' : 'Ngày sinh không được ở tương lai'
  },

  positiveInteger(value) {
    if (isBlank(value)) return ''
    const number = finiteNumber(value)
    return number !== null && Number.isInteger(number) && number > 0
      ? ''
      : 'Giá trị phải là số nguyên dương'
  },

  nonNegativeNumber(value) {
    if (isBlank(value)) return ''
    const number = finiteNumber(value)
    return number !== null && number >= 0 ? '' : 'Giá trị phải là số không âm'
  },

  maxLength(max, message) {
    return value => asString(value).length <= max ? '' : message
  },

  oneOf(allowed, message) {
    return value => isBlank(value) || allowed.includes(asTrimmedString(value)) ? '' : message
  },

  pattern(regexp, message) {
    return value => isBlank(value) || regexp.test(asTrimmedString(value)) ? '' : message
  },

  positiveId(message) {
    return value => {
      const number = finiteNumber(value)
      return number !== null && Number.isInteger(number) && number > 0 ? '' : message
    }
  },

  imagePath(value) {
    return isBlank(value) || /^\/images\/.+/.test(asTrimmedString(value))
      ? ''
      : 'Ảnh nhân viên phải dùng đường dẫn /images/...'
  },

  futureOrToday(value) {
    const date = dateParts(value)
    if (!date) return 'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ'
    const today = new Date()
    const todayParts = [today.getFullYear(), today.getMonth() + 1, today.getDate()]
    return compareCalendarDates(date, todayParts) >= 0
      ? ''
      : 'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ'
  },
}

function maxLength(max, message) {
  return (value) => asString(value).length <= max ? '' : message
}

export const authSchemas = {
  login: {
    username: [
      rules.required('Tài khoản không được để trống'),
      maxLength(255, 'Tài khoản tối đa 255 ký tự'),
    ],
    password: [
      rules.required('Mật khẩu không được để trống'),
      maxLength(72, 'Mật khẩu tối đa 72 ký tự'),
    ],
  },
  registration: {
    fullName: [rules.required('Vui lòng nhập họ và tên'), rules.fullName],
    phone: [rules.required('Vui lòng nhập số điện thoại'), rules.phone],
    email: [rules.emailOptional],
    ngaySinh: [rules.pastOrToday],
    password: [rules.required('Vui lòng nhập mật khẩu'), rules.password],
    confirmPassword: [
      rules.required('Vui lòng xác nhận mật khẩu'),
      (value, values) => rules.confirmPassword(value, values.password),
    ],
  },
  forgotPassword: {
    username: [
      rules.required('Tài khoản không được để trống'),
      maxLength(255, 'Tài khoản tối đa 255 ký tự'),
    ],
  },
  otp: {
    otp: [rules.required('Mã OTP không được để trống'), rules.otp],
  },
  passwordReset: {
    newPassword: [rules.required('Mật khẩu không được để trống'), rules.password],
    confirmPassword: [
      rules.required('Vui lòng xác nhận mật khẩu'),
      (value, values) => rules.confirmPassword(value, values.newPassword),
    ],
  },
  standalonePasswordReset: {
    password: [rules.required('Mật khẩu không được để trống'), rules.password],
    confirmPassword: [
      rules.required('Vui lòng xác nhận mật khẩu'),
      (value, values) => rules.confirmPassword(value, values.password),
    ],
  },
}

const requiredPhone = [rules.required('Số điện thoại không được để trống'), rules.phone]
const requiredEmail100 = [
  rules.required('Email không được để trống'),
  rules.emailOptional,
  rules.maxLength(100, 'Email tối đa 100 ký tự'),
]
const staffBase = {
  hoTen: [rules.required('Họ tên không được để trống'), rules.fullName],
  gioiTinh: [rules.oneOf(['Nam', 'Nu', 'Khac'], 'Giới tính không hợp lệ')],
  ngaySinh: [rules.pastOrToday],
  ngayLam: [value => rules.pastOrToday(value).replace('Ngày sinh', 'Ngày vào làm')],
  soDienThoai: requiredPhone,
  email: requiredEmail100,
  vaiTro: [
    rules.required('Vai trò nhân viên không được để trống'),
    rules.oneOf(['BAC_SI', 'DIEU_DUONG', 'DUOC_SI', 'THU_KHO'], 'Vai trò nhân viên không hợp lệ'),
  ],
  trangThai: [rules.oneOf(['0', '1'], 'Trạng thái chỉ được nhận giá trị 0 hoặc 1')],
  anhNhanVien: [rules.maxLength(200, 'Đường dẫn ảnh tối đa 200 ký tự'), rules.imagePath],
}

export const staffSchemas = {
  create: {
    ...staffBase,
    matKhau: [rules.required('Mật khẩu không được để trống'), rules.password],
  },
  update: { ...staffBase, matKhau: [rules.password] },
}

export const profileSchema = {
  fullName: [rules.required('Họ tên không được để trống'), rules.fullName],
  phone: requiredPhone,
  email: [rules.emailOptional, rules.maxLength(100, 'Email tối đa 100 ký tự')],
  gender: [rules.oneOf(['Nam', 'Nu', 'Khac'], 'Giới tính không hợp lệ')],
  ngaySinh: [rules.pastOrToday],
}

export const changePasswordSchema = {
  oldPassword: [
    rules.required('Mật khẩu cũ không được để trống'),
    rules.maxLength(72, 'Mật khẩu cũ tối đa 72 ký tự'),
  ],
  newPassword: [rules.required('Mật khẩu không được để trống'), rules.password],
  confirmPassword: [
    rules.required('Vui lòng xác nhận mật khẩu'),
    (value, values) => rules.confirmPassword(value, values.newPassword),
  ],
}

export const bioSchema = {
  maTaiKhoan: [
    rules.required('Mã tài khoản bác sĩ không được để trống'),
    rules.positiveId('Mã tài khoản bác sĩ phải là số dương'),
  ],
  noiDung: [rules.required('Nội dung Bio không được để trống')],
}

export const departmentSchema = {
  tenKhoa: [
    rules.required('Tên chuyên khoa không được để trống'),
    rules.maxLength(150, 'Tên chuyên khoa không được vượt quá 150 ký tự'),
    rules.pattern(/^[\p{L}\s]+$/u, 'Tên chuyên khoa chỉ được chứa chữ cái và khoảng trắng'),
  ],
  giaKham: [
    rules.required('Giá khám không được để trống'),
    value => {
      const number = finiteNumber(value)
      return number !== null && number >= 0 ? '' : 'Giá khám phải lớn hơn hoặc bằng 0'
    },
  ],
  truongKhoaId: [
    rules.required('Vui lòng chọn trưởng khoa'),
    rules.positiveId('Mã trưởng khoa phải là số dương'),
  ],
  bacSiDieuTriIds: [value => {
    if (!Array.isArray(value)) return 'Mã bác sĩ điều trị phải là số dương'
    return value.every(item => rules.positiveId('Mã bác sĩ điều trị phải là số dương')(item) === '')
      ? ''
      : 'Mã bác sĩ điều trị phải là số dương'
  }],
  moTaNgan: [
    rules.maxLength(300, 'Mô tả ngắn không được vượt quá 300 ký tự'),
    rules.pattern(/^[\p{L}\p{N}\s.,;:!?()\/-]*$/u, 'Mô tả chuyên khoa chứa ký tự không hợp lệ'),
  ],
  noiDungGioiThieu: [
    rules.pattern(/^[\p{L}\p{N}\s.,;:!?()\/-]*$/u, 'Giới thiệu chuyên khoa chứa ký tự không hợp lệ'),
  ],
  trangThai: [rules.oneOf(['0', '1'], 'Trạng thái chỉ được nhận giá trị 0 hoặc 1')],
}

export const floorSchema = {
  tenTang: [rules.required('Tên tầng không được để trống'), rules.maxLength(100, 'Tên tầng tối đa 100 ký tự')],
}

export const roomSchema = {
  maSoDo: [rules.required('Mã tầng không được để trống'), rules.positiveId('Mã tầng phải là số dương')],
  soPhong: [rules.maxLength(20, 'Số phòng tối đa 20 ký tự')],
  tenPhong: [rules.required('Tên phòng không được để trống'), rules.maxLength(100, 'Tên phòng tối đa 100 ký tự')],
}

export const scheduleSchema = {
  maBacSi: [rules.required('Vui lòng chọn bác sĩ'), rules.positiveId('Mã bác sĩ phải là số dương')],
  ngayLam: [rules.required('Ngày làm không được để trống'), rules.futureOrToday],
  caLam: [
    rules.required('Ca làm không được để trống'),
    rules.oneOf(['SANG', 'CHIEU', 'CA_NGAY'], 'Ca làm chỉ gồm SANG, CHIEU hoặc CA_NGAY'),
  ],
  maPhong: [rules.required('Vui lòng chọn phòng khám'), rules.positiveId('Mã phòng phải là số dương')],
  trangThai: [
    rules.oneOf(['CHO_BAT_DAU', 'DANG_KHAM', 'KET_THUC'], 'Trạng thái lịch làm việc không hợp lệ'),
  ],
}

function trimmedOrNull(value) {
  const normalized = asTrimmedString(value)
  return normalized || null
}

function normalizeId(value) {
  return finiteNumber(value)
}

export function prepareStaffSubmission(form, isCreate) {
  const values = {
    hoTen: asTrimmedString(form?.hoTen),
    gioiTinh: asTrimmedString(form?.gioiTinh),
    diaChi: asTrimmedString(form?.diaChi),
    ngaySinh: asTrimmedString(form?.ngaySinh),
    ngayLam: asTrimmedString(form?.ngayLam),
    soDienThoai: asTrimmedString(form?.soDienThoai),
    email: asTrimmedString(form?.email),
    matKhau: asString(form?.matKhau),
    vaiTro: asTrimmedString(form?.vaiTro),
    trangThai: asTrimmedString(form?.trangThai),
    anhNhanVien: asTrimmedString(form?.anhNhanVien),
  }
  const payload = {
    hoTen: values.hoTen,
    gioiTinh: trimmedOrNull(values.gioiTinh),
    diaChi: trimmedOrNull(values.diaChi),
    ngaySinh: trimmedOrNull(values.ngaySinh),
    ngayLam: trimmedOrNull(values.ngayLam),
    soDienThoai: values.soDienThoai,
    email: values.email,
    matKhau: isCreate ? values.matKhau : (isBlank(values.matKhau) ? null : values.matKhau),
    vaiTro: values.vaiTro,
    trangThai: Number(values.trangThai),
    anhNhanVien: trimmedOrNull(values.anhNhanVien),
  }
  return { values, payload }
}

export function prepareProfileSubmission(form) {
  const values = {
    fullName: asTrimmedString(form?.fullName),
    phone: asTrimmedString(form?.phone),
    email: asTrimmedString(form?.email),
    gender: asTrimmedString(form?.gender),
    address: asTrimmedString(form?.address),
    ngaySinh: asTrimmedString(form?.ngaySinh),
  }
  return {
    values,
    payload: {
      fullName: values.fullName,
      phone: values.phone,
      email: trimmedOrNull(values.email),
      gender: trimmedOrNull(values.gender),
      address: trimmedOrNull(values.address),
      ngaySinh: trimmedOrNull(values.ngaySinh),
    },
  }
}

export function prepareBioSubmission(form) {
  const values = {
    maTaiKhoan: form?.maTaiKhoan,
    noiDung: asTrimmedString(form?.noiDung ?? form?.bio),
  }
  return {
    values,
    payload: { maTaiKhoan: normalizeId(values.maTaiKhoan), noiDung: values.noiDung },
  }
}

export function prepareDepartmentSubmission(form) {
  const status = form?.status === 'TAM_NGUNG'
    ? 0
    : form?.status === 'HOAT_DONG'
      ? 1
      : form?.trangThai
  const headId = normalizeId(form?.headDoctorId ?? form?.truongKhoaId)
  const treatingIds = Array.isArray(form?.treatingDoctorIds ?? form?.bacSiDieuTriIds)
    ? (form.treatingDoctorIds ?? form.bacSiDieuTriIds)
      .map(normalizeId)
      .filter(id => id !== null && Number.isInteger(id) && id > 0 && id !== headId)
      .filter((id, index, ids) => ids.indexOf(id) === index)
    : []
  const values = {
    tenKhoa: asTrimmedString(form?.name ?? form?.tenKhoa),
    giaKham: form?.price ?? form?.giaKham,
    truongKhoaId: form?.headDoctorId ?? form?.truongKhoaId,
    bacSiDieuTriIds: treatingIds,
    moTaNgan: asTrimmedString(form?.description ?? form?.moTaNgan),
    noiDungGioiThieu: asTrimmedString(form?.introduction ?? form?.noiDungGioiThieu),
    trangThai: status,
  }
  return {
    values,
    payload: {
      tenKhoa: values.tenKhoa,
      giaKham: normalizeId(values.giaKham),
      truongKhoaId: headId,
      bacSiDieuTriIds: treatingIds,
      moTaNgan: trimmedOrNull(values.moTaNgan),
      noiDungGioiThieu: trimmedOrNull(values.noiDungGioiThieu),
      trangThai: Number(values.trangThai),
    },
  }
}

export function prepareFloorSubmission(form) {
  const values = { tenTang: asTrimmedString(form?.tenTang) }
  return { values, payload: { tenTang: values.tenTang } }
}

export function prepareRoomSubmission(form) {
  const values = {
    maSoDo: form?.maSoDo ?? form?.soDo?.id,
    soPhong: asTrimmedString(form?.soPhong),
    tenPhong: asTrimmedString(form?.tenPhong),
    moTa: asTrimmedString(form?.moTa),
  }
  return {
    values,
    payload: {
      maSoDo: normalizeId(values.maSoDo),
      soPhong: trimmedOrNull(values.soPhong),
      tenPhong: values.tenPhong,
      moTa: trimmedOrNull(values.moTa),
    },
  }
}

export function prepareScheduleSubmission(form) {
  const values = {
    maBacSi: form?.maBacSi,
    maPhong: form?.maPhong,
    ngayLam: asTrimmedString(form?.ngayLam),
    caLam: asTrimmedString(form?.caLam),
    trangThai: asTrimmedString(form?.trangThai),
  }
  return {
    values,
    payload: {
      maBacSi: normalizeId(values.maBacSi),
      maPhong: normalizeId(values.maPhong),
      ngayLam: values.ngayLam,
      caLam: values.caLam,
      trangThai: values.trangThai,
    },
  }
}

export function prepareLoginSubmission(form) {
  const values = {
    username: asTrimmedString(form?.username),
    password: asString(form?.password),
  }
  return { values, payload: { ...values } }
}

export function prepareRegistrationSubmission(form) {
  const values = {
    fullName: asTrimmedString(form?.fullName),
    gender: asTrimmedString(form?.gender),
    phone: asTrimmedString(form?.phone),
    email: asTrimmedString(form?.email),
    address: asTrimmedString(form?.address),
    password: asString(form?.password),
    confirmPassword: asString(form?.confirmPassword),
    ngaySinh: asTrimmedString(form?.ngaySinh),
  }
  const payload = {
    fullName: values.fullName,
    gender: values.gender,
    phone: values.phone,
    email: values.email || null,
    address: values.address || null,
    password: values.password,
    ngaySinh: values.ngaySinh || null,
  }
  return { values, payload }
}

export function prepareForgotPasswordSubmission(form) {
  const values = { username: asTrimmedString(form?.username) }
  return { values, payload: { ...values } }
}

export function preparePasswordResetSubmission(form) {
  const values = {
    username: asTrimmedString(form?.username),
    otp: asString(form?.otp),
    newPassword: asString(form?.newPassword),
    confirmPassword: asString(form?.confirmPassword),
  }
  const payload = {
    username: values.username,
    otp: values.otp,
    newPassword: values.newPassword,
  }
  return { values, payload }
}

export function validateFields(schema, values) {
  return Object.fromEntries(Object.entries(schema).flatMap(([field, validators]) => {
    for (const validator of validators) {
      const message = validator(values[field], values)
      if (message) return [[field, message]]
    }
    return []
  }))
}

export function apiFieldErrors(error) {
  const fieldErrors = error?.response?.data?.errors
  if (!fieldErrors || typeof fieldErrors !== 'object' || Array.isArray(fieldErrors)) return {}
  return { ...fieldErrors }
}

export function clearFieldError(errors, field) {
  if (!errors || typeof errors !== 'object') return {}
  const nextErrors = { ...errors }
  delete nextErrors[field]
  return nextErrors
}

export function inputErrorAttrs(errors, field) {
  const hasError = Boolean(errors?.[field])
  return {
    'aria-invalid': hasError,
    'aria-describedby': hasError ? `${field}-error` : undefined,
  }
}

export function focusFirstInvalid(errors, inputIds, root = document) {
  const field = Object.keys(errors)[0]
  const id = inputIds[field]
  if (id) root.getElementById(id)?.focus()
}
