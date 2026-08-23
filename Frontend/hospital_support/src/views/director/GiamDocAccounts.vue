<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { ref } from 'vue'
import axios from '../../services/api'

const props = defineProps({
  accounts: {
    type: Array,
    required: true,
    default: () => []
  }
})

const emit = defineEmits(['reload-accounts'])

const API_TAI_KHOAN =
  '/giam-doc/tai-khoan'

const updatingId = ref(null)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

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

function isDirector(account) {
  const role = String(
    account?.role ??
    account?.vaiTro ??
    ''
  )
    .trim()
    .toUpperCase()

  return (
    role === 'GIÁM ĐỐC' ||
    role === 'GIAM_DOC' ||
    role === 'GIAM DOC'
  )
}

async function toggleAccountStatus(account) {
  if (isDirector(account)) {
    showToast(
      'Không thể khóa tài khoản Giám đốc',
      'error'
    )
    return
  }

  const isActive =
    account.status === 'Hoạt động'

  const nextStatus = isActive ? 0 : 1

  const actionText = isActive
    ? 'khóa'
    : 'mở khóa'

  const confirmed = await confirm(
    `Bạn có chắc muốn ${actionText} tài khoản "${account.username}" không?`
  )

  if (!confirmed) {
    return
  }

  updatingId.value = account.id

  try {
    await axios.put(
      `${API_TAI_KHOAN}/${account.id}/trang-thai`,
      {
        trangThai: nextStatus
      }
    )

    showToast(
      isActive
        ? 'Khóa tài khoản thành công'
        : 'Mở khóa tài khoản thành công'
    )

    emit('reload-accounts')
  } catch (error) {
    console.error(
      'Lỗi cập nhật trạng thái tài khoản:',
      error
    )

    showToast(
      error.response?.data?.message ||
        'Không thể cập nhật trạng thái tài khoản',
      'error'
    )
  } finally {
    updatingId.value = null
  }
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <!-- Thông báo -->
    <div
      v-if="toast.show"
      class="fixed top-24 right-6 z-[99999] flex items-center gap-3 px-5 py-4 rounded-2xl shadow-2xl text-white font-semibold"
      :class="
        toast.type === 'success'
          ? 'bg-emerald-600'
          : 'bg-red-600'
      "
    >
      <span>
        {{ toast.type === 'success' ? '✅' : '⚠️' }}
      </span>

      <span>{{ toast.message }}</span>
    </div>

    <!-- Tiêu đề -->
    <div>
      <h2 class="text-2xl font-black text-gray-800">
        Quản lý bảo mật tài khoản
      </h2>

      <p class="text-sm text-gray-400">
        Khóa hoặc kích hoạt lại tài khoản bệnh nhân
        và các vai trò nhân viên y tế để bảo mật thông tin.
      </p>
    </div>

    <!-- Bảng tài khoản -->
    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden"
    >
      <div class="overflow-x-auto">
        <table
          class="w-full text-left border-collapse text-sm"
        >
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500"
            >
              <th class="py-3.5 px-6">
                Tên đăng nhập
              </th>

              <th class="py-3.5 px-6">
                Vai trò người dùng
              </th>

              <th class="py-3.5 px-6">
                Tên hiển thị
              </th>

              <th class="py-3.5 px-6 text-center">
                Trạng thái bảo mật
              </th>

              <th class="py-3.5 px-6 text-center">
                Hành động khóa
              </th>
            </tr>
          </thead>

          <tbody
            class="divide-y divide-gray-100 text-gray-700"
          >
            <tr
              v-for="account in accounts"
              :key="account.id"
              class="hover:bg-gray-50/20"
            >
              <td
                class="py-4 px-6 font-mono font-bold text-xs"
              >
                {{ account.username }}
              </td>

              <td
                class="py-4 px-6 font-medium text-gray-600"
              >
                {{ account.role }}
              </td>

              <td
                class="py-4 px-6 font-bold text-gray-800"
              >
                {{ account.name }}
              </td>

              <td class="py-4 px-6 text-center">
                <span
                  class="text-[10px] font-bold px-2 py-0.5 rounded-full"
                  :class="
                    account.status === 'Hoạt động'
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-rose-100 text-rose-800'
                  "
                >
                  {{ account.status }}
                </span>
              </td>

              <td class="py-4 px-6 text-center">
                <span
                  v-if="isDirector(account)"
                  class="inline-flex items-center text-xs font-bold py-1.5 px-3 rounded-lg bg-gray-100 text-gray-500 border border-gray-200"
                >
                  Không thể khóa
                </span>

                <button
                  v-else
                  type="button"
                  @click="toggleAccountStatus(account)"
                  :disabled="updatingId === account.id"
                  class="text-xs font-bold py-1.5 px-3 rounded-lg border transition-all disabled:opacity-50 disabled:cursor-not-allowed"
                  :class="
                    account.status === 'Hoạt động'
                      ? 'border-rose-200 text-rose-600 hover:bg-rose-50'
                      : 'border-emerald-200 text-emerald-600 hover:bg-emerald-50'
                  "
                >
                  <span
                    v-if="updatingId === account.id"
                  >
                    Đang xử lý...
                  </span>

                  <span v-else>
                    {{
                      account.status === 'Hoạt động'
                        ? 'Khóa Tài Khoản'
                        : 'Mở Khóa'
                    }}
                  </span>
                </button>
              </td>
            </tr>

            <tr v-if="accounts.length === 0">
              <td
                colspan="5"
                class="py-12 text-center text-gray-400"
              >
                Không có tài khoản nào.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>