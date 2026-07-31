<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'

const canLamSangList = ref([])
const loading = ref(false)
const errorMsg = ref('')
const selectedRoomMap = ref({})
const noteMap = ref({})

const availableRooms = [
  'Phòng Xét nghiệm 101 (Tầng 1)',
  'Phòng Xét nghiệm Huyết học 102',
  'Phòng X-Quang 201 (Tầng 2)',
  'Phòng Siêu âm 202 (Tầng 2)',
  'Phòng Đo điện tim (ECG) 203',
  'Phòng Chụp CT Scanner 301',
  'Phòng Nội soi 302'
]

onMounted(() => {
  fetchCanLamSang()
})

async function fetchCanLamSang() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await axios.get('http://localhost:8080/api/dieu-duong/can-lam-sang')
    canLamSangList.value = res.data
    // Initialize default selection map
    res.data.forEach(item => {
      if (item.phongThucHien) {
        selectedRoomMap.value[item.yeuCauId] = item.phongThucHien
      } else {
        selectedRoomMap.value[item.yeuCauId] = availableRooms[0]
      }
      noteMap.value[item.yeuCauId] = item.ghiChu || ''
    })
  } catch (err) {
    console.error('Lỗi khi lấy danh sách điều phối cận lâm sàng:', err)
    errorMsg.value = 'Không thể tải danh sách chỉ định cận lâm sàng!'
  } finally {
    loading.value = false
  }
}

async function handleDieuPhoi(yeuCauId) {
  const room = selectedRoomMap.value[yeuCauId]
  const note = noteMap.value[yeuCauId]

  if (!room) {
    alert('Vui lòng chọn phòng cận lâm sàng!')
    return
  }

  try {
    await axios.put(`http://localhost:8080/api/dieu-duong/dieu-phoi-can-lam-sang/${yeuCauId}`, {
      phongThucHien: room,
      ghiChu: note
    })
    alert('✅ Điều phối bệnh nhân sang phòng cận lâm sàng thành công!')
    await fetchCanLamSang()
  } catch (err) {
    alert(err.response?.data?.message || 'Có lỗi xảy ra khi điều phối cận lâm sàng!')
  }
}

async function handleHuyDieuPhoi(yeuCauId) {
  if (confirm('Bạn có chắc chắn muốn hủy điều phối phòng cận lâm sàng này?')) {
    try {
      await axios.delete(`http://localhost:8080/api/dieu-duong/dieu-phoi-can-lam-sang/${yeuCauId}`)
      alert('Đã hủy điều phối thành công!')
      await fetchCanLamSang()
    } catch (err) {
      alert(err.response?.data?.message || 'Có lỗi xảy ra khi hủy điều phối!')
    }
  }
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 bg-gray-50 min-h-[calc(100vh-112px)] animate-fade-in">
    <!-- HEADER -->
    <div class="bg-white p-6 rounded-3xl border border-gray-200 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
      <div>
        <div class="flex items-center gap-2">
          <span class="p-2.5 bg-amber-50 text-amber-600 rounded-2xl text-xl">
            <i class="bi bi-signpost-split-fill"></i>
          </span>
          <h2 class="text-xl font-black text-gray-800">Điều phối bệnh nhân sang phòng cận lâm sàng</h2>
        </div>
        <p class="text-xs text-gray-500 mt-1">Chỉ định phòng thực hiện xét nghiệm, X-Quang, siêu âm cho bệnh nhân theo đúng lệnh của bác sĩ.</p>
      </div>

      <button 
        @click="fetchCanLamSang" 
        class="px-4 py-2.5 bg-indigo-50 text-indigo-700 hover:bg-indigo-100 font-bold text-xs rounded-xl transition-all flex items-center gap-2"
      >
        <i class="bi bi-arrow-clockwise text-sm"></i> Làm mới danh sách
      </button>
    </div>

    <!-- MAIN CONTENT TABLE -->
    <div class="bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden flex flex-col">
      <div class="p-6 border-b border-gray-100 bg-gray-50/50 flex items-center justify-between">
        <h3 class="text-sm font-bold text-gray-700 uppercase tracking-wider flex items-center gap-2">
          <i class="bi bi-list-check text-indigo-600"></i> Danh sách chỉ định cận lâm sàng ({{ canLamSangList.length }})
        </h3>
      </div>

      <div v-if="loading" class="p-12 text-center text-gray-400">
        <i class="bi bi-arrow-repeat text-3xl animate-spin block mb-2"></i>
        <p class="text-sm font-medium">Đang tải danh sách chỉ định...</p>
      </div>

      <div v-else-if="errorMsg" class="p-12 text-center text-rose-500">
        <i class="bi bi-exclamation-triangle text-3xl block mb-2"></i>
        <p class="text-sm font-bold">{{ errorMsg }}</p>
      </div>

      <div v-else-if="canLamSangList.length === 0" class="p-16 text-center text-gray-400">
        <i class="bi bi-check-circle text-4xl block mb-2 text-gray-300"></i>
        <p class="text-sm font-bold">Hiện tại không có chỉ định cận lâm sàng nào cần điều phối</p>
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left text-xs border-collapse">
          <thead>
            <tr class="bg-gray-100/70 text-gray-500 font-bold uppercase text-[11px] border-b border-gray-200">
              <th class="p-4">STT / ID</th>
              <th class="p-4">Bệnh nhân</th>
              <th class="p-4">Dịch vụ chỉ định</th>
              <th class="p-4">Bác sĩ chỉ định</th>
              <th class="p-4">Trạng thái</th>
              <th class="p-4">Phòng cận lâm sàng</th>
              <th class="p-4">Ghi chú</th>
              <th class="p-4 text-center">Thao tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700 font-medium">
            <tr v-for="(item, index) in canLamSangList" :key="item.yeuCauId" class="hover:bg-gray-50/50 transition-colors">
              <td class="p-4 font-bold text-gray-500">#{{ index + 1 }} (Yêu cầu {{ item.yeuCauId }})</td>
              <td class="p-4">
                <div class="font-bold text-gray-800 text-sm">{{ item.hoTenBenhNhan }}</div>
                <div class="text-[11px] text-gray-400">SĐT: {{ item.soDienThoai || 'N/A' }} | GT: {{ item.gioiTinh }}</div>
              </td>
              <td class="p-4">
                <span class="font-bold text-indigo-700 bg-indigo-50 px-2.5 py-1 rounded-lg">
                  {{ item.tenDichVu }}
                </span>
              </td>
              <td class="p-4 font-semibold text-gray-600">{{ item.tenBacSiChiDinh }}</td>
              <td class="p-4">
                <span 
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold inline-flex items-center gap-1"
                  :class="item.phongThucHien ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-amber-50 text-amber-700 border border-amber-200'"
                >
                  <i class="bi" :class="item.phongThucHien ? 'bi-check-circle-fill' : 'bi-clock-fill'"></i>
                  {{ item.phongThucHien ? 'Đã điều phối' : 'Chờ điều phối' }}
                </span>
              </td>
              <td class="p-4">
                <select 
                  v-model="selectedRoomMap[item.yeuCauId]" 
                  class="w-full p-2 border border-gray-200 rounded-xl text-xs focus:ring-2 focus:ring-indigo-200 focus:outline-none bg-white font-medium"
                >
                  <option v-for="r in availableRooms" :key="r" :value="r">{{ r }}</option>
                </select>
              </td>
              <td class="p-4">
                <input 
                  v-model="noteMap[item.yeuCauId]"
                  type="text" 
                  placeholder="Ghi chú hướng dẫn..." 
                  class="w-full p-2 border border-gray-200 rounded-xl text-xs focus:ring-2 focus:ring-indigo-200 focus:outline-none"
                />
              </td>
              <td class="p-4 text-center">
                <div class="flex items-center justify-center gap-2">
                  <button 
                    @click="handleDieuPhoi(item.yeuCauId)" 
                    class="px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl shadow-sm text-xs transition-all flex items-center gap-1"
                  >
                    <i class="bi bi-send-fill text-[10px]"></i> Điều phối
                  </button>

                  <button 
                    v-if="item.phongThucHien"
                    @click="handleHuyDieuPhoi(item.yeuCauId)" 
                    class="p-1.5 bg-rose-50 hover:bg-rose-100 text-rose-600 font-bold rounded-xl transition-all"
                    title="Hủy điều phối"
                  >
                    <i class="bi bi-x-lg"></i>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
