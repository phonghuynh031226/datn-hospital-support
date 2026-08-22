<script setup>

import { notify as alert, confirmDialog as confirm } from '../../services/notification'
import { computed, ref } from 'vue'
import axios from '../../services/api'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['reload-staff'])

const API_URL =
  '/bac-si/giam-doc/nhan-vien'

const API_UPLOAD_URL =
  '/cai-dat/upload'

const BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080'

const today = new Date().toISOString().split('T')[0]

const showModal = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const isSaving = ref(false)
const isUploadingImage = ref(false)
const searchText = ref('')

const emptyForm = () => ({
  hoTen: '',
  gioiTinh: 'Nam',
  diaChi: '',
  ngaySinh: '',
  ngayLam: '',
  soDienThoai: '',
  email: '',
  matKhau: '',
  vaiTro: 'BAC_SI',
  trangThai: 1,
  anhNhanVien: ''
})

const form = ref(emptyForm())

const filteredStaff = computed(() => {
  const keyword = searchText.value
    .trim()
    .toLowerCase()

  if (!keyword) {
    return props.staff
  }

  return props.staff.filter(item => {
    return (
      String(item.name || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.phone || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.email || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.role || '')
        .toLowerCase()
        .includes(keyword)
    )
  })
})

function roleToCode(role) {
  if (role === 'Bác sĩ' || role === 'Bác sĩ chuyên khoa') {
    return 'BAC_SI'
  }

  if (role === 'Điều dưỡng' || role === 'Điều dưỡng hành chính') {
    return 'DIEU_DUONG'
  }

  if (role === 'Dược sĩ' || role === 'Dược sĩ cấp phát') {
    return 'DUOC_SI'
  }

  if (role === 'Thủ kho' || role === 'Thủ kho dược phẩm') {
    return 'THU_KHO'
  }

  return role || 'BAC_SI'
}

function formatGender(gender) {
  if (!gender) return 'Chưa cập nhật'
  const g = String(gender).trim().toLowerCase()
  if (g === 'nu' || g === 'nữ') return 'Nữ'
  if (g === 'khac' || g === 'khác') return 'Khác'
  if (g === 'nam') return 'Nam'
  return gender
}

function normalizeGenderForForm(gender) {
  if (!gender) return 'Nam'
  const g = String(gender).trim().toLowerCase()
  if (g === 'nu' || g === 'nữ') return 'Nu'
  if (g === 'khac' || g === 'khác') return 'Khac'
  return 'Nam'
}

function openAddModal() {
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
  showModal.value = true
}

function openEditModal(employee) {
  isEditing.value = true
  editingId.value = employee.id

  form.value = {
    hoTen: employee.name || '',
    gioiTinh: normalizeGenderForForm(employee.gender),
    diaChi: employee.address || '',
    ngaySinh: employee.ngaySinh || '',
    ngayLam: employee.ngayLam || '',
    soDienThoai: employee.phone || '',
    email: employee.email || '',
    matKhau: '',
    vaiTro: roleToCode(employee.role),
    trangThai:
      employee.status === 'Đang trực' ? 1 : 0,
    anhNhanVien: normalizeStoredImagePath(
      employee.anhNhanVien ||
      employee.image ||
      employee.avatar ||
      ''
    )
  }

  showModal.value = true
}

function closeModal() {
  showModal.value = false
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
}


function normalizeStoredImagePath(value) {
  if (!value || typeof value !== 'string') {
    return ''
  }

  const imageValue = value.trim()

  if (imageValue.startsWith('/images/')) {
    return imageValue
  }

  if (imageValue.startsWith('images/')) {
    return `/${imageValue}`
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

  return imageValue
}

function resolveEmployeeImageUrl(value) {
  const imagePath = normalizeStoredImagePath(value)

  if (!imagePath) {
    return ''
  }

  if (imagePath.startsWith('/images/')) {
    return `${BACKEND_URL}${imagePath}`
  }

  return imagePath
}

function validateForm() {
  const hoTen = form.value.hoTen?.trim() || ''
  const soDienThoai =
    form.value.soDienThoai?.replace(/\s+/g, '') || ''
  const email = form.value.email?.trim() || ''
  const diaChi = form.value.diaChi?.trim() || ''

  if (!hoTen) {
    alert('Vui lòng nhập họ tên nhân viên')
    return false
  }

  if (!/^[\p{L}\s]+$/u.test(hoTen)) {
    alert('Họ tên nhân viên chỉ được chứa chữ cái và khoảng trắng')
    return false
  }

  if (!soDienThoai) {
    alert('Vui lòng nhập số điện thoại')
    return false
  }

  if (!/^0\d{9}$/.test(soDienThoai)) {
    alert('Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0')
    return false
  }

  if (!email) {
    alert('Vui lòng nhập email')
    return false
  }

  const emailRegex =
    /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/

  if (!emailRegex.test(email)) {
    alert('Email không đúng định dạng')
    return false
  }

  if (form.value.ngaySinh && form.value.ngaySinh > today) {
    alert('Ngày sinh nhân viên không được lớn hơn ngày hiện tại')
    return false
  }

  if (form.value.ngayLam && form.value.ngayLam > today) {
    alert('Ngày vào làm không được lớn hơn ngày hiện tại')
    return false
  }

  if (diaChi && !/^[\p{L}\p{N}\s]+$/u.test(diaChi)) {
    alert('Địa chỉ nhân viên không được chứa ký tự đặc biệt')
    return false
  }

  const imagePath = normalizeStoredImagePath(
    form.value.anhNhanVien
  )

  if (
    imagePath &&
    !imagePath.startsWith('/images/')
  ) {
    alert('Ảnh nhân viên phải được lưu bằng đường dẫn /images/..., không dùng đường dẫn HTTP')
    return false
  }

  if (
    !isEditing.value &&
    form.value.matKhau.length < 6
  ) {
    alert('Mật khẩu phải có ít nhất 6 ký tự')
    return false
  }

  if (
    isEditing.value &&
    form.value.matKhau &&
    form.value.matKhau.length < 6
  ) {
    alert('Mật khẩu mới phải có ít nhất 6 ký tự')
    return false
  }

  return true
}

async function handleEmployeeImage(event) {
  const file = event.target.files?.[0]

  if (!file) {
    return
  }

  if (!file.type.startsWith('image/')) {
    alert('Vui lòng chọn đúng định dạng hình ảnh')
    event.target.value = ''
    return
  }

  const maxSize = 5 * 1024 * 1024

  if (file.size > maxSize) {
    alert('Dung lượng ảnh không được vượt quá 5MB')
    event.target.value = ''
    return
  }

  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', 'staff')

  isUploadingImage.value = true

  try {
    const response = await axios.post(
      API_UPLOAD_URL,
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      }
    )

    if (!response.data?.url) {
      throw new Error('Server không trả về đường dẫn ảnh')
    }

    const imagePath = normalizeStoredImagePath(response.data.url)

    if (!imagePath.startsWith('/images/')) {
      throw new Error('Server trả về đường dẫn ảnh không hợp lệ')
    }

    form.value.anhNhanVien = imagePath
    alert('Tải ảnh nhân viên thành công')
  } catch (error) {
    console.error('Lỗi tải ảnh nhân viên:', error)

    alert(
      error.response?.data?.error ||
      'Không thể tải ảnh nhân viên lên server'
    )
  } finally {
    isUploadingImage.value = false
    event.target.value = ''
  }
}

function removeEmployeeImage() {
  form.value.anhNhanVien = ''
}

function getEmployeeImage(employee) {
  const image =
    employee.anhNhanVien ||
    employee.image ||
    employee.avatar

  return resolveEmployeeImageUrl(image)
}

function formatDate(value) {
  if (!value) {
    return 'Chưa cập nhật'
  }

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return value
  }

  return date.toLocaleDateString('vi-VN')
}

async function saveEmployee() {
  if (!validateForm()) {
    return
  }

  isSaving.value = true

  const payload = {
    hoTen: form.value.hoTen.trim(),
    gioiTinh: form.value.gioiTinh,
    diaChi: form.value.diaChi.trim(),
    ngaySinh: form.value.ngaySinh || null,
    ngayLam: form.value.ngayLam || null,
    soDienThoai:
    form.value.soDienThoai.replace(/\s+/g, ''),
    email: form.value.email.trim(),
    matKhau: form.value.matKhau,
    vaiTro: form.value.vaiTro,
    trangThai: Number(form.value.trangThai),
    anhNhanVien: normalizeStoredImagePath(form.value.anhNhanVien) || null
  }

  try {
    if (isEditing.value) {
      await axios.put(
        `${API_URL}/${editingId.value}`,
        payload
      )

      alert('Cập nhật nhân viên thành công')
    } else {
      await axios.post(API_URL, payload)
      alert('Thêm nhân viên thành công')
    }

    closeModal()
    emit('reload-staff')
  } catch (error) {
    console.error(error)

    alert(
      error.response?.data?.message ||
      'Không thể lưu thông tin nhân viên'
    )
  } finally {
    isSaving.value = false
  }
}

async function deleteEmployee(employee) {
  const confirmDelete = await confirm(
    `Bạn có chắc muốn xóa nhân viên "${employee.name}" không?`
  )

  if (!confirmDelete) {
    return
  }

  try {
    await axios.delete(`${API_URL}/${employee.id}`)

    alert('Xóa nhân viên thành công')
    emit('reload-staff')
  } catch (error) {
    console.error(error)

    alert(
      error.response?.data?.message ||
      'Không thể xóa nhân viên. Nhân viên có thể đang liên kết với dữ liệu khác.'
    )
  }
}

function getStatusClass(status) {
  if (status === 'Đang trực') {
    return 'bg-emerald-100 text-emerald-700'
  }

  return 'bg-red-100 text-red-600'
}
</script>

<template>
  <div class="space-y-6">
    <div
      class="flex flex-col md:flex-row md:items-center md:justify-between gap-4"
    >
      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Danh sách tài khoản nhân viên
        </h2>

        <p class="text-sm text-gray-400">
          Xem danh sách tài khoản nhân viên trong hệ thống.
        </p>
      </div>

      <button
        type="button"
        @click="openAddModal"
        class="px-5 py-3 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl transition"
      >
        <i class="bi bi-person-plus-fill mr-1"></i>
        Thêm nhân viên
      </button>
    </div>

    <div
      class="bg-white border border-gray-100 rounded-2xl p-4 shadow-sm"
    >
      <div class="relative">
        <i
          class="bi bi-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
        ></i>

        <input
          v-model="searchText"
          type="text"
          placeholder="Tìm theo họ tên, email, số điện thoại..."
          class="w-full pl-11 pr-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
        />
      </div>
    </div>

    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden"
    >
      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 text-gray-500"
            >
              <th class="py-3.5 px-3.5 whitespace-nowrap text-center">ID</th>
              <th class="py-3.5 px-3.5">Nhân viên</th>
              <th class="py-3.5 px-3.5">Liên hệ</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Vai trò</th>
              <th class="py-3.5 px-3.5">Thông tin cá nhân</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Ngày vào làm</th>
              <th class="py-3.5 px-3.5 text-center whitespace-nowrap">Trạng thái</th>
              <th class="py-3.5 px-3.5 text-center whitespace-nowrap">Hành động</th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">
            <tr
              v-for="employee in filteredStaff"
              :key="employee.id"
              class="hover:bg-gray-50 transition"
            >
              <td class="py-3.5 px-3.5 font-bold whitespace-nowrap text-center text-gray-600">
                {{ employee.id }}
              </td>

              <td class="py-3.5 px-3.5">
                <div class="flex items-center gap-2.5 min-w-[150px]">
                  <div
                    class="w-10 h-10 rounded-xl overflow-hidden bg-primary-50 border border-primary-100 flex items-center justify-center flex-shrink-0"
                  >
                    <img
                      v-if="getEmployeeImage(employee)"
                      :src="getEmployeeImage(employee)"
                      :alt="employee.name"
                      class="w-full h-full object-cover"
                    />

                    <i
                      v-else
                      class="bi bi-person-fill text-lg text-primary-400"
                    ></i>
                  </div>

                  <div class="min-w-0">
                    <p class="font-bold text-gray-800 leading-tight">
                      {{ employee.name }}
                    </p>

                    <p class="text-xs text-gray-400 mt-0.5">
                      {{ formatGender(employee.gender) }}
                    </p>
                  </div>
                </div>
              </td>

              <td class="py-3.5 px-3.5">
                <div class="space-y-0.5 text-xs min-w-[140px]">
                  <p class="text-gray-700 leading-tight truncate">
                    <i class="bi bi-envelope-fill text-primary-500 mr-1.5"></i>
                    {{ employee.email || 'Chưa cập nhật' }}
                  </p>

                  <p class="text-gray-500 leading-tight">
                    <i class="bi bi-telephone-fill text-primary-500 mr-1.5"></i>
                    {{ employee.phone || 'Chưa cập nhật' }}
                  </p>
                </div>
              </td>

              <td class="py-3.5 px-3.5 whitespace-nowrap font-medium text-gray-700">
                {{ employee.role }}
              </td>

              <td class="py-3.5 px-3.5">
                <div class="space-y-0.5 text-xs min-w-[130px]">
                  <p class="text-gray-700 leading-tight whitespace-nowrap">
                    <i class="bi bi-calendar-heart-fill text-primary-500 mr-1.5"></i>
                    {{ formatDate(employee.ngaySinh) }}
                  </p>

                  <p class="text-gray-500 leading-tight line-clamp-1" :title="employee.address">
                    <i class="bi bi-geo-alt-fill text-primary-500 mr-1.5"></i>
                    {{ employee.address || 'Chưa cập nhật địa chỉ' }}
                  </p>
                </div>
              </td>

              <td class="py-3.5 px-3.5 whitespace-nowrap text-gray-600">
                {{ formatDate(employee.ngayLam) }}
              </td>

              <td class="py-3.5 px-3.5 text-center whitespace-nowrap">
                <span
                  class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-bold whitespace-nowrap"
                  :class="getStatusClass(employee.status)"
                >
                  {{
                    employee.status === 'Đang trực'
                      ? 'Hoạt động'
                      : 'Đã khóa'
                  }}
                </span>
              </td>

              <td class="py-3.5 px-3.5 whitespace-nowrap text-center">
                <div class="flex items-center justify-center gap-1.5">
                  <button
                    type="button"
                    @click="openEditModal(employee)"
                    class="w-8 h-8 rounded-lg bg-blue-50 text-blue-600 hover:bg-blue-100 flex items-center justify-center transition"
                    title="Sửa nhân viên"
                  >
                    <i class="bi bi-pencil-square text-sm"></i>
                  </button>

                  <button
                    type="button"
                    @click="deleteEmployee(employee)"
                    class="w-8 h-8 rounded-lg bg-red-50 text-red-600 hover:bg-red-100 flex items-center justify-center transition"
                    title="Xóa nhân viên"
                  >
                    <i class="bi bi-trash text-sm"></i>
                  </button>
                </div>
              </td>
            </tr>

            <tr v-if="filteredStaff.length === 0">
              <td
                colspan="8"
                class="py-10 text-center text-gray-400"
              >
                Không có nhân viên nào.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div
      v-if="showModal"
      class="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4"
    >
      <div
        class="bg-white rounded-3xl w-full max-w-3xl max-h-[95vh] overflow-y-auto shadow-2xl"
      >
        <div
          class="flex items-center justify-between px-6 py-5 border-b"
        >
          <div>
            <h3 class="text-xl font-black text-gray-800">
              {{
                isEditing
                  ? 'Cập nhật tài khoản nhân viên'
                  : 'Thêm tài khoản nhân viên'
              }}
            </h3>

            <p
              v-if="isEditing"
              class="text-xs text-gray-400 mt-1"
            >
              Để trống mật khẩu nếu không muốn đổi mật khẩu.
            </p>
          </div>

          <button
            type="button"
            @click="closeModal"
            class="text-gray-400 hover:text-red-500 text-xl"
          >
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form
          @submit.prevent="saveEmployee"
          class="p-6 space-y-5"
        >
          <div class="grid md:grid-cols-2 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                Họ và tên
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model="form.hoTen"
                type="text"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
                placeholder="Nhập họ và tên"
              />
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Vai trò
                <span class="text-red-500">*</span>
              </label>

              <select
                v-model="form.vaiTro"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              >
                <option value="BAC_SI">Bác sĩ</option>
                <option value="DIEU_DUONG">
                  Điều dưỡng
                </option>
                <option value="DUOC_SI">Dược sĩ</option>
                <option value="THU_KHO">Thủ kho</option>
              </select>
            </div>
          </div>

          <div class="grid md:grid-cols-2 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                Email
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model="form.email"
                type="email"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
                placeholder="example@gmail.com"
              />
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Số điện thoại
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model="form.soDienThoai"
                type="text"
                inputmode="numeric"
                maxlength="10"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
                placeholder="0901234567"
              />
            </div>
          </div>

          <div class="grid md:grid-cols-2 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                {{
                  isEditing
                    ? 'Mật khẩu mới'
                    : 'Mật khẩu'
                }}
                <span
                  v-if="!isEditing"
                  class="text-red-500"
                >
                  *
                </span>
              </label>

              <input
                v-model="form.matKhau"
                type="password"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
                :placeholder="
                  isEditing
                    ? 'Để trống nếu không đổi'
                    : 'Tối thiểu 6 ký tự'
                "
              />
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Trạng thái tài khoản
              </label>

              <select
                v-model="form.trangThai"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              >
                <option :value="1">Hoạt động</option>
                <option :value="0">Khóa tài khoản</option>
              </select>
            </div>
          </div>

          <div class="grid md:grid-cols-3 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                Giới tính
              </label>

              <select
                v-model="form.gioiTinh"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              >
                <option value="Nam">Nam</option>
                <option value="Nu">Nữ</option>
                <option value="Khac">Khác</option>
              </select>
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Ngày sinh
              </label>

              <input
                v-model="form.ngaySinh"
                type="date"
                :max="today"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              />
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Ngày vào làm
              </label>

              <input
                v-model="form.ngayLam"
                type="date"
                :max="today"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              />
            </div>
          </div>

          <div class="border border-gray-100 rounded-2xl p-4 bg-gray-50/60">
            <div class="flex items-start gap-4">
              <div
                class="w-24 h-24 rounded-2xl overflow-hidden bg-white border border-gray-200 flex items-center justify-center flex-shrink-0"
              >
                <img
                  v-if="form.anhNhanVien"
                  :src="getEmployeeImage(form)"
                  alt="Ảnh nhân viên"
                  class="w-full h-full object-cover"
                />

                <i
                  v-else
                  class="bi bi-person-bounding-box text-3xl text-gray-300"
                ></i>
              </div>

              <div class="flex-1">
                <label class="block font-semibold mb-2">
                  <i class="bi bi-camera-fill text-primary-600 mr-1"></i>
                  Ảnh nhân viên
                </label>

                <input
                  v-model="form.anhNhanVien"
                  type="text"
                  readonly
                  class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100 text-sm"
                  placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                />

                <div class="flex flex-wrap gap-2 mt-3">
                  <label
                    class="inline-flex items-center gap-2 px-4 py-2.5 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl cursor-pointer transition-colors"
                    :class="{
                      'opacity-50 pointer-events-none':
                        isUploadingImage
                    }"
                  >
                    <i
                      :class="
                        isUploadingImage
                          ? 'bi bi-arrow-clockwise animate-spin'
                          : 'bi bi-cloud-arrow-up-fill'
                      "
                    ></i>

                    {{
                      isUploadingImage
                        ? 'Đang tải ảnh...'
                        : 'Chọn ảnh'
                    }}

                    <input
                      type="file"
                      accept="image/*"
                      class="hidden"
                      :disabled="isUploadingImage"
                      @change="handleEmployeeImage"
                    />
                  </label>

                  <button
                    v-if="form.anhNhanVien"
                    type="button"
                    @click="removeEmployeeImage"
                    class="inline-flex items-center gap-2 px-4 py-2.5 bg-red-50 hover:bg-red-100 text-red-600 font-bold rounded-xl transition-colors"
                  >
                    <i class="bi bi-trash"></i>
                    Xóa ảnh
                  </button>
                </div>

                <p class="text-xs text-gray-400 mt-2">
                  Hỗ trợ JPG, PNG, WEBP và dung lượng tối đa 5MB.
                </p>
              </div>
            </div>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Địa chỉ
            </label>

            <textarea
              v-model="form.diaChi"
              rows="3"
              class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-primary-500 focus:ring-2 focus:ring-primary-100 resize-none"
              placeholder="Nhập địa chỉ nhân viên"
            ></textarea>
          </div>

          <div class="flex justify-end gap-3 pt-3">
            <button
              type="button"
              @click="closeModal"
              class="px-6 py-3 border border-gray-200 rounded-xl font-bold text-gray-600"
            >
              <i class="bi bi-x-circle mr-1"></i>
              Hủy
            </button>

            <button
              type="submit"
              :disabled="isSaving || isUploadingImage"
              class="px-6 py-3 bg-primary-700 hover:bg-primary-800 disabled:bg-gray-400 text-white rounded-xl font-bold"
            >
              <i
                :class="
                  isSaving
                    ? 'bi bi-arrow-clockwise animate-spin mr-1'
                    : isEditing
                      ? 'bi bi-floppy-fill mr-1'
                      : 'bi bi-person-plus-fill mr-1'
                "
              ></i>

              {{
                isSaving
                  ? 'Đang lưu...'
                  : isEditing
                    ? 'Cập nhật'
                    : 'Thêm nhân viên'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>