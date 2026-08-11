<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()
const step = ref(1) // 1: Enter Phone/Email, 2: Enter OTP, 3: Reset Password
const info = ref('')
const otp = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)

const loading = ref(false)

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

async function handleSendOTP() {
  hideAlert()
  if (!info.value) {
    showAlert('Vui lòng nhập số điện thoại hoặc email của bạn!', 'error')
    return
  }
  loading.value = true
  try {
    await axios.post('https://datn-hospital-support-production.up.railway.app/api/auth/forgot-password', { username: info.value })
    showAlert(`Mã OTP đã được gửi về tài khoản: ${info.value}.`, 'success')
    step.value = 2
  } catch (err) {
    showAlert(err.response?.data?.message || 'Không tìm thấy tài khoản hoặc lỗi gửi mã OTP!', 'error')
  } finally {
    loading.value = false
  }
}

function handleVerifyOTP() {
  hideAlert()
  if (!otp.value) {
    showAlert('Vui lòng nhập mã OTP!', 'error')
    return
  }
  step.value = 3
}

async function handleResetPassword() {
  hideAlert()
  if (!newPassword.value || !confirmPassword.value) {
    showAlert('Vui lòng điền mật khẩu mới!', 'error')
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    showAlert('Mật khẩu xác nhận không khớp!', 'error')
    return
  }

  try {
    await axios.post('https://datn-hospital-support-production.up.railway.app/api/auth/reset-password', {
      username: info.value,
      otp: otp.value,
      newPassword: newPassword.value
    })
    showAlert('Đặt lại mật khẩu thành công! Bạn có thể đăng nhập bằng mật khẩu mới.', 'success')
    setTimeout(() => {
      router.push('/dang-nhap')
    }, 1500)
  } catch (err) {
    showAlert(err.response?.data?.message || 'Đặt lại mật khẩu thất bại!', 'error')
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

    <div class="max-w-md w-full bg-white rounded-3xl shadow-xl border border-gray-100 p-8 md:p-10 animate-fade-in-up">
      
      <div class="text-center mb-6">
        <div class="w-16 h-16 bg-primary-100 text-primary-700 rounded-full flex items-center justify-center mx-auto mb-4">
          <i class="bi bi-shield-lock text-3xl"></i>
        </div>
        <h2 class="text-3xl font-extrabold text-gray-800">Quên Mật Khẩu?</h2>
        <p class="text-base text-gray-500 mt-2">Chúng tôi sẽ giúp bạn khôi phục lại mật khẩu chỉ với vài bước đơn giản.</p>
      </div>

      <!-- STEP 1: Enter Phone/Email -->
      <form v-if="step === 1" @submit.prevent="handleSendOTP" class="space-y-6">
        <div>
          <label for="recovery-info" class="block text-lg font-semibold text-gray-700 mb-2">
            Nhập số điện thoại hoặc email đăng ký:
          </label>
          <input
            id="recovery-info"
            v-model="info"
            type="text"
            required
            placeholder="VD: 0901234567"
            class="w-full px-5 py-4 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400"
          />
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
        >
          <span v-if="loading" class="animate-spin inline-block w-5 h-5 border-2 border-t-transparent border-white rounded-full"></span>
          {{ loading ? 'Đang gửi mã...' : 'Nhận Mã Xác Thực (OTP)' }}
        </button>
      </form>

      <!-- STEP 2: Enter OTP -->
      <form v-else-if="step === 2" @submit.prevent="handleVerifyOTP" class="space-y-6">
        <div>
          <label for="recovery-otp" class="block text-lg font-semibold text-gray-700 mb-2">
            Nhập mã OTP đã nhận:
          </label>
          <input
            id="recovery-otp"
            v-model="otp"
            type="text"
            required
            placeholder="Nhập 6 chữ số (VD: 123456)"
            class="w-full px-5 py-4 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 tracking-widest"
          />
        </div>

        <button
          type="submit"
          class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg"
        >
          Xác Nhận OTP
        </button>
      </form>

      <!-- STEP 3: Reset Password -->
      <form v-else-if="step === 3" @submit.prevent="handleResetPassword" class="space-y-6">
        <div>
          <label for="forgot-new-password" class="block text-lg font-semibold text-gray-700 mb-2">Mật khẩu mới:</label>
          <div class="relative">
            <input
              id="forgot-new-password"
              v-model="newPassword"
              :type="showPassword ? 'text' : 'password'"
              required
              placeholder="Nhập mật khẩu mới"
              class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400"
            />
            <button
              type="button"
              @click="showPassword = !showPassword"
              class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
            >
              <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
            </button>
          </div>
        </div>

        <div>
          <label for="forgot-confirm-password" class="block text-lg font-semibold text-gray-700 mb-2">Nhập lại mật khẩu mới:</label>
          <div class="relative">
            <input
              id="forgot-confirm-password"
              v-model="confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              required
              placeholder="Xác nhận mật khẩu mới"
              class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400"
            />
            <button
              type="button"
              @click="showConfirmPassword = !showConfirmPassword"
              class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
            >
              <i :class="showConfirmPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
            </button>
          </div>
        </div>

        <button
          type="submit"
          class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg"
        >
          Cập Nhật Mật Khẩu
        </button>
      </form>

      <div class="mt-8 text-center border-t border-gray-100 pt-6">
        <RouterLink to="/dang-nhap" class="text-base font-semibold text-primary-700 hover:underline inline-flex items-center gap-2">
          <i class="bi bi-arrow-left"></i> Quay lại trang Đăng Nhập
        </RouterLink>
      </div>

    </div>
  </div>
</template>
