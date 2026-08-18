<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { computed, onMounted, ref } from 'vue'
import axios from '../../services/api'

const API_CA_LAM_VIEC =
  '/ca-lam-viec'

const API_NHAN_VIEN =
  '/bac-si/giam-doc/nhan-vien'

const API_VI_TRI_PHONG =
  '/vi-tri-phong'

const schedules = ref([])
const doctors = ref([])
const rooms = ref([])

const searchKeyword = ref('')
const loading = ref(false)
const saving = ref(false)
const deletingId = ref(null)

const showModal = ref(false)
const editingId = ref(null)

const form = ref({
  maBacSi: '',
  ngayLam: '',
  caLam: 'SANG',
  phongKham: '',
  trangThai: 'CHO_BAT_DAU'
})

const formErrors = ref({
  maBacSi: '',
  ngayLam: '',
  caLam: '',
  phongKham: '',
  trangThai: ''
})

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

const isEditing = computed(() => editingId.value !== null)

const today = new Date().toISOString().split('T')[0]
const originalStatus = ref('CHO_BAT_DAU')

const filteredSchedules = computed(() => {
  const keyword = searchKeyword.value
    .trim()
    .toLowerCase()

  if (!keyword) {
    return schedules.value
  }

  return schedules.value.filter(item => {
    return (
      String(item.id || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.tenBacSi || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.tenCa || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.caLam || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.phongKham || '')
        .toLowerCase()
        .includes(keyword) ||
      String(item.ngayLam || '')
        .toLowerCase()
        .includes(keyword) ||
      formatStatus(item.trangThai)
        .toLowerCase()
        .includes(keyword)
    )
  })
})

const selectedShiftInfo = computed(() => {
  return getShiftInfo(form.value.caLam)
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

function getErrorMessage(error, fallbackMessage) {
  return (
    error?.response?.data?.message ||
    error?.message ||
    fallbackMessage
  )
}

async function loadSchedules() {
  loading.value = true

  try {
    const response = await axios.get(
      API_CA_LAM_VIEC
    )

    schedules.value = Array.isArray(response.data)
      ? response.data
      : []
  } catch (error) {
    console.error(
      'Lỗi tải lịch làm việc:',
      error
    )

    schedules.value = []

    showToast(
      getErrorMessage(
        error,
        'Không thể tải danh sách lịch làm việc'
      ),
      'error'
    )
  } finally {
    loading.value = false
  }
}

async function loadDoctors() {
  try {
    const response = await axios.get(
      API_NHAN_VIEN
    )

    const data = Array.isArray(response.data)
      ? response.data
      : []

    doctors.value = data.filter(item =>
      String(item.vaiTro || '')
        .toUpperCase() === 'BAC_SI'
    )
  } catch (error) {
    console.error(
      'Lỗi tải danh sách bác sĩ:',
      error
    )

    doctors.value = []

    showToast(
      'Không thể tải danh sách bác sĩ',
      'error'
    )
  }
}

async function loadRooms() {
  try {
    const response = await axios.get(
      API_VI_TRI_PHONG
    )

    rooms.value = Array.isArray(response.data)
      ? response.data
      : []
  } catch (error) {
    console.error(
      'Lỗi tải danh sách phòng khám:',
      error
    )
    rooms.value = []
    showToast(
      'Không thể tải danh sách phòng khám',
      'error'
    )
  }
}

function resetForm() {
  editingId.value = null
  originalStatus.value = 'CHO_BAT_DAU'

  form.value = {
    maBacSi: '',
    ngayLam: '',
    caLam: 'SANG',
    phongKham: '',
    trangThai: 'CHO_BAT_DAU'
  }

  clearFormErrors()
}

function clearFormErrors() {
  formErrors.value = {
    maBacSi: '',
    ngayLam: '',
    caLam: '',
    phongKham: '',
    trangThai: ''
  }
}

function openCreateModal() {
  resetForm()
  showModal.value = true
}

function openEditModal(schedule) {
  editingId.value = schedule.id
  originalStatus.value =
    schedule.trangThai || 'CHO_BAT_DAU'

  form.value = {
    maBacSi:
      schedule.maBacSi !== null &&
      schedule.maBacSi !== undefined
        ? String(schedule.maBacSi)
        : '',
    ngayLam: schedule.ngayLam || '',
    caLam: schedule.caLam || 'SANG',
    phongKham: schedule.phongKham || '',
    trangThai:
      schedule.trangThai || 'CHO_BAT_DAU'
  }

  clearFormErrors()
  showModal.value = true
}

function closeModal() {
  if (saving.value) {
    return
  }

  showModal.value = false
  resetForm()
}

function validateForm() {
  clearFormErrors()

  let valid = true

  if (!form.value.maBacSi) {
    formErrors.value.maBacSi =
      'Vui lòng chọn bác sĩ'
    valid = false
  }

  if (!form.value.ngayLam) {
    formErrors.value.ngayLam =
      'Vui lòng chọn ngày làm'
    valid = false
  } else if (form.value.ngayLam < today) {
    formErrors.value.ngayLam =
      'Không được tạo hoặc cập nhật lịch làm việc trong quá khứ'
    valid = false
  }

  if (!form.value.caLam) {
    formErrors.value.caLam =
      'Vui lòng chọn ca làm'
    valid = false
  }

  if (
    !form.value.phongKham ||
    !form.value.phongKham.trim()
  ) {
    formErrors.value.phongKham =
      'Phòng khám không được để trống'
    valid = false
  }

  if (!form.value.trangThai) {
    formErrors.value.trangThai =
      'Vui lòng chọn trạng thái'
    valid = false
  } else {
    const status = form.value.trangThai

    if (
      !['CHO_BAT_DAU', 'DANG_KHAM', 'KET_THUC'].includes(status)
    ) {
      formErrors.value.trangThai =
        'Trạng thái lịch làm việc không hợp lệ'
      valid = false
    }

    if (!isEditing.value && status !== 'CHO_BAT_DAU') {
      formErrors.value.trangThai =
        'Lịch mới phải ở trạng thái Chờ bắt đầu'
      valid = false
    }

    if (
      form.value.ngayLam > today &&
      status !== 'CHO_BAT_DAU'
    ) {
      formErrors.value.trangThai =
        'Lịch trong tương lai chỉ được ở trạng thái Chờ bắt đầu'
      valid = false
    }

    if (
      isEditing.value &&
      originalStatus.value === 'KET_THUC' &&
      status !== 'KET_THUC'
    ) {
      formErrors.value.trangThai =
        'Lịch đã kết thúc không thể chuyển về trạng thái trước đó'
      valid = false
    }

    if (
      isEditing.value &&
      originalStatus.value === 'DANG_KHAM' &&
      status === 'CHO_BAT_DAU'
    ) {
      formErrors.value.trangThai =
        'Lịch đang khám không thể chuyển về Chờ bắt đầu'
      valid = false
    }
  }

  return valid
}

async function saveSchedule() {
  if (!validateForm()) {
    showToast(
      'Vui lòng kiểm tra lại thông tin',
      'error'
    )
    return
  }

  saving.value = true

  const payload = {
    maBacSi: Number(form.value.maBacSi),
    ngayLam: form.value.ngayLam,
    caLam: form.value.caLam,
    phongKham: form.value.phongKham.trim(),
    trangThai: form.value.trangThai
  }

  try {
    if (isEditing.value) {
      await axios.put(
        `${API_CA_LAM_VIEC}/${editingId.value}`,
        payload
      )

      showToast(
        'Cập nhật lịch làm việc thành công'
      )
    } else {
      await axios.post(
        API_CA_LAM_VIEC,
        payload
      )

      showToast(
        'Thêm lịch làm việc thành công'
      )
    }

    showModal.value = false
    resetForm()

    await loadSchedules()
  } catch (error) {
    console.error(
      'Lỗi lưu lịch làm việc:',
      error
    )

    showToast(
      getErrorMessage(
        error,
        isEditing.value
          ? 'Không thể cập nhật lịch làm việc'
          : 'Không thể thêm lịch làm việc'
      ),
      'error'
    )
  } finally {
    saving.value = false
  }
}

async function deleteSchedule(schedule) {
  const confirmed = await confirm(
    `Bạn có chắc muốn xóa lịch làm việc của bác sĩ "${schedule.tenBacSi}" vào ngày ${formatDate(schedule.ngayLam)} không?`
  )

  if (!confirmed) {
    return
  }

  deletingId.value = schedule.id

  try {
    await axios.delete(
      `${API_CA_LAM_VIEC}/${schedule.id}`
    )

    showToast(
      'Xóa lịch làm việc thành công'
    )

    await loadSchedules()
  } catch (error) {
    console.error(
      'Lỗi xóa lịch làm việc:',
      error
    )

    showToast(
      getErrorMessage(
        error,
        'Không thể xóa lịch làm việc'
      ),
      'error'
    )
  } finally {
    deletingId.value = null
  }
}

function getShiftInfo(caLam) {
  switch (caLam) {
    case 'SANG':
      return {
        name: 'Ca sáng',
        time: '07:00 - 11:30',
        limit: 500
      }

    case 'CHIEU':
      return {
        name: 'Ca chiều',
        time: '13:00 - 17:00',
        limit: 500
      }

    case 'CA_NGAY':
      return {
        name: 'Ca nguyên ngày',
        time: '07:00 - 17:00',
        limit: 1000
      }

    default:
      return {
        name: caLam || 'Không xác định',
        time: '',
        limit: 0
      }
  }
}

function formatDate(dateValue) {
  if (!dateValue) {
    return 'Chưa cập nhật'
  }

  const parts = String(dateValue).split('-')

  if (parts.length !== 3) {
    return dateValue
  }

  return `${parts[2]}/${parts[1]}/${parts[0]}`
}

function formatStatus(status) {
  switch (status) {
    case 'CHO_BAT_DAU':
      return 'Chờ bắt đầu'

    case 'DANG_KHAM':
      return 'Đang khám'

    case 'KET_THUC':
      return 'Kết thúc'

    default:
      return status || 'Không xác định'
  }
}

function statusClass(status) {
  switch (status) {
    case 'CHO_BAT_DAU':
      return 'bg-amber-100 text-amber-700'

    case 'DANG_KHAM':
      return 'bg-emerald-100 text-emerald-700'

    case 'KET_THUC':
      return 'bg-gray-200 text-gray-700'

    default:
      return 'bg-gray-100 text-gray-600'
  }
}

function shiftClass(caLam) {
  switch (caLam) {
    case 'SANG':
      return 'bg-sky-100 text-sky-700'

    case 'CHIEU':
      return 'bg-violet-100 text-violet-700'

    case 'CA_NGAY':
      return 'bg-orange-100 text-orange-700'

    default:
      return 'bg-gray-100 text-gray-600'
  }
}

onMounted(async () => {
  await Promise.all([
    loadSchedules(),
    loadDoctors(),
    loadRooms()
  ])
})
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div
      v-if="toast.show"
      class="fixed top-[90px] right-6 z-[99999] flex items-center gap-3 rounded-2xl px-5 py-4 font-semibold text-white shadow-2xl"
      :class="
        toast.type === 'success'
          ? 'bg-emerald-600'
          : 'bg-red-600'
      "
    >
      <span>
        {{
          toast.type === 'success'
            ? '✅'
            : '⚠️'
        }}
      </span>

      <span>{{ toast.message }}</span>
    </div>

    <!-- Header -->
    <div
      class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"
    >
      <div>
        <h2
          class="text-2xl font-black text-gray-800"
        >
          Quản lý lịch làm việc bác sĩ
        </h2>

        <p class="text-sm text-gray-400">
          Xem, thêm, sửa và xóa lịch làm việc của
          bác sĩ trong bệnh viện.
        </p>
      </div>

      <button
        type="button"
        class="inline-flex items-center justify-center gap-2 rounded-xl bg-purple-700 px-5 py-3 text-sm font-bold text-white shadow-lg transition hover:bg-purple-800"
        @click="openCreateModal"
      >
        <span class="text-lg">＋</span>
        Thêm lịch làm việc
      </button>
    </div>

    <div
      class="grid grid-cols-1 gap-4 md:grid-cols-4"
    >
      <div
        class="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
      >
        <p class="text-sm text-gray-400">
          Tổng lịch làm việc
        </p>

        <p
          class="mt-2 text-3xl font-black text-purple-700"
        >
          {{ schedules.length }}
        </p>
      </div>

      <div
        class="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
      >
        <p class="text-sm text-gray-400">
          Ca sáng
        </p>

        <p
          class="mt-2 text-3xl font-black text-sky-600"
        >
          {{
            schedules.filter(
              item => item.caLam === 'SANG'
            ).length
          }}
        </p>
      </div>

      <div
        class="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
      >
        <p class="text-sm text-gray-400">
          Ca chiều
        </p>

        <p
          class="mt-2 text-3xl font-black text-violet-600"
        >
          {{
            schedules.filter(
              item => item.caLam === 'CHIEU'
            ).length
          }}
        </p>
      </div>

      <div
        class="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
      >
        <p class="text-sm text-gray-400">
          Ca nguyên ngày
        </p>

        <p
          class="mt-2 text-3xl font-black text-orange-600"
        >
          {{
            schedules.filter(
              item => item.caLam === 'CA_NGAY'
            ).length
          }}
        </p>
      </div>
    </div>

    <div
      class="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm"
    >
      <div class="relative">
        <span
          class="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
        >
          🔍
        </span>

        <input
          v-model="searchKeyword"
          type="text"
          placeholder="Tìm theo tên bác sĩ, ngày làm, ca làm hoặc phòng khám..."
          class="w-full rounded-xl border border-gray-200 py-3 pl-12 pr-4 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
        />
      </div>
    </div>

    <div
      class="overflow-hidden rounded-3xl border border-gray-100 bg-white shadow-sm"
    >
      <div class="overflow-x-auto">
        <table
          class="w-full min-w-[1200px] border-collapse text-left text-sm"
        >
          <thead>
            <tr
              class="border-b border-gray-100 bg-gray-50 font-bold text-gray-500"
            >
              <th class="px-5 py-4">ID</th>
              <th class="px-5 py-4">Bác sĩ</th>
              <th class="px-5 py-4">Ngày làm</th>
              <th class="px-5 py-4">Ca làm</th>
              <th class="px-5 py-4">Thời gian</th>
              <th class="px-5 py-4">Giới hạn</th>
              <th class="px-5 py-4">Phòng khám</th>
              <th class="px-5 py-4">Trạng thái</th>
              <th class="px-5 py-4 text-center">
                Hành động
              </th>
            </tr>
          </thead>

          <tbody
            class="divide-y divide-gray-100 text-gray-700"
          >
            <tr v-if="loading">
              <td
                colspan="9"
                class="px-5 py-12 text-center text-gray-400"
              >
                Đang tải danh sách lịch làm việc...
              </td>
            </tr>

            <tr
              v-for="schedule in filteredSchedules"
              v-else
              :key="schedule.id"
              class="transition hover:bg-gray-50"
            >
              <td
                class="px-5 py-4 font-bold text-gray-700"
              >
                {{ schedule.id }}
              </td>

              <td class="px-5 py-4">
                <div class="font-bold text-gray-800">
                  {{ schedule.tenBacSi }}
                </div>

                <div class="mt-1 text-xs text-gray-400">
                  Mã bác sĩ: {{ schedule.maBacSi }}
                </div>
              </td>

              <td
                class="px-5 py-4 font-medium text-gray-700"
              >
                {{ formatDate(schedule.ngayLam) }}
              </td>

              <td class="px-5 py-4">
                <span
                  class="rounded-full px-3 py-1 text-xs font-bold"
                  :class="shiftClass(schedule.caLam)"
                >
                  {{
                    schedule.tenCa ||
                    getShiftInfo(schedule.caLam).name
                  }}
                </span>
              </td>

              <td class="px-5 py-4">
                <div class="font-semibold text-gray-700">
                  {{
                    schedule.gioBatDau ||
                    getShiftInfo(schedule.caLam)
                      .time.split(' - ')[0]
                  }}
                  -
                  {{
                    schedule.gioKetThuc ||
                    getShiftInfo(schedule.caLam)
                      .time.split(' - ')[1]
                  }}
                </div>
              </td>

              <td class="px-5 py-4">
                <span
                  class="font-bold text-purple-700"
                >
                  {{
                    schedule.soLuongToiDa ||
                    getShiftInfo(schedule.caLam).limit
                  }}
                </span>
                người
              </td>

              <td class="px-5 py-4">
                {{ schedule.phongKham }}
              </td>

              <td class="px-5 py-4">
                <span
                  class="rounded-full px-3 py-1 text-xs font-bold"
                  :class="
                    statusClass(schedule.trangThai)
                  "
                >
                  {{
                    formatStatus(
                      schedule.trangThai
                    )
                  }}
                </span>
              </td>

              <td class="px-5 py-4">
                <div
                  class="flex items-center justify-center gap-2"
                >
                  <button
                    type="button"
                    title="Sửa lịch làm việc"
                    class="rounded-lg bg-blue-50 px-3 py-2 text-blue-600 transition hover:bg-blue-100"
                    @click="openEditModal(schedule)"
                  >
                    ✏️
                  </button>

                  <button
                    type="button"
                    title="Xóa lịch làm việc"
                    :disabled="
                      deletingId === schedule.id
                    "
                    class="rounded-lg bg-red-50 px-3 py-2 text-red-600 transition hover:bg-red-100 disabled:cursor-not-allowed disabled:opacity-50"
                    @click="deleteSchedule(schedule)"
                  >
                    {{
                      deletingId === schedule.id
                        ? '...'
                        : '🗑️'
                    }}
                  </button>
                </div>
              </td>
            </tr>

            <tr
              v-if="
                !loading &&
                filteredSchedules.length === 0
              "
            >
              <td
                colspan="9"
                class="px-5 py-14 text-center text-gray-400"
              >
                Không có lịch làm việc nào.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div
      v-if="showModal"
      class="fixed inset-0 z-[9999] flex items-center justify-center bg-black/50 p-4"
      @click.self="closeModal"
    >
      <div
        class="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-3xl bg-white shadow-2xl"
      >
        <div
          class="flex items-center justify-between border-b border-gray-100 px-6 py-5"
        >
          <div>
            <h3
              class="text-xl font-black text-gray-800"
            >
              {{
                isEditing
                  ? 'Cập nhật lịch làm việc'
                  : 'Thêm lịch làm việc'
              }}
            </h3>

            <p class="mt-1 text-sm text-gray-400">
              Nhập thông tin lịch làm việc của bác sĩ.
            </p>
          </div>

          <button
            type="button"
            class="rounded-lg px-3 py-2 text-xl text-gray-400 transition hover:bg-gray-100 hover:text-gray-700"
            @click="closeModal"
          >
            ✕
          </button>
        </div>

        <form
          class="space-y-5 p-6"
          @submit.prevent="saveSchedule"
        >
          <div>
            <label
              class="mb-2 block text-sm font-bold text-gray-700"
            >
              Bác sĩ
              <span class="text-red-500">*</span>
            </label>

            <select
              v-model="form.maBacSi"
              class="w-full rounded-xl border px-4 py-3 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
              :class="
                formErrors.maBacSi
                  ? 'border-red-400'
                  : 'border-gray-200'
              "
            >
              <option value="">
                -- Chọn bác sĩ --
              </option>

              <option
                v-for="doctor in doctors"
                :key="doctor.id"
                :value="doctor.id"
              >
                {{ doctor.hoTen }} -
                {{ doctor.email }}
              </option>
            </select>

            <p
              v-if="formErrors.maBacSi"
              class="mt-1 text-xs text-red-500"
            >
              {{ formErrors.maBacSi }}
            </p>
          </div>

          <div
            class="grid grid-cols-1 gap-5 md:grid-cols-2"
          >
            <div>
              <label
                class="mb-2 block text-sm font-bold text-gray-700"
              >
                Ngày làm
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model="form.ngayLam"
                type="date"
                :min="today"
                class="w-full rounded-xl border px-4 py-3 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
                :class="
                  formErrors.ngayLam
                    ? 'border-red-400'
                    : 'border-gray-200'
                "
              />

              <p
                v-if="formErrors.ngayLam"
                class="mt-1 text-xs text-red-500"
              >
                {{ formErrors.ngayLam }}
              </p>
            </div>

            <div>
              <label
                class="mb-2 block text-sm font-bold text-gray-700"
              >
                Ca làm
                <span class="text-red-500">*</span>
              </label>

              <select
                v-model="form.caLam"
                class="w-full rounded-xl border px-4 py-3 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
                :class="
                  formErrors.caLam
                    ? 'border-red-400'
                    : 'border-gray-200'
                "
              >
                <option value="SANG">
                  Ca sáng
                </option>

                <option value="CHIEU">
                  Ca chiều
                </option>

                <option value="CA_NGAY">
                  Ca nguyên ngày
                </option>
              </select>

              <p
                v-if="formErrors.caLam"
                class="mt-1 text-xs text-red-500"
              >
                {{ formErrors.caLam }}
              </p>
            </div>
          </div>

          <div
            class="rounded-2xl border border-purple-100 bg-purple-50 p-4"
          >
            <div
              class="grid grid-cols-1 gap-3 text-sm md:grid-cols-3"
            >
              <div>
                <p class="text-gray-400">
                  Tên ca
                </p>

                <p
                  class="mt-1 font-bold text-purple-700"
                >
                  {{ selectedShiftInfo.name }}
                </p>
              </div>

              <div>
                <p class="text-gray-400">
                  Thời gian
                </p>

                <p
                  class="mt-1 font-bold text-purple-700"
                >
                  {{ selectedShiftInfo.time }}
                </p>
              </div>

              <div>
                <p class="text-gray-400">
                  Giới hạn khám
                </p>

                <p
                  class="mt-1 font-bold text-purple-700"
                >
                  {{ selectedShiftInfo.limit }}
                  người
                </p>
              </div>
            </div>
          </div>

          <div>
            <label
              class="mb-2 block text-sm font-bold text-gray-700"
            >
              Phòng khám
              <span class="text-red-500">*</span>
            </label>

            <select
              v-model="form.phongKham"
              class="w-full rounded-xl border px-4 py-3 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
              :class="
                formErrors.phongKham
                  ? 'border-red-400'
                  : 'border-gray-200'
              "
            >
              <option value="">-- Chọn phòng khám --</option>
              <option
                v-for="room in rooms"
                :key="room.id"
                :value="room.soPhong + ' - ' + room.tenPhong"
              >
                {{ room.soPhong }} - {{ room.tenPhong }}
              </option>
            </select>

            <p
              v-if="formErrors.phongKham"
              class="mt-1 text-xs text-red-500"
            >
              {{ formErrors.phongKham }}
            </p>
          </div>

          <div>
            <label
              class="mb-2 block text-sm font-bold text-gray-700"
            >
              Trạng thái
              <span class="text-red-500">*</span>
            </label>

            <select
              v-model="form.trangThai"
              :disabled="!isEditing"
              class="w-full rounded-xl border px-4 py-3 text-sm outline-none transition focus:border-purple-400 focus:ring-2 focus:ring-purple-100"
              :class="
                formErrors.trangThai
                  ? 'border-red-400'
                  : 'border-gray-200'
              "
            >
              <option value="CHO_BAT_DAU">
                Chờ bắt đầu
              </option>

              <option value="DANG_KHAM">
                Đang khám
              </option>

              <option value="KET_THUC">
                Kết thúc
              </option>
            </select>

            <p
              v-if="!isEditing"
              class="mt-1 text-xs text-gray-400"
            >
              Lịch mới luôn bắt đầu ở trạng thái Chờ bắt đầu.
            </p>

            <p
              v-if="formErrors.trangThai"
              class="mt-1 text-xs text-red-500"
            >
              {{ formErrors.trangThai }}
            </p>
          </div>

          <div
            class="flex justify-end gap-3 border-t border-gray-100 pt-5"
          >
            <button
              type="button"
              class="rounded-xl border border-gray-200 px-5 py-3 text-sm font-bold text-gray-600 transition hover:bg-gray-50"
              :disabled="saving"
              @click="closeModal"
            >
              Hủy
            </button>

            <button
              type="submit"
              class="rounded-xl bg-purple-700 px-6 py-3 text-sm font-bold text-white shadow-lg transition hover:bg-purple-800 disabled:cursor-not-allowed disabled:opacity-60"
              :disabled="saving"
            >
              {{
                saving
                  ? 'Đang lưu...'
                  : isEditing
                    ? 'Cập nhật lịch'
                    : 'Thêm lịch'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>