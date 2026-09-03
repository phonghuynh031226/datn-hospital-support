<script setup>

import { notify as alert } from '../../services/notification'
import axios from '../../services/api'
import { ref, computed, watch, onMounted } from 'vue'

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

function openDestroyModal(med = null) {
  if (med) {
    selectedMedicine.value = med
    destroyQuantity.value = med.soLuongConLai || 1
  } else {
    selectedMedicine.value = null
    destroyQuantity.value = 0
  }
  destroyNote.value = ''
  showDestroyModal.value = true
}

function onSelectMedicine() {
  if (selectedMedicine.value) {
    destroyQuantity.value = selectedMedicine.value.soLuongConLai || 1
  } else {
    destroyQuantity.value = 0
  }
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
    const userJson = localStorage.getItem('currentUser')
    const currentUser = userJson ? JSON.parse(userJson) : null
    const staffId = currentUser?.id || 26

    const body = {
      loThuoc: {
        id: selectedMedicine.value.id
      },
      nhanVien: {
        id: staffId
      },
      soLuongXuat: Number(destroyQuantity.value),
      lyDo: "HET_HAN",
      ghiChu: destroyNote.value || "Xuất hủy thuốc hết hạn/cận hạn"
    }

    await axios.post(
      "/xuat-kho",
      body
    )

    alert("Xuất hủy thuốc thành công!")

    closeDestroyModal()

    // Reset form
    selectedMedicine.value = null
    destroyQuantity.value = 0
    destroyNote.value = ''

    emit('refresh-stock')
    if (currentTab.value === 'export') {
      loadExportHistory()
    }
  } catch (e) {
    console.error("Lỗi xuất thuốc:", e)
    alert(
      e.response?.data?.message ||
      "Xuất thuốc thất bại"
    )
  }
}

const searchKeyword = ref('')
const selectedFilter = ref('all') // 'all', 'expired', '1month', '3month', '6month'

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
  today.setHours(0, 0, 0, 0)

  return allLots.value.filter(item => {
    if (!item.hanSuDung) return false
    const exp = new Date(item.hanSuDung)
    exp.setHours(0, 0, 0, 0)
    return exp < today
  })
})

const nearExpiryList = computed(() => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const limit6M = new Date(today)
  limit6M.setMonth(limit6M.getMonth() + 6)

  return allLots.value.filter(item => {
    if (!item.hanSuDung) return false
    const exp = new Date(item.hanSuDung)
    exp.setHours(0, 0, 0, 0)
    return exp >= today && exp <= limit6M
  })
})

const otherLots = computed(() => {
  const expiredIds = new Set(expiredList.value.map(i => i.id))
  const nearExpiryIds = new Set(nearExpiryList.value.map(i => i.id))
  return allLots.value.filter(i => !expiredIds.has(i.id) && !nearExpiryIds.has(i.id))
})

const combinedExpiryList = computed(() => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)

  return allLots.value
    .map(lot => {
      if (!lot.hanSuDung) return null
      const exp = new Date(lot.hanSuDung)
      exp.setHours(0, 0, 0, 0)

      const diffTime = exp.getTime() - today.getTime()
      const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
      const isExpired = diffDays < 0

      const limit6M = new Date(today)
      limit6M.setMonth(limit6M.getMonth() + 6)
      const isNearExpiry = !isExpired && exp <= limit6M

      if (!isExpired && !isNearExpiry) return null

      return {
        ...lot,
        diffDays,
        isExpired,
        isNearExpiry,
        expDate: exp
      }
    })
    .filter(Boolean)
    .filter(item => {
      if (searchKeyword.value.trim()) {
        const kw = searchKeyword.value.trim().toLowerCase()
        const matchName = (item.tenThuoc || '').toLowerCase().includes(kw)
        const matchLot = (item.soLo || '').toLowerCase().includes(kw)
        if (!matchName && !matchLot) return false
      }

      if (selectedFilter.value === 'expired') {
        return item.isExpired
      }
      if (selectedFilter.value === '1month') {
        const limit = new Date(today)
        limit.setMonth(limit.getMonth() + 1)
        return item.isExpired || item.expDate <= limit
      }
      if (selectedFilter.value === '3month') {
        const limit = new Date(today)
        limit.setMonth(limit.getMonth() + 3)
        return item.isExpired || item.expDate <= limit
      }
      if (selectedFilter.value === '6month') {
        const limit = new Date(today)
        limit.setMonth(limit.getMonth() + 6)
        return item.isExpired || item.expDate <= limit
      }
      return true
    })
    .sort((a, b) => a.expDate - b.expDate)
})

/* ==========================================
          TAB 2: EXPORT HISTORY STATE
========================================== */
const exportHistory = ref([])
const loadingExport = ref(false)

const API_XUAT_KHO = '/xuat-kho'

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
        <h2 class="text-xl font-extrabold text-gray-800">
          Báo cáo & Lịch sử xuất kho
        </h2>
        <p class="text-xs text-gray-400 mt-0.5">
          Theo dõi thuốc hết hạn, cận hạn sử dụng và lịch sử xuất hủy thuốc khỏi kho.
        </p>
      </div>

      <button
        v-if="currentTab === 'report'"
        @click="openDestroyModal()"
        class="px-4 py-2.5 bg-red-600 hover:bg-red-700 text-white font-bold rounded-xl shadow-xs transition-all flex items-center gap-2 self-start"
      >
        <i class="bi bi-trash"></i>
        <span>Xuất thuốc hủy</span>
      </button>
    </div>

    <!-- TABS NAVIGATION -->
    <div class="flex items-center gap-8 border-b border-gray-200">
      <button
        @click="currentTab = 'report'"
        class="pb-3 font-bold transition-all relative"
        :class="currentTab === 'report' ? 'text-primary-700' : 'text-gray-400 hover:text-gray-600'"
      >
        <i class="bi bi-calendar-x mr-1.5 text-primary-600"></i>Báo cáo hết hạn & cận hạn
        <span
          v-if="currentTab === 'report'"
          class="absolute bottom-0 left-0 right-0 h-0.5 bg-primary-600 rounded-full"
        ></span>
      </button>

      <button
        @click="currentTab = 'export'"
        class="pb-3 font-bold transition-all relative"
        :class="currentTab === 'export' ? 'text-primary-700' : 'text-gray-400 hover:text-gray-600'"
      >
        <i class="bi bi-clock-history mr-1.5 text-primary-600"></i>Lịch sử xuất kho
        <span
          v-if="currentTab === 'export'"
          class="absolute bottom-0 left-0 right-0 h-0.5 bg-primary-600 rounded-full"
        ></span>
      </button>
    </div>

    <!-- TAB 1: REPORT CONTENT (GỘP 1 BẢNG DUY NHẤT) -->
    <div v-if="currentTab === 'report'" class="space-y-4">
      
      <!-- Thẻ thống kê tổng quan -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-xs flex items-center justify-between">
          <div>
            <span class="text-[11px] text-gray-400 font-bold uppercase">Tổng lô theo dõi</span>
            <h4 class="text-xl font-extrabold text-gray-800 mt-0.5">{{ combinedExpiryList.length }} lô</h4>
          </div>
          <span class="w-10 h-10 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center text-lg font-bold">
            <i class="bi bi-boxes"></i>
          </span>
        </div>

        <div class="bg-white p-4 rounded-2xl border border-red-100 shadow-xs flex items-center justify-between">
          <div>
            <span class="text-[11px] text-red-600 font-bold uppercase">Đã hết hạn</span>
            <h4 class="text-xl font-extrabold text-red-700 mt-0.5">{{ expiredList.length }} lô</h4>
          </div>
          <span class="w-10 h-10 rounded-xl bg-red-50 text-red-600 flex items-center justify-center text-lg font-bold">
            <i class="bi bi-exclamation-octagon"></i>
          </span>
        </div>

        <div class="bg-white p-4 rounded-2xl border border-amber-100 shadow-xs flex items-center justify-between">
          <div>
            <span class="text-[11px] text-amber-600 font-bold uppercase">Cận hạn sử dụng</span>
            <h4 class="text-xl font-extrabold text-amber-700 mt-0.5">{{ nearExpiryList.length }} lô</h4>
          </div>
          <span class="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center text-lg font-bold">
            <i class="bi bi-hourglass-split"></i>
          </span>
        </div>
      </div>

      <!-- Bảng gộp duy nhất -->
      <div class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden">
        <!-- Thanh công cụ tìm kiếm và lọc -->
        <div class="p-4 border-b border-gray-100 flex flex-col md:flex-row md:items-center md:justify-between gap-3 bg-gray-50/50">
          <div class="flex flex-wrap items-center gap-3 flex-1">
            <!-- Tìm kiếm -->
            <div class="relative w-full sm:w-64">
              <i class="bi bi-search absolute left-3 top-1/2 -translate-y-1/2 text-gray-400"></i>
              <input
                v-model="searchKeyword"
                type="text"
                placeholder="Tìm theo tên thuốc, số lô..."
                class="w-full pl-9 pr-3 py-2 text-xs border border-gray-200 rounded-xl focus:outline-hidden focus:ring-2 focus:ring-primary-100 bg-white"
              />
            </div>

            <!-- Bộ lọc -->
            <div class="flex items-center gap-2">
              <span class="text-xs text-gray-500 font-semibold whitespace-nowrap">Lọc HSD:</span>
              <select
                v-model="selectedFilter"
                class="px-3 py-2 text-xs border border-gray-200 rounded-xl focus:outline-hidden focus:ring-2 focus:ring-primary-100 bg-white font-medium"
              >
                <option value="all">Tất cả (Hết hạn & Cận hạn 6 tháng)</option>
                <option value="expired">🚨 Chỉ thuốc đã hết hạn</option>
                <option value="1month">⏳ Cận hạn dưới 1 tháng</option>
                <option value="3month">⏳ Cận hạn dưới 3 tháng</option>
                <option value="6month">⏳ Cận hạn dưới 6 tháng</option>
              </select>
            </div>
          </div>
        </div>

        <!-- Bảng hiển thị danh sách -->
        <div class="overflow-x-auto">
          <table class="w-full text-xs text-left border-collapse">
            <thead>
              <tr class="bg-gray-50/80 border-b border-gray-100 font-bold text-gray-500 uppercase tracking-wider text-[11px]">
                <th class="py-3.5 px-5 text-center w-12">STT</th>
                <th class="py-3.5 px-5">Tên thuốc & Quy cách</th>
                <th class="py-3.5 px-5">Số lô</th>
                <th class="py-3.5 px-5">Hạn sử dụng</th>
                <th class="py-3.5 px-5 text-center">Tồn kho</th>
                <th class="py-3.5 px-5 text-center">Tình trạng</th>
                <th class="py-3.5 px-5 text-center">Hành động</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-100">
              <tr
                v-for="(item, index) in combinedExpiryList"
                :key="item.id"
                class="hover:bg-gray-50/60 transition-colors"
              >
                <td class="py-3 px-5 text-center text-gray-400 font-semibold">{{ index + 1 }}</td>
                <td class="py-3 px-5">
                  <span class="font-bold text-gray-800 text-sm block">{{ item.tenThuoc }}</span>
                  <span class="text-[11px] text-gray-400">ĐVT: {{ item.donViTinh || '---' }}</span>
                </td>
                <td class="py-3 px-5">
                  <span class="px-2.5 py-1 rounded-lg bg-blue-50 text-blue-700 font-mono font-bold text-xs">
                    {{ item.soLo }}
                  </span>
                </td>
                <td class="py-3 px-5">
                  <div class="font-bold" :class="item.isExpired ? 'text-red-600' : 'text-amber-700'">
                    {{ formatDate(item.hanSuDung) }}
                  </div>
                  <span v-if="item.isExpired" class="text-[10px] text-red-500 font-medium">
                    (Đã quá hạn {{ Math.abs(item.diffDays) }} ngày)
                  </span>
                  <span v-else class="text-[10px] text-amber-600 font-medium">
                    (Còn {{ item.diffDays === 0 ? 'hôm nay' : item.diffDays + ' ngày' }})
                  </span>
                </td>
                <td class="py-3 px-5 text-center">
                  <span class="font-extrabold text-sm" :class="item.isExpired ? 'text-red-600' : 'text-gray-800'">
                    {{ item.soLuongConLai }}
                  </span>
                  <span class="text-[11px] text-gray-400 ml-1">{{ item.donViTinh || '' }}</span>
                </td>
                <td class="py-3 px-5 text-center">
                  <span
                    v-if="item.isExpired"
                    class="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-red-100 text-red-700"
                  >
                    <i class="bi bi-exclamation-octagon-fill text-[10px]"></i> Đã hết hạn
                  </span>
                  <span
                    v-else
                    class="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-amber-100 text-amber-800"
                  >
                    <i class="bi bi-hourglass-split text-[10px]"></i> Cận hạn
                  </span>
                </td>
                <td class="py-3 px-5 text-center">
                  <button
                    @click="openDestroyModal(item)"
                    class="px-3 py-1.5 bg-red-50 hover:bg-red-100 text-red-700 border border-red-200 rounded-xl font-bold transition flex items-center gap-1.5 mx-auto"
                    title="Xuất hủy lô thuốc này"
                  >
                    <i class="bi bi-trash"></i>
                    <span>Xuất hủy</span>
                  </button>
                </td>
              </tr>

              <tr v-if="combinedExpiryList.length === 0">
                <td colspan="7" class="text-center py-12 text-gray-400">
                  <i class="bi bi-check-circle text-2xl text-emerald-500 block mb-2"></i>
                  <span>Tuyệt vời! Không có loại thuốc nào hết hạn hoặc cận hạn theo tiêu chí tìm kiếm.</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

    </div>

    <!-- TAB 2: EXPORT HISTORY CONTENT -->
    <div v-else class="space-y-4">
      <div v-if="loadingExport" class="bg-white p-12 rounded-3xl border border-gray-100 shadow-xs text-center text-gray-400 text-sm">
        <div class="animate-spin inline-block w-6 h-6 border-4 border-amber-700 border-t-transparent rounded-full mb-3"></div>
        <p>Đang tải lịch sử xuất kho...</p>
      </div>

      <div v-else class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden text-sm">
        <table class="w-full text-sm text-left border-collapse">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3 px-6">STT</th>
              <th class="py-3 px-6">Tên thuốc</th>
              <th class="py-3 px-6">Số lô</th>
              <th class="py-3 px-6 text-center">Số lượng xuất</th>
              <th class="py-3 px-6">Lý do</th>
              <th class="py-3 px-6">Ghi chú</th>
              <th class="py-3 px-6 text-center">Thời gian</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100">
            <tr v-for="(item, index) in exportHistory" :key="item.id" class="hover:bg-gray-50/50">
              <td class="py-3 px-6 font-semibold">{{ index + 1 }}</td>
              <td class="py-3 px-6 font-bold text-gray-855">{{ item.loThuoc?.thuoc?.tenThuoc || '---' }}</td>
              <td class="py-3 px-6 text-blue-600 font-semibold">{{ item.loThuoc?.soLo || '---' }}</td>
              <td class="py-3 px-6 text-center font-bold text-red-600">{{ item.soLuongXuat }}</td>
              <td class="py-3 px-6">
                <span class="px-2.5 py-1 rounded-full text-xs font-semibold bg-red-100 text-red-700">
                  {{ item.lyDo === 'HET_HAN' ? 'Xuất hủy hết hạn' : item.lyDo }}
                </span>
              </td>
              <td class="py-3 px-6 text-gray-600">{{ item.ghiChu || '---' }}</td>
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
          <i class="bi bi-trash text-red-600 mr-1"></i> Xuất thuốc hết hạn / cận hạn hủy bỏ
        </h2>

        <div class="space-y-3">
          <div>
            <label class="block text-xs text-gray-450 font-bold uppercase mb-1">Tên thuốc cần hủy</label>
            <select
              v-model="selectedMedicine"
              @change="onSelectMedicine"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-hidden focus:ring-2 focus:ring-amber-200 bg-white"
            >
              <option :value="null">-- Chọn thuốc cần xuất hủy --</option>
              <optgroup label="🚨 Thuốc đã hết hạn" v-if="expiredList.length > 0">
                <option
                  v-for="item in expiredList"
                  :key="'exp-' + item.id"
                  :value="item"
                >
                  {{ item.tenThuoc }} (Lô: {{ item.soLo }} - HSD: {{ formatDate(item.hanSuDung) }} - Tồn: {{ item.soLuongConLai }} {{ item.donViTinh || '' }})
                </option>
              </optgroup>
              <optgroup label="⏳ Thuốc cận hạn sử dụng" v-if="nearExpiryList.length > 0">
                <option
                  v-for="item in nearExpiryList"
                  :key="'near-' + item.id"
                  :value="item"
                >
                  {{ item.tenThuoc }} (Lô: {{ item.soLo }} - HSD: {{ formatDate(item.hanSuDung) }} - Tồn: {{ item.soLuongConLai }} {{ item.donViTinh || '' }})
                </option>
              </optgroup>
              <optgroup label="📦 Các lô thuốc khác trong kho" v-if="otherLots.length > 0">
                <option
                  v-for="item in otherLots"
                  :key="'other-' + item.id"
                  :value="item"
                >
                  {{ item.tenThuoc }} (Lô: {{ item.soLo }} - HSD: {{ formatDate(item.hanSuDung) }} - Tồn: {{ item.soLuongConLai }} {{ item.donViTinh || '' }})
                </option>
              </optgroup>
            </select>
          </div>

          <div>
            <div class="flex justify-between items-center mb-1">
              <label class="text-xs text-gray-450 font-bold uppercase">Số lượng hủy</label>
              <span v-if="selectedMedicine" class="text-[11px] text-gray-500">
                Tối đa: <strong class="text-amber-700">{{ selectedMedicine.soLuongConLai }} {{ selectedMedicine.donViTinh || '' }}</strong>
              </span>
            </div>
            <input
              type="number"
              min="1"
              :max="selectedMedicine ? selectedMedicine.soLuongConLai : 9999"
              v-model="destroyQuantity"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-hidden focus:ring-2 focus:ring-amber-200 font-bold text-center"
            />
          </div>

          <div>
            <label class="block text-xs text-gray-450 font-bold uppercase mb-1">Ghi chú / Lý do chi tiết</label>
            <textarea
              v-model="destroyNote"
              placeholder="Nhập lý do hủy chi tiết (ví dụ: Hết hạn ngày mai, hư hỏng...)"
              rows="3"
              class="w-full px-3 py-2 border border-gray-200 rounded-xl focus:outline-hidden focus:ring-2 focus:ring-amber-200"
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
            class="px-4 py-2 rounded-xl bg-red-600 hover:bg-red-700 text-white font-bold shadow-sm transition"
          >
            Xác nhận xuất hủy
          </button>
        </div>
      </div>
    </div>

  </div>
</template>
