<script setup>
import axios from 'axios'
<<<<<<< HEAD
import { ref, computed, watch  } from 'vue'

const showDestroyModal = ref(false)
const emit = defineEmits(['refresh-stock'])


function openDestroyModal() {
    showDestroyModal.value = true
}

function closeDestroyModal() {
    showDestroyModal.value = false    
}

async function confirmDestroy() {

    if (!selectedMedicine.value) {
        alert("Vui lòng chọn thuốc!")
        return
    }

    if (destroyQuantity.value <= 0) {
        alert("Nhập số lượng hợp lệ!")
        return
    }

   if (destroyQuantity.value > selectedMedicine.value.soLuongTon) {
        alert("Số lượng hủy lớn hơn tồn kho!")
        return
    }

    try {

        const body = {
            loThuoc: {
                id: selectedMedicine.value.id
            },
            nhanVien: {
                id: 1
            },
               soLuongXuat: Number(destroyQuantity.value),
            lyDo: "HET_HAN",
            ghiChu: destroyNote.value
        }

        await axios.post(
            "http://localhost:8080/api/xuat-kho",
            body
        )

        alert("Xuất thuốc thành công")

        // Đóng modal
        closeDestroyModal()

        // Reset form
        selectedMedicine.value = null
        destroyQuantity.value = 0
        destroyNote.value = ''

        // 🔥 Báo Dashboard tải lại dữ liệu kho
        emit('refresh-stock')

    } catch (e) {

        console.error("Lỗi xuất thuốc:", e)

        alert(
            e.response?.data?.message ||
            "Xuất thuốc thất bại"
        )
    }
}



const filterType = ref('all')
const expiredFilter = ref('all')
const nearExpiryFilter = ref('6month')
const selectedMedicine = ref(null)
const destroyQuantity = ref(0)
const destroyNote = ref('')

watch(selectedMedicine, (value) => {
    console.log("ID:", value?.id)
    console.log("Tên thuốc:", value?.tenThuoc)
    console.log("HSD:", value?.hanSuDung)
    console.log("Số lượng:", value?.soLuongConLai)
// console.log("THUỐC ĐƯỢC CHỌN:", JSON.stringify(value, null, 2))

    console.log(value)
})

const filteredList = computed(() => {
  const today = new Date()

  return props.stock.filter(item => {
    const exp = new Date(item.hanSuDung)

    switch (filterType.value) {
      case 'expired':
        return exp <= today

      case '1month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 1)
        return exp > today && exp <= limit
      }

      case '3month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 3)
        return exp > today && exp <= limit
      }

      case '6month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 6)
        return exp > today && exp <= limit
      }

      default:
        return true
    }
  })
})
=======
import { ref, computed, watch, onMounted } from 'vue'
>>>>>>> develop

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['refresh-stock'])

const currentTab = ref('report') // 'report' or 'export'

/* ==========================================
          TAB 1: EXPIRY REPORT STATE
========================================== */
const showDestroyModal = ref(false)
const expiredFilter = ref('all')
const nearExpiryFilter = ref('6month')
const selectedMedicine = ref(null)
const destroyQuantity = ref(0)
const destroyNote = ref('')

function openDestroyModal() {
  showDestroyModal.value = true
}

function closeDestroyModal() {
  showDestroyModal.value = false    
}

async function confirmDestroy() {
  if (!selectedMedicine.value) {
    alert("Vui lòng chọn thuốc!")
    return
  }

  if (destroyQuantity.value <= 0) {
    alert("Nhập số lượng hợp lệ!")
    return
  }

  if (destroyQuantity.value > selectedMedicine.value.soLuongConLai) {
    alert("Số lượng hủy lớn hơn tồn kho!")
    return
  }

  try {
    const body = {
      loThuoc: {
        id: selectedMedicine.value.id
      },
      nhanVien: {
        id: 26
      },
      soLuongXuat: Number(destroyQuantity.value),
      lyDo: "HET_HAN",
      ghiChu: destroyNote.value
    }

    await axios.post(
      "/api/xuat-kho",
      body
    )

    alert("Xuất thuốc thành công")

    closeDestroyModal()

    // Reset form
    selectedMedicine.value = null
    destroyQuantity.value = 0
    destroyNote.value = ''

    emit('refresh-stock')
  } catch (e) {
    console.error("Lỗi xuất thuốc:", e)
    alert(
      e.response?.data?.message ||
      "Xuất thuốc thất bại"
    )
  }
}

const allLots = computed(() => {
  const list = []
  props.stock.forEach(medicine => {
    if (medicine.lots && Array.isArray(medicine.lots)) {
      medicine.lots.forEach(lot => {
        if (Number(lot.soLuongConLai || 0) > 0) {
          list.push({
            ...lot,
            tenThuoc: medicine.tenThuoc,
            donViTinh: medicine.donViTinh
          })
        }
      })
    }
  })
  return list
})

const expiredList = computed(() => {
  const today = new Date()

  return allLots.value.filter(item => {
    if (!item.hanSuDung) return false
    const exp = new Date(item.hanSuDung)

    if (exp > today) return false

    if (expiredFilter.value === 'all') return true

    if (expiredFilter.value === '30day') {
      const before30 = new Date(today)
      before30.setDate(before30.getDate() - 30)
      return exp >= before30
    }

    if (expiredFilter.value === '90day') {
      const before90 = new Date(today)
      before90.setDate(before90.getDate() - 90)
      return exp >= before90
    }

    return true
  })
})

const nearExpiryList = computed(() => {
  const today = new Date()

  return allLots.value.filter(item => {
    if (!item.hanSuDung) return false
    const exp = new Date(item.hanSuDung)

    if (exp <= today) return false

    const limit = new Date(today)

    switch (nearExpiryFilter.value) {
      case '1month':
        limit.setMonth(limit.getMonth() + 1)
        break

      case '3month':
        limit.setMonth(limit.getMonth() + 3)
        break

      case '6month':
        limit.setMonth(limit.getMonth() + 6)
        break

      default:
        return true
    }

    return exp <= limit
  })
})

/* ==========================================
          TAB 2: EXPORT HISTORY STATE
========================================== */
const exportHistory = ref([])
const loadingExport = ref(false)

const API_XUAT_KHO = '/api/xuat-kho'

async function loadExportHistory() {
  try {
    loadingExport.value = true
    const res = await axios.get(API_XUAT_KHO)
    exportHistory.value = res.data
    console.log('LỊCH SỬ XUẤT KHO:', res.data)
  } catch (error) {
    console.error('Lỗi tải lịch sử xuất kho:', error)
  } finally {
    loadingExport.value = false
  }
}

// Watch tab change to load export history
watch(currentTab, (newTab) => {
  if (newTab === 'export') {
    loadExportHistory()
  }
})

// Initial load if tab is export
onMounted(() => {
  if (currentTab.value === 'export') {
    loadExportHistory()
  }
})

/* ==========================================
                COMMON FORMAT
========================================== */
function formatDate(date) {
  if (!date) return ''
  return new Date(date).toLocaleDateString('vi-VN')
}

function formatDateTime(date) {
  if (!date) return ''
  return new Date(date).toLocaleString('vi-VN')
}
</script>

<template>
  <div class="space-y-6 animate-fade-in text-xs">

    <!-- HEADER -->
    <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-rose-800">Báo cáo & Lịch sử xuất kho</h2>
        <p class="text-sm text-gray-400">Theo dõi thuốc hết hạn, cận hạn sử dụng và lịch sử xuất hủy thuốc khỏi kho.</p>
      </div>
    </div>

    <!-- TABS CONTROLLER -->
    <div class="flex border-b border-gray-150 gap-6 text-sm">
      <button
        @click="currentTab = 'report'"
        class="pb-3 font-bold transition-all relative"
        :class="currentTab === 'report' ? 'text-amber-850' : 'text-gray-400 hover:text-gray-600'"
      >
        <i class="bi bi-calendar-x mr-1.5 text-rose-600"></i>Báo cáo hết hạn & cận hạn
        <span
          v-if="currentTab === 'report'"
          class="absolute bottom-0 left-0 right-0 h-0.5 bg-amber-700 rounded-full"
        ></span>
      </button>
      <button
        @click="currentTab = 'export'"
        class="pb-3 font-bold transition-all relative"
        :class="currentTab === 'export' ? 'text-amber-850' : 'text-gray-400 hover:text-gray-600'"
      >
        <i class="bi bi-clock-history mr-1.5 text-blue-600"></i>Lịch sử xuất kho
        <span
          v-if="currentTab === 'export'"
          class="absolute bottom-0 left-0 right-0 h-0.5 bg-amber-700 rounded-full"
        ></span>
      </button>
    </div>

    <!-- TAB 1: REPORT CONTENT -->
    <div v-if="currentTab === 'report'" class="grid grid-cols-1 md:grid-cols-2 gap-8">
      
      <!-- Hết hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-red-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-red-700 border-b pb-2 flex items-center justify-between border-red-50">
          <span>🚨 ĐÃ HẾT HẠN SỬ DỤNG</span>
          <div class="flex items-center gap-2">
            <span class="text-xs font-black px-2 py-0.5 bg-red-100 rounded text-red-800">
              Cần xử lý hủy
            </span>
            <button
              @click="openDestroyModal"
              class="px-3 py-1 rounded-lg bg-red-600 text-white text-xs hover:bg-red-700 font-bold"
            >
              Xuất thuốc hủy
            </button>
          </div>
        </h3>
        
        <div class="flex items-center justify-between">
          <span class="text-gray-400 font-semibold">Bộ lọc HSD:</span>
          <select
            v-model="expiredFilter"
            class="border rounded-lg px-2 py-1 text-sm bg-white"
          >
            <option value="all">Tất cả</option>
            <option value="30day">30 ngày gần đây</option>
            <option value="90day">90 ngày gần đây</option>
          </select>
        </div>

        <div class="divide-y divide-gray-50 max-h-[350px] overflow-y-auto pr-1">
          <div
            v-for="med in expiredList"
            :key="med.id"
            class="py-3 flex justify-between items-center"
          >
            <div>
              <h4 class="text-sm font-bold text-gray-800">
                {{ med.tenThuoc }}
              </h4>
              <p class="text-xs text-gray-450">Số lô: <span class="font-semibold text-blue-600">{{ med.soLo }}</span></p>
            </div>
            <div class="text-right space-y-1">
              <p class="text-xs font-bold text-red-600">
                HSD: {{ formatDate(med.hanSuDung) }}
              </p>
              <p class="text-xs text-gray-500">
                Số lượng: <b class="text-red-500">{{ med.soLuongConLai }}</b>
              </p>
            </div>
          </div>

          <div
            v-if="expiredList.length === 0"
            class="py-8 text-center text-gray-400 italic"
          >
            Tuyệt vời! Hiện tại không có loại thuốc nào bị hết hạn sử dụng.
          </div>
        </div>
      </div>

      <!-- Cận hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-amber-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-amber-700 border-b pb-2 flex items-center justify-between border-amber-50">
          <span>⏳ CẬN HẠN SỬ DỤNG (DƯỚI 6 THÁNG)</span>
          <span class="text-xs font-black px-2 py-0.5 bg-amber-100 rounded text-amber-800 font-bold">Ưu tiên xuất kê</span>
        </h3>
        
        <div class="flex items-center justify-between">
          <span class="text-gray-400 font-semibold">Khoảng thời gian:</span>
          <select
            v-model="nearExpiryFilter"
            class="border rounded-lg px-2 py-1 text-sm bg-white"
          >
            <option value="1month">Dưới 1 tháng</option>
            <option value="3month">Dưới 3 tháng</option>
            <option value="6month">Dưới 6 tháng</option>
          </select>
        </div>

        <div class="divide-y divide-gray-50 max-h-[350px] overflow-y-auto pr-1">
          <div v-for="med in nearExpiryList" :key="med.id" class="py-3 flex justify-between items-center">
            <div>
              <h4 class="text-sm font-bold text-gray-800">{{ med.tenThuoc }}</h4>
              <p class="text-xs text-gray-450">Số lô: <span class="font-semibold text-blue-600">{{ med.soLo }}</span></p>
            </div>
            <div class="text-right space-y-1">
              <p class="text-xs font-bold text-orange-700">
                HSD: {{ formatDate(med.hanSuDung) }}
              </p>
              <p class="text-xs text-gray-500">
                Số lượng: <b class="text-amber-600">{{ med.soLuongConLai }}</b>
              </p>
            </div>
          </div>

          <div v-if="nearExpiryList.length === 0" class="py-8 text-center text-gray-400 italic">
            Không có thuốc cận hạn sử dụng nào trong khoảng thời gian đã chọn.
          </div>
        </div>
      </div>

    </div>

    <!-- TAB 2: EXPORT HISTORY CONTENT -->
    <div v-else class="space-y-4">
      <div v-if="loadingExport" class="bg-white p-12 rounded-3xl border border-gray-100 shadow-sm text-center text-gray-400 text-sm">
        <div class="animate-spin inline-block w-6 h-6 border-4 border-amber-700 border-t-transparent rounded-full mb-3"></div>
        <p>Đang tải lịch sử xuất kho...</p>
      </div>

      <div v-else class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden text-sm">
        <table class="w-full text-sm text-left border-collapse">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3 px-6">STT</th>
              <th class="py-3 px-6">Tên thuốc</th>
              <th class="py-3 px-6">Số lô</th>
              <th class="py-3 px-6 text-center">Số lượng xuất</th>
              <th class="py-3 px-6">Lý do</th>
              <th class="py-3 px-6">Ghi chú</th>
              <th class="py-3 px-6 text-center">Ngày xuất</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-xs">
            <tr v-for="(item, index) in exportHistory" :key="item.id" class="hover:bg-gray-50 transition-colors">
              <td class="py-3 px-6 text-gray-500">{{ index + 1 }}</td>
              <td class="py-3 px-6 font-bold text-gray-800">{{ item.loThuoc?.thuoc?.tenThuoc || '—' }}</td>
              <td class="py-3 px-6"><span class="px-2 py-0.5 rounded bg-blue-50 text-blue-600 font-semibold">{{ item.loThuoc?.soLo || '—' }}</span></td>
              <td class="py-3 px-6 text-center font-bold text-red-600">{{ Number(item.soLuongXuat || 0).toLocaleString() }}</td>
              <td class="py-3 px-6">
                <span class="px-2 py-0.5 rounded text-xxs font-bold bg-rose-50 text-rose-700">
                  {{ item.lyDo === 'HET_HAN' ? 'HỦY HẾT HẠN' : item.lyDo }}
                </span>
              </td>
              <td class="py-3 px-6 text-gray-600">{{ item.ghiChu || '—' }}</td>
              <td class="py-3 px-6 text-center text-gray-500">{{ formatDateTime(item.ngayXuat) }}</td>
            </tr>
            <tr v-if="exportHistory.length === 0">
              <td colspan="7" class="text-center py-10 text-gray-400">
                Chưa có dữ liệu lịch sử xuất kho.
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- MODAL POPUP FOR EXPORT DESTROY FORM -->
    <div
      v-if="showDestroyModal"
      class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4"
      @click.self="closeDestroyModal"
    >
      <div class="bg-white rounded-3xl w-full max-w-md p-6 space-y-4 animate-fade-in text-sm">
        <h2 class="text-lg font-black text-gray-855 border-b pb-3">
          <i class="bi bi-trash text-red-600 mr-1"></i> Xuất thuốc hết hạn hủy bỏ
        </h2>

<<<<<<< HEAD
<!-- <pre>{{ selectedMedicine }}</pre> -->
</div>

<div
  v-if="selectedMedicine"
  class="mt-3 p-3 rounded-lg bg-blue-50 border border-blue-200"
>
    <p class="font-semibold">
        📦 Thuốc:
        {{ selectedMedicine.tenThuoc }}
    </p>

    <p>
        📋 Lô:
        {{ selectedMedicine.lots[0]?.soLo }}
    </p>

    <p>
        💊 Còn:
        {{ selectedMedicine.lots[0]?.soLuongConLai }}
        {{ selectedMedicine.donViTinh }}
    </p>
</div>


<div>
=======
        <div class="space-y-3">
          <div>
            <label class="block text-xs text-gray-450 font-bold uppercase mb-1">Tên thuốc cần hủy</label>
            <select
              v-model="selectedMedicine"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-200 bg-white"
            >
              <option :value="null">-- Chọn thuốc cần xuất hủy --</option>
              <option
                v-for="item in expiredList"
                :key="item.id"
                :value="item"
              >
                {{ item.tenThuoc }} (Lô: {{ item.soLo }} - Tồn: {{ item.soLuongConLai }})
              </option>
            </select>
          </div>

          <div>
            <label class="block text-xs text-gray-450 font-bold uppercase mb-1">Số lượng hủy</label>
            <input
              type="number"
              min="1"
              v-model="destroyQuantity"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-200 font-bold text-center"
            />
          </div>
>>>>>>> develop

          <div>
            <label class="block text-xs text-gray-450 font-bold uppercase mb-1">Ghi chú / Lý do chi tiết</label>
            <textarea
              v-model="destroyNote"
              placeholder="Nhập lý do hủy chi tiết..."
              rows="3"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-200"
            ></textarea>
          </div>
        </div>

        <div class="flex justify-end gap-3 pt-3 border-t">
          <button
            class="px-4 py-2 rounded-xl border border-gray-200 text-gray-600 hover:bg-gray-50 font-bold"
            @click="closeDestroyModal"
          >
            Hủy bỏ
          </button>
          <button
            @click="confirmDestroy"
            class="px-4 py-2 rounded-xl bg-red-600 hover:bg-red-750 text-white font-bold"
          >
            Xác nhận xuất hủy
          </button>
        </div>
      </div>
    </div>

  </div>
</template>
