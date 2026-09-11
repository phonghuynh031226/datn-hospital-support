<template>
  <div class="h-full bg-gray-50 flex overflow-hidden">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 shrink-0 h-full overflow-y-auto">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="pharmacistAvatarUrl" class="w-12 h-12 rounded-full shadow-xs border border-blue-100 overflow-hidden bg-white">
            <img :src="pharmacistAvatarUrl" alt="Pharmacist Avatar" class="w-full h-full object-cover" />
          </div>
          <div>
            <h4 class="text-sm font-bold text-gray-800">Dược Sĩ Cấp Phát</h4>
            <span class="text-xs text-blue-600 font-semibold"><p>{{ currentUser.fullName }}</p></span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'prescriptions'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'prescriptions' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-receipt-cutoff text-lg"></i>
            Xử lý đơn thuốc
          </button>
          
          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'queue' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-megaphone text-lg"></i>
            Màn hình gọi tên
          </button>
          <button 
            @click="activeMenu = 'reports'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'reports' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-graph-up-arrow text-lg"></i>
            Báo cáo hiệu suất
          </button>
          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-blue-50 text-blue-855 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 h-full overflow-y-auto p-4 md:p-8 pb-24 bg-blue-50/40">
      <!-- Stats Cards -->
      <div v-if="activeMenu === 'prescriptions'" class="grid grid-cols-1 sm:grid-cols-3 lg:grid-cols-3 gap-5 mb-8 animate-fade-in">
        <div class="bg-linear-to-br/srgb from-amber-50/40 to-white hover:from-amber-50 hover:to-white p-5 rounded-[24px] border border-amber-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-amber-700 font-black uppercase tracking-wider">Đơn Chờ Phát</span>
            <h4 class="text-2xl font-black text-amber-800 mt-1">{{ summaryStats.pendingDispense }} toa</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-amber-500 to-orange-500 text-white shadow-lg shadow-amber-200/50 flex items-center justify-center">
            <i class="bi bi-clock-history text-lg"></i>
          </span>
        </div>

        <div class="bg-linear-to-br/srgb from-blue-50/40 to-white hover:from-blue-50 hover:to-white p-5 rounded-[24px] border border-blue-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-blue-700 font-black uppercase tracking-wider">Đã Cấp Hôm Nay</span>
            <h4 class="text-2xl font-black text-blue-800 mt-1">{{ summaryStats.totalDispensed }} toa</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-blue-500 to-indigo-500 text-white shadow-lg shadow-blue-200/50 flex items-center justify-center">
            <i class="bi bi-check-circle text-lg"></i>
          </span>
        </div>

        <div class="bg-linear-to-br/srgb from-emerald-50/40 to-white hover:from-emerald-50 hover:to-white p-5 rounded-[24px] border border-emerald-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-emerald-700 font-black uppercase tracking-wider">Bán Thuốc Mua Kèm</span>
            <h4 class="text-2xl font-black text-emerald-800 mt-1">{{ summaryStats.todayRevenue.toLocaleString('vi-VN') }}đ</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-emerald-500 to-teal-500 text-white shadow-lg shadow-emerald-200/50 flex items-center justify-center">
            <i class="bi bi-wallet2 text-lg"></i>
          </span>
        </div>
      </div>

      <!-- ==================== TAB 1: PRESCRIPTIONS & WORKSPACE ==================== -->
      <div v-if="activeMenu === 'prescriptions'" class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start animate-fade-in">
        
        <!-- Danh sách đơn (ds_don.vue) -->
        <DsDon
          :filtered-prescriptions="filteredPrescriptions"
          :active-prescription="activePrescription"
          :selected-time-range="selectedTimeRange"
          :custom-filter-date="customFilterDate"
          :search-prescription-query="searchPrescriptionQuery"
          @select="selectPrescription"
          @update:search="searchPrescriptionQuery = $event"
          @set-time-filter="setTimeFilter"
          @update:custom-date="customFilterDate = $event"
          @custom-date-change="onCustomDateChange"
        />

        <!-- Không gian cấp phát (cap_phat.vue) -->
        <CapPhat
          :active-prescription="activePrescription"
          :current-dispense-step="currentDispenseStep"
          :verified-medicines="verifiedMedicines"
          :show-add-extra-form="showAddExtraForm"
          :selected-extra-med="selectedExtraMed"
          :extra-qty="extraQty"
          :available-extra-medicines="availableExtraMedicines"
          :payment-method="paymentMethod"
          :cash-amount-given="cashAmountGiven"
          :change-amount-due="changeAmountDue"
          :active-prescription-costs="activePrescriptionCosts"
          :receipt-prescription="receiptPrescription"
          :stock="stock"
          @start-dispense="startDispenseFlow"
          @reset-flow="resetDispenseFlow"
          @proceed-payment="proceedToPaymentStep"
          @call-patient="callPatientName"
          @confirm-checkout="confirmDispenseAndCheckout"
          @open-receipt="openReceipt"
          @update:step="currentDispenseStep = $event"
          @update:show-add-extra="showAddExtraForm = $event"
          @update:selected-extra="selectedExtraMed = $event"
          @update:extra-qty="extraQty = $event"
          @add-extra="addExtraMedicine"
          @remove-extra="removeExtraMedicine"
          @update:payment-method="paymentMethod = $event"
          @update:cash-amount="cashAmountGiven = $event"
          @create-vnpay="createVNPayPayment"
          @check-stock="checkStockSufficiency"
        />
      </div>

      <!-- Các tab khác -->
      <div v-else-if="activeMenu === 'queue'">
        <DuocSiQueue :currentUser="currentUser" />
      </div>

      <div v-else-if="activeMenu === 'profile'">
        <DuocSiProfile :currentUser="currentUser" />
      </div>

      <div v-else-if="activeMenu === 'reports'">
        <DuocSiReports :summary-stats="summaryStats" />
      </div>
    </main>

    <!-- Modal đổi thuốc -->
    <ModalDoi
      v-if="showReplaceModal"
      :replace-target-med="replaceTargetMed"
      :available-alternatives="availableAlternatives"
      :selected-replace-with="selectedReplaceWith"
      :replace-qty="replaceQty"
      :replace-note="replaceNote"
      @close="showReplaceModal = false"
      @update:selected="selectedReplaceWith = $event"
      @update:qty="replaceQty = $event"
      @update:note="replaceNote = $event"
      @submit="submitReplacementRequest"
    />

    <!-- Modal in hóa đơn -->
    <ModalIn
      v-if="showReceiptModal"
      :receipt-prescription="receiptPrescription"
      :stock="stock"
      @close="showReceiptModal = false"
      @print="printInvoice"
    />
  </div>
</template>

<script setup>
import { notify as alert } from '../../services/notification'
import axios from '../../services/api'
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import wsService from '../../services/websocket'
import apiClient from '../../services/api'

import DuocSiQueue from './DuocSiQueue.vue'
import DuocSiProfile from './DuocSiProfile.vue'
import DuocSiReports from './DuocSiReports.vue'
import DsDon from './ds_don.vue'
import CapPhat from './cap_phat.vue'
import ModalDoi from './modal_doi.vue'
import ModalIn from './modal_in.vue'

const activeMenu = ref('prescriptions')
const prescriptions = ref([])
const activePrescription = ref({ medicines: [], extraMedicines: [] })
const currentDispenseStep = ref('detail')
const verifiedMedicines = ref([])

const searchPrescriptionQuery = ref('')
const selectedTimeRange = ref('all')
const customFilterDate = ref('')

const showAddExtraForm = ref(false)
const selectedExtraMed = ref('')
const extraQty = ref(1)

const paymentMethod = ref('cash')
const cashAmountGiven = ref(0)
const onlinePaymentStatus = ref('waiting')

const receiptPrescription = ref(null)
const showReceiptModal = ref(false)
const showReplaceModal = ref(false)
const replaceTargetMed = ref(null)
const selectedReplaceWith = ref('')
const replaceQty = ref(1)
const replaceNote = ref('')

const stock = ref([])
const currentCallingPatient = ref(null)
const queueList = ref([])

const currentUser = ref({
  fullName: '',
  phone: '',
  email: '',
  avatar: '',
  gender: '',
  ngaySinh: '',
  address: '',
  staffId: '',
  joinDate: ''
})

const pharmacistAvatarUrl = computed(() => {
  const path = currentUser.value?.avatar
  if (!path) return null
  if (path.startsWith('http') || path.startsWith('data:')) return path
  return `${path}`
})

const summaryStats = ref({
  totalDispensed: 0,
  pendingDispense: 0,
  todayRevenue: 0,
  replacedRequests: 0,
  alertStockCount: 0,
  totalDispensedValue: 0,
  topMedicines: []
})

const STATUS_DB_TO_UI = {
  'CHO_PHAT_THUOC': 'Chờ gọi tên',
  'DANG_CHUAN_BI': 'Đang soạn thuốc',
  'DA_PHAT_THUOC': 'Đã nhận thuốc',
  'YEU_CAU_SUA_DON': 'Yêu cầu sửa đơn'
}
const STATUS_UI_TO_DB = Object.fromEntries(
  Object.entries(STATUS_DB_TO_UI).map(([db, ui]) => [ui, db])
)

function mapStatusToUi(dbStatus) {
  return STATUS_DB_TO_UI[dbStatus] || dbStatus
}
function mapStatusToDb(uiStatus) {
  return STATUS_UI_TO_DB[uiStatus] || uiStatus
}

// ==================== LOAD DATA ====================
async function loadUser() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const data = JSON.parse(userJson)
    try {
      const res = await apiClient.get(`/bac-si/profile/${data.id}`)
      const d = res.data
      currentUser.value = {
        ...currentUser.value,
        ...data,
        fullName: d.hoTen || data.fullName || data.name || '',
        phone: d.soDienThoai || data.phone || '',
        email: d.email || data.email || '',
        avatar: d.anhNhanVien || '',
        gender: d.gioiTinh === 'Nu' ? 'Nữ' : (d.gioiTinh === 'Nam' ? 'Nam' : (d.gioiTinh || 'Chưa cập nhật')),
        ngaySinh: d.ngaySinh || '',
        address: d.diaChi || 'Chưa cập nhật',
        staffId: d.id ? String(d.id) : '',
        joinDate: d.ngayLam ? new Date(d.ngayLam).toLocaleDateString('vi-VN') : 'Chưa cập nhật'
      }
      data.name = currentUser.value.fullName
      data.avatar = currentUser.value.avatar
      localStorage.setItem('currentUser', JSON.stringify(data))
    } catch (err) {
      console.error('Lỗi tải thông tin dược sĩ:', err)
    }
  }
}

async function loadStock() {
  try {
    const response = await apiClient.get('/kho-duoc/ton-kho')
    stock.value = response.data.map(item => ({
      name: item.tenThuoc,
      qty: item.soLuongKhaDung,
      unit: item.donViTinh,
      price: item.donGia,
      minStock: item.soLuongToiThieu
    }))
  } catch (error) {
    console.error('Lỗi load stock:', error)
  }
}

async function loadPrescriptions() {
  try {
    if (stock.value.length === 0) await loadStock()

    const response = await apiClient.get('/don-thuoc/pending')
    let data = response.data

    if (typeof data === 'string') {
      try { data = JSON.parse(data) } catch (e) {
        prescriptions.value = []
        return
      }
    }
    if (!Array.isArray(data)) {
      prescriptions.value = []
      return
    }

    const mapped = data.map(item => ({
      id: item.id,
      code: `DT-${item.id}`,
      date: item.ngayTao ? new Date(item.ngayTao).toLocaleDateString('vi-VN') : '',
      rawDate: item.ngayTao ? new Date(item.ngayTao) : null,
      doctor: item.bacSi?.hoTen || item.benhAn?.bacSi?.hoTen || item.nhanVien?.hoTen || 'Chưa rõ',
      diagnose: item.benhAn?.chanDoan || 'Chưa có chẩn đoán',
      status: mapStatusToUi(item.trangThai),
      stt: item.soThuTu || item.benhAn?.lichHen?.soThuTu || item.id,
      patientName: item.benhNhan?.hoTen || item.benhNhan?.ten || item.benhAn?.benhNhan?.hoTen || 'Ẩn danh',
      patientAge: (item.benhNhan?.ngaySinh || item.benhAn?.benhNhan?.ngaySinh)
        ? new Date().getFullYear() - new Date(item.benhNhan?.ngaySinh || item.benhAn?.benhNhan?.ngaySinh).getFullYear()
        : (item.benhNhan?.tuoi || 0),
      medicines: item.ctDonThuocList || [],
      extraMedicines: []
    }))

    await Promise.all(mapped.map(async (p) => {
      try {
        const detailRes = await apiClient.get(`/don-thuoc/${p.id}/chi-tiet`)
        if (detailRes.data && Array.isArray(detailRes.data)) {
          p.medicines = detailRes.data.filter(item => item.loai !== 'MUA_THEM')
          p.extraMedicines = detailRes.data.filter(item => item.loai === 'MUA_THEM').map(item => ({
            name: item.medicine?.tenThuoc || item.medicine?.name || item.name,
            qty: item.soLuong,
            price: item.medicine?.donGia || item.medicine?.gia || 0,
            unit: item.medicine?.donViTinh || 'Hộp',
            huongDanSuDung: item.huongDanSuDung
          }))
        }
      } catch (e) {
        console.warn(`Không thể tải chi tiết đơn thuốc DT-${p.id}:`, e)
      }
    }))

    prescriptions.value = mapped
    calculateStats()
  } catch (error) {
    console.error('Lỗi khi gọi API /pending:', error)
    prescriptions.value = []
  }
}

function calculateStats() {
  const list = prescriptions.value
  const completedList = list.filter(p => p.status === 'Đã nhận thuốc')

  summaryStats.value.totalDispensed = completedList.length
  summaryStats.value.pendingDispense = list.filter(p =>
    p.status === 'Chờ gọi tên' || p.status === 'Chờ lấy thuốc' || p.status === 'Đang soạn thuốc'
  ).length
  summaryStats.value.alertStockCount = stock.value.filter(item => item.qty <= (item.minStock || 10)).length

  let extraRevenue = 0
  let totalPrescriptionValue = 0
  const medCounts = {}

  completedList.forEach(p => {
    if (p.medicines && Array.isArray(p.medicines)) {
      p.medicines.forEach(m => {
        const nameToMatch = m.medicine?.tenThuoc || m.name || ''
        const stockItem = stock.value.find(s => s.name?.toLowerCase() === nameToMatch.toLowerCase())
        const price = stockItem ? stockItem.price : (m.donGia || m.price || 0)
        const qty = m.soLuong || m.qty || 0
        totalPrescriptionValue += qty * price
        if (nameToMatch) medCounts[nameToMatch] = (medCounts[nameToMatch] || 0) + qty
      })
    }
    if (p.extraMedicines && Array.isArray(p.extraMedicines)) {
      p.extraMedicines.forEach(em => {
        const price = em.price || 0
        const qty = em.qty || 0
        extraRevenue += qty * price
        totalPrescriptionValue += qty * price
        if (em.name) medCounts[em.name] = (medCounts[em.name] || 0) + qty
      })
    }
  })

  summaryStats.value.todayRevenue = extraRevenue
  summaryStats.value.totalDispensedValue = totalPrescriptionValue

  const sortedMeds = Object.entries(medCounts)
    .map(([name, qty]) => ({ name, qty }))
    .sort((a, b) => b.qty - a.qty)
    .slice(0, 4)

  const maxQty = sortedMeds.length > 0 ? Math.max(...sortedMeds.map(m => m.qty)) : 1
  summaryStats.value.topMedicines = sortedMeds.map(m => ({
    name: m.name,
    qty: m.qty,
    percent: Math.round((m.qty / maxQty) * 100)
  }))
}

// ==================== FILTER ====================
function isSameDay(d1, d2) {
  return d1.getFullYear() === d2.getFullYear() && d1.getMonth() === d2.getMonth() && d1.getDate() === d2.getDate()
}
function isToday(d) {
  return isSameDay(d, new Date())
}
function isThisWeek(d) {
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const dayOfWeek = today.getDay()
  const monday = new Date(today)
  monday.setDate(today.getDate() - (dayOfWeek === 0 ? 6 : dayOfWeek - 1))
  const sunday = new Date(monday)
  sunday.setDate(monday.getDate() + 6)
  const target = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  return target >= monday && target <= sunday
}
function isThisMonth(d) {
  const now = new Date()
  return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()
}
function isSameAsSelectedCustomDate(d, customStr) {
  if (!customStr) return true
  const parts = customStr.split('-')
  if (parts.length !== 3) return false
  return d.getFullYear() === parseInt(parts[0], 10) &&
         d.getMonth() === parseInt(parts[1], 10) - 1 &&
         d.getDate() === parseInt(parts[2], 10)
}

function setTimeFilter(range) {
  selectedTimeRange.value = range
  if (range !== 'custom') customFilterDate.value = ''
}
function onCustomDateChange() {
  selectedTimeRange.value = customFilterDate.value ? 'custom' : 'all'
}

const filteredPrescriptions = computed(() => {
  let list = prescriptions.value
  if (searchPrescriptionQuery.value.trim() !== '') {
    const q = searchPrescriptionQuery.value.toLowerCase()
    list = list.filter(p =>
      p.code.toLowerCase().includes(q) ||
      p.patientName.toLowerCase().includes(q) ||
      p.doctor.toLowerCase().includes(q)
    )
  }
  if (selectedTimeRange.value === 'today') list = list.filter(p => p.rawDate && isToday(p.rawDate))
  else if (selectedTimeRange.value === 'week') list = list.filter(p => p.rawDate && isThisWeek(p.rawDate))
  else if (selectedTimeRange.value === 'month') list = list.filter(p => p.rawDate && isThisMonth(p.rawDate))
  else if (selectedTimeRange.value === 'custom' && customFilterDate.value) {
    list = list.filter(p => p.rawDate && isSameAsSelectedCustomDate(p.rawDate, customFilterDate.value))
  }
  return list
})

// ==================== SELECT & DISPENSE ====================
async function selectPrescription(p) {
  activePrescription.value = p
  try {
    const response = await apiClient.get(`/don-thuoc/${p.id}/chi-tiet`)
    const allItems = response.data
    activePrescription.value.medicines = allItems.filter(item => item.loai !== 'MUA_THEM')
    activePrescription.value.extraMedicines = allItems.filter(item => item.loai === 'MUA_THEM').map(item => ({
      name: item.medicine.tenThuoc,
      qty: item.soLuong,
      price: item.medicine.donGia
    }))
  } catch (err) {
    console.error('Lỗi selectPrescription:', err)
  }
}

async function startDispenseFlow() {
  if (!activePrescription.value) return
  try {
    activePrescription.value.status = 'Đang soạn thuốc'
    verifiedMedicines.value = activePrescription.value.medicines.map(m => ({
      name: m.medicine?.tenThuoc || 'Thuốc không xác định',
      use: m.huongDanSuDung || '',
      qty: m.soLuong || 0,
      unit: m.medicine?.donViTinh || '',
      verifiedQty: m.soLuong || 0
    }))
    currentDispenseStep.value = 'verify'
    await apiClient.put(`/don-thuoc/${activePrescription.value.id}/trang-thai`, {
      trangThai: mapStatusToDb('Đang soạn thuốc')
    })
  } catch (error) {
    console.error('Lỗi startDispenseFlow:', error)
  }
}

function getStockItem(medName) {
  return stock.value.find(s => s.name.toLowerCase() === medName.toLowerCase())
}

function checkStockSufficiency(medName, neededQty) {
  const item = getStockItem(medName)
  if (!item) return { ok: false, available: 0, text: 'Hết hàng (Không có trong kho)' }
  if (item.qty >= neededQty) {
    return { ok: true, available: item.qty, text: `Đủ hàng (Tồn: ${item.qty} ${item.unit})` }
  }
  return { ok: false, available: item.qty, text: `Thiếu hàng (Chỉ còn: ${item.qty} ${item.unit})` }
}

const availableExtraMedicines = computed(() => stock.value.filter(s => s.qty > 0))

const availableAlternatives = computed(() => {
  if (!replaceTargetMed.value) return []
  return stock.value.filter(s => s.qty > 0 && s.name !== replaceTargetMed.value.name)
})

function addExtraMedicine(medicine) {
  const stockItem = stock.value.find(s => s.name.toLowerCase() === medicine.name.toLowerCase())
  const price = stockItem ? stockItem.price : 0
  const newItem = { name: medicine.name, qty: medicine.selectedQty, price }
  activePrescription.value.extraMedicines = [...(activePrescription.value.extraMedicines || []), newItem]
}

function removeExtraMedicine(index) {
  activePrescription.value.extraMedicines.splice(index, 1)
}

function proceedToPaymentStep() {
  if (!verifiedMedicines.value?.length) {
    alert('Không có thuốc nào để xác nhận!')
    return
  }
  for (const m of verifiedMedicines.value) {
    if (!m.verifiedQty || m.verifiedQty <= 0) {
      alert(`Số lượng thực tế của thuốc ${m.name} phải lớn hơn 0!`)
      return
    }
    const check = checkStockSufficiency(m.name, m.verifiedQty)
    if (!check?.ok) {
      alert(`Thuốc ${m.name} không đủ tồn kho. (${check?.text || 'Lỗi'})`)
      return
    }
  }
  activePrescription.value.medicines = verifiedMedicines.value.map(m => ({
    medicine: { tenThuoc: m.name, donViTinh: m.unit },
    soLuong: m.verifiedQty,
    huongDanSuDung: m.use
  }))
  currentDispenseStep.value = 'payment'
}

async function confirmDispenseAndCheckout() {
  try {
    const extraMedicinesPayload = (activePrescription.value.extraMedicines || []).map(em => ({
      name: em.name,
      qty: em.qty,
      price: em.price
    }))
    const payload = {
      paymentMethod: paymentMethod.value,
      extraMedicines: extraMedicinesPayload,

      totalAmount: activePrescriptionCosts.value.total
    }
    await apiClient.post(`/don-thuoc/${activePrescription.value.id}/xac-nhan`, payload)
    alert('Đã cập nhật trạng thái đơn thuốc và trừ tồn kho thành công!')
    receiptPrescription.value = activePrescription.value
    await loadPrescriptions()
    await loadStock()
    currentDispenseStep.value = 'complete'
  } catch (error) {
    const errorMsg = error.response?.data?.message || error.response?.data || 'Không thể thực hiện phát thuốc'
    alert('Có lỗi xảy ra: ' + errorMsg)
  }

}

const activePrescriptionCosts = computed(() => {
  if (!activePrescription.value) return { base: 0, extra: 0, total: 0 }
  let baseCost = 0
  activePrescription.value.medicines?.forEach(m => {
    const nameToMatch = m.medicine?.tenThuoc || m.name
    const stockItem = stock.value.find(s => s.name.toLowerCase() === nameToMatch?.toLowerCase())
    const price = stockItem ? stockItem.price : 0
    baseCost += (m.soLuong || m.qty || 0) * price
  })
  let extraCost = 0
  activePrescription.value.extraMedicines?.forEach(em => {
    extraCost += (em.qty || 0) * (em.price || 0)
  })
  return { base: baseCost, extra: extraCost, total: baseCost + extraCost }
})

const changeAmountDue = computed(() => cashAmountGiven.value - activePrescriptionCosts.value.total)

const totalAmount = computed(() => activePrescriptionCosts.value.total)

async function createVNPayPayment() {
  if (!activePrescription.value) return
  const payload = {
    lichHenId: Number(activePrescription.value.id),
    amount: Number(totalAmount.value),
    orderInfo: `Thanh toan don thuoc ${activePrescription.value.code || ''}`,
    bankCode: '',
    language: 'vn',
    returnUrl: `${window.location.origin}/duoc-si?prescriptionCode=${encodeURIComponent(activePrescription.value.code || '')}`
  }
  try {
    const response = await axios.post('/vnpay/create-payment', payload)
    const paymentUrl = response.data.paymentUrl || response.data.url || response.data.payUrl
    if (paymentUrl) window.location.href = paymentUrl
    else alert('Không thể tạo liên kết thanh toán VNPay.')
  } catch (error) {
    alert('Lỗi tạo giao dịch: ' + (error.response?.data?.message || error.message))
  }
}

const handleVNPayCallback = async () => {
  const urlParams = new URLSearchParams(window.location.search)
  const vnp_ResponseCode = urlParams.get('vnp_ResponseCode')
  const pCode = urlParams.get('prescriptionCode') || urlParams.get('code')
  if (vnp_ResponseCode) {
    if (vnp_ResponseCode === '00') {
      const donThuocId = pCode ? pCode.replace('DT-', '').trim() : null
      if (donThuocId) {
        try {
          await apiClient.post(`/don-thuoc/${donThuocId}/xac-nhan`, {
            paymentMethod: 'VNPAY',
            maGiaoDich: urlParams.get('vnp_TxnRef') || urlParams.get('vnp_TransactionNo') || '',
            extraMedicines: []
          })
        } catch (err) {
          console.error('Lỗi xác nhận VNPay:', err)
        }
      }
      alert('Thanh toán đơn thuốc qua VNPay thành công!')
      await loadStock()
      await loadPrescriptions()
      if (pCode && prescriptions.value?.length) {
        const found = prescriptions.value.find(p => p.code === pCode || String(p.id) === String(donThuocId))
        if (found) {
          activePrescription.value = found
          receiptPrescription.value = JSON.parse(JSON.stringify(found))
          currentDispenseStep.value = 'complete'
        }
      }
    } else {
      alert('Thanh toán VNPay không thành công. Mã lỗi: ' + vnp_ResponseCode)
      currentDispenseStep.value = 'payment'
    }
    window.history.replaceState({}, document.title, window.location.pathname)
  }
}

function callPatientName() {
  if (!activePrescription.value) return
  const p = activePrescription.value
  currentCallingPatient.value = { code: p.code, name: p.patientName, location: 'Nhà thuốc bệnh viện' }
  if (p.status === 'Chờ gọi tên') {
    p.status = 'Đang soạn thuốc'
    syncQueueList()
  }
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel()
    const speechText = `Xin mời bệnh nhân ${p.patientName}, sở hữu mã số đơn thuốc ${p.code.replace('DT-', 'Đê Tê ')}, đến Nhà thuốc bệnh viện để nhận thuốc.`
    const utterance = new SpeechSynthesisUtterance(speechText)
    utterance.lang = 'vi-VN'
    utterance.rate = 0.85
    utterance.volume = 1.0
    const voices = window.speechSynthesis.getVoices()
    const viVoice = voices.find(v => v.lang === 'vi-VN' || v.name.toLowerCase().includes('vietnamese'))
    if (viVoice) utterance.voice = viVoice
    window.speechSynthesis.speak(utterance)
  }
}

function resetDispenseFlow() {
  activePrescription.value = { medicines: [], extraMedicines: [] }
  currentDispenseStep.value = 'detail'
}

function openReceipt(p) {
  if (!p) return
  receiptPrescription.value = p
  showReceiptModal.value = true
}

function printInvoice() {
  const printContent = document.getElementById('printable-receipt')
  if (!printContent) {
    alert('Không tìm thấy nội dung đơn thuốc để in!')
    return
  }
  const winPrint = window.open('', '', 'width=950,height=750')
  winPrint.document.write(`
    <!DOCTYPE html>
    <html>
      <head>
        <meta charset="utf-8" />
        <title>Đơn Thuốc - Bệnh Viện Đa Khoa FPOLY</title>
        <style>
          @page { size: A4; margin: 15mm; }
          body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; padding: 20px; color: #000; background: #fff; line-height: 1.5; }
          table { width: 100%; border-collapse: collapse; margin-top: 12px; margin-bottom: 12px; }
          th, td { border: 1px solid #000; padding: 6px 8px; text-align: left; font-size: 13px; }
          th { background-color: #f3f4f6; }
          .no-print, button { display: none !important; }
        </style>
      </head>
      <body>${printContent.innerHTML}</body>
    </html>
  `)
  winPrint.document.close()
  winPrint.focus()
  setTimeout(() => { winPrint.print(); winPrint.close() }, 400)
}

function submitReplacementRequest() {
  // TODO: implement logic gửi yêu cầu đổi thuốc
  alert('Đã gửi yêu cầu đổi thuốc thay thế cho bác sĩ!')
  showReplaceModal.value = false
}


function syncQueueList() {
  queueList.value = prescriptions.value
    .filter(p => p.status === 'Chờ gọi tên' || p.status === 'Đang soạn thuốc')
    .map((p, idx) => ({
      code: p.code,
      name: p.patientName,
      status: p.status,
      stt: p.stt || p.id || (idx + 1)
    }))

}

// ==================== LIFECYCLE ====================
let wsUnsubs = []
let pollTimer = null

onMounted(async () => {
  await loadUser()
  await loadStock()
  await loadPrescriptions()
  syncQueueList()
  await handleVNPayCallback()

  wsUnsubs.push(wsService.subscribe('/topic/duoc-si', async () => {
    await loadStock()
    await loadPrescriptions()
  }))

  pollTimer = setInterval(async () => {
    await loadPrescriptions()
  }, 10000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
  wsUnsubs.forEach(unsub => unsub())
})

watch(prescriptions, () => syncQueueList(), { deep: true })
</script>