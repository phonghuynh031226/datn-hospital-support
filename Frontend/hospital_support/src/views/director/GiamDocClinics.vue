<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { computed, onMounted, ref } from 'vue'
import axios from '../../services/api'

const API_KHOA = '/khoa'
const API_NHAN_VIEN = '/bac-si'

const props = defineProps({
  clinics: {
    type: Array,
    required: true,
    default: () => []
  }
})

const emit = defineEmits(['update-clinics'])

const searchText = ref('')
const showModal = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const isSaving = ref(false)
const deletingId = ref(null)
const employees = ref([])
const isLoadingEmployees = ref(false)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

const emptyForm = () => ({
  id: null,
  name: '',
  price: '',
  headDoctorId: '',
  treatingDoctorIds: [],
  description: '',
  introduction: '',
  status: 'HOAT_DONG'
})

const form = ref(emptyForm())


function isDoctorAssignedToOtherClinic(employeeId) {
  const doctorId = Number(employeeId)
  const currentClinicId = isEditing.value
    ? Number(editingId.value)
    : null

  return props.clinics.some(clinic => {
    const clinicId = Number(clinic.id)

    if (
      currentClinicId !== null &&
      clinicId === currentClinicId
    ) {
      return false
    }

    const headDoctorId = Number(clinic.headDoctorId)

    const treatingIds = Array.isArray(
      clinic.treatingDoctorIds
    )
      ? clinic.treatingDoctorIds.map(Number)
      : []

    return (
      headDoctorId === doctorId ||
      treatingIds.includes(doctorId)
    )
  })
}

const employeeOptions = computed(() => {
  return employees.value
    .filter(employee => {
      const status = employee.trangThai
      const role = String(
        employee.vaiTro || employee.role || ''
      ).toUpperCase()

      const validDoctor =
        (status === undefined ||
          status === null ||
          Number(status) === 1) &&
        (role === '' || role === 'BAC_SI')

      if (!validDoctor) {
        return false
      }

      return !isDoctorAssignedToOtherClinic(
        employee.id
      )
    })
    .map(employee => ({
      id: employee.id,
      name: employee.hoTen || employee.name || '',
      role: employee.vaiTro || employee.role || 'BAC_SI'
    }))
    .filter(employee => employee.id && employee.name)
})

const treatingDoctorOptions = computed(() => {
  const headId = Number(form.value.headDoctorId)

  return employeeOptions.value.filter(
    employee => Number(employee.id) !== headId
  )
})

async function loadEmployees() {
  isLoadingEmployees.value = true

  try {
    const response = await axios.get(API_NHAN_VIEN)

    const data = Array.isArray(response.data)
      ? response.data
      : Array.isArray(response.data?.content)
        ? response.data.content
        : []

    employees.value = data
  } catch (error) {
    console.error('Lỗi tải danh sách nhân viên:', error)
    employees.value = []

    showToast(
      getErrorMessage(
        error,
        'Không thể tải danh sách nhân viên'
      ),
      'error'
    )
  } finally {
    isLoadingEmployees.value = false
  }
}

onMounted(() => {
  loadEmployees()
})

const filteredClinics = computed(() => {
  const keyword = searchText.value.trim().toLowerCase()

  if (!keyword) {
    return props.clinics
  }

  return props.clinics.filter(clinic => {
    return (
      String(clinic.name || '').toLowerCase().includes(keyword) ||
      String(clinic.headDoctor || '').toLowerCase().includes(keyword) ||
      String(
        (clinic.treatingDoctors || []).join(' ')
      ).toLowerCase().includes(keyword) ||
      String(clinic.description || '').toLowerCase().includes(keyword)
    )
  })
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

function openAddModal() {
  loadEmployees()
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
  showModal.value = true
}

function openEditModal(clinic) {
  loadEmployees()
  isEditing.value = true
  editingId.value = clinic.id

  form.value = {
    id: clinic.id,
    name: clinic.name || '',
    price: clinic.price ?? '',
    headDoctorId: clinic.headDoctorId || '',
    treatingDoctorIds: Array.isArray(clinic.treatingDoctorIds)
      ? clinic.treatingDoctorIds.map(Number)
      : [],
    description:
      clinic.description === 'Chưa có mô tả'
        ? ''
        : clinic.description || '',
    introduction: clinic.introduction || '',
    status: clinic.status || 'HOAT_DONG'
  }

  showModal.value = true
}

function closeModal() {
  if (isSaving.value) {
    return
  }

  showModal.value = false
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
}

function validateForm() {
  const name = form.value.name?.trim() || ''
  const description = form.value.description?.trim() || ''
  const introduction = form.value.introduction?.trim() || ''

  if (!name) {
    showToast('Vui lòng nhập tên chuyên khoa', 'error')
    return false
  }

  if (!/^[\p{L}\s]+$/u.test(name)) {
    showToast(
      'Tên chuyên khoa chỉ được chứa chữ cái và khoảng trắng',
      'error'
    )
    return false
  }

  if (!form.value.headDoctorId) {
    showToast('Vui lòng chọn trưởng khoa', 'error')
    return false
  }

  const headDoctorId = Number(form.value.headDoctorId)

  if (
    form.value.treatingDoctorIds
      .map(Number)
      .includes(headDoctorId)
  ) {
    showToast(
      'Trưởng khoa không thể đồng thời là bác sĩ điều trị',
      'error'
    )
    return false
  }

  const validContentRegex =
    /^[\p{L}\p{N}\s.,;:!?()\/-]*$/u

  if (
    description &&
    !validContentRegex.test(description)
  ) {
    showToast(
      'Mô tả chuyên khoa chứa ký tự không hợp lệ',
      'error'
    )
    return false
  }

  if (
    introduction &&
    !validContentRegex.test(introduction)
  ) {
    showToast(
      'Giới thiệu chuyên khoa chứa ký tự không hợp lệ',
      'error'
    )
    return false
  }

  if (
    form.value.price === '' ||
    form.value.price === null ||
    Number.isNaN(Number(form.value.price)) ||
    Number(form.value.price) < 0
  ) {
    showToast('Giá khám phải lớn hơn hoặc bằng 0', 'error')
    return false
  }

  const duplicate = props.clinics.some(clinic => {
    const sameName =
      String(clinic.name || '').trim().toLowerCase() ===
      name.toLowerCase()

    const differentClinic =
      !isEditing.value ||
      Number(clinic.id) !== Number(editingId.value)

    return sameName && differentClinic
  })

  if (duplicate) {
    showToast('Tên chuyên khoa đã tồn tại', 'error')
    return false
  }

  return true
}

function toClinic(responseData) {
  return {
    id: responseData.id,
    name: responseData.tenKhoa || '',
    price: Number(responseData.giaKham || 0),
    headDoctorId: responseData.truongKhoaId || null,
    headDoctor: responseData.truongKhoa || 'Chưa cập nhật',
    treatingDoctorIds: Array.isArray(responseData.bacSiDieuTriIds)
      ? responseData.bacSiDieuTriIds.map(Number)
      : [],
    treatingDoctors: Array.isArray(responseData.bacSiDieuTri)
      ? responseData.bacSiDieuTri
      : [],
    description: responseData.moTaNgan || 'Chưa có mô tả',
    introduction: responseData.noiDungGioiThieu || '',
    status:
      Number(responseData.trangThai) === 0
        ? 'TAM_NGUNG'
        : 'HOAT_DONG'
  }
}

function getErrorMessage(error, fallbackMessage) {
  const responseData = error?.response?.data

  if (typeof responseData === 'string' && responseData.trim()) {
    return responseData
  }

  if (responseData?.message) {
    return responseData.message
  }

  if (error?.message) {
    return error.message
  }

  return fallbackMessage
}

async function saveClinic() {
  if (!validateForm() || isSaving.value) {
    return
  }

  isSaving.value = true

  const payload = {
    tenKhoa: form.value.name.trim(),
    giaKham: Number(form.value.price),
    truongKhoaId: Number(form.value.headDoctorId),
    bacSiDieuTriIds: form.value.treatingDoctorIds
      .map(Number)
      .filter(
        id => id !== Number(form.value.headDoctorId)
      ),
    moTaNgan: form.value.description.trim() || null,
    noiDungGioiThieu: form.value.introduction.trim() || null,
    trangThai: form.value.status === 'TAM_NGUNG' ? 0 : 1
  }

  try {
    let response

    if (isEditing.value) {
      response = await axios.put(
        `${API_KHOA}/${editingId.value}`,
        payload
      )

      const updatedClinic = toClinic(response.data)

      const newClinics = props.clinics.map(clinic =>
        Number(clinic.id) === Number(editingId.value)
          ? {
              ...clinic,
              ...updatedClinic
            }
          : clinic
      )

      emit('update-clinics', newClinics)
      showToast('Cập nhật chuyên khoa thành công')
    } else {
      response = await axios.post(API_KHOA, payload)

      const createdClinic = toClinic(response.data)

      emit('update-clinics', [
        ...props.clinics,
        createdClinic
      ])

      showToast('Thêm chuyên khoa thành công')
    }

    closeModal()
  } catch (error) {
    console.error(
      isEditing.value
        ? 'Lỗi cập nhật chuyên khoa:'
        : 'Lỗi thêm chuyên khoa:',
      error
    )

    showToast(
      getErrorMessage(
        error,
        isEditing.value
          ? 'Không thể cập nhật chuyên khoa'
          : 'Không thể thêm chuyên khoa'
      ),
      'error'
    )
  } finally {
    isSaving.value = false
  }
}

async function deleteClinic(clinic) {
  if (deletingId.value !== null) {
    return
  }

  const result = await confirm(
    `Bạn có chắc muốn xóa chuyên khoa "${clinic.name}" không?`
  )

  if (!result) {
    return
  }

  deletingId.value = clinic.id

  try {
    await axios.delete(`${API_KHOA}/${clinic.id}`)

    const newClinics = props.clinics.filter(
      item => Number(item.id) !== Number(clinic.id)
    )

    emit('update-clinics', newClinics)
    showToast('Xóa chuyên khoa thành công')
  } catch (error) {
    console.error('Lỗi xóa chuyên khoa:', error)

    showToast(
      getErrorMessage(
        error,
        'Không thể xóa chuyên khoa'
      ),
      'error'
    )
  } finally {
    deletingId.value = null
  }
}

function formatPrice(price) {
  const value = Number(price || 0)

  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(value)
}

function getStatusText(status) {
  return status === 'TAM_NGUNG'
    ? 'Tạm ngừng'
    : 'Hoạt động'
}

function getStatusClass(status) {
  return status === 'TAM_NGUNG'
    ? 'bg-red-100 text-red-700'
    : 'bg-emerald-100 text-emerald-700'
}
</script>

<template>
  <div class="space-y-6">
    <!-- Thông báo -->
    <div
      v-if="toast.show"
      class="fixed top-5 right-5 z-9999 px-5 py-4 rounded-2xl shadow-2xl text-white font-semibold"
      :class="
        toast.type === 'success'
          ? 'bg-emerald-600'
          : 'bg-red-600'
      "
    >
      {{ toast.message }}
    </div>

    <!-- Tiêu đề -->
    <div
      class="flex flex-col md:flex-row md:items-center md:justify-between gap-4"
    >
      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Quản lý chuyên khoa
        </h2>

        <p class="text-sm text-gray-400 mt-1">
          Xem danh sách, thêm, sửa và xóa chuyên khoa.
        </p>
      </div>

      <button
        type="button"
        @click="openAddModal"
        class="px-5 py-3 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl transition"
      >
        <i class="bi bi-plus-circle mr-2"></i>
        Thêm chuyên khoa
      </button>
    </div>

    <!-- Thống kê -->
    <div class="grid md:grid-cols-3 gap-4">
      <div
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-xs"
      >
        <p class="text-sm text-gray-400">
          Tổng chuyên khoa
        </p>

        <p class="text-3xl font-black text-primary-700 mt-2">
          {{ clinics.length }}
        </p>
      </div>

      <div
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-xs"
      >
        <p class="text-sm text-gray-400">
          Đang hoạt động
        </p>

        <p class="text-3xl font-black text-emerald-600 mt-2">
          {{
            clinics.filter(
              clinic => clinic.status !== 'TAM_NGUNG'
            ).length
          }}
        </p>
      </div>

      <div
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-xs"
      >
        <p class="text-sm text-gray-400">
          Tạm ngừng
        </p>

        <p class="text-3xl font-black text-red-600 mt-2">
          {{
            clinics.filter(
              clinic => clinic.status === 'TAM_NGUNG'
            ).length
          }}
        </p>
      </div>
    </div>

    <!-- Tìm kiếm -->
    <div
      class="bg-white border border-gray-100 rounded-2xl p-4 shadow-xs"
    >
      <div class="relative">
        <i
          class="bi bi-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
        ></i>

        <input
          v-model="searchText"
          type="text"
          placeholder="Tìm theo tên chuyên khoa hoặc trưởng khoa..."
          class="w-full pl-11 pr-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
        />
      </div>
    </div>

    <!-- Danh sách chuyên khoa -->
    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden"
    >
      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 text-gray-500"
            >
              <th class="py-3.5 px-3.5 whitespace-nowrap text-center">STT</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Tên chuyên khoa</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Trưởng khoa</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Bác sĩ điều trị</th>
              <th class="py-3.5 px-3.5 whitespace-nowrap">Giá khám</th>
              <th class="py-3.5 px-3.5">Mô tả</th>
              <th class="py-3.5 px-3.5 text-center whitespace-nowrap">Trạng thái</th>
              <th class="py-3.5 px-3.5 text-center whitespace-nowrap">
                Hành động
              </th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">
            <tr
              v-for="(clinic, index) in filteredClinics"
              :key="clinic.id"
              class="hover:bg-gray-50 transition"
            >
              <td class="py-3.5 px-3.5 font-bold text-gray-600 whitespace-nowrap text-center">
                {{ index + 1 }}
              </td>

              <td class="py-3.5 px-3.5 whitespace-nowrap">
                <div class="flex items-center gap-2.5">
                  <div
                    class="w-9 h-9 rounded-xl bg-primary-100 text-primary-700 flex items-center justify-center shrink-0"
                  >
                    <i class="bi bi-hospital"></i>
                  </div>

                  <span class="font-bold text-gray-800">
                    {{ clinic.name }}
                  </span>
                </div>
              </td>

              <td class="py-3.5 px-3.5 text-gray-700 whitespace-nowrap font-medium">
                {{ clinic.headDoctor || 'Chưa cập nhật' }}
              </td>

              <td class="py-3.5 px-3.5 text-gray-600 whitespace-nowrap">
                <span
                  v-if="clinic.treatingDoctors?.length"
                  class="leading-6"
                >
                  {{ clinic.treatingDoctors.join(', ') }}
                </span>
                <span v-else class="text-gray-400">
                  Chưa có bác sĩ
                </span>
              </td>

              <td class="py-3.5 px-3.5 font-bold text-primary-700 whitespace-nowrap">
                {{ formatPrice(clinic.price) }}
              </td>

              <td class="py-3.5 px-3.5 text-gray-500 max-w-xs">
                <p class="line-clamp-2">
                  {{
                    clinic.description ||
                    'Chưa có mô tả'
                  }}
                </p>
              </td>

              <td class="py-3.5 px-3.5 text-center whitespace-nowrap">
                <span
                  class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-bold whitespace-nowrap"
                  :class="getStatusClass(clinic.status)"
                >
                  {{ getStatusText(clinic.status) }}
                </span>
              </td>

              <td class="py-3.5 px-3.5 whitespace-nowrap text-center">
                <div class="flex items-center justify-center gap-1.5">
                  <button
                    type="button"
                    @click="openEditModal(clinic)"
                    class="w-8 h-8 rounded-lg bg-blue-50 text-blue-600 hover:bg-blue-100 flex items-center justify-center transition"
                    title="Sửa chuyên khoa"
                  >
                    <i class="bi bi-pencil-square text-sm"></i>
                  </button>

                  <button
                    type="button"
                    @click="deleteClinic(clinic)"
                    :disabled="deletingId === clinic.id"
                    class="w-8 h-8 rounded-lg bg-red-50 text-red-600 hover:bg-red-100 flex items-center justify-center transition disabled:opacity-50 disabled:cursor-not-allowed"
                    title="Xóa chuyên khoa"
                  >
                    <i
                      class="bi text-sm"
                      :class="
                        deletingId === clinic.id
                          ? 'bi-arrow-repeat animate-spin'
                          : 'bi-trash'
                      "
                    ></i>
                  </button>
                </div>
              </td>
            </tr>

            <tr v-if="filteredClinics.length === 0">
              <td
                colspan="8"
                class="py-12 text-center text-gray-400"
              >
                <i
                  class="bi bi-inbox text-4xl block mb-3"
                ></i>

                Không tìm thấy chuyên khoa nào.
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
        class="bg-white rounded-3xl w-full max-w-2xl max-h-[95vh] overflow-y-auto shadow-2xl"
      >
        <div
          class="flex items-center justify-between px-6 py-5 border-b border-gray-100"
        >
          <div>
            <h3 class="text-xl font-black text-gray-800">
              {{
                isEditing
                  ? 'Cập nhật chuyên khoa'
                  : 'Thêm chuyên khoa'
              }}
            </h3>

            <p class="text-sm text-gray-400 mt-1">
              Nhập đầy đủ thông tin chuyên khoa.
            </p>
          </div>

          <button
            type="button"
            @click="closeModal"
            class="w-10 h-10 rounded-xl text-gray-400 hover:text-red-500 hover:bg-red-50"
          >
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form
          @submit.prevent="saveClinic"
          class="p-6 space-y-5"
        >
          <div>
            <label class="block font-semibold mb-2">
              Tên chuyên khoa
              <span class="text-red-500">*</span>
            </label>

            <input
              v-model="form.name"
              type="text"
              placeholder="Ví dụ: Tim mạch"
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
            />
          </div>

          <div class="grid md:grid-cols-2 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                Trưởng khoa
                <span class="text-red-500">*</span>
              </label>

              <select
                v-model="form.headDoctorId"
                :disabled="isLoadingEmployees"
                class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 disabled:bg-gray-100 disabled:cursor-not-allowed"
              >
                <option value="" disabled>
                  {{
                    isLoadingEmployees
                      ? 'Đang tải danh sách nhân viên...'
                      : 'Chọn trưởng khoa'
                  }}
                </option>

                <option
                  v-for="employee in employeeOptions"
                  :key="employee.id"
                  :value="employee.id"
                >
                  {{ employee.name }}
                  {{ employee.role ? ` - ${employee.role}` : '' }}
                </option>
              </select>

              <p
                v-if="!isLoadingEmployees && employeeOptions.length === 0"
                class="text-xs text-red-500 mt-2"
              >
                Không có nhân viên đang hoạt động để chọn.
              </p>
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Giá khám
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model.number="form.price"
                type="number"
                min="0"
                step="1000"
                placeholder="Ví dụ: 150000"
                class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              />
            </div>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Bác sĩ điều trị
            </label>

            <div
              v-if="isLoadingEmployees"
              class="px-4 py-3 border border-gray-200 rounded-xl text-gray-400"
            >
              Đang tải danh sách bác sĩ...
            </div>

            <div
              v-else-if="treatingDoctorOptions.length"
              class="border border-gray-200 rounded-xl p-4 max-h-52 overflow-y-auto grid md:grid-cols-2 gap-3"
            >
              <label
                v-for="employee in treatingDoctorOptions"
                :key="employee.id"
                class="flex items-center gap-3 px-3 py-2 rounded-lg hover:bg-primary-50 cursor-pointer"
              >
                <input
                  v-model="form.treatingDoctorIds"
                  type="checkbox"
                  :value="employee.id"
                  class="w-4 h-4 accent-primary-700"
                />

                <span class="text-sm text-gray-700">
                  {{ employee.name }}
                  <span class="text-gray-400">
                    {{ employee.role ? ` - ${employee.role}` : '' }}
                  </span>
                </span>
              </label>
            </div>

            <p
              v-else
              class="text-sm text-gray-400"
            >
              Không có bác sĩ điều trị phù hợp để chọn.
            </p>

            <p class="text-xs text-gray-400 mt-2">
              Có thể chọn nhiều bác sĩ. Trưởng khoa sẽ tự động bị loại khỏi danh sách bác sĩ điều trị.
            </p>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Trạng thái
            </label>

            <select
              v-model="form.status"
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
            >
              <option value="HOAT_DONG">
                Hoạt động
              </option>

              <option value="TAM_NGUNG">
                Tạm ngừng
              </option>
            </select>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Mô tả chuyên khoa
            </label>

            <textarea
              v-model="form.description"
              rows="4"
              placeholder="Nhập mô tả chuyên khoa..."
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 resize-none"
            ></textarea>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Nội dung giới thiệu
            </label>

            <textarea
              v-model="form.introduction"
              rows="5"
              placeholder="Nhập nội dung giới thiệu chi tiết về chuyên khoa..."
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 resize-y"
            ></textarea>
          </div>
<div
            class="flex justify-end gap-3 pt-4 border-t border-gray-100"
          >
            <button
              type="button"
              @click="closeModal"
              class="px-6 py-3 border border-gray-200 rounded-xl font-bold text-gray-600 hover:bg-gray-50 transition"
            >
              Hủy
            </button>

            <button
              type="submit"
              :disabled="isSaving"
              class="px-6 py-3 bg-primary-700 hover:bg-primary-800 text-white rounded-xl font-bold disabled:opacity-60 disabled:cursor-not-allowed transition"
            >
              <i
                class="bi mr-2"
                :class="
                  isSaving
                    ? 'bi-arrow-repeat animate-spin'
                    : isEditing
                      ? 'bi-check-circle'
                      : 'bi-plus-circle'
                "
              ></i>

              {{
                isSaving
                  ? 'Đang lưu...'
                  : isEditing
                    ? 'Cập nhật'
                    : 'Thêm chuyên khoa'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>