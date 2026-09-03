<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { computed, onMounted, ref } from 'vue'
import axios from '../../services/api'

const props = defineProps({
  doctorsList: {
    type: Array,
    required: true,
    default: () => []
  }
})

const API_BIO =
  '/bio-bac-si'

const bioList = ref([])
const searchText = ref('')
const showModal = ref(false)
const selectedDoctor = ref(null)
const isSaving = ref(false)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

const bioForm = ref({
  bioId: null,
  maTaiKhoan: null,
  name: '',
  bio: ''
})

const displayedDoctors = computed(() => {
  const keyword = searchText.value
    .trim()
    .toLowerCase()

  const doctors = props.doctorsList.map(doctor => {
    const savedBio = bioList.value.find(
      item =>
        Number(item.maTaiKhoan) ===
        Number(doctor.maTaiKhoan)
    )

    return {
      ...doctor,
      bioId: savedBio?.id || null,
      bio: savedBio?.noiDung || '',
      maTaiKhoan:
        doctor.maTaiKhoan || savedBio?.maTaiKhoan
    }
  })

  if (!keyword) {
    return doctors
  }

  return doctors.filter(doctor =>
    String(doctor.name || '')
      .toLowerCase()
      .includes(keyword) ||
    String(doctor.specialty || '')
      .toLowerCase()
      .includes(keyword) ||
    String(doctor.bio || '')
      .toLowerCase()
      .includes(keyword)
  )
})

onMounted(() => {
  loadBioList()
})

async function loadBioList() {
  try {
    const response = await axios.get(API_BIO)
    bioList.value = response.data || []
  } catch (error) {
    console.error(error)

    showToast(
      error.response?.data?.message ||
        'Không thể tải danh sách Bio bác sĩ',
      'error'
    )
  }
}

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

function openBioModal(doctor) {
  if (!doctor.maTaiKhoan) {
    showToast(
      'Bác sĩ chưa có mã tài khoản',
      'error'
    )
    return
  }

  selectedDoctor.value = doctor

  bioForm.value = {
    bioId: doctor.bioId,
    maTaiKhoan: doctor.maTaiKhoan,
    name: doctor.name,
    bio: doctor.bio || ''
  }

  showModal.value = true
}

function closeModal() {
  showModal.value = false
  selectedDoctor.value = null

  bioForm.value = {
    bioId: null,
    maTaiKhoan: null,
    name: '',
    bio: ''
  }
}

async function saveDoctorBio() {
  if (!bioForm.value.bio.trim()) {
    showToast(
      'Vui lòng nhập nội dung Bio',
      'error'
    )
    return
  }

  isSaving.value = true

  try {
    await axios.put(
      `${API_BIO}/tai-khoan/${bioForm.value.maTaiKhoan}`,
      {
        maTaiKhoan: bioForm.value.maTaiKhoan,
        noiDung: bioForm.value.bio.trim()
      }
    )

    showToast(
      bioForm.value.bioId
        ? 'Cập nhật Bio thành công'
        : 'Thêm Bio thành công'
    )

    closeModal()
    await loadBioList()
  } catch (error) {
    console.error(error)

    showToast(
      error.response?.data?.message ||
        'Không thể lưu Bio bác sĩ',
      'error'
    )
  } finally {
    isSaving.value = false
  }
}

async function deleteDoctorBio(doctor) {
  if (!doctor.bioId) {
    showToast(
      'Bác sĩ này chưa có Bio để xóa',
      'error'
    )
    return
  }

  const confirmed = await confirm(
    `Bạn có chắc muốn xóa Bio của bác sĩ "${doctor.name}" không?`
  )

  if (!confirmed) {
    return
  }

  try {
    await axios.delete(
      `${API_BIO}/${doctor.bioId}`
    )

    showToast('Xóa Bio bác sĩ thành công')
    await loadBioList()
  } catch (error) {
    console.error(error)

    showToast(
      error.response?.data?.message ||
        'Không thể xóa Bio bác sĩ',
      'error'
    )
  }
}
</script>

<template>
  <div class="space-y-6">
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

    <div>
      <h2 class="text-2xl font-black text-gray-800">
        Quản lý Bio bác sĩ
      </h2>

      <p class="text-sm text-gray-400 mt-1">
        Xem, thêm, sửa và xóa thông tin giới thiệu
        của bác sĩ chuyên khoa.
      </p>
    </div>

    <div
      class="bg-white rounded-2xl border border-gray-100 p-4 shadow-xs"
    >
      <div class="relative">
        <i
          class="bi bi-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
        ></i>

        <input
          v-model="searchText"
          type="text"
          placeholder="Tìm theo tên bác sĩ, chuyên khoa hoặc nội dung Bio..."
          class="w-full pl-11 pr-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
        />
      </div>
    </div>

    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden"
    >
      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 text-gray-500"
            >
              <th class="py-3.5 px-4 whitespace-nowrap">ID</th>
              <th class="py-3.5 px-4 whitespace-nowrap">Họ và tên</th>
              <th class="py-3.5 px-4 whitespace-nowrap">Chuyên khoa</th>
              <th class="py-3.5 px-4">
                Tiểu sử/Bio
              </th>
              <th class="py-3.5 px-4 text-center whitespace-nowrap">
                Hành động
              </th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">
            <tr
              v-for="doctor in displayedDoctors"
              :key="doctor.id"
              class="hover:bg-gray-50"
            >
              <td class="py-4 px-5 font-bold">
                {{ doctor.id }}
              </td>

              <td class="py-4 px-5 font-bold text-gray-800">
                {{ doctor.name }}
              </td>

              <td class="py-4 px-5 text-primary-700 font-semibold">
                {{
                  doctor.specialty ||
                  'Chưa phân khoa'
                }}
              </td>

              <td class="py-4 px-5 max-w-xl">
                <p
                  class="line-clamp-3 text-gray-600 leading-relaxed"
                >
                  {{
                    doctor.bio ||
                    'Chưa cập nhật Bio.'
                  }}
                </p>
              </td>

              <td class="py-4 px-5">
                <div class="flex justify-center gap-2">
                  <button
                    type="button"
                    @click="openBioModal(doctor)"
                    class="px-3 py-2 rounded-lg bg-blue-50 text-blue-600 hover:bg-blue-100 font-semibold"
                  >
                    <i
                      class="bi bi-pencil-square mr-1"
                    ></i>

                    {{
                      doctor.bioId
                        ? 'Sửa'
                        : 'Thêm'
                    }}
                  </button>

                  <button
                    v-if="doctor.bioId"
                    type="button"
                    @click="deleteDoctorBio(doctor)"
                    class="px-3 py-2 rounded-lg bg-red-50 text-red-600 hover:bg-red-100 font-semibold"
                  >
                    <i class="bi bi-trash mr-1"></i>
                    Xóa
                  </button>
                </div>
              </td>
            </tr>

            <tr v-if="displayedDoctors.length === 0">
              <td
                colspan="5"
                class="py-12 text-center text-gray-400"
              >
                Không có bác sĩ chuyên khoa nào.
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
        class="bg-white rounded-3xl w-full max-w-2xl shadow-2xl"
      >
        <div
          class="flex items-center justify-between px-6 py-5 border-b"
        >
          <div>
            <h3 class="text-xl font-black">
              {{
                bioForm.bioId
                  ? 'Cập nhật Bio bác sĩ'
                  : 'Thêm Bio bác sĩ'
              }}
            </h3>

            <p class="text-sm text-gray-400 mt-1">
              Bác sĩ:
              <strong class="text-primary-700">
                {{ bioForm.name }}
              </strong>
            </p>
          </div>

          <button
            type="button"
            @click="closeModal"
            class="text-gray-400 hover:text-red-500"
          >
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form
          @submit.prevent="saveDoctorBio"
          class="p-6 space-y-5"
        >
          <div>
            <label class="block font-semibold mb-2">
              Nội dung Bio
              <span class="text-red-500">*</span>
            </label>

            <textarea
              v-model="bioForm.bio"
              rows="10"
              placeholder="Nhập học hàm, học vị, kinh nghiệm, chuyên môn, quá trình công tác..."
              class="w-full px-4 py-3 border border-gray-200 rounded-xl focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 resize-none"
            ></textarea>
          </div>

          <div class="flex justify-end gap-3">
            <button
              type="button"
              @click="closeModal"
              class="px-6 py-3 border rounded-xl font-bold hover:bg-gray-50 transition"
            >
              Hủy
            </button>

            <button
              type="submit"
              :disabled="isSaving"
              class="px-6 py-3 bg-primary-700 hover:bg-primary-800 text-white rounded-xl font-bold disabled:bg-gray-400 transition"
            >
              {{
                isSaving
                  ? 'Đang lưu...'
                  : 'Lưu Bio'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>