<script setup>

import { notify as alert } from '../../services/notification'
import { ref, computed, onMounted } from "vue"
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

const currentUser = ref(null)
const backendProfile = ref(null)
const loadingProfile = ref(false)

const showChangePasswordModal = ref(false)
const isEditingProfile = ref(false)
const profileErrors = ref({})
const profileInputIds = {
  fullName: 'warehouse-fullName',
  gender: 'warehouse-gender',
  ngaySinh: 'warehouse-ngaySinh',
  phone: 'warehouse-phone',
  email: 'warehouse-email',
  address: 'warehouse-address'
}

// Password form state
const passwordForm = ref({
  oldPassword: "",
  newPassword: "",
  confirmPassword: ""
})
const loading = ref(false)
const passwordErrors = ref({})
const passwordInputIds = {
  oldPassword: 'warehouse-oldPassword',
  newPassword: 'warehouse-newPassword',
  confirmPassword: 'warehouse-confirmPassword'
}

onMounted(async () => {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    console.log("Thủ kho logged in user info (localStorage):", currentUser.value)
    
    // Fetch detailed profile from backend using Account ID
    if (currentUser.value?.id) {
      await fetchDetailedProfile(currentUser.value.id)
    }
  }
})

async function fetchDetailedProfile(accountId) {
  try {
    loadingProfile.value = true
    const response = await axios.get(`/bac-si/profile/${accountId}`)
    backendProfile.value = response.data
    console.log("Thủ kho logged in user info (Backend):", backendProfile.value)
  } catch (error) {
    console.error("Lỗi lấy thông tin hồ sơ chi tiết từ Backend:", error)
  } finally {
    loadingProfile.value = false
  }
}

/* =========================
   Computed profile data
========================= */
const hoTen = computed({
  get: () => backendProfile.value?.hoTen || currentUser.value?.fullName || currentUser.value?.hoTen || 'Thủ kho',
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), hoTen: val } }
})
const email = computed({
  get: () => backendProfile.value?.email || currentUser.value?.email || '',
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), email: val } }
})
const soDienThoai = computed({
  get: () => backendProfile.value?.soDienThoai || currentUser.value?.phone || currentUser.value?.soDienThoai || '',
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), soDienThoai: val } }
})
const maNhanVien = computed(() => {
  const val = backendProfile.value?.id || backendProfile.value?.maNhanVien || currentUser.value?.staffId || currentUser.value?.maNhanVien || ''
  return String(val).replace(/^(Mã nhân viên\s*|NV-)/i, '') || 'N/A'
})
const gioiTinh = computed({
  get: () => {
    const gender = backendProfile.value?.gioiTinh || currentUser.value?.gender || currentUser.value?.gioiTinh || ''
    if (gender === 'Nu') return 'Nữ'
    if (gender === 'Nam') return 'Nam'
    return gender
  },
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), gioiTinh: val } }
})
const ngaySinh = computed({
  get: () => backendProfile.value?.ngaySinh || currentUser.value?.ngaySinh || null,
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), ngaySinh: val } }
})
const ngayLam = computed({
  get: () => backendProfile.value?.ngayLam || currentUser.value?.ngayLam || currentUser.value?.startDate || null,
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), ngayLam: val } }
})
const diaChi = computed({
  get: () => backendProfile.value?.diaChi || currentUser.value?.address || currentUser.value?.diaChi || '',
  set: (val) => { backendProfile.value = { ...(backendProfile.value || {}), diaChi: val } }
})
const vaiTro = computed(() => {
  const role = backendProfile.value?.vaiTro || currentUser.value?.vaiTro || currentUser.value?.role || 'TH_KHO'
  const map = {
    BENH_NHAN: 'Bệnh nhân',
    DIEU_DUONG: 'Điều dưỡng',
    BAC_SI: 'Bác sĩ',
    DUOC_SI: 'Dược sĩ',
    TH_KHO: 'Thủ kho',
    THU_KHO: 'Thủ kho'
  }
  return map[role.toUpperCase()] || role
})

const avatarUrl = computed(() => {
  const path = backendProfile.value?.anhNhanVien || currentUser.value?.anhNhanVien || currentUser.value?.avatar
  if (!path) return null
  if (path.startsWith('http')) return path
  return `${path}`
})

const defaultAvatar = computed(() => {
  return hoTen.value ? hoTen.value.charAt(0).toUpperCase() : 'K'
})

/* =========================
   Định dạng ngày
========================= */
function formatDate(date) {
  if (!date) return "Chưa cập nhật"
  return new Date(date).toLocaleDateString("vi-VN")
}

function formatDisplayDate(dStr) {
  if (!dStr) return 'Chưa cập nhật'
  const parts = dStr.split('T')[0].split('-')
  if (parts.length === 3) return `${parts[2]}/${parts[1]}/${parts[0]}`
  
  if (dStr.includes('/')) return dStr
  return dStr
}

/* =========================
   Đổi mật khẩu
========================= */
function apiGender(value) {
  if (value === 'Nữ') return 'Nu'
  if (value === 'Khác') return 'Khac'
  return value
}

function clearProfileError(field) {
  profileErrors.value = clearFieldError(profileErrors.value, field)
}

function clearPasswordError(field) {
  passwordErrors.value = clearFieldError(passwordErrors.value, field)
}

function startEditingProfile() {
  profileErrors.value = {}
  isEditingProfile.value = true
}

function cancelProfileEdit() {
  profileErrors.value = {}
  isEditingProfile.value = false
  if (currentUser.value?.id) fetchDetailedProfile(currentUser.value.id)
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

  try {
    loading.value = true
    const userId = currentUser.value?.id
    if (!userId) {
      alert("Không tìm thấy ID người dùng đăng nhập!")
      return
    }

    const response = await axios.post(`/auth/change-password/${userId}`, {
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })

    alert(response.data?.message || '✅ Đổi mật khẩu thành công!')
    showChangePasswordModal.value = false
    
    // Reset form
    passwordForm.value.oldPassword = ""
    passwordForm.value.newPassword = ""
    passwordForm.value.confirmPassword = ""
  } catch (error) {
    console.error("Lỗi đổi mật khẩu:", error)
    const fieldErrors = apiFieldErrors(error)
    if (Object.keys(fieldErrors).length) {
      passwordErrors.value = fieldErrors
      focusFirstInvalid(passwordErrors.value, passwordInputIds)
      return
    }
    alert(error.response?.data?.message || '❌ Lỗi khi đổi mật khẩu!')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Thông tin cá nhân</h2>
        <p class="text-sm text-gray-400 mt-0.5">Hồ sơ thủ kho và thông tin nghề nghiệp của bạn.</p>
      </div>
      <div class="flex gap-2">
        <button @click="openChangePassword" class="py-2.5 px-5 bg-primary-700 hover:bg-primary-800 text-white text-sm font-bold rounded-xl shadow-xs transition-all flex items-center gap-2">
          <i class="bi bi-key"></i> Đổi mật khẩu
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loadingProfile" class="py-12 text-center text-gray-400">
      <div class="animate-spin inline-block w-6 h-6 border-2 border-primary-600 border-t-transparent rounded-full mb-2"></div>
      <p class="text-xs">Đang tải thông tin cá nhân...</p>
    </div>

    <div v-else class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Avatar & Summary Card -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs text-center">
        <div v-if="avatarUrl" class="w-24 h-24 rounded-full mx-auto shadow-md overflow-hidden border-2 border-white">
          <img :src="avatarUrl" alt="Avatar" class="w-full h-full object-cover" />
        </div>
        <div v-else class="w-24 h-24 rounded-full bg-primary-100 text-primary-700 mx-auto flex items-center justify-center text-3xl font-black shadow-xs">
          {{ defaultAvatar }}
        </div>
        <h3 class="text-lg font-black text-gray-800 mt-4">{{ hoTen }}</h3>
        <span class="text-xs bg-primary-50 text-primary-700 font-bold px-3 py-1 rounded-full border border-primary-100">{{ vaiTro }}</span>
        <div class="mt-4 space-y-2 text-sm text-gray-500">
          <p v-if="maNhanVien"><i class="bi bi-person-vcard text-primary-500 mr-1.5"></i>{{ maNhanVien }}</p>
        </div>
      </div>

      <!-- Detail Fields -->
      <div class="lg:col-span-2 bg-white p-6 rounded-3xl border border-gray-100 shadow-xs">
        <h3 class="text-base font-bold text-gray-800 mb-5 flex items-center gap-2"><i class="bi bi-person-vcard text-primary-600"></i>Chi tiết hồ sơ</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ hoTen || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ gioiTinh || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày sinh</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(ngaySinh) }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ soDienThoai || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Email</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ email || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày vào làm</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(ngayLam) }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ diaChi || 'Chưa cập nhật' }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>

  <!-- Change Password Modal -->
  <div v-if="showChangePasswordModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-xs">
    <div class="bg-white rounded-3xl p-6 w-full max-w-md shadow-2xl animate-fade-in-up">
      <h3 class="text-xl font-bold text-gray-800 mb-4 flex items-center gap-2"><i class="bi bi-shield-lock text-orange-500"></i> Đổi mật khẩu</h3>
      
      <div class="space-y-4">
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu cũ</label>
          <input id="warehouse-oldPassword" type="password" v-model="passwordForm.oldPassword" v-bind="inputErrorAttrs(passwordErrors, 'oldPassword')" @input="clearPasswordError('oldPassword')" :class="passwordErrors.oldPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-hidden" placeholder="Nhập mật khẩu hiện tại" />
          <p v-if="passwordErrors.oldPassword" id="oldPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.oldPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu mới</label>
          <input id="warehouse-newPassword" type="password" v-model="passwordForm.newPassword" v-bind="inputErrorAttrs(passwordErrors, 'newPassword')" @input="clearPasswordError('newPassword')" :class="passwordErrors.newPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-hidden" placeholder="Nhập mật khẩu mới" />
          <p v-if="passwordErrors.newPassword" id="newPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.newPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Xác nhận mật khẩu mới</label>
          <input id="warehouse-confirmPassword" type="password" v-model="passwordForm.confirmPassword" v-bind="inputErrorAttrs(passwordErrors, 'confirmPassword')" @input="clearPasswordError('confirmPassword')" :class="passwordErrors.confirmPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-hidden" placeholder="Nhập lại mật khẩu mới" />
          <p v-if="passwordErrors.confirmPassword" id="confirmPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.confirmPassword }}</p>
        </div>
      </div>
      
      <div class="flex justify-end gap-3 mt-6">
        <button @click="showChangePasswordModal = false" :disabled="loading" class="px-5 py-2 rounded-xl border text-gray-600 hover:bg-gray-50 font-semibold">Hủy</button>
        <button @click="handleChangePassword" :disabled="loading" class="px-5 py-2 rounded-xl bg-orange-500 text-white hover:bg-orange-600 font-semibold flex items-center gap-2">
          <i v-if="loading" class="bi bi-arrow-repeat animate-spin"></i>
          Lưu mật khẩu
        </button>
      </div>
    </div>
  </div>
</template>
