<script setup>

import { notify as alert } from '../../services/notification'
import { ref, watch, computed } from 'vue'
import axios from '../../services/api'
import {
  apiFieldErrors,
  changePasswordSchema,
  clearFieldError,
  focusFirstInvalid,
  inputErrorAttrs,
  prepareProfileSubmission,
  profileSchema,
  validateFields
} from '../../utils/validation'

const props = defineProps({
  profileData: {
    type: Object,
    required: true
  }
})

const isEditingProfile = ref(false)
const localProfile = ref(JSON.parse(JSON.stringify(props.profileData)))
const profileErrors = ref({})
const profileInputIds = {
  fullName: 'nurse-fullName',
  gender: 'nurse-gender',
  ngaySinh: 'nurse-ngaySinh',
  phone: 'nurse-phone',
  email: 'nurse-email',
  address: 'nurse-address'
}

watch(() => props.profileData, (newVal) => {
  localProfile.value = JSON.parse(JSON.stringify(newVal))
}, { deep: true })

const avatarUrl = computed(() => {
  const path = localProfile.value.avatar
  if (!path) return null
  if (path.startsWith('http') || path.startsWith('data:')) return path
  return `${path}`
})

const defaultAvatar = computed(() => {
  return localProfile.value.name ? localProfile.value.name.charAt(0).toUpperCase() : 'ĐD'
})

function formatRole(role) {
  if (!role) return 'Điều dưỡng'
  const r = String(role).toLowerCase()
  if (r === 'nurse' || r === 'dieu_duong' || r === 'dieuduong') return 'Điều dưỡng'
  if (r === 'doctor' || r === 'bac_si' || r === 'bacsi') return 'Bác sĩ'
  if (r === 'pharmacist' || r === 'duoc_si' || r === 'duocsi') return 'Dược sĩ'
  if (r === 'warehouse' || r === 'pharmacist_stock' || r === 'thu_kho' || r === 'kho_thuoc' || r === 'khothuoc') return 'Thủ kho dược'
  if (r === 'director' || r === 'giam_doc' || r === 'giamdoc' || r === 'admin') return 'Giám đốc'
  return 'Điều dưỡng'
}

// Đổi mật khẩu
const showChangePasswordModal = ref(false)
const isChangingPassword = ref(false)
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const passwordErrors = ref({})
const passwordInputIds = {
  oldPassword: 'nurse-oldPassword',
  newPassword: 'nurse-newPassword',
  confirmPassword: 'nurse-confirmPassword'
}

function clearPasswordError(field) {
  passwordErrors.value = clearFieldError(passwordErrors.value, field)
}

function openChangePassword() {
  passwordErrors.value = {}
  showChangePasswordModal.value = true
}

async function handleChangePassword() {
  passwordErrors.value = validateFields(changePasswordSchema, passwordForm.value)
  if (Object.keys(passwordErrors.value).length) {
    focusFirstInvalid(passwordErrors.value, passwordInputIds)
    return
  }
  
  const userJson = localStorage.getItem('currentUser')
  if (!userJson) return
  const user = JSON.parse(userJson)

  try {
    isChangingPassword.value = true
    await axios.post(`/auth/change-password/${user.id}`, {
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })
    alert('✅ Đổi mật khẩu thành công!')
    showChangePasswordModal.value = false
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  } catch (err) {
    const fieldErrors = apiFieldErrors(err)
    if (Object.keys(fieldErrors).length) {
      passwordErrors.value = fieldErrors
      focusFirstInvalid(passwordErrors.value, passwordInputIds)
      return
    }
    const errMsg = err.response?.data?.message || 'Mật khẩu cũ không chính xác hoặc đã xảy ra lỗi!'
    alert(errMsg)
  } finally {
    isChangingPassword.value = false
  }
}

function formatDisplayDate(dStr) {
  if (!dStr) return 'Chưa cập nhật'
  const parts = dStr.split('T')[0].split('-')
  if (parts.length === 3) return `${parts[2]}/${parts[1]}/${parts[0]}`
  if (dStr.includes('/')) return dStr
  return dStr
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Thông tin cá nhân</h2>
        <p class="text-sm text-gray-400">Hồ sơ điều dưỡng và thông tin nghề nghiệp của bạn.</p>
      </div>
      <div class="flex gap-2">
        <button @click="openChangePassword" class="py-2.5 px-5 bg-orange-500 hover:bg-orange-600 text-white text-sm font-bold rounded-xl shadow transition-all flex items-center gap-2">
          <i class="bi bi-key"></i> Đổi mật khẩu
        </button>
      </div>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Avatar & Summary Card -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm text-center">
        <div v-if="avatarUrl" class="w-24 h-24 rounded-full mx-auto shadow-lg overflow-hidden border-2 border-white">
          <img :src="avatarUrl" alt="Avatar" class="w-full h-full object-cover" />
        </div>
        <div v-else class="w-24 h-24 rounded-full bg-gradient-to-br from-indigo-400 to-indigo-600 mx-auto flex items-center justify-center text-white text-3xl font-black shadow-lg">
          {{ defaultAvatar }}
        </div>
        <h3 class="text-lg font-black text-gray-800 mt-4">{{ localProfile.name }}</h3>
        <span class="text-xs bg-indigo-100 text-indigo-700 font-bold px-3 py-1 rounded-full mt-2 inline-block">{{ formatRole(localProfile.role) }}</span>
        <div class="mt-4 space-y-2 text-sm text-gray-500">
          <p v-if="localProfile.employeeId && localProfile.employeeId !== 'N/A'"><i class="bi bi-person-vcard text-indigo-400 mr-1.5"></i>{{ String(localProfile.employeeId).replace(/^(Mã nhân viên\s*|NV-)/i, '') }}</p>
        </div>
      </div>

      <!-- Detail Fields -->
      <div class="lg:col-span-2 bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
        <h3 class="text-base font-bold text-gray-800 mb-5 flex items-center gap-2"><i class="bi bi-person-vcard text-indigo-600"></i>Chi tiết hồ sơ</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.name || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.gender || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày sinh</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(localProfile.dob) }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.phone || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Email</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.email || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày vào làm</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(localProfile.startDate) }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.address || 'Chưa cập nhật' }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>

  <!-- Change Password Modal -->
  <div v-if="showChangePasswordModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm">
    <div class="bg-white rounded-3xl p-6 w-full max-w-md shadow-2xl animate-fade-in-up">
      <h3 class="text-xl font-bold text-gray-800 mb-4 flex items-center gap-2"><i class="bi bi-shield-lock text-orange-500"></i> Đổi mật khẩu</h3>
      
      <div class="space-y-4">
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu cũ</label>
          <input id="nurse-oldPassword" type="password" v-model="changePasswordForm.oldPassword" v-bind="inputErrorAttrs(passwordErrors, 'oldPassword')" @input="clearPasswordError('oldPassword')" :class="passwordErrors.oldPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-indigo-200 focus:outline-none" placeholder="Nhập mật khẩu hiện tại" />
          <p v-if="passwordErrors.oldPassword" id="oldPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.oldPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu mới</label>
          <input id="nurse-newPassword" type="password" v-model="changePasswordForm.newPassword" v-bind="inputErrorAttrs(passwordErrors, 'newPassword')" @input="clearPasswordError('newPassword')" :class="passwordErrors.newPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-indigo-200 focus:outline-none" placeholder="Nhập mật khẩu mới" />
          <p v-if="passwordErrors.newPassword" id="newPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.newPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Xác nhận mật khẩu mới</label>
          <input id="nurse-confirmPassword" type="password" v-model="changePasswordForm.confirmPassword" v-bind="inputErrorAttrs(passwordErrors, 'confirmPassword')" @input="clearPasswordError('confirmPassword')" :class="passwordErrors.confirmPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-indigo-200 focus:outline-none" placeholder="Nhập lại mật khẩu mới" />
          <p v-if="passwordErrors.confirmPassword" id="confirmPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.confirmPassword }}</p>
        </div>
      </div>
      
      <div class="flex justify-end gap-3 mt-6">
        <button @click="showChangePasswordModal = false" :disabled="isChangingPassword" class="px-5 py-2 rounded-xl border text-gray-600 hover:bg-gray-50 font-semibold">Hủy</button>
        <button @click="handleChangePassword" :disabled="isChangingPassword" class="px-5 py-2 rounded-xl bg-orange-500 text-white hover:bg-orange-600 font-semibold flex items-center gap-2">
          <i v-if="isChangingPassword" class="bi bi-arrow-repeat animate-spin"></i>
          Lưu mật khẩu
        </button>
      </div>
    </div>
  </div>
</template>
