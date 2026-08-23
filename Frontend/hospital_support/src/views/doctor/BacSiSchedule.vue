<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from '../../services/api'

const props = defineProps({
  shifts: {
    type: Array,
    default: () => []
  },
  currentDoctorName: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['start-shift-and-navigate'])

const localShifts = ref([])
const loading = ref(false)
const filterType = ref('all') // all, today, morning, afternoon, upcoming

onMounted(() => {
  loadDoctorShifts()
})

async function loadDoctorShifts() {
  loading.value = true
  try {
    const userJson = localStorage.getItem('currentUser')
    if (!userJson) return
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || props.currentDoctorName || ''
    
    const resBS = await axios.get('/bac-si')
    const doc = resBS.data.find(d => d.hoTen === userName || d.taiKhoan?.id === user.id || d.maTaiKhoan === user.id)
    
    if (doc) {
      const resCa = await axios.get(`/ca-lam-viec/doctor/${doc.id}`)
      localShifts.value = resCa.data || []
    }
  } catch (err) {
    console.error('Lỗi khi tải danh sách ca làm thật:', err)
  } finally {
    loading.value = false
  }
}

const displayShifts = computed(() => {
  const list = localShifts.value.length > 0 ? localShifts.value : (props.shifts || [])
  return [...list].sort((a, b) => (b.ngayLam || '').localeCompare(a.ngayLam || ''))
})

const todayString = computed(() => {
  const d = new Date()
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
})

const todayShift = computed(() => {
  return displayShifts.value.find(s => s.ngayLam === todayString.value) || null
})

const upcomingShiftsCount = computed(() => {
  return displayShifts.value.filter(s => s.ngayLam >= todayString.value).length
})

const filteredShifts = computed(() => {
  return displayShifts.value.filter(s => {
    if (filterType.value === 'today') {
      return s.ngayLam === todayString.value
    }
    if (filterType.value === 'morning') {
      return (s.caLam || '').toUpperCase() === 'SANG'
    }
    if (filterType.value === 'afternoon') {
      return (s.caLam || '').toUpperCase() === 'CHIEU'
    }
    if (filterType.value === 'upcoming') {
      return s.ngayLam >= todayString.value
    }
    return true
  })
})

function formatDayOfWeek(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (isNaN(d.getTime())) return ''
  const days = ['Chủ Nhật', 'Thứ Hai', 'Thứ Ba', 'Thứ Tư', 'Thứ Năm', 'Thứ Sáu', 'Thứ Bảy']
  return days[d.getDay()]
}

function formatDate(dateStr) {
  if (!dateStr) return '---'
  if (typeof dateStr === 'string' && dateStr.includes('-')) {
    const parts = dateStr.split('T')[0].split('-')
    if (parts.length === 3) {
      const [year, month, day] = parts
      if (year.length === 4 && month.length === 2 && day.length === 2) {
        return `${day}/${month}/${year}`
      }
    }
  }
  const d = new Date(dateStr)
  if (isNaN(d.getTime())) return dateStr
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${day}/${month}/${year}`
}

function mapStatusBadge(status) {
  const s = (status || '').toUpperCase()
  if (s === 'DANG_KHAM') {
    return {
      text: 'Đang diễn ra',
      class: 'bg-emerald-50 text-emerald-700 border-emerald-200/80',
      dotClass: 'bg-emerald-500 animate-pulse'
    }
  }
  if (s === 'CHO_BAT_DAU') {
    return {
      text: 'Chờ bắt đầu',
      class: 'bg-amber-50 text-amber-700 border-amber-200/80',
      dotClass: 'bg-amber-500'
    }
  }
  if (s === 'KET_THUC' || s === 'HOAN_THANH') {
    return {
      text: 'Đã kết thúc',
      class: 'bg-slate-100 text-slate-600 border-slate-200/80',
      dotClass: 'bg-slate-400'
    }
  }
  return {
    text: status || 'Chờ bắt đầu',
    class: 'bg-blue-50 text-blue-700 border-blue-200/80',
    dotClass: 'bg-blue-500'
  }
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)] overflow-y-auto">
    
    <!-- Title & Action Bar -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-sky-100 text-sky-800 text-xs font-bold mb-2">
          <i class="bi bi-calendar-check-fill text-sky-600"></i> Lịch Làm Việc & Ca Trực Thực Tế
        </div>
        <h2 class="text-2xl font-black text-slate-800">Lịch trực cá nhân</h2>
        <p class="text-xs md:text-sm text-slate-500 mt-0.5">
          Danh sách ca trực và phòng khám được phân công từ hệ thống quản lý bệnh viện.
        </p>
      </div>

      <button 
        @click="loadDoctorShifts" 
        :disabled="loading"
        class="px-4 py-2 bg-white border border-slate-200 hover:bg-slate-50 active:bg-slate-100 text-slate-700 text-xs font-bold rounded-xl shadow-xs transition-all inline-flex items-center gap-1.5 self-start sm:self-auto disabled:opacity-50"
      >
        <i class="bi bi-arrow-clockwise" :class="{ 'animate-spin': loading }"></i>
        <span>Làm mới lịch</span>
      </button>
    </div>

    <!-- Summary KPI Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      
      <!-- Card 1: Ca hôm nay -->
      <div class="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs relative overflow-hidden flex flex-col justify-between">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-slate-500 uppercase tracking-wider">Ca trực hôm nay</span>
          <div class="w-8 h-8 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center text-sm font-bold">
            <i class="bi bi-calendar2-day"></i>
          </div>
        </div>
        <div v-if="todayShift">
          <h4 class="text-lg font-extrabold text-slate-900">{{ todayShift.tenCa || todayShift.caLam }}</h4>
          <p class="text-xs text-sky-700 font-bold mt-0.5">
            <i class="bi bi-clock mr-1"></i> {{ todayShift.gioBatDau }} - {{ todayShift.gioKetThuc }}
          </p>
          <p class="text-xs text-slate-600 mt-1 font-semibold">
            <i class="bi bi-geo-alt-fill text-red-500 mr-1"></i> {{ todayShift.phongKham || 'Chưa phân phòng' }}
          </p>
        </div>
        <div v-else>
          <h4 class="text-base font-bold text-slate-500">Không có ca trực</h4>
          <p class="text-xs text-slate-400 mt-0.5">Hôm nay bạn không có lịch phân ca.</p>
        </div>
      </div>

      <!-- Card 2: Tổng ca trực -->
      <div class="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs relative overflow-hidden flex flex-col justify-between">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-slate-500 uppercase tracking-wider">Tổng số ca trực</span>
          <div class="w-8 h-8 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center text-sm font-bold">
            <i class="bi bi-collection"></i>
          </div>
        </div>
        <div>
          <h4 class="text-2xl font-extrabold text-slate-900">{{ displayShifts.length }}</h4>
          <p class="text-xs text-slate-500 mt-0.5">Ca làm việc đã được thiết lập</p>
        </div>
      </div>

      <!-- Card 3: Ca sắp tới -->
      <div class="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs relative overflow-hidden flex flex-col justify-between">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-slate-500 uppercase tracking-wider">Ca trực sắp tới</span>
          <div class="w-8 h-8 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center text-sm font-bold">
            <i class="bi bi-clock-history"></i>
          </div>
        </div>
        <div>
          <h4 class="text-2xl font-extrabold text-emerald-600">{{ upcomingShiftsCount }}</h4>
          <p class="text-xs text-slate-500 mt-0.5">Tính từ ngày hôm nay trở đi</p>
        </div>
      </div>

    </div>

    <!-- Filter Buttons -->
    <div class="flex flex-wrap items-center gap-2 pt-2">
      <button 
        v-for="btn in [
          { id: 'all', label: 'Tất cả ca' },
          { id: 'today', label: 'Hôm nay' },
          { id: 'upcoming', label: 'Sắp tới' },
          { id: 'morning', label: 'Ca sáng' },
          { id: 'afternoon', label: 'Ca chiều' }
        ]"
        :key="btn.id"
        type="button"
        @click="filterType = btn.id"
        class="px-3.5 py-1.5 rounded-xl text-xs font-bold border transition-all"
        :class="filterType === btn.id 
          ? 'bg-sky-600 text-white border-sky-600 shadow-2xs' 
          : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
      >
        {{ btn.label }}
      </button>
    </div>

    <!-- Main List of Shifts -->
    <div class="bg-white rounded-3xl border border-slate-200/80 shadow-xs overflow-hidden">
      
      <!-- Table Header -->
      <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
        <h3 class="text-sm font-bold text-slate-800 flex items-center gap-2">
          <i class="bi bi-list-check text-sky-600"></i>
          Danh Sách Ca Làm Việc ({{ filteredShifts.length }} ca)
        </h3>
      </div>

      <!-- Shifts List Table -->
      <div class="overflow-x-auto">
        <table class="w-full text-left text-xs md:text-sm">
          <thead class="bg-slate-50/70 text-slate-400 uppercase text-[10px] font-bold tracking-wider border-b border-slate-100">
            <tr>
              <th class="px-6 py-3.5">Ngày làm việc</th>
              <th class="px-6 py-3.5">Ca trực</th>
              <th class="px-6 py-3.5">Thời gian</th>
              <th class="px-6 py-3.5">Phòng khám</th>
              <th class="px-6 py-3.5">Giới hạn BN</th>
              <th class="px-6 py-3.5">Trạng thái</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr 
              v-for="s in filteredShifts" 
              :key="s.id" 
              class="hover:bg-slate-50/50 transition-colors"
              :class="{ 'bg-sky-50/30 font-medium': s.ngayLam === todayString }"
            >
              <!-- Date column -->
              <td class="px-6 py-4">
                <div class="flex items-center gap-2">
                  <div>
                    <div class="font-bold text-slate-900 text-sm flex items-center gap-1.5">
                      {{ formatDate(s.ngayLam) }}
                      <span v-if="s.ngayLam === todayString" class="px-2 py-0.5 rounded-full bg-sky-500 text-white text-[10px] font-bold shadow-2xs">
                        Hôm nay
                      </span>
                    </div>
                    <div class="text-xs text-slate-400 font-normal">
                      {{ formatDayOfWeek(s.ngayLam) }}
                    </div>
                  </div>
                </div>
              </td>

              <!-- Shift type -->
              <td class="px-6 py-4">
                <span class="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-bold"
                      :class="s.caLam === 'SANG' ? 'bg-amber-50 text-amber-800' : (s.caLam === 'CHIEU' ? 'bg-indigo-50 text-indigo-800' : 'bg-emerald-50 text-emerald-800')">
                  <i class="bi" :class="s.caLam === 'SANG' ? 'bi-sun-fill text-amber-500' : 'bi-moon-stars-fill text-indigo-500'"></i>
                  {{ s.tenCa || (s.caLam === 'SANG' ? 'Ca sáng' : (s.caLam === 'CHIEU' ? 'Ca chiều' : 'Ca ngày')) }}
                </span>
              </td>

              <!-- Time -->
              <td class="px-6 py-4 font-mono font-bold text-slate-700">
                {{ s.gioBatDau }} — {{ s.gioKetThuc }}
              </td>

              <!-- Room -->
              <td class="px-6 py-4">
                <div class="font-bold text-slate-800 flex items-center gap-1.5">
                  <i class="bi bi-door-open-fill text-sky-600"></i>
                  {{ s.phongKham || 'Chưa phân phòng' }}
                </div>
              </td>

              <!-- Max patients -->
              <td class="px-6 py-4 text-slate-600 font-semibold">
                {{ s.soLuongToiDa ? `${s.soLuongToiDa} BN / ca` : 'Tối đa 20 BN' }}
              </td>

              <!-- Status -->
              <td class="px-6 py-4">
                <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold border"
                      :class="mapStatusBadge(s.trangThai).class">
                  <span class="w-2 h-2 rounded-full" :class="mapStatusBadge(s.trangThai).dotClass"></span>
                  {{ mapStatusBadge(s.trangThai).text }}
                </span>
              </td>
            </tr>

            <!-- Empty State -->
            <tr v-if="filteredShifts.length === 0">
              <td colspan="6" class="px-6 py-12 text-center text-slate-400">
                <div class="w-12 h-12 rounded-2xl bg-slate-100 flex items-center justify-center mx-auto mb-2 text-xl text-slate-400">
                  <i class="bi bi-calendar-x"></i>
                </div>
                <p class="font-bold text-slate-600">Chưa có ca trực nào phù hợp</p>
                <p class="text-xs text-slate-400 mt-0.5">Hiện tại chưa có ca làm việc nào được phân công trong danh mục này.</p>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

    </div>

  </div>
</template>
