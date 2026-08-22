<script setup>

import { notify as alert } from '../../services/notification'
import { ref, watch } from 'vue'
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

const emit = defineEmits(['save-profile'])

const isEditingProfile = ref(false)
const localProfile = ref(JSON.parse(JSON.stringify(props.profileData)))
const profileErrors = ref({})
const profileInputIds = {
  fullName: 'doctor-fullName',
  gender: 'doctor-gender',
  ngaySinh: 'doctor-ngaySinh',
  phone: 'doctor-phone',
  email: 'doctor-email',
  address: 'doctor-address'
}

const showChangePasswordModal = ref(false)
const isChangingPassword = ref(false)
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const passwordErrors = ref({})
const passwordInputIds = {
  oldPassword: 'doctor-oldPassword',
  newPassword: 'doctor-newPassword',
  confirmPassword: 'doctor-confirmPassword'
}

watch(() => props.profileData, (newVal) => {
  localProfile.value = JSON.parse(JSON.stringify(newVal))
}, { deep: true })

function apiGender(value) {
  if (value === 'Nữ') return 'Nu'
  if (value === 'Khác') return 'Khac'
  return value
}

function displayGender(value) {
  if (value === 'Nu') return 'Nữ'
  if (value === 'Khac') return 'Khác'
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
  localProfile.value = JSON.parse(JSON.stringify(props.profileData))
  profileErrors.value = {}
  isEditingProfile.value = false
}

function openChangePassword() {
  passwordErrors.value = {}
  showChangePasswordModal.value = true
}

async function saveProfile() {
  const user = JSON.parse(localStorage.getItem('currentUser') || '{}')
  if (!user.id) {
    alert('Không tìm thấy tài khoản đang đăng nhập!')
    return
  }

  const { values, payload } = prepareProfileSubmission({
    fullName: localProfile.value.name,
    phone: localProfile.value.phone,
    email: localProfile.value.email,
    gender: apiGender(localProfile.value.gender),
    address: localProfile.value.address,
    ngaySinh: localProfile.value.dob
  })
  profileErrors.value = validateFields(profileSchema, values)
  if (Object.keys(profileErrors.value).length) {
    focusFirstInvalid(profileErrors.value, profileInputIds)
    return
  }

  try {
    const response = await axios.put(`/auth/update-profile/${user.id}`, payload)
    const saved = response.data || payload
    localProfile.value = {
      ...localProfile.value,
      name: saved.fullName ?? values.fullName,
      phone: saved.phone ?? values.phone,
      email: saved.email ?? values.email,
      gender: displayGender(saved.gender ?? values.gender),
      address: saved.address ?? values.address,
      dob: saved.ngaySinh ?? values.ngaySinh
    }
    localStorage.setItem('currentUser', JSON.stringify({ ...user, ...saved }))
    profileErrors.value = {}
    isEditingProfile.value = false
    emit('save-profile', localProfile.value)
  } catch (err) {
    const fieldErrors = apiFieldErrors(err)
    if (Object.keys(fieldErrors).length) {
      profileErrors.value = fieldErrors
      focusFirstInvalid(profileErrors.value, profileInputIds)
      return
    }
    alert(err.response?.data?.message || 'Không thể cập nhật hồ sơ!')
  }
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
    alert(err.response?.data?.message || '❌ Lỗi khi đổi mật khẩu!')
  } finally {
    isChangingPassword.value = false
  }
}

function formatDisplayDate(dStr) {
  if (!dStr) return 'Chưa cập nhật'
  const parts = dStr.split('T')[0].split('-')
  if (parts.length === 3) return `${parts[2]}/${parts[1]}/${parts[0]}`
  return dStr
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Thông tin cá nhân</h2>
        <p class="text-sm text-gray-400">Hồ sơ bác sĩ và thông tin nghề nghiệp của bạn.</p>
      </div>
      <div class="flex gap-2">
        <button v-if="!isEditingProfile" @click="startEditingProfile" class="py-2.5 px-5 border border-sky-200 text-sky-700 hover:bg-sky-50 text-sm font-bold rounded-xl transition-all flex items-center gap-2">
          <i class="bi bi-pencil"></i> Chỉnh sửa hồ sơ
        </button>
        <button @click="openChangePassword" class="py-2.5 px-5 bg-orange-500 hover:bg-orange-600 text-white text-sm font-bold rounded-xl shadow transition-all flex items-center gap-2">
          <i class="bi bi-key"></i> Đổi mật khẩu
        </button>
      </div>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Avatar & Summary Card -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm text-center">
        <div v-if="localProfile.avatar" class="w-24 h-24 rounded-full mx-auto shadow-lg overflow-hidden border-2 border-white">
          <img :src="localProfile.avatar" alt="Avatar" class="w-full h-full object-cover" />
        </div>
        <div v-else class="w-24 h-24 rounded-full bg-gradient-to-br from-sky-400 to-blue-600 mx-auto flex items-center justify-center text-white text-3xl font-black shadow-lg">
          {{ localProfile.name.replace(/^(GS\.TS|PGS\.TS|TS\.BS|ThS\.BS|BS)\s*/, '').charAt(0) }}
        </div>
        <h3 class="text-lg font-black text-gray-800 mt-4">{{ localProfile.name }}</h3>
        <span class="text-xs bg-sky-100 text-sky-700 font-bold px-3 py-1 rounded-full">{{ localProfile.role }}</span>
        <div class="mt-4 space-y-2 text-sm text-gray-500">
          <p v-if="localProfile.employeeId"><i class="bi bi-person-vcard text-sky-400 mr-1.5"></i>{{ localProfile.employeeId }}</p>
          <p v-if="localProfile.department"><i class="bi bi-building text-sky-400 mr-1.5"></i>{{ localProfile.department }}</p>
        </div>
        <div v-if="localProfile.bio || isEditingProfile" class="mt-4 p-3 bg-sky-50 rounded-xl border border-sky-100 text-left">
          <span class="text-[10px] uppercase font-bold text-sky-500 block mb-1">Tiểu sử / Bio</span>
          <p v-if="!isEditingProfile" class="text-xs text-gray-600 leading-relaxed">{{ localProfile.bio }}</p>
          <textarea v-else v-model="localProfile.bio" rows="3" class="w-full text-xs px-3 py-2 rounded-lg border border-sky-200 focus:outline-none resize-none"></textarea>
        </div>
      </div>

      <!-- Detail Fields -->
      <div class="lg:col-span-2 bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
        <h3 class="text-base font-bold text-gray-800 mb-5 flex items-center gap-2"><i class="bi bi-person-vcard text-sky-600"></i>Chi tiết hồ sơ</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên</label>
            <input v-if="isEditingProfile" id="doctor-fullName" v-model="localProfile.name" v-bind="inputErrorAttrs(profileErrors, 'fullName')" @input="clearProfileError('fullName')" :class="profileErrors.fullName ? 'border-red-500' : 'border-gray-200'" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-if="isEditingProfile && profileErrors.fullName" id="fullName-error" class="mt-1 text-xs text-red-600">{{ profileErrors.fullName }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.name || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <select v-if="isEditingProfile" id="doctor-gender" v-model="localProfile.gender" v-bind="inputErrorAttrs(profileErrors, 'gender')" @input="clearProfileError('gender')" :class="profileErrors.gender ? 'border-red-500' : 'border-gray-200'" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none">
              <option value="">Chưa cập nhật</option><option>Nam</option><option>Nữ</option><option>Khác</option>
            </select>
            <p v-if="isEditingProfile && profileErrors.gender" id="gender-error" class="mt-1 text-xs text-red-600">{{ profileErrors.gender }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.gender || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày sinh</label>
            <input v-if="isEditingProfile" id="doctor-ngaySinh" v-model="localProfile.dob" v-bind="inputErrorAttrs(profileErrors, 'ngaySinh')" @input="clearProfileError('ngaySinh')" :class="profileErrors.ngaySinh ? 'border-red-500' : 'border-gray-200'" type="date" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-if="isEditingProfile && profileErrors.ngaySinh" id="ngaySinh-error" class="mt-1 text-xs text-red-600">{{ profileErrors.ngaySinh }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(localProfile.dob) }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại</label>
            <input v-if="isEditingProfile" id="doctor-phone" v-model="localProfile.phone" v-bind="inputErrorAttrs(profileErrors, 'phone')" @input="clearProfileError('phone')" :class="profileErrors.phone ? 'border-red-500' : 'border-gray-200'" type="tel" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-if="isEditingProfile && profileErrors.phone" id="phone-error" class="mt-1 text-xs text-red-600">{{ profileErrors.phone }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.phone || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Email</label>
            <input v-if="isEditingProfile" id="doctor-email" v-model="localProfile.email" v-bind="inputErrorAttrs(profileErrors, 'email')" @input="clearProfileError('email')" :class="profileErrors.email ? 'border-red-500' : 'border-gray-200'" type="email" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-if="isEditingProfile && profileErrors.email" id="email-error" class="mt-1 text-xs text-red-600">{{ profileErrors.email }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.email || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày vào làm</label>
            <p class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(localProfile.startDate) }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
            <input v-if="isEditingProfile" id="doctor-address" v-model="localProfile.address" v-bind="inputErrorAttrs(profileErrors, 'address')" @input="clearProfileError('address')" :class="profileErrors.address ? 'border-red-500' : 'border-gray-200'" class="w-full px-4 py-2.5 rounded-xl border text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-if="isEditingProfile && profileErrors.address" id="address-error" class="mt-1 text-xs text-red-600">{{ profileErrors.address }}</p>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.address || 'Chưa cập nhật' }}</p>
          </div>
        </div>
        <div v-if="isEditingProfile" class="flex gap-3 mt-6 pt-4 border-t border-gray-100">
          <button @click="cancelProfileEdit" class="py-2.5 px-5 border border-gray-200 rounded-xl text-sm font-bold text-gray-600 hover:bg-gray-50">Hủy</button>
          <button @click="saveProfile" class="py-2.5 px-5 bg-sky-700 hover:bg-sky-800 text-white text-sm font-bold rounded-xl shadow">Lưu thay đổi</button>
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
          <input id="doctor-oldPassword" type="password" v-model="passwordForm.oldPassword" v-bind="inputErrorAttrs(passwordErrors, 'oldPassword')" @input="clearPasswordError('oldPassword')" :class="passwordErrors.oldPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập mật khẩu hiện tại" />
          <p v-if="passwordErrors.oldPassword" id="oldPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.oldPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu mới</label>
          <input id="doctor-newPassword" type="password" v-model="passwordForm.newPassword" v-bind="inputErrorAttrs(passwordErrors, 'newPassword')" @input="clearPasswordError('newPassword')" :class="passwordErrors.newPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập mật khẩu mới" />
          <p v-if="passwordErrors.newPassword" id="newPassword-error" class="mt-1 text-xs text-red-600">{{ passwordErrors.newPassword }}</p>
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Xác nhận mật khẩu mới</label>
          <input id="doctor-confirmPassword" type="password" v-model="passwordForm.confirmPassword" v-bind="inputErrorAttrs(passwordErrors, 'confirmPassword')" @input="clearPasswordError('confirmPassword')" :class="passwordErrors.confirmPassword ? 'border-red-500' : ''" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập lại mật khẩu mới" />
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
