<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../../services/api'
import {
  apiFieldErrors,
  authSchemas,
  clearFieldError,
  prepareLoginSubmission,
  prepareRegistrationSubmission,
  validateFields,
} from '../../utils/validation'

const props = defineProps({
  activeTab: {
    type: String,
    default: 'login'
  }
})

const router = useRouter()
const currentTab = ref(props.activeTab)

watch(() => props.activeTab, (newVal) => {
  currentTab.value = newVal
  hideAlert()
})

// Notification State (Floating Toast)
const alertState = ref({
  show: false,
  type: 'error',
  message: ''
})

let alertTimer = null
function showAlert(message, type = 'error') {
  alertState.value = { show: true, type, message }
  if (alertTimer) clearTimeout(alertTimer)
  alertTimer = setTimeout(() => {
    hideAlert()
  }, 4000)
}

function hideAlert() {
  alertState.value.show = false
}

// Form state
const loginForm = ref({
  username: '',
  password: ''
})

const registerForm = ref({
  fullName: '',
  gender: 'Nam',
  phone: '',
  email: '',
  address: '',
  password: '',
  confirmPassword: '',
  ngaySinh: ''
})

const loginErrors = ref({})
const registerErrors = ref({})

const loginInputIds = {
  username: 'login-username',
  password: 'login-password',
}

const registerInputIds = {
  fullName: 'reg-name',
  phone: 'reg-phone',
  email: 'reg-email',
  ngaySinh: 'reg-dob',
  password: 'reg-password',
  confirmPassword: 'reg-confirm-password',
}

function focusFirstInvalid(errors, inputIds) {
  for (const field of Object.keys(errors)) {
    const inputId = inputIds[field]
    const input = inputId && document.getElementById(inputId)
    if (!input) continue

    requestAnimationFrame(() => input.focus())
    return
  }
}

function clearLoginFieldError(field) {
  loginErrors.value = clearFieldError(loginErrors.value, field)
}

function clearRegisterFieldError(field) {
  registerErrors.value = clearFieldError(registerErrors.value, field)
}

function errorMessage(error, fallback) {
  const message = error?.response?.data?.message
  return typeof message === 'string' && message.trim() ? message : fallback
}

// UI state
const showPassword = ref(false)
const showConfirmPassword = ref(false)

function togglePasswordVisibility() {
  showPassword.value = !showPassword.value
}

function toggleConfirmPasswordVisibility() {
  showConfirmPassword.value = !showConfirmPassword.value
}

function switchTab(tab) {
  currentTab.value = tab
  hideAlert()
  router.push(tab === 'login' ? '/dang-nhap' : '/dang-ky')
}

function mapRole(backendRole) {
  const roleMap = {
    'BENH_NHAN': 'patient',
    'DIEU_DUONG': 'nurse',
    'BAC_SI': 'doctor',
    'DUOC_SI': 'pharmacist',
    'THU_KHO': 'warehouse',
    'GIAM_DOC': 'director'
  }
  return roleMap[backendRole] || 'patient'
}

function redirectByRole(role) {
  if (role === 'patient') router.push('/dat-lich')
  else if (role === 'nurse') router.push('/dieu-duong')
  else if (role === 'doctor') router.push('/bac-si-dashboard')
  else if (role === 'pharmacist') router.push('/duoc-si')
  else if (role === 'warehouse') router.push('/kho-thuoc')
  else if (role === 'director') router.push('/giam-doc')
  else router.push('/')
}

async function handleLogin() {
  hideAlert()
  const submission = prepareLoginSubmission(loginForm.value)

  loginErrors.value = validateFields(authSchemas.login, submission.values)
  if (Object.keys(loginErrors.value).length) {
    focusFirstInvalid(loginErrors.value, loginInputIds)
    return
  }

  try {
    const res = await axios.post('/auth/login', submission.payload)
      const user = res.data
      const backendRole = user.role || user.vaiTro

      const mappedUser = {
        id: user.id || user.maTaiKhoan,
        maTaiKhoan: user.maTaiKhoan || user.id,
        fullName: user.fullName || user.hoTen || user.name || '',
        hoTen: user.hoTen || user.fullName || user.name || '',
        gender: user.gender || user.gioiTinh || '',
        gioiTinh: user.gioiTinh || user.gender || '',
        phone: user.phone || user.soDienThoai || '',
        soDienThoai: user.soDienThoai || user.phone || '',
        email: user.email || '',
        address: user.address || user.diaChi || '',
        diaChi: user.diaChi || user.address || '',
        role: mapRole(backendRole),
        vaiTro: backendRole,
        ngaySinh: user.ngaySinh || '',
        ngayLam: user.ngayLam || '',
        avatar: user.anhNhanVien || user.avatar || '',
        anhNhanVien: user.anhNhanVien || user.avatar || ''
      }
      localStorage.setItem('currentUser', JSON.stringify(mappedUser))
      showAlert(`Chào mừng ${mappedUser.fullName} quay trở lại!`, 'success')
      

      setTimeout(() => {
        redirectByRole(mappedUser.role)
      }, 1000)

    } catch (err) {
      const fieldErrors = apiFieldErrors(err)
      loginErrors.value = { ...loginErrors.value, ...fieldErrors }
      if (Object.keys(fieldErrors).length) {
        focusFirstInvalid(loginErrors.value, loginInputIds)
        return
      }
      showAlert(errorMessage(err, 'Tài khoản hoặc mật khẩu không chính xác!'), 'error')
    }
}

async function handleRegister() {
  hideAlert()
  const submission = prepareRegistrationSubmission(registerForm.value)

  registerErrors.value = validateFields(authSchemas.registration, submission.values)
  if (Object.keys(registerErrors.value).length) {
    focusFirstInvalid(registerErrors.value, registerInputIds)
    return
  }

  try {
    await axios.post('/auth/register', submission.payload)
    showAlert('Đăng ký tài khoản thành công! Bạn có thể đăng nhập ngay.', 'success')
    setTimeout(() => {
      switchTab('login')
    }, 1500)
  } catch (err) {
    const fieldErrors = apiFieldErrors(err)
    registerErrors.value = { ...registerErrors.value, ...fieldErrors }
    if (Object.keys(fieldErrors).length) {
      focusFirstInvalid(registerErrors.value, registerInputIds)
      return
    }
    showAlert(errorMessage(err, 'Đăng ký tài khoản thất bại!'), 'error')
  }
}
</script>

<template>
  <div class="min-h-[calc(100vh-140px)] bg-linear-to-br/srgb from-primary-50 via-white to-primary-100 flex items-center justify-center px-4 py-12">
    
    <!-- FLOATING TOAST NOTIFICATION OVERLAY (TOP RIGHT) -->
    <div 
      v-if="alertState.show" 
      class="fixed top-6 right-6 z-50 max-w-md w-auto px-5 py-3.5 rounded-2xl border shadow-2xl flex items-center justify-between gap-3 text-sm font-bold bg-white/95 backdrop-blur-md animate-fade-in transition-all duration-300"
      :class="[
        alertState.type === 'error' ? 'border-red-200 text-red-900 shadow-red-500/10' :
        alertState.type === 'success' ? 'border-emerald-200 text-emerald-900 shadow-emerald-500/10' :
        alertState.type === 'warning' ? 'border-amber-200 text-amber-900 shadow-amber-500/10' :
        'border-blue-200 text-blue-900 shadow-blue-500/10'
      ]"
    >
      <div class="flex items-center gap-3">
        <div 
          class="w-8 h-8 rounded-xl flex items-center justify-center text-base shrink-0"
          :class="[
            alertState.type === 'error' ? 'bg-red-100 text-red-600' :
            alertState.type === 'success' ? 'bg-emerald-100 text-emerald-600' :
            alertState.type === 'warning' ? 'bg-amber-100 text-amber-600' :
            'bg-blue-100 text-blue-600'
          ]"
        >
          <i 
            class="bi" 
            :class="[
              alertState.type === 'error' ? 'bi-x-circle-fill' :
              alertState.type === 'success' ? 'bi-check-circle-fill' :
              alertState.type === 'warning' ? 'bi-exclamation-triangle-fill' :
              'bi-info-circle-fill'
            ]"
          ></i>
        </div>
        <p class="text-xs md:text-sm/5 font-bold leading-tight">{{ alertState.message }}</p>
      </div>
      <button type="button" @click="hideAlert" class="text-slate-400 hover:text-slate-600 p-1 shrink-0 ml-2">
        <i class="bi bi-x-lg text-xs"></i>
      </button>
    </div>

    <div class="max-w-2xl w-full bg-white rounded-2xl sm:rounded-3xl shadow-xl border border-gray-100 overflow-hidden animate-fade-in-up">
      <!-- Tabs header -->
      <div class="flex border-b border-gray-100 bg-gray-50/50">
        <button
          @click="switchTab('login')"
          class="flex-1 py-3.5 sm:py-5 text-base sm:text-xl font-bold text-center border-b-2 sm:border-b-4 transition-all duration-300 flex items-center justify-center gap-2"
          :class="currentTab === 'login'
            ? 'border-primary-700 text-primary-700 bg-white'
            : 'border-transparent text-gray-400 hover:text-gray-600'"
        >
          <i class="bi bi-box-arrow-in-right"></i> Đăng Nhập
        </button>
        <button
          @click="switchTab('register')"
          class="flex-1 py-3.5 sm:py-5 text-base sm:text-xl font-bold text-center border-b-2 sm:border-b-4 transition-all duration-300 flex items-center justify-center gap-2"
          :class="currentTab === 'register'
            ? 'border-primary-700 text-primary-700 bg-white'
            : 'border-transparent text-gray-400 hover:text-gray-600'"
        >
          <i class="bi bi-person-plus-fill"></i> Đăng Ký
        </button>
      </div>

      <div class="p-4 sm:p-8 md:p-10">

        <!-- ==================== TAB 1: LOGIN FORM ==================== -->
        <div v-if="currentTab === 'login'" class="space-y-6">
          
          <form @submit.prevent="handleLogin" novalidate class="space-y-6">
            
            <div>
              <label for="login-username" class="block text-lg font-semibold text-gray-700 mb-2">Email / SĐT:</label>
              <input
                id="login-username"
                v-model="loginForm.username"
                type="text"
                placeholder="Nhập Email hoặc SĐT..."
                :aria-invalid="Boolean(loginErrors.username)"
                :aria-describedby="loginErrors.username ? 'login-username-error' : undefined"
                :class="loginErrors.username ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                class="w-full px-5 py-4 text-lg rounded-2xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                @input="clearLoginFieldError('username')"
              />
              <p v-if="loginErrors.username" id="login-username-error" class="mt-1 text-sm text-red-600">
                {{ loginErrors.username }}
              </p>
            </div>

            <div>
              <div class="flex justify-between items-center mb-2">
                <label for="login-password" class="block text-lg font-semibold text-gray-700">Mật khẩu:</label>
                <RouterLink to="/quen-mat-khau" class="text-sm font-semibold text-primary-700 hover:underline">
                  Quên mật khẩu?
                </RouterLink>
              </div>
              <div class="relative">
                <input
                  id="login-password"
                  v-model="loginForm.password"
                  :type="showPassword ? 'text' : 'password'"
                  placeholder="Nhập mật khẩu..."
                  :aria-invalid="Boolean(loginErrors.password)"
                  :aria-describedby="loginErrors.password ? 'login-password-error' : undefined"
                  :class="loginErrors.password ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                  class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                  @input="clearLoginFieldError('password')"
                />
                <button
                  type="button"
                  @click="togglePasswordVisibility"
                  class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
                >
                  <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                </button>
              </div>
              <p v-if="loginErrors.password" id="login-password-error" class="mt-1 text-sm text-red-600">
                {{ loginErrors.password }}
              </p>
            </div>

            <button
              type="submit"
              class="w-full btn-primary text-xl! rounded-2xl! shadow-lg flex items-center justify-center gap-2 mt-4"
            >
              <i class="bi bi-box-arrow-in-right"></i> Đăng Nhập Hệ Thống
            </button>
          </form>

        </div>

        <!-- ==================== TAB 2: REGISTER FORM ==================== -->
        <div v-else-if="currentTab === 'register'" class="space-y-5">
          <form @submit.prevent="handleRegister" novalidate class="space-y-4">
            
            <div>
              <label for="reg-name" class="block text-sm font-bold text-slate-700 mb-1">
                Họ và tên bệnh nhân <span class="text-red-500">*</span>
              </label>
              <input
                id="reg-name"
                v-model="registerForm.fullName"
                type="text"
                placeholder="VD: Nguyễn Văn A"
                :aria-invalid="Boolean(registerErrors.fullName)"
                :aria-describedby="registerErrors.fullName ? 'reg-name-error' : undefined"
                :class="registerErrors.fullName ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                class="w-full px-4 py-3 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                @input="clearRegisterFieldError('fullName')"
              />
              <p v-if="registerErrors.fullName" id="reg-name-error" class="mt-1 text-sm text-red-600">
                {{ registerErrors.fullName }}
              </p>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <span class="block text-sm font-bold text-slate-700 mb-1">Giới tính <span class="text-red-500">*</span></span>
                <div class="flex gap-2">
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2.5 border rounded-xl cursor-pointer text-sm font-semibold transition-all"
                         :class="registerForm.gender === 'Nam' ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold' : 'border-gray-200 text-gray-600'">
                    <input type="radio" value="Nam" v-model="registerForm.gender" class="sr-only" />
                    <i class="bi bi-gender-male"></i> Nam
                  </label>
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2.5 border rounded-xl cursor-pointer text-sm font-semibold transition-all"
                         :class="registerForm.gender === 'Nữ' ? 'bg-pink-50 border-pink-500 text-pink-700 font-bold' : 'border-gray-200 text-gray-600'">
                    <input type="radio" value="Nữ" v-model="registerForm.gender" class="sr-only" />
                    <i class="bi bi-gender-female"></i> Nữ
                  </label>
                </div>
              </div>

              <div>
                <label for="reg-phone" class="block text-sm font-bold text-slate-700 mb-1">
                  Số điện thoại <span class="text-red-500">*</span>
                </label>
                <input
                  id="reg-phone"
                  v-model="registerForm.phone"
                  type="tel"
                  placeholder="VD: 0901234567"
                  :aria-invalid="Boolean(registerErrors.phone)"
                  :aria-describedby="registerErrors.phone ? 'reg-phone-error' : undefined"
                  :class="registerErrors.phone ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                  class="w-full px-4 py-3 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                  @input="clearRegisterFieldError('phone')"
                />
                <p v-if="registerErrors.phone" id="reg-phone-error" class="mt-1 text-sm text-red-600">
                  {{ registerErrors.phone }}
                </p>
              </div>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="reg-email" class="block text-sm font-bold text-slate-700 mb-1">Địa chỉ Email</label>
                <input
                  id="reg-email"
                  v-model="registerForm.email"
                  type="email"
                  placeholder="email@example.com"
                  :aria-invalid="Boolean(registerErrors.email)"
                  :aria-describedby="registerErrors.email ? 'reg-email-error' : undefined"
                  :class="registerErrors.email ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                  class="w-full px-4 py-3 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                  @input="clearRegisterFieldError('email')"
                />
                <p v-if="registerErrors.email" id="reg-email-error" class="mt-1 text-sm text-red-600">
                  {{ registerErrors.email }}
                </p>
              </div>

              <div>
                <label for="reg-dob" class="block text-sm font-bold text-slate-700 mb-1">Ngày sinh</label>
                <input
                  id="reg-dob"
                  v-model="registerForm.ngaySinh"
                  type="date"
                  :aria-invalid="Boolean(registerErrors.ngaySinh)"
                  :aria-describedby="registerErrors.ngaySinh ? 'reg-dob-error' : undefined"
                  :class="registerErrors.ngaySinh ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                  class="w-full px-4 py-3 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50 text-slate-700"
                  @input="clearRegisterFieldError('ngaySinh')"
                />
                <p v-if="registerErrors.ngaySinh" id="reg-dob-error" class="mt-1 text-sm text-red-600">
                  {{ registerErrors.ngaySinh }}
                </p>
              </div>
            </div>

            <div>
              <label for="reg-address" class="block text-sm font-bold text-slate-700 mb-1">Địa chỉ thường trú</label>
              <input
                id="reg-address"
                v-model="registerForm.address"
                type="text"
                placeholder="Nhập địa chỉ nhà..."
                class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
              />
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="reg-password" class="block text-sm font-bold text-slate-700 mb-1">Mật khẩu <span class="text-red-500">*</span></label>
                <div class="relative">
                  <input
                    id="reg-password"
                    v-model="registerForm.password"
                    :type="showPassword ? 'text' : 'password'"
                    placeholder="Nhập mật khẩu..."
                    :aria-invalid="Boolean(registerErrors.password)"
                    :aria-describedby="registerErrors.password ? 'reg-password-error' : undefined"
                    :class="registerErrors.password ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                    class="w-full px-4 py-3 pr-10 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                    @input="clearRegisterFieldError('password')"
                  />
                  <button
                    type="button"
                    @click="togglePasswordVisibility"
                    class="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                  </button>
                </div>
                <p v-if="registerErrors.password" id="reg-password-error" class="mt-1 text-sm text-red-600">
                  {{ registerErrors.password }}
                </p>
              </div>

              <div>
                <label for="reg-confirm-password" class="block text-sm font-bold text-slate-700 mb-1">Xác nhận mật khẩu <span class="text-red-500">*</span></label>
                <div class="relative">
                  <input
                    id="reg-confirm-password"
                    v-model="registerForm.confirmPassword"
                    :type="showConfirmPassword ? 'text' : 'password'"
                    placeholder="Xác nhận mật khẩu..."
                    :aria-invalid="Boolean(registerErrors.confirmPassword)"
                    :aria-describedby="registerErrors.confirmPassword ? 'reg-confirm-password-error' : undefined"
                    :class="registerErrors.confirmPassword ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
                    class="w-full px-4 py-3 pr-10 text-base rounded-xl border focus:outline-hidden focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                    @input="clearRegisterFieldError('confirmPassword')"
                  />
                  <button
                    type="button"
                    @click="toggleConfirmPasswordVisibility"
                    class="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    <i :class="showConfirmPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                  </button>
                </div>
                <p v-if="registerErrors.confirmPassword" id="reg-confirm-password-error" class="mt-1 text-sm text-red-600">
                  {{ registerErrors.confirmPassword }}
                </p>
              </div>
            </div>

            <button
              type="submit"
              class="w-full btn-primary py-4! text-lg! rounded-xl! shadow-md mt-4 flex items-center justify-center gap-2"
            >
              <i class="bi bi-person-check-fill"></i> Đăng Ký Tài Khoản Mới
            </button>
          </form>
        </div>

      </div>
    </div>
  </div>
</template>
