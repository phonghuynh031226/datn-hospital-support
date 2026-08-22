<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { authSchemas, clearFieldError, validateFields } from '../../utils/validation'

const router = useRouter()
const password = ref('')
const confirmPassword = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const errors = ref({})

const inputIds = {
  password: 'new-password',
  confirmPassword: 'confirm-password',
}

function focusFirstInvalid(fieldErrors) {
  for (const field of Object.keys(fieldErrors)) {
    const input = document.getElementById(inputIds[field])
    if (!input) continue

    requestAnimationFrame(() => input.focus())
    return
  }
}

function clearResetFieldError(field) {
  errors.value = clearFieldError(errors.value, field)
}

// Notification State (In-page alert)
const alertState = ref({
  show: false,
  type: 'error',
  message: ''
})

function showAlert(message, type = 'error') {
  alertState.value = { show: true, type, message }
}

function hideAlert() {
  alertState.value.show = false
}

function handleReset() {
  hideAlert()
  errors.value = validateFields(authSchemas.standalonePasswordReset, {
    password: password.value,
    confirmPassword: confirmPassword.value,
  })
  if (Object.keys(errors.value).length) {
    focusFirstInvalid(errors.value)
    return
  }
  showAlert('Đặt lại mật khẩu thành công! Đang chuyển đến trang đăng nhập...', 'success')
  setTimeout(() => {
    router.push('/dang-nhap')
  }, 1500)
}
</script>

<template>
  <div class="min-h-[calc(100vh-140px)] bg-gradient-to-br from-primary-50 via-white to-primary-100 flex items-center justify-center px-4 py-12">
    <div class="max-w-md w-full bg-white rounded-3xl shadow-xl border border-gray-100 p-8 md:p-10 animate-fade-in-up">
      <div class="text-center mb-6">
        <div class="w-16 h-16 bg-primary-100 text-primary-700 rounded-full flex items-center justify-center mx-auto mb-4">
          <i class="bi bi-key-fill text-3xl"></i>
        </div>
        <h2 class="text-3xl font-extrabold text-gray-800">Đặt Lại Mật Khẩu</h2>
        <p class="text-base text-gray-500 mt-2">Nhập mật khẩu mới bên dưới để thay thế mật khẩu cũ.</p>
      </div>

      <!-- IN-PAGE ALERT NOTIFICATION BANNER -->
      <div 
        v-if="alertState.show" 
        class="p-4 rounded-2xl border flex items-center justify-between gap-3 text-sm font-bold animate-fade-in mb-6 shadow-xs"
        :class="[
          alertState.type === 'error' ? 'bg-red-50 text-red-800 border-red-200/80' :
          alertState.type === 'success' ? 'bg-emerald-50 text-emerald-800 border-emerald-200/80' :
          alertState.type === 'warning' ? 'bg-amber-50 text-amber-800 border-amber-200/80' :
          'bg-blue-50 text-blue-800 border-blue-200/80'
        ]"
      >
        <div class="flex items-center gap-3">
          <i 
            class="bi text-xl flex-shrink-0" 
            :class="[
              alertState.type === 'error' ? 'bi-x-circle-fill text-red-600' :
              alertState.type === 'success' ? 'bi-check-circle-fill text-emerald-600' :
              alertState.type === 'warning' ? 'bi-exclamation-triangle-fill text-amber-600' :
              'bi-info-circle-fill text-blue-600'
            ]"
          ></i>
          <span>{{ alertState.message }}</span>
        </div>
        <button type="button" @click="hideAlert" class="text-slate-400 hover:text-slate-600 p-1">
          <i class="bi bi-x-lg text-xs"></i>
        </button>
      </div>

      <form @submit.prevent="handleReset" novalidate class="space-y-6">
        <div>
          <label for="new-password" class="block text-lg font-semibold text-gray-700 mb-2">Mật khẩu mới:</label>
          <div class="relative">
            <input
              id="new-password"
              v-model="password"
              :type="showPassword ? 'text' : 'password'"
              placeholder="Nhập mật khẩu mới"
              :aria-invalid="Boolean(errors.password)"
              :aria-describedby="errors.password ? 'new-password-error' : undefined"
              :class="errors.password ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
              class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400"
              @input="clearResetFieldError('password')"
            />
            <button
              type="button"
              @click="showPassword = !showPassword"
              class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
            >
              <i :class="showPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
            </button>
          </div>
          <p v-if="errors.password" id="new-password-error" class="mt-1 text-sm text-red-600">
            {{ errors.password }}
          </p>
        </div>

        <div>
          <label for="confirm-password" class="block text-lg font-semibold text-gray-700 mb-2">Nhập lại mật khẩu mới:</label>
          <div class="relative">
            <input
              id="confirm-password"
              v-model="confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              placeholder="Xác nhận lại mật khẩu mới"
              :aria-invalid="Boolean(errors.confirmPassword)"
              :aria-describedby="errors.confirmPassword ? 'confirm-password-error' : undefined"
              :class="errors.confirmPassword ? 'border-red-500 focus:ring-red-200' : 'border-gray-200'"
              class="w-full px-5 py-4 pr-12 text-lg rounded-2xl border focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400"
              @input="clearResetFieldError('confirmPassword')"
            />
            <button
              type="button"
              @click="showConfirmPassword = !showConfirmPassword"
              class="absolute right-4 top-1/2 -translate-y-1/2 text-2xl text-gray-400 hover:text-gray-600"
            >
              <i :class="showConfirmPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
            </button>
          </div>
          <p v-if="errors.confirmPassword" id="confirm-password-error" class="mt-1 text-sm text-red-600">
            {{ errors.confirmPassword }}
          </p>
        </div>

        <button
          type="submit"
          class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg"
        >
          Đặt Lại Mật Khẩu
        </button>
      </form>
    </div>
  </div>
</template>
