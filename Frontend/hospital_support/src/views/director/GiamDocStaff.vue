<script setup>
import { computed, ref } from 'vue'
import axios from 'axios'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['reload-staff'])

const API_URL =
  'http://localhost:8080/api/bac-si/giam-doc/nhan-vien'

const showModal = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const isSaving = ref(false)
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
  trangThai: 1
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
  if (role === 'Bác sĩ chuyên khoa') {
    return 'BAC_SI'
  }

  if (role === 'Điều dưỡng hành chính') {
    return 'DIEU_DUONG'
  }

  if (role === 'Dược sĩ cấp phát') {
    return 'DUOC_SI'
  }

  if (role === 'Thủ kho dược phẩm') {
    return 'THU_KHO'
  }

  return role || 'BAC_SI'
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
    gioiTinh: employee.gender || 'Nam',
    diaChi: employee.address || '',
    ngaySinh: employee.ngaySinh || '',
    ngayLam: employee.ngayLam || '',
    soDienThoai: employee.phone || '',
    email: employee.email || '',
    matKhau: '',
    vaiTro: roleToCode(employee.role),
    trangThai:
      employee.status === 'Đang trực' ? 1 : 0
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
  if (!form.value.hoTen.trim()) {
    alert('Vui lòng nhập họ tên nhân viên')
    return false
  }

  if (!form.value.soDienThoai.trim()) {
    alert('Vui lòng nhập số điện thoại')
    return false
  }

  const phoneRegex = /^(0|\+84)[0-9]{9,10}$/

  if (
    !phoneRegex.test(
      form.value.soDienThoai.replace(/\s+/g, '')
    )
  ) {
    alert('Số điện thoại không đúng định dạng')
    return false
  }

  if (!form.value.email.trim()) {
    alert('Vui lòng nhập email')
    return false
  }

  const emailRegex =
    /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$/

  if (!emailRegex.test(form.value.email)) {
    alert('Email không đúng định dạng')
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
    trangThai: Number(form.value.trangThai)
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
  const confirmDelete = confirm(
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
        class="px-5 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl"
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
          class="w-full pl-11 pr-4 py-3 border border-gray-200 rounded-xl focus:outline-none focus:border-purple-500"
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
              <th class="py-4 px-5">ID</th>
              <th class="py-4 px-5">Họ tên</th>
              <th class="py-4 px-5">Email</th>
              <th class="py-4 px-5">Số điện thoại</th>
              <th class="py-4 px-5">Vai trò</th>
              <th class="py-4 px-5">Giới tính</th>
              <th class="py-4 px-5">Trạng thái</th>
              <th class="py-4 px-5 text-center">Hành động</th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">
            <tr
              v-for="employee in filteredStaff"
              :key="employee.id"
              class="hover:bg-gray-50"
            >
              <td class="py-4 px-5 font-bold">
                {{ employee.id }}
              </td>

              <td class="py-4 px-5 font-bold text-gray-800">
                {{ employee.name }}
              </td>

              <td class="py-4 px-5">
                {{ employee.email || 'Chưa cập nhật' }}
              </td>

              <td class="py-4 px-5">
                {{ employee.phone }}
              </td>

              <td class="py-4 px-5">
                {{ employee.role }}
              </td>

              <td class="py-4 px-5">
                {{ employee.gender || 'Chưa cập nhật' }}
              </td>

              <td class="py-4 px-5">
                <span
                  class="px-3 py-1 rounded-full text-xs font-bold"
                  :class="getStatusClass(employee.status)"
                >
                  {{
                    employee.status === 'Đang trực'
                      ? 'Hoạt động'
                      : 'Đã khóa'
                  }}
                </span>
              </td>

              <td class="py-4 px-5">
                <div class="flex justify-center gap-2">
                  <button
                    type="button"
                    @click="openEditModal(employee)"
                    class="w-9 h-9 rounded-lg bg-blue-50 text-blue-600 hover:bg-blue-100"
                    title="Sửa nhân viên"
                  >
                    <i class="bi bi-pencil-square"></i>
                  </button>

                  <button
                    type="button"
                    @click="deleteEmployee(employee)"
                    class="w-9 h-9 rounded-lg bg-red-50 text-red-600 hover:bg-red-100"
                    title="Xóa nhân viên"
                  >
                    <i class="bi bi-trash"></i>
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

    <!-- Form thêm/sửa -->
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
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                type="tel"
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500"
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
                class="w-full px-4 py-3 border rounded-xl"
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
                class="w-full px-4 py-3 border rounded-xl"
              />
            </div>

            <div>
              <label class="block font-semibold mb-2">
                Ngày vào làm
              </label>

              <input
                v-model="form.ngayLam"
                type="date"
                class="w-full px-4 py-3 border rounded-xl"
              />
            </div>
          </div>

          <div>
            <label class="block font-semibold mb-2">
              Địa chỉ
            </label>

            <textarea
              v-model="form.diaChi"
              rows="3"
              class="w-full px-4 py-3 border rounded-xl focus:outline-none focus:border-purple-500 resize-none"
              placeholder="Nhập địa chỉ nhân viên"
            ></textarea>
          </div>

          <div class="flex justify-end gap-3 pt-3">
            <button
              type="button"
              @click="closeModal"
              class="px-6 py-3 border border-gray-200 rounded-xl font-bold text-gray-600"
            >
              Hủy
            </button>

            <button
              type="submit"
              :disabled="isSaving"
              class="px-6 py-3 bg-purple-700 hover:bg-purple-800 disabled:bg-gray-400 text-white rounded-xl font-bold"
            >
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