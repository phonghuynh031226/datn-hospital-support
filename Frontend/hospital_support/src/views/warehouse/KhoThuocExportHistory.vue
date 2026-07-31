<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'

const exportHistory = ref([])
const loading = ref(false)

const API_XUAT_KHO = 'http://localhost:8080/api/xuat-kho'

async function loadExportHistory() {
  try {
    loading.value = true

    const res = await axios.get(API_XUAT_KHO)

    console.log('LỊCH SỬ XUẤT KHO:', res.data)

    exportHistory.value = res.data

  } catch (error) {
    console.error('Lỗi tải lịch sử xuất kho:', error)
  } finally {
    loading.value = false
  }
}

function formatDate(date) {
  if (!date) return ''

  return new Date(date).toLocaleString('vi-VN')
}

onMounted(() => {
  loadExportHistory()
})
</script>

<template>

  <div class="space-y-6">

    <!-- Tiêu đề -->
    <div>
      <h2 class="text-2xl font-black text-rose-800">
        Lịch sử xuất kho thuốc
      </h2>

      <p class="text-sm text-gray-400">
        Theo dõi lịch sử các lần xuất thuốc khỏi kho.
      </p>
    </div>


    <!-- Loading -->
    <div
      v-if="loading"
      class="bg-white p-8 rounded-2xl text-center text-gray-400"
    >
      Đang tải dữ liệu...
    </div>


    <!-- Bảng -->
    <div
      v-else
      class="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden"
    >

      <table class="w-full text-sm">

        <thead class="bg-gray-50">

          <tr>

            <th class="px-4 py-3 text-left">
              STT
            </th>

            <th class="px-4 py-3 text-left">
              Tên thuốc
            </th>

            <th class="px-4 py-3 text-left">
              Số lô
            </th>

            <th class="px-4 py-3 text-center">
              Số lượng xuất
            </th>

            <th class="px-4 py-3 text-left">
              Lý do
            </th>

            <th class="px-4 py-3 text-left">
              Ghi chú
            </th>

            <th class="px-4 py-3 text-left">
              Ngày xuất
            </th>

          </tr>

        </thead>


        <tbody>

          <tr
            v-for="(item, index) in exportHistory"
            :key="item.id"
            class="border-t hover:bg-gray-50"
          >

            <td class="px-4 py-3">
              {{ index + 1 }}
            </td>


            <td class="px-4 py-3 font-bold text-gray-800">
              {{ item.loThuoc?.thuoc?.tenThuoc }}
            </td>


            <td class="px-4 py-3">
              {{ item.loThuoc?.soLo }}
            </td>


            <td class="px-4 py-3 text-center font-bold text-red-600">
              {{ item.soLuongXuat }}
            </td>


            <td class="px-4 py-3">
              {{ item.lyDo }}
            </td>


            <td class="px-4 py-3">
              {{ item.ghiChu || '—' }}
            </td>


            <td class="px-4 py-3">
              {{ formatDate(item.ngayXuat) }}
            </td>

          </tr>


          <tr v-if="exportHistory.length === 0">

            <td
              colspan="7"
              class="px-4 py-10 text-center text-gray-400"
            >
              Chưa có lịch sử xuất kho.
            </td>

          </tr>

        </tbody>

      </table>

    </div>

  </div>

</template>