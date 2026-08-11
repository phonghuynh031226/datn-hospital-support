<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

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
  password: '',
  phone: '',
  otp: '',
  usePhone: false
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

// UI state
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const otpSent = ref(false)
const otpCountdown = ref(0)
let timer = null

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

function sendOTP() {
  if (!loginForm.value.phone) {
    showAlert('Vui lòng nhập số điện thoại để nhận mã OTP!', 'warning')
    return
  }
  otpSent.value = true
  showAlert('Hệ thống đã gửi mã OTP (mặc định: 123456) về số điện thoại của bạn.', 'info')
  otpCountdown.value = 60
  timer = setInterval(() => {
    if (otpCountdown.value > 0) {
      otpCountdown.value--
    } else {
      clearInterval(timer)
    }
  }, 1000)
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
  
  // Bypass cho Giám đốc
  if (!loginForm.value.usePhone && loginForm.value.username === 'giamdoc@gmail.com' && loginForm.value.password === '123456') {
    const fakeDirector = {
      id: 999,
      fullName: 'Giám Đốc Hệ Thống',
      gender: 'Nam',
      phone: '0900000000',
      email: 'giamdoc@gmail.com',
      address: 'Bệnh Viện Đa Khoa',
      role: 'director',
      ngaySinh: '1980-01-01'
    }
    localStorage.setItem('currentUser', JSON.stringify(fakeDirector))
    showAlert(`Chào mừng ${fakeDirector.fullName} quay trở lại! (Chế độ Bypass)`, 'success')
    setTimeout(() => {
      router.push('/giam-doc')
    }, 1000)
    return
  }


  if (loginForm.value.usePhone) {
    if (!loginForm.value.phone || !loginForm.value.otp) {
      showAlert('Vui lòng điền đầy đủ số điện thoại và mã OTP!', 'error')
      return
    }
    if (loginForm.value.otp !== '123456') {
      showAlert('Mã OTP không đúng! (Mã mặc định là: 123456)', 'error')
      return
    }
    
    try {
      const res = await axios.post('https://datn-hospital-support-production.up.railway.app/api/auth/login', {
        username: loginForm.value.phone,
        password: '123456'
      })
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
      showAlert('Đăng nhập thành công bằng số điện thoại!', 'success')
      setTimeout(() => {
        router.push('/')
      }, 1000)

    } catch (err) {
      showAlert(err.response?.data?.message || 'Không tìm thấy tài khoản tương ứng với số điện thoại này!', 'error')
    }
  } else {
    if (!loginForm.value.username || !loginForm.value.password) {
      showAlert('Vui lòng nhập tài khoản và mật khẩu!', 'error')
      return
    }
    
    try {
      const res = await axios.post('https://datn-hospital-support-production.up.railway.app/api/auth/login', {
        username: loginForm.value.username,
        password: loginForm.value.password
      })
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
      showAlert(err.response?.data?.message || 'Tài khoản hoặc mật khẩu không chính xác!', 'error')
    }
  }
}

async function handleRegister() {
  hideAlert()
  const f = registerForm.value
  if (!f.fullName || !f.phone || !f.password || !f.confirmPassword) {
    showAlert('Vui lòng nhập đầy đủ các trường bắt buộc (*)!', 'error')
    return
  }
  if (f.password !== f.confirmPassword) {
    showAlert('Mật khẩu xác nhận không khớp!', 'error')
    return
  }
  
  try {
    await axios.post('https://datn-hospital-support-production.up.railway.app/api/auth/register', {
      fullName: f.fullName,
      gender: f.gender,
      phone: f.phone,
      email: f.email || null,
      address: f.address || null,
      password: f.password,
      ngaySinh: f.ngaySinh || null
    })
    showAlert('Đăng ký tài khoản thành công! Bạn có thể đăng nhập ngay.', 'success')
    setTimeout(() => {
      switchTab('login')
    }, 1500)
  } catch (err) {
    showAlert(err.response?.data?.message || 'Đăng ký tài khoản thất bại!', 'error')
  }
}
</script>

<template>
  <div class="min-h-[calc(100vh-140px)] bg-gradient-to-br from-primary-50 via-white to-primary-100 flex items-center justify-center px-4 py-12">
    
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
          class="w-8 h-8 rounded-xl flex items-center justify-center text-base flex-shrink-0"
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
        <p class="text-xs md:text-sm font-bold leading-tight">{{ alertState.message }}</p>
      </div>
      <button type="button" @click="hideAlert" class="text-slate-400 hover:text-slate-600 p-1 flex-shrink-0 ml-2">
        <i class="bi bi-x-lg text-xs"></i>
      </button>
    </div>

    <div class="max-w-2xl w-full bg-white rounded-3xl shadow-xl border border-gray-100 overflow-hidden animate-fade-in-up">
      <!-- Tabs header -->
      <div class="flex border-b border-gray-100 bg-gray-50/50">
        <button
          @click="switchTab('login')"
          class="flex-1 py-5 text-xl font-bold text-center border-b-4 transition-all duration-300 flex items-center justify-center gap-2"
          :class="currentTab === 'login'
            ? 'border-primary-700 text-primary-700 bg-white'
            : 'border-transparent text-gray-400 hover:text-gray-600'"
        >
          <i class="bi bi-box-arrow-in-right"></i> Đăng Nhập
        </button>
        <button
          @click="switchTab('register')"
          class="flex-1 py-5 text-xl font-bold text-center border-b-4 transition-all duration-300 flex items-center justify-center gap-2"
          :class="currentTab === 'register'
            ? 'border-primary-700 text-primary-700 bg-white'
            : 'border-transparent text-gray-400 hover:text-gray-600'"
        >
          <i class="bi bi-person-plus-fill"></i> Đăng Ký
        </button>
      </div>

      <div class="p-8 md:p-10">

        <!-- ==================== TAB 1: LOGIN FORM ==================== -->
        <div v-if="currentTab === 'login'" class="space-y-6">
          
          <!-- Mode Toggle: Password vs Phone OTP -->
          <div class="flex bg-gray-100 p-1.5 rounded-2xl mb-6">
            <button
              @click="loginForm.usePhone = false; hideAlert()"
              class="flex-1 py-2.5 rounded-xl text-base font-bold transition-all flex items-center justify-center gap-2"
              :class="!loginForm.usePhone ? 'bg-white text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-700'"
            >
              <i class="bi bi-key-fill"></i> Mật Khẩu
            </button>
            <button
              @click="loginForm.usePhone = true; hideAlert()"
              class="flex-1 py-2.5 rounded-xl text-base font-bold transition-all flex items-center justify-center gap-2"
              :class="loginForm.usePhone ? 'bg-white text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-700'"
            >
              <i class="bi bi-phone-fill"></i> Số Điện Thoại (OTP)
            </button>
          </div>

          <form @submit.prevent="handleLogin" class="space-y-6">
            
            <!-- Standard Login (Username/Email/Phone + Password) -->
            <template v-if="!loginForm.usePhone">
              <div>
                <label for="login-username" class="block text-lg font-semibold text-gray-700 mb-2">Tên đăng nhập / Email / SĐT:</label>
                <input
                  id="login-username"
                  v-model="loginForm.username"
                  type="text"
                  required
                  placeholder="Nhập tên đăng nhập hoặc SĐT..."
                  class="w-full px-5 py-4 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                />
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
                    required
                    placeholder="Nhập mật khẩu..."
                    class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                  />
                  <button
                    type="button"
                    @click="togglePasswordVisibility"
                    class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
                  >
                    <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                  </button>
                </div>
              </div>
            </template>

            <!-- OTP Login (Phone + OTP Code) -->
            <template v-else>
              <div>
                <label for="login-phone-otp" class="block text-lg font-semibold text-gray-700 mb-2">Số điện thoại đăng ký:</label>
                <div class="flex gap-3">
                  <input
                    id="login-phone-otp"
                    v-model="loginForm.phone"
                    type="tel"
                    required
                    placeholder="VD: 0901234567"
                    class="flex-1 px-5 py-4 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                  />
                  <button
                    type="button"
                    @click="sendOTP"
                    :disabled="otpCountdown > 0"
                    class="px-5 py-4 bg-primary-50 text-primary-700 hover:bg-primary-100 font-bold rounded-2xl border border-primary-200 transition-all text-base disabled:opacity-50 flex items-center gap-1.5"
                  >
                    <i class="bi bi-send-fill"></i>
                    {{ otpCountdown > 0 ? `${otpCountdown}s` : (otpSent ? 'Gửi lại' : 'Gửi OTP') }}
                  </button>
                </div>
              </div>

              <div>
                <label for="login-otp-code" class="block text-lg font-semibold text-gray-700 mb-2">Mã xác thực OTP:</label>
                <input
                  id="login-otp-code"
                  v-model="loginForm.otp"
                  type="text"
                  placeholder="Nhập mã 6 chữ số (Mặc định: 123456)"
                  class="w-full px-5 py-4 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 tracking-widest bg-gray-50/50"
                />
              </div>
            </template>

            <button
              type="submit"
              class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg flex items-center justify-center gap-2 mt-4"
            >
              <i class="bi bi-box-arrow-in-right"></i> Đăng Nhập Hệ Thống
            </button>
          </form>

        </div>

        <!-- ==================== TAB 2: REGISTER FORM ==================== -->
        <div v-else-if="currentTab === 'register'" class="space-y-5">
          <form @submit.prevent="handleRegister" class="space-y-4">
            
            <div>
              <label for="reg-name" class="block text-sm font-bold text-slate-700 mb-1">
                Họ và tên bệnh nhân <span class="text-red-500">*</span>
              </label>
              <input
                id="reg-name"
                v-model="registerForm.fullName"
                type="text"
                required
                placeholder="VD: Nguyễn Văn A"
                class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
              />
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
                  required
                  placeholder="VD: 0901234567"
                  class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                />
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
                  class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                />
              </div>

              <div>
                <label for="reg-dob" class="block text-sm font-bold text-slate-700 mb-1">Ngày sinh</label>
                <input
                  id="reg-dob"
                  v-model="registerForm.ngaySinh"
                  type="date"
                  class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50 text-slate-700"
                />
              </div>
            </div>

            <div>
              <label for="reg-address" class="block text-sm font-bold text-slate-700 mb-1">Địa chỉ thường trú</label>
              <input
                id="reg-address"
                v-model="registerForm.address"
                type="text"
                placeholder="Nhập địa chỉ nhà..."
                class="w-full px-4 py-3 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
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
                    required
                    placeholder="Nhập mật khẩu..."
                    class="w-full px-4 py-3 pr-10 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                  />
                  <button
                    type="button"
                    @click="togglePasswordVisibility"
                    class="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                  </button>
                </div>
              </div>

              <div>
                <label for="reg-confirm-password" class="block text-sm font-bold text-slate-700 mb-1">Xác nhận mật khẩu <span class="text-red-500">*</span></label>
                <div class="relative">
                  <input
                    id="reg-confirm-password"
                    v-model="registerForm.confirmPassword"
                    :type="showConfirmPassword ? 'text' : 'password'"
                    required
                    placeholder="Xác nhận mật khẩu..."
                    class="w-full px-4 py-3 pr-10 text-base rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 bg-gray-50/50"
                  />
                  <button
                    type="button"
                    @click="toggleConfirmPasswordVisibility"
                    class="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    <i :class="showConfirmPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                  </button>
                </div>
              </div>
            </div>

            <button
              type="submit"
              class="w-full btn-primary !py-4 !text-lg !rounded-xl shadow-md mt-4 flex items-center justify-center gap-2"
            >
              <i class="bi bi-person-check-fill"></i> Đăng Ký Tài Khoản Mới
            </button>
          </form>
        </div>

      </div>
    </div>
  </div>
</template>
