<script setup>
import { computed, onMounted, ref } from 'vue'
import axios from '../../services/api'

const API_PROFILE =
  '/bac-si/giam-doc/thong-tin-ca-nhan'

const API_UPLOAD =
  '/cai-dat/upload'

const BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080'
const imageVersion = ref(Date.now())

const today = new Date().toLocaleDateString('en-CA')

const emit = defineEmits(['profile-updated'])

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const directorAccountId = ref(null)
const originalData = ref(null)
const selectedFile = ref(null)
const previewUrl = ref('')

const form = ref({
  hoTen: '',
  gioiTinh: '',
  diaChi: '',
  ngaySinh: '',
  ngayLam: '',
  soDienThoai: '',
  email: '',
  anhNhanVien: '',
  matKhau: ''
})

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null


function normalizeStoredImagePath(value) {
  if (!value || typeof value !== 'string') {
    return ''
  }

  const imageValue = value.trim()

  if (imageValue.startsWith('/images/')) {
    return imageValue
  }


  if (
    imageValue.startsWith('http://') ||
    imageValue.startsWith('https://')
  ) {
    try {
      const url = new URL(imageValue)

      if (url.pathname.startsWith('/images/')) {
        return url.pathname
      }
    } catch {
      return imageValue
    }
  }

  if (imageValue.startsWith('images/')) {
    return `/${imageValue}`
  }

  return imageValue
}

function resolveImageUrl(imagePath) {
  if (!imagePath) {
    return ''
  }

  if (
    imagePath.startsWith('blob:') ||
    imagePath.startsWith('data:') ||
    imagePath.startsWith('http://') ||
    imagePath.startsWith('https://')
  ) {
    return imagePath
  }

  const normalizedPath = imagePath.startsWith('/')
    ? imagePath
    : `/${imagePath}`

  return `${BACKEND_URL}${normalizedPath}?v=${imageVersion.value}`
}

const displayedImage = computed(() => {
  if (previewUrl.value) {
    return previewUrl.value
  }

  return resolveImageUrl(form.value.anhNhanVien)
})

function showToast(message, type = 'success') {
  toast.value = {
    show: true,
    message,
    type
  }

  if (toastTimer) {
    clearTimeout(toastTimer)
  }

  toastTimer = setTimeout(() => {
    toast.value.show = false
  }, 3000)
}

function getCurrentUser() {
  try {
    return JSON.parse(
      localStorage.getItem('currentUser') || 'null'
    )
  } catch {
    return null
  }
}

function assignForm(data) {
  form.value = {
    hoTen: data.hoTen || '',
    gioiTinh: data.gioiTinh || '',
    diaChi: data.diaChi || '',
    ngaySinh: data.ngaySinh || '',
    ngayLam: data.ngayLam || '',
    soDienThoai: data.soDienThoai || '',
    email: data.email || '',
    anhNhanVien: normalizeStoredImagePath(data.anhNhanVien || ''),
    matKhau: ''
  }

  originalData.value = JSON.parse(
    JSON.stringify(form.value)
  )

  previewUrl.value = ''
  selectedFile.value = null
}

async function loadProfile() {
  const currentUser = getCurrentUser()

  if (!currentUser?.id) {
    showToast(
      'Không tìm thấy tài khoản giám đốc đang đăng nhập',
      'error'
    )
    return
  }

  directorAccountId.value = currentUser.id
  loading.value = true

  try {
    const response = await axios.get(
      `${API_PROFILE}/${currentUser.id}`
    )

    assignForm(response.data)
    emit('profile-updated', response.data)
  } catch (error) {
    showToast(
      error.response?.data?.message ||
        'Không thể tải thông tin cá nhân',
      'error'
    )
  } finally {
    loading.value = false
  }
}

function handleImageSelected(event) {
  const file = event.target.files?.[0]

  if (!file) {
    return
  }

  if (!file.type.startsWith('image/')) {
    showToast('Vui lòng chọn đúng file ảnh', 'error')
    event.target.value = ''
    return
  }

  const maxSize = 5 * 1024 * 1024

  if (file.size > maxSize) {
    showToast('Ảnh không được vượt quá 5MB', 'error')
    event.target.value = ''
    return
  }

  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
  }

  selectedFile.value = file
  previewUrl.value = URL.createObjectURL(file)
}

async function uploadSelectedImage() {
  if (!selectedFile.value) {
    return normalizeStoredImagePath(form.value.anhNhanVien) || null
  }

  uploading.value = true

  try {
    const formData = new FormData()
    formData.append('file', selectedFile.value)
    formData.append('type', 'staff')

    const response = await axios.post(
      API_UPLOAD,
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      }
    )

    const imageUrl =
      response.data?.url ||
      response.data?.path ||
      response.data?.filePath ||
      response.data?.duongDan ||
      response.data?.data?.url ||
      response.data?.data?.path

    if (!imageUrl) {
      console.error(
        'Dữ liệu backend trả về khi upload ảnh:',
        response.data
      )

      throw new Error(
        'Backend không trả về đường dẫn ảnh hợp lệ'
      )
    }

    const imagePath = normalizeStoredImagePath(imageUrl)

    if (!imagePath.startsWith('/images/')) {
      throw new Error('Đường dẫn ảnh backend trả về không hợp lệ')
    }

    form.value.anhNhanVien = imagePath
    imageVersion.value = Date.now()

    return imagePath
  } finally {
    uploading.value = false
  }
}

function validate() {
  const hoTen = form.value.hoTen?.trim() || ''
  const soDienThoai = form.value.soDienThoai?.trim() || ''
  const email = form.value.email?.trim() || ''
  const diaChi = form.value.diaChi?.trim() || ''

  if (!hoTen) {
    showToast('Họ tên không được để trống', 'error')
    return false
  }
  if (!/^[\p{L}\s]+$/u.test(hoTen)) {
    showToast('Họ tên chỉ được chứa chữ cái và khoảng trắng', 'error')
    return false
  }

  if (form.value.ngaySinh && form.value.ngaySinh > today) {
    showToast('Ngày sinh không được lớn hơn ngày hiện tại', 'error')
    return false
  }
  if (form.value.ngayLam && form.value.ngayLam > today) {
    showToast('Ngày làm không được lớn hơn ngày hiện tại', 'error')
    return false
  }

  if (!soDienThoai) {
    showToast('Số điện thoại không được để trống', 'error')
    return false
  }
  if (!/^0\d{9}$/.test(soDienThoai)) {
    showToast('Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0', 'error')
    return false
  }

  if (!email) {
    showToast('Email không được để trống', 'error')
    return false
  }
  const emailRegex = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/
  if (!emailRegex.test(email)) {
    showToast('Email không đúng định dạng', 'error')
    return false
  }

  if (diaChi && !/^[\p{L}\p{N}\s]+$/u.test(diaChi)) {
    showToast('Địa chỉ không được chứa ký tự đặc biệt', 'error')
    return false
  }

  if (form.value.matKhau && form.value.matKhau.length < 6) {
    showToast('Mật khẩu mới phải có ít nhất 6 ký tự', 'error')
    return false
  }

  return true
}

async function saveProfile() {
  if (!validate() || saving.value) {
    return
  }

  saving.value = true

  try {
    const imageUrl = await uploadSelectedImage()

    const payload = {
      hoTen: form.value.hoTen.trim(),
      gioiTinh: form.value.gioiTinh || null,
      diaChi: form.value.diaChi?.trim() || null,
      ngaySinh: form.value.ngaySinh || null,
      ngayLam: form.value.ngayLam || null,

      soDienThoai: form.value.soDienThoai.trim(),
      email: form.value.email.trim(),

      anhNhanVien: normalizeStoredImagePath(imageUrl) || null,
      vaiTro: 'GIAM_DOC',
      trangThai: 1,
      matKhau: form.value.matKhau || null
    }

    const response = await axios.put(
      `${API_PROFILE}/${directorAccountId.value}`,
      payload
    )

    assignForm(response.data)
    imageVersion.value = Date.now()

    const currentUser = getCurrentUser() || {}

    const updatedCurrentUser = {
      ...currentUser,
      id:
        response.data.maTaiKhoan ||
        directorAccountId.value,
      fullName: response.data.hoTen,
      name: response.data.hoTen,
      gender: response.data.gioiTinh,
      phone: response.data.soDienThoai,
      email: response.data.email,
      address: response.data.diaChi,
      ngaySinh: response.data.ngaySinh,
      avatar: response.data.anhNhanVien,
      anhNhanVien: response.data.anhNhanVien,
      role: 'director'
    }

    localStorage.setItem(
      'currentUser',
      JSON.stringify(updatedCurrentUser)
    )

    emit('profile-updated', response.data)

    window.dispatchEvent(
      new CustomEvent('director-profile-updated', {
        detail: response.data
      })
    )

    showToast(
      'Cập nhật thông tin cá nhân thành công'
    )
  } catch (error) {
    console.error(
      'Lỗi cập nhật thông tin giám đốc:',
      error
    )

    showToast(
      error.response?.data?.message ||
        error.message ||
        'Không thể cập nhật thông tin cá nhân',
      'error'
    )
  } finally {
    saving.value = false
    uploading.value = false
  }
}

function handleImageError(event) {
  console.error(
    'Không tải được ảnh:',
    event.target?.src
  )

  showToast(
    'Đã lưu đường dẫn ảnh nhưng trình duyệt không tải được ảnh từ backend',
    'error'
  )
}

function removeSelectedImage() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
  }

  previewUrl.value = ''
  selectedFile.value = null
  form.value.anhNhanVien = ''
}

function resetForm() {
  if (!originalData.value) {
    return
  }

  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
  }

  form.value = JSON.parse(
    JSON.stringify(originalData.value)
  )

  previewUrl.value = ''
  selectedFile.value = null
}

onMounted(loadProfile)
</script>

<template>
  <section class="space-y-6">
    <div
      v-if="toast.show"
      class="fixed top-5 right-5 z-9999 px-5 py-4 rounded-xl text-white font-semibold shadow-xl"
      :class="
        toast.type === 'success'
          ? 'bg-emerald-600'
          : 'bg-red-600'
      "
    >
      {{ toast.message }}
    </div>

    <div>
      <h1 class="text-2xl font-bold text-gray-900">
        Thông tin cá nhân giám đốc
      </h1>

      <p class="text-sm text-gray-500 mt-1">
        Email và số điện thoại được lấy từ tài khoản
        giám đốc đang đăng nhập.
      </p>
    </div>

    <div
      v-if="loading"
      class="bg-white rounded-2xl border p-10 text-center text-gray-500"
    >
      <i
        class="bi bi-arrow-repeat animate-spin text-3xl"
      ></i>

      <p class="mt-3">Đang tải thông tin...</p>
    </div>

    <form
      v-else
      @submit.prevent="saveProfile"
      class="bg-white rounded-2xl border border-gray-100 shadow-xs overflow-hidden"
    >
      <div
        class="p-6 border-b bg-linear-to-r/srgb from-primary-50 to-white flex flex-col md:flex-row md:items-center gap-5"
      >
        <div
          class="w-28 h-28 rounded-2xl bg-primary-100 overflow-hidden flex items-center justify-center border-4 border-white shadow-sm"
        >
          <img
            v-if="displayedImage"
            :src="displayedImage"
            class="w-full h-full object-cover"
            alt="Ảnh giám đốc"
            @error="handleImageError"
          />

          <i
            v-else
            class="bi bi-person-circle text-6xl text-primary-600"
          ></i>
        </div>

        <div class="flex-1">
          <h2
            class="text-xl font-bold text-gray-900"
          >
            {{ form.hoTen || 'Giám đốc' }}
          </h2>

          <p class="text-primary-700 font-semibold">
            GIÁM ĐỐC
          </p>

          <p class="text-sm text-gray-500">
            {{ form.email }}
          </p>

          <div class="flex flex-wrap gap-2 mt-4">
            <label
              class="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-primary-700 text-white font-semibold cursor-pointer hover:bg-primary-800 transition-colors"
            >
              <i class="bi bi-image"></i>
              Chọn ảnh từ máy

              <input
                type="file"
                accept="image/*"
                class="hidden"
                @change="handleImageSelected"
              />
            </label>

            <button
              v-if="displayedImage"
              type="button"
              @click="removeSelectedImage"
              class="px-4 py-2 rounded-xl border border-red-200 text-red-600 font-semibold hover:bg-red-50 transition-colors"
            >
              <i class="bi bi-trash mr-2"></i>
              Xóa ảnh
            </button>
          </div>

          <p class="text-xs text-gray-500 mt-2">
            Chấp nhận JPG, PNG, WEBP; tối đa 5MB.
            Ảnh xem trước sẽ hiện ngay sau khi chọn.
          </p>
        </div>
      </div>

      <div
        class="p-6 grid grid-cols-1 md:grid-cols-2 gap-5"
      >
        <div>
          <label class="block text-sm font-semibold mb-2">
            Họ và tên
            <span class="text-red-500">*</span>
          </label>

          <input
            v-model="form.hoTen"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>

        <div>
          <label class="block text-sm font-semibold mb-2">
            Giới tính
          </label>

          <select
            v-model="form.gioiTinh"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          >
            <option value="">Chọn giới tính</option>
            <option value="Nam">Nam</option>
            <option value="Nữ">Nữ</option>
            <option value="Khác">Khác</option>
          </select>
        </div>

        <div>
          <label class="block text-sm font-semibold mb-2">
            Ngày sinh
          </label>

          <input
            v-model="form.ngaySinh"
            type="date"
            :max="today"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>

        <div>
          <label class="block text-sm font-semibold mb-2">
            Ngày làm
          </label>

          <input
            v-model="form.ngayLam"
            type="date"
            :max="today"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>

        <div>
          <label class="block text-sm font-semibold mb-2">
            Số điện thoại trong tài khoản
            <span class="text-red-500">*</span>
          </label>

          <input
            v-model="form.soDienThoai"
            type="text"
            inputmode="numeric"
            maxlength="10"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>

        <div>
          <label class="block text-sm font-semibold mb-2">
            Email trong tài khoản
            <span class="text-red-500">*</span>
          </label>

          <input
            v-model="form.email"
            type="email"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>

        <div class="md:col-span-2">
          <label class="block text-sm font-semibold mb-2">
            Địa chỉ
          </label>

          <textarea
            v-model="form.diaChi"
            rows="3"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          ></textarea>
        </div>

        <div class="md:col-span-2">
          <label class="block text-sm font-semibold mb-2">
            Mật khẩu mới
          </label>

          <input
            v-model="form.matKhau"
            type="password"
            placeholder="Để trống nếu không đổi mật khẩu"
            class="w-full px-4 py-3 border rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
          />
        </div>
      </div>

      <div
        class="px-6 py-4 border-t flex justify-end gap-3"
      >
        <button
          type="button"
          @click="resetForm"
          :disabled="saving || uploading"
          class="px-5 py-3 rounded-xl border font-semibold disabled:opacity-50 hover:bg-gray-50 transition-colors"
        >
          Khôi phục
        </button>

        <button
          type="submit"
          :disabled="saving || uploading"
          class="px-6 py-3 rounded-xl bg-primary-700 hover:bg-primary-800 text-white font-bold disabled:opacity-60 transition-colors"
        >
          <i
            class="bi mr-2"
            :class="
              saving || uploading
                ? 'bi-arrow-repeat animate-spin'
                : 'bi-check-circle'
            "
          ></i>

          {{
            uploading
              ? 'Đang tải ảnh...'
              : saving
                ? 'Đang lưu...'
                : 'Lưu thay đổi'
          }}
        </button>
      </div>
    </form>
  </section>
</template>
