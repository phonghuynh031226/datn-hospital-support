<script setup>
import { computed, ref } from 'vue'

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
  headDoctor: '',
  description: '',
  status: 'HOAT_DONG'
})

const form = ref(emptyForm())

const filteredClinics = computed(() => {
  const keyword = searchText.value.trim().toLowerCase()

  if (!keyword) {
    return props.clinics
  }

  return props.clinics.filter(clinic => {
    return (
      String(clinic.name || '')
        .toLowerCase()
        .includes(keyword) ||
      String(clinic.headDoctor || '')
        .toLowerCase()
        .includes(keyword) ||
      String(clinic.description || '')
        .toLowerCase()
        .includes(keyword)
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
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
  showModal.value = true
}

function openEditModal(clinic) {
  isEditing.value = true
  editingId.value = clinic.id

  form.value = {
    id: clinic.id,
    name: clinic.name || '',
    price: clinic.price || '',
    headDoctor: clinic.headDoctor || '',
    description: clinic.description || '',
    status: clinic.status || 'HOAT_DONG'
  }

  showModal.value = true
}

function closeModal() {
  showModal.value = false
  isEditing.value = false
  editingId.value = null
  form.value = emptyForm()
}

function validateForm() {
  if (!form.value.name.trim()) {
    showToast('Vui lòng nhập tên chuyên khoa', 'error')
    return false
  }

  if (!form.value.headDoctor.trim()) {
    showToast('Vui lòng nhập trưởng khoa', 'error')
    return false
  }

  if (
    form.value.price === '' ||
    form.value.price === null ||
    Number(form.value.price) < 0
  ) {
    showToast('Giá khám phải lớn hơn hoặc bằng 0', 'error')
    return false
  }

  const duplicate = props.clinics.some(clinic => {
    const sameName =
      String(clinic.name || '').trim().toLowerCase() ===
      form.value.name.trim().toLowerCase()

    const differentClinic =
      !isEditing.value || clinic.id !== editingId.value

    return sameName && differentClinic
  })

  if (duplicate) {
    showToast('Tên chuyên khoa đã tồn tại', 'error')
    return false
  }

  return true
}

function generateId() {
  if (props.clinics.length === 0) {
    return 1
  }

  const ids = props.clinics.map(clinic =>
    Number(clinic.id || 0)
  )

  return Math.max(...ids) + 1
}

function saveClinic() {
  if (!validateForm()) {
    return
  }

  const clinicData = {
    id: isEditing.value
      ? editingId.value
      : generateId(),
    name: form.value.name.trim(),
    price: Number(form.value.price),
    headDoctor: form.value.headDoctor.trim(),
    description: form.value.description.trim(),
    status: form.value.status
  }

  let newClinics = []

  if (isEditing.value) {
    newClinics = props.clinics.map(clinic => {
      if (clinic.id === editingId.value) {
        return clinicData
      }

      return clinic
    })

    showToast('Cập nhật chuyên khoa thành công')
  } else {
    newClinics = [
      ...props.clinics,
      clinicData
    ]

    showToast('Thêm chuyên khoa thành công')
  }

  emit('update-clinics', newClinics)
  closeModal()
}

function deleteClinic(clinic) {
  const result = confirm(
    `Bạn có chắc muốn xóa chuyên khoa "${clinic.name}" không?`
  )

  if (!result) {
    return
  }

  const newClinics = props.clinics.filter(
    item => item.id !== clinic.id
  )

  emit('update-clinics', newClinics)
  showToast('Xóa chuyên khoa thành công')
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
      class="fixed top-5 right-5 z-[9999] px-5 py-4 rounded-2xl shadow-2xl text-white font-semibold"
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
        class="px-5 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl transition"
      >
        <i class="bi bi-plus-circle mr-2"></i>
        Thêm chuyên khoa
      </button>
    </div>

    <!-- Thống kê -->
    <div class="grid md:grid-cols-3 gap-4">
      <div
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-sm"
      >
        <p class="text-sm text-gray-400">
          Tổng chuyên khoa
        </p>

        <p class="text-3xl font-black text-purple-700 mt-2">
          {{ clinics.length }}
        </p>
      </div>

      <div
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-sm"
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
        class="bg-white border border-gray-100 rounded-2xl p-5 shadow-sm"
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
      class="bg-white border border-gray-100 rounded-2xl p-4 shadow-sm"
    >
      <div class="relative">
        <i
          class="bi bi-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
        ></i>

        <input
          v-model="searchText"
          type="text"
          placeholder="Tìm theo tên chuyên khoa hoặc trưởng khoa..."
          class="w-full pl-11 pr-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
        />
      </div>
    </div>

    <!-- Danh sách chuyên khoa -->
    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden"
    >
      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 text-gray-500"
            >
              <th class="py-4 px-5">STT</th>
              <th class="py-4 px-5">Tên chuyên khoa</th>
              <th class="py-4 px-5">Trưởng khoa</th>
              <th class="py-4 px-5">Giá khám</th>
              <th class="py-4 px-5">Mô tả</th>
              <th class="py-4 px-5">Trạng thái</th>
              <th class="py-4 px-5 text-center">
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
              <td class="py-4 px-5 font-bold text-gray-600">
                {{ index + 1 }}
              </td>

              <td class="py-4 px-5">
                <div class="flex items-center gap-3">
                  <div
                    class="w-10 h-10 rounded-xl bg-purple-100 text-purple-700 flex items-center justify-center"
                  >
                    <i class="bi bi-hospital"></i>
                  </div>

                  <span class="font-bold text-gray-800">
                    {{ clinic.name }}
                  </span>
                </div>
              </td>

              <td class="py-4 px-5 text-gray-600">
                {{ clinic.headDoctor || 'Chưa cập nhật' }}
              </td>

              <td class="py-4 px-5 font-bold text-purple-700">
                {{ formatPrice(clinic.price) }}
              </td>

              <td class="py-4 px-5 text-gray-500 max-w-xs">
                <p class="line-clamp-2">
                  {{
                    clinic.description ||
                    'Chưa có mô tả'
                  }}
                </p>
              </td>

              <td class="py-4 px-5">
                <span
                  class="px-3 py-1 rounded-full text-xs font-bold"
                  :class="getStatusClass(clinic.status)"
                >
                  {{ getStatusText(clinic.status) }}
                </span>
              </td>

              <td class="py-4 px-5">
                <div class="flex justify-center gap-2">
                  <button
                    type="button"
                    @click="openEditModal(clinic)"
                    class="w-9 h-9 rounded-lg bg-blue-50 text-blue-600 hover:bg-blue-100 transition"
                    title="Sửa chuyên khoa"
                  >
                    <i class="bi bi-pencil-square"></i>
                  </button>

                  <button
                    type="button"
                    @click="deleteClinic(clinic)"
                    class="w-9 h-9 rounded-lg bg-red-50 text-red-600 hover:bg-red-100 transition"
                    title="Xóa chuyên khoa"
                  >
                    <i class="bi bi-trash"></i>
                  </button>
                </div>
              </td>
            </tr>

            <tr v-if="filteredClinics.length === 0">
              <td
                colspan="7"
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

    <!-- Modal thêm/sửa -->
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
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
            />
          </div>

          <div class="grid md:grid-cols-2 gap-5">
            <div>
              <label class="block font-semibold mb-2">
                Trưởng khoa
                <span class="text-red-500">*</span>
              </label>

              <input
                v-model="form.headDoctor"
                type="text"
                placeholder="Nhập tên trưởng khoa"
                class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
              />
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
                class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
              />
            </div>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Trạng thái
            </label>

            <select
              v-model="form.status"
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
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
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500 resize-none"
            ></textarea>
          </div>

          <div
            class="flex justify-end gap-3 pt-4 border-t border-gray-100"
          >
            <button
              type="button"
              @click="closeModal"
              class="px-6 py-3 border border-gray-200 rounded-xl font-bold text-gray-600 hover:bg-gray-50"
            >
              Hủy
            </button>

            <button
              type="submit"
              class="px-6 py-3 bg-purple-700 hover:bg-purple-800 text-white rounded-xl font-bold"
            >
              <i
                class="bi mr-2"
                :class="
                  isEditing
                    ? 'bi-check-circle'
                    : 'bi-plus-circle'
                "
              ></i>

              {{
                isEditing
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