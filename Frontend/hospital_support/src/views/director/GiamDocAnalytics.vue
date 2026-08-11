<script setup>
import { ref, computed, onMounted, watch } from 'vue'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const activePeriod = ref('month')

// ===============================
// DỮ LIỆU TỔNG QUAN TỪ BACKEND
// ===============================

const loadingAnalytics = ref(false)
const dbAnalytics = ref({
  revenue: 0,
  tienKham: 0,
  tienThuoc: 0,
  patients: 0,
  dispensedPrescriptions: 0,
  receptionsOnline: 0,
  receptionsCounter: 0,
  receptionsTotal: 0,
  completedExams: 0,
  efficiency: [],
  chart: {
    labels: ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'],
    values: [0, 0, 0, 0, 0, 0, 0]
  }
})

const loadAnalyticsData = async () => {
  loadingAnalytics.value = true
  try {
    const response = await fetch(`https://datn-hospital-support-production.up.railway.app/api/giam-doc/bao-cao-kham-benh/analytics?period=${activePeriod.value}`)
    if (!response.ok) throw new Error('Không tải được phân tích doanh thu')
    const data = await response.json()
    
    // Đổi đơn vị sang triệu đồng cho biểu đồ nếu cần
    let chartValues = data.chart?.values ?? [];
    let convertedValues = chartValues.map(val => Number((val / 1000000).toFixed(2)));

    dbAnalytics.value = {
      revenue: data.revenue ?? 0,
      tienKham: data.tienKham ?? 0,
      tienThuoc: data.tienThuoc ?? 0,
      patients: data.patients ?? 0,
      dispensedPrescriptions: data.dispensedPrescriptions ?? 0,
      receptionsOnline: data.receptionsOnline ?? 0,
      receptionsCounter: data.receptionsCounter ?? 0,
      receptionsTotal: data.receptionsTotal ?? 0,
      completedExams: data.completedExams ?? 0,
      efficiency: Array.isArray(data.efficiency) ? data.efficiency : [],
      chart: {
        labels: data.chart?.labels ?? [],
        values: convertedValues.length ? convertedValues : [0, 0, 0, 0, 0, 0, 0]
      }
    }
  } catch (error) {
    console.error('Lỗi tải dữ liệu phân tích:', error)
  } finally {
    loadingAnalytics.value = false
  }
}

const currentRevenue = computed(
  () => dbAnalytics.value.revenue
)

const currentPatients = computed(
  () => dbAnalytics.value.patients
)

const currentEfficiency = computed(
  () => dbAnalytics.value.efficiency
)

const currentRevenueChart = computed(
  () => dbAnalytics.value.chart
)

const chartWidth = 760
const chartHeight = 280
const chartPadding = 28

const revenueChartMax = computed(() => {
  const maxValue = Math.max(...currentRevenueChart.value.values)
  return Math.ceil(maxValue / 10) * 10 || 10
})

const revenueChartPoints = computed(() => {
  const values = currentRevenueChart.value.values
  const usableWidth = chartWidth - chartPadding * 2
  const usableHeight = chartHeight - chartPadding * 2

  return values.map((value, index) => {
    const x = chartPadding +
      (values.length === 1 ? usableWidth / 2 : (index * usableWidth) / (values.length - 1))
    const y = chartHeight - chartPadding -
      (value / revenueChartMax.value) * usableHeight

    return { x, y, value }
  })
})

const revenuePolyline = computed(() =>
  revenueChartPoints.value
    .map(point => `${point.x},${point.y}`)
    .join(' ')
)

const revenueAreaPath = computed(() => {
  const points = revenueChartPoints.value

  if (!points.length) {
    return ''
  }

  const first = points[0]
  const last = points[points.length - 1]

  return `M ${first.x} ${chartHeight - chartPadding} L ${points
    .map(point => `${point.x} ${point.y}`)
    .join(' L ')} L ${last.x} ${chartHeight - chartPadding} Z`
})

const revenueChartTotal = computed(() =>
  currentRevenueChart.value.values.reduce((total, value) => total + value, 0)
)

const revenueChartAverage = computed(() => {
  const values = currentRevenueChart.value.values
  return values.length ? revenueChartTotal.value / values.length : 0
})

const formatChartMoney = value => {
  if (value >= 1000) {
    return `${(value / 1000).toFixed(1)} tỷ`
  }

  return `${value.toFixed(1)} triệu`
}

// ===============================
// BÁO CÁO KHÁM BỆNH TỪ BACKEND
// ===============================

const loadingReport = ref(false)
const reportError = ref('')

const medicalReport = ref({
  tongLichHen: 0,
  choXacNhan: 0,
  daXacNhan: 0,
  daHuy: 0,
  danhSach: []
})

const filters = ref({
  tuNgay: '',
  denNgay: '',
  trangThai: ''
})

const searchKeyword = ref('')

const buildReportUrl = () => {
  const params = new URLSearchParams()

  if (filters.value.tuNgay) {
    params.append('tuNgay', filters.value.tuNgay)
  }

  if (filters.value.denNgay) {
    params.append('denNgay', filters.value.denNgay)
  }

  if (filters.value.trangThai) {
    params.append('trangThai', filters.value.trangThai)
  }

  const queryString = params.toString()

  return queryString
    ? `https://datn-hospital-support-production.up.railway.app/api/giam-doc/bao-cao-kham-benh?${queryString}`
    : 'https://datn-hospital-support-production.up.railway.app/api/giam-doc/bao-cao-kham-benh'
}

const loadMedicalReport = async () => {
  loadingReport.value = true
  reportError.value = ''

  try {
    const response = await fetch(buildReportUrl())

    if (!response.ok) {
      throw new Error(
        `Không thể tải báo cáo. Mã lỗi: ${response.status}`
      )
    }

    const data = await response.json()

    medicalReport.value = {
      tongLichHen: data.tongLichHen ?? 0,
      choXacNhan: data.choXacNhan ?? 0,
      daXacNhan: data.daXacNhan ?? 0,
      daHuy: data.daHuy ?? 0,
      danhSach: Array.isArray(data.danhSach)
        ? data.danhSach
        : []
    }
  } catch (error) {
    console.error('Lỗi tải báo cáo khám bệnh:', error)

    reportError.value =
      'Không thể kết nối đến máy chủ. Vui lòng kiểm tra backend.'
  } finally {
    loadingReport.value = false
  }
}

const filteredAppointments = computed(() => {
  const keyword = searchKeyword.value
    .trim()
    .toLowerCase()

  if (!keyword) {
    return medicalReport.value.danhSach
  }

  return medicalReport.value.danhSach.filter(item => {
    return [
      item.tenBenhNhan,
      item.tenBacSi,
      item.tenKhoa,
      item.ngayHen,
      item.khungGio,
      item.trangThai,
      item.nguonTao
    ]
      .filter(Boolean)
      .some(value =>
        String(value)
          .toLowerCase()
          .includes(keyword)
      )
  })
})

const resetFilters = () => {
  filters.value = {
    tuNgay: '',
    denNgay: '',
    trangThai: ''
  }

  searchKeyword.value = ''

  loadMedicalReport()
}

const formatDate = dateValue => {
  if (!dateValue) {
    return 'Chưa cập nhật'
  }

  const parts = dateValue.split('-')

  if (parts.length !== 3) {
    return dateValue
  }

  return `${parts[2]}/${parts[1]}/${parts[0]}`
}

const getStatusLabel = status => {
  const labels = {
    CHO_XAC_NHAN: 'Chờ xác nhận',
    DA_XAC_NHAN: 'Đã xác nhận',
    DA_HUY: 'Đã hủy'
  }

  return labels[status] || status || 'Chưa cập nhật'
}

const getStatusClass = status => {
  const classes = {
    CHO_XAC_NHAN:
      'bg-amber-50 text-amber-700 border-amber-200',

    DA_XAC_NHAN:
      'bg-emerald-50 text-emerald-700 border-emerald-200',

    DA_HUY:
      'bg-rose-50 text-rose-700 border-rose-200'
  }

  return classes[status] ||
    'bg-gray-50 text-gray-600 border-gray-200'
}

const getSourceLabel = source => {
  const labels = {
    ONLINE: 'Trực tuyến',
    TAI_QUAY: 'Tại quầy'
  }

  return labels[source] || source || 'Chưa cập nhật'
}

onMounted(() => {
  loadMedicalReport()
  loadAnalyticsData()
})

watch(activePeriod, () => {
  loadAnalyticsData()
})
</script>

<template>
  <div class="space-y-7 animate-fade-in">
    <!-- HERO -->
    <section class="relative overflow-hidden rounded-[32px] bg-gradient-to-br from-violet-800 via-purple-700 to-indigo-700 p-6 md:p-8 text-white shadow-xl">
      <div class="absolute -top-24 -right-20 h-64 w-64 rounded-full bg-white/10 blur-2xl"></div>
      <div class="absolute -bottom-28 -left-20 h-72 w-72 rounded-full bg-fuchsia-300/10 blur-3xl"></div>

      <div class="relative flex flex-col xl:flex-row xl:items-center xl:justify-between gap-6">
        <div class="max-w-2xl">
          <div class="mb-3 inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-bold backdrop-blur">
            <i class="bi bi-activity"></i>
            Trung tâm điều hành bệnh viện
          </div>

          <h2 class="text-3xl md:text-4xl font-black tracking-tight">
            Báo cáo vận hành & khám bệnh
          </h2>

          <p class="mt-3 text-sm md:text-base text-purple-100 leading-relaxed">
            Theo dõi doanh thu, lưu lượng bệnh nhân, hiệu suất các khoa và tình trạng lịch khám trên cùng một bảng điều khiển.
          </p>
        </div>

        <div class="grid grid-cols-2 gap-3 min-w-fit">
          <div class="rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur">
            <p class="text-[11px] font-bold uppercase text-purple-200">Kỳ đang xem</p>
            <p class="mt-1 text-lg font-black">
              {{ activePeriod === 'week' ? 'Tuần này' : activePeriod === 'month' ? 'Tháng này' : activePeriod === 'quarter' ? 'Quý này' : 'Năm nay' }}
            </p>
          </div>

          <div class="rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur">
            <p class="text-[11px] font-bold uppercase text-purple-200">Nhân sự</p>
            <p class="mt-1 text-lg font-black">{{ staff.length }} người</p>
          </div>
        </div>
      </div>

      <div class="relative mt-7 flex flex-wrap gap-2 rounded-2xl bg-black/10 p-1.5 w-fit">
        <button
          v-for="period in [
            { key: 'week', label: 'Tuần này' },
            { key: 'month', label: 'Tháng này' },
            { key: 'quarter', label: 'Quý này' },
            { key: 'year', label: 'Năm nay' }
          ]"
          :key="period.key"
          type="button"
          @click="activePeriod = period.key"
          class="rounded-xl px-4 py-2.5 text-xs font-black transition-all"
          :class="activePeriod === period.key ? 'bg-white text-purple-700 shadow-lg' : 'text-purple-100 hover:bg-white/10'"
        >
          {{ period.label }}
        </button>
      </div>
    </section>

    <!-- KPI CARDS -->
    <section class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
      <!-- Card 1: Doanh thu -->
      <article class="group relative overflow-hidden rounded-3xl border border-purple-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-purple-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Tổng doanh thu</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ currentRevenue.toLocaleString('vi-VN') }}đ</h3>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-purple-700 text-white shadow-lg shadow-purple-200">
              <i class="bi bi-cash-stack text-xl"></i>
            </div>
          </div>
          <div class="mt-3 pt-3 border-t border-gray-100 flex flex-wrap gap-x-4 gap-y-1 text-xs">
            <div>
              <span class="text-gray-400 font-medium">Tiền khám:</span>
              <span class="ml-1 font-bold text-indigo-600">{{ dbAnalytics.tienKham.toLocaleString('vi-VN') }}đ</span>
            </div>
            <div>
              <span class="text-gray-400 font-medium">Tiền thuốc:</span>
              <span class="ml-1 font-bold text-purple-600">{{ dbAnalytics.tienThuoc.toLocaleString('vi-VN') }}đ</span>
            </div>
          </div>
        </div>
      </article>

      <!-- Card 2: Ca tiếp đón (Online vs Quầy) -->
      <article class="group relative overflow-hidden rounded-3xl border border-blue-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-blue-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Ca tiếp đón bệnh nhân</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ dbAnalytics.receptionsTotal }} ca</h3>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-600 text-white shadow-lg shadow-blue-200">
              <i class="bi bi-people-fill text-xl"></i>
            </div>
          </div>
          <div class="mt-3 pt-3 border-t border-gray-100 flex flex-wrap gap-x-4 gap-y-1 text-xs">
            <div>
              <span class="text-gray-400 font-medium">Online:</span>
              <span class="ml-1 font-bold text-cyan-600">{{ dbAnalytics.receptionsOnline }} ca</span>
            </div>
            <div>
              <span class="text-gray-400 font-medium">Tại quầy:</span>
              <span class="ml-1 font-bold text-blue-650">{{ dbAnalytics.receptionsCounter }} ca</span>
            </div>
          </div>
        </div>
      </article>

      <!-- Card 3: Số đơn thuốc đã cấp phát -->
      <article class="group relative overflow-hidden rounded-3xl border border-emerald-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-emerald-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Đơn thuốc đã cấp phát</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ dbAnalytics.dispensedPrescriptions }} đơn</h3>
              <p class="mt-2 text-xs font-bold text-emerald-700"><i class="bi bi-capsule-hd mr-1"></i>Trạng thái đã phát thuốc</p>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-600 text-white shadow-lg shadow-emerald-200">
              <i class="bi bi-capsule text-xl"></i>
            </div>
          </div>
        </div>
      </article>

      <!-- Card 4: Số ca đã khám xong -->
      <article class="group relative overflow-hidden rounded-3xl border border-cyan-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-cyan-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Số ca khám hoàn thành</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ dbAnalytics.completedExams }} ca</h3>
              <p class="mt-2 text-xs font-bold text-cyan-700"><i class="bi bi-clipboard2-pulse mr-1"></i>Đã hoàn thành khám & kê đơn</p>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-cyan-600 text-white shadow-lg shadow-cyan-200">
              <i class="bi bi-activity text-xl"></i>
            </div>
          </div>
        </div>
      </article>

      <!-- Card 5: Lịch đã xác nhận -->
      <article class="group relative overflow-hidden rounded-3xl border border-indigo-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-indigo-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Lịch đã xác nhận</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ medicalReport.daXacNhan }} ca</h3>
              <p class="mt-2 text-xs font-bold text-indigo-700"><i class="bi bi-calendar-check mr-1"></i>Sắp diễn ra</p>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-indigo-600 text-white shadow-lg shadow-indigo-200">
              <i class="bi bi-calendar2-check text-xl"></i>
            </div>
          </div>
        </div>
      </article>

      <!-- Card 6: Chờ xác nhận -->
      <article class="group relative overflow-hidden rounded-3xl border border-amber-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-amber-100/70"></div>
        <div class="relative flex flex-col justify-between h-full min-h-[110px]">
          <div class="relative flex items-start justify-between gap-4">
            <div>
              <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Chờ xác nhận</p>
              <h3 class="mt-2 text-2xl font-black text-gray-900">{{ medicalReport.choXacNhan }} ca</h3>
              <p class="mt-2 text-xs font-bold text-amber-700"><i class="bi bi-hourglass-split mr-1"></i>Cần duyệt gấp</p>
            </div>
            <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-amber-500 text-white shadow-lg shadow-amber-200">
              <i class="bi bi-hourglass-bottom text-xl"></i>
            </div>
          </div>
        </div>
      </article>
    </section>

    <!-- REVENUE CHART + APPOINTMENT SUMMARY -->
    <section class="grid grid-cols-1 xl:grid-cols-12 gap-6">
      <!-- LEFT: REVENUE CHART -->
      <div class="xl:col-span-8 rounded-3xl border border-gray-100 bg-white p-5 md:p-6 shadow-sm">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between mb-6">
          <div>
            <p class="text-xs font-black uppercase tracking-wider text-purple-600">Biểu đồ tiền</p>
            <h3 class="mt-1 text-xl font-black text-gray-900">Doanh thu theo thời gian</h3>
            <p class="mt-1 text-sm text-gray-400">Đơn vị hiển thị: triệu đồng</p>
          </div>

          <div class="flex items-center gap-3">
            <div class="rounded-2xl bg-purple-50 px-4 py-3">
              <p class="text-[10px] font-black uppercase text-purple-500">Tổng kỳ</p>
              <p class="mt-1 text-sm font-black text-purple-800">{{ currentRevenue.toLocaleString('vi-VN') }}đ</p>
            </div>
            <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-purple-700 text-white shadow-lg shadow-purple-200">
              <i class="bi bi-graph-up-arrow text-xl"></i>
            </div>
          </div>
        </div>

        <div class="grid grid-cols-2 gap-3 mb-5">
          <div class="rounded-2xl border border-gray-100 bg-gray-50 p-4">
            <div class="flex items-center gap-2 text-xs font-bold text-gray-500">
              <i class="bi bi-wallet2 text-purple-600"></i>
              Tổng dữ liệu biểu đồ
            </div>
            <p class="mt-2 text-lg font-black text-gray-900">{{ formatChartMoney(revenueChartTotal) }}</p>
          </div>
          <div class="rounded-2xl border border-gray-100 bg-gray-50 p-4">
            <div class="flex items-center gap-2 text-xs font-bold text-gray-500">
              <i class="bi bi-calculator-fill text-purple-600"></i>
              Trung bình mỗi mốc
            </div>
            <p class="mt-2 text-lg font-black text-gray-900">{{ formatChartMoney(revenueChartAverage) }}</p>
          </div>
        </div>

        <div class="overflow-x-auto">
          <div class="min-w-[680px] rounded-3xl bg-gradient-to-b from-purple-50/70 to-white p-4">
            <svg
              :viewBox="`0 0 ${chartWidth} ${chartHeight}`"
              class="h-[300px] w-full"
              role="img"
              aria-label="Biểu đồ doanh thu"
            >
              <defs>
                <linearGradient id="revenueArea" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#7e22ce" stop-opacity="0.28" />
                  <stop offset="100%" stop-color="#7e22ce" stop-opacity="0.02" />
                </linearGradient>
              </defs>

              <g v-for="line in 5" :key="line">
                <line
                  :x1="chartPadding"
                  :x2="chartWidth - chartPadding"
                  :y1="chartPadding + ((line - 1) * (chartHeight - chartPadding * 2)) / 4"
                  :y2="chartPadding + ((line - 1) * (chartHeight - chartPadding * 2)) / 4"
                  stroke="#e5e7eb"
                  stroke-dasharray="5 6"
                />
                <text
                  x="4"
                  :y="chartPadding + ((line - 1) * (chartHeight - chartPadding * 2)) / 4 + 4"
                  fill="#9ca3af"
                  font-size="10"
                  font-weight="700"
                >
                  {{ Math.round(revenueChartMax - ((line - 1) * revenueChartMax) / 4) }}
                </text>
              </g>

              <path :d="revenueAreaPath" fill="url(#revenueArea)" />

              <polyline
                :points="revenuePolyline"
                fill="none"
                stroke="#7e22ce"
                stroke-width="5"
                stroke-linecap="round"
                stroke-linejoin="round"
              />

              <g v-for="(point, index) in revenueChartPoints" :key="index">
                <circle
                  :cx="point.x"
                  :cy="point.y"
                  r="8"
                  fill="white"
                  stroke="#7e22ce"
                  stroke-width="4"
                />
                <text
                  :x="point.x"
                  :y="point.y - 15"
                  text-anchor="middle"
                  fill="#581c87"
                  font-size="11"
                  font-weight="800"
                >
                  {{ point.value }}
                </text>
                <text
                  :x="point.x"
                  :y="chartHeight - 6"
                  text-anchor="middle"
                  fill="#6b7280"
                  font-size="11"
                  font-weight="700"
                >
                  {{ currentRevenueChart.labels[index] }}
                </text>
              </g>
            </svg>
          </div>
        </div>

        <div class="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-emerald-50 px-4 py-3">
          <div class="flex items-center gap-3">
            <span class="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-600 text-white">
              <i class="bi bi-arrow-up-right"></i>
            </span>
            <div>
              <p class="text-xs font-bold text-emerald-700">Xu hướng doanh thu</p>
              <p class="text-sm font-black text-gray-900">Tăng 12% so với kỳ trước</p>
            </div>
          </div>
          <span class="rounded-full bg-white px-3 py-1.5 text-xs font-black text-emerald-700 shadow-sm">Đang tăng trưởng</span>
        </div>
      </div>

      <!-- RIGHT: APPOINTMENT SUMMARY -->
      <div class="xl:col-span-4 rounded-3xl border border-gray-100 bg-white p-5 md:p-6 shadow-sm">
        <div class="flex items-center justify-between mb-6">
          <div>
            <p class="text-xs font-black uppercase tracking-wider text-indigo-600">Tình trạng lịch khám</p>
            <h3 class="mt-1 text-xl font-black text-gray-900">Tổng quan hôm nay</h3>
          </div>
          <button type="button" @click="loadMedicalReport" :disabled="loadingReport" class="flex h-10 w-10 items-center justify-center rounded-xl bg-gray-100 text-gray-600 hover:bg-purple-100 hover:text-purple-700 disabled:opacity-50">
            <i class="bi bi-arrow-clockwise" :class="{ 'animate-spin': loadingReport }"></i>
          </button>
        </div>

        <div class="space-y-3">
          <div class="flex items-center justify-between rounded-2xl border border-purple-100 bg-purple-50 p-4">
            <div class="flex items-center gap-3">
              <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-purple-700 text-white"><i class="bi bi-calendar3"></i></span>
              <div><p class="text-xs font-bold text-gray-500">Tổng lịch hẹn</p><p class="text-2xl font-black text-gray-900">{{ medicalReport.tongLichHen }}</p></div>
            </div>
            <i class="bi bi-chevron-right text-purple-300"></i>
          </div>

          <div class="flex items-center justify-between rounded-2xl border border-emerald-100 bg-emerald-50 p-4">
            <div class="flex items-center gap-3">
              <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-600 text-white"><i class="bi bi-calendar-check-fill"></i></span>
              <div><p class="text-xs font-bold text-gray-500">Đã xác nhận</p><p class="text-2xl font-black text-gray-900">{{ medicalReport.daXacNhan }}</p></div>
            </div>
            <span class="rounded-full bg-white px-2.5 py-1 text-xs font-black text-emerald-700">Sẵn sàng</span>
          </div>

          <div class="flex items-center justify-between rounded-2xl border border-amber-100 bg-amber-50 p-4">
            <div class="flex items-center gap-3">
              <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-500 text-white"><i class="bi bi-hourglass-split"></i></span>
              <div><p class="text-xs font-bold text-gray-500">Chờ xác nhận</p><p class="text-2xl font-black text-gray-900">{{ medicalReport.choXacNhan }}</p></div>
            </div>
            <span class="rounded-full bg-white px-2.5 py-1 text-xs font-black text-amber-700">Cần xử lý</span>
          </div>

          <div class="flex items-center justify-between rounded-2xl border border-rose-100 bg-rose-50 p-4">
            <div class="flex items-center gap-3">
              <span class="flex h-11 w-11 items-center justify-center rounded-xl bg-rose-500 text-white"><i class="bi bi-calendar-x-fill"></i></span>
              <div><p class="text-xs font-bold text-gray-500">Đã hủy</p><p class="text-2xl font-black text-gray-900">{{ medicalReport.daHuy }}</p></div>
            </div>
            <span class="rounded-full bg-white px-2.5 py-1 text-xs font-black text-rose-700">Đã đóng</span>
          </div>
        </div>

        <div class="mt-5 rounded-2xl bg-gray-900 p-4 text-white">
          <div class="flex items-start gap-3">
            <span class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white/10"><i class="bi bi-lightning-charge-fill"></i></span>
            <div>
              <p class="text-sm font-black">Ưu tiên xử lý lịch chờ</p>
              <p class="mt-1 text-xs leading-relaxed text-gray-300">Hiện có {{ medicalReport.choXacNhan }} lịch cần xác nhận sớm để tránh ảnh hưởng thời gian khám.</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- DEPARTMENT PERFORMANCE (HIỆU SUẤT CÁC KHOA) -->
    <section class="rounded-3xl border border-gray-100 bg-white p-5 md:p-6 shadow-sm">
      <div class="mb-6">
        <p class="text-xs font-black uppercase tracking-wider text-purple-600">Vận hành chuyên khoa</p>
        <h3 class="mt-1 text-xl font-black text-gray-900">Hiệu suất hoạt động các khoa</h3>
        <p class="mt-1 text-sm text-gray-400">Tỷ lệ đóng góp lượt khám và số lượng bệnh nhân của từng chuyên khoa trong kỳ.</p>
      </div>

      <div v-if="currentEfficiency.length === 0" class="py-8 text-center text-gray-400 font-bold">
        Chưa có dữ liệu hiệu suất khoa cho kỳ này.
      </div>
      <div v-else class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
        <div v-for="dept in currentEfficiency" :key="dept.name" class="rounded-2xl border border-gray-100 bg-gray-50/50 p-4 transition hover:bg-white hover:shadow-md">
          <div class="flex items-center justify-between mb-3">
            <span class="text-sm font-black text-gray-800">{{ dept.name }}</span>
            <span class="rounded-full bg-purple-50 px-2.5 py-1 text-xs font-black text-purple-700">{{ dept.patients }} lượt</span>
          </div>
          <div class="relative w-full h-3 rounded-full bg-gray-100 overflow-hidden">
            <div class="absolute top-0 left-0 h-full rounded-full transition-all duration-500" :class="dept.color || 'bg-purple-600'" :style="{ width: `${dept.rate}%` }"></div>
          </div>
          <div class="flex justify-between items-center mt-2 text-xs font-bold text-gray-400">
            <span>Hiệu suất/Tỷ lệ</span>
            <span class="text-gray-700 font-extrabold">{{ dept.rate }}%</span>
          </div>
        </div>
      </div>
    </section>

    <!-- REPORT HEADER -->
    <section class="flex flex-col gap-4 rounded-3xl border border-gray-100 bg-white p-6 shadow-sm lg:flex-row lg:items-center lg:justify-between">
      <div>
        <p class="text-xs font-black uppercase tracking-wider text-purple-600">Dữ liệu từ hệ thống</p>
        <h3 class="mt-1 text-2xl font-black text-gray-900">Báo cáo chi tiết lịch khám</h3>
        <p class="mt-1 text-sm text-gray-400">Tra cứu lịch khám theo ngày, trạng thái, bệnh nhân, bác sĩ hoặc khoa.</p>
      </div>
      <button type="button" @click="loadMedicalReport" :disabled="loadingReport" class="inline-flex items-center justify-center rounded-2xl bg-gray-900 px-5 py-3 text-sm font-black text-white hover:bg-purple-800 disabled:opacity-50">
        <i class="bi bi-arrow-repeat mr-2" :class="{ 'animate-spin': loadingReport }"></i>
        Làm mới dữ liệu
      </button>
    </section>

    <!-- FILTERS -->
    <section class="rounded-3xl border border-gray-100 bg-white p-5 md:p-6 shadow-sm">
      <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-12 gap-4">
        <div class="xl:col-span-2">
          <label class="mb-2 block text-xs font-black uppercase text-gray-500">Từ ngày</label>
          <input v-model="filters.tuNgay" type="date" class="w-full rounded-2xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm outline-none transition focus:border-purple-500 focus:bg-white focus:ring-4 focus:ring-purple-100" />
        </div>
        <div class="xl:col-span-2">
          <label class="mb-2 block text-xs font-black uppercase text-gray-500">Đến ngày</label>
          <input v-model="filters.denNgay" type="date" class="w-full rounded-2xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm outline-none transition focus:border-purple-500 focus:bg-white focus:ring-4 focus:ring-purple-100" />
        </div>
        <div class="xl:col-span-2">
          <label class="mb-2 block text-xs font-black uppercase text-gray-500">Trạng thái</label>
          <select v-model="filters.trangThai" class="w-full rounded-2xl border border-gray-200 bg-gray-50 px-4 py-3 text-sm outline-none transition focus:border-purple-500 focus:bg-white focus:ring-4 focus:ring-purple-100">
            <option value="">Tất cả trạng thái</option>
            <option value="CHO_XAC_NHAN">Chờ xác nhận</option>
            <option value="DA_XAC_NHAN">Đã xác nhận</option>
            <option value="DA_HUY">Đã hủy</option>
          </select>
        </div>
        <div class="xl:col-span-4">
          <label class="mb-2 block text-xs font-black uppercase text-gray-500">Tìm kiếm nhanh</label>
          <div class="relative">
            <i class="bi bi-search absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"></i>
            <input v-model="searchKeyword" type="text" placeholder="Tên bệnh nhân, bác sĩ, khoa..." class="w-full rounded-2xl border border-gray-200 bg-gray-50 py-3 pl-11 pr-4 text-sm outline-none transition focus:border-purple-500 focus:bg-white focus:ring-4 focus:ring-purple-100" />
          </div>
        </div>
        <div class="xl:col-span-2 flex items-end gap-2">
          <button type="button" @click="loadMedicalReport" :disabled="loadingReport" class="flex-1 rounded-2xl bg-purple-700 px-4 py-3 text-sm font-black text-white hover:bg-purple-800 disabled:opacity-50">Lọc</button>
          <button type="button" @click="resetFilters" class="rounded-2xl bg-gray-100 px-4 py-3 text-sm font-black text-gray-600 hover:bg-gray-200" title="Đặt lại"><i class="bi bi-arrow-counterclockwise"></i></button>
        </div>
      </div>
    </section>

    <div v-if="reportError" class="rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm font-bold text-rose-700">
      <i class="bi bi-exclamation-triangle-fill mr-2"></i>{{ reportError }}
    </div>

    <!-- TABLE -->
    <section class="overflow-hidden rounded-3xl border border-gray-100 bg-white shadow-sm">
      <div class="flex flex-col gap-3 border-b border-gray-100 px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h3 class="text-lg font-black text-gray-900">Danh sách lịch khám</h3>
          <p class="mt-1 text-xs font-semibold text-gray-400">Hiển thị {{ filteredAppointments.length }} kết quả</p>
        </div>
        <span class="w-fit rounded-full bg-purple-50 px-3 py-1.5 text-xs font-black text-purple-700">Cập nhật theo dữ liệu backend</span>
      </div>

      <div v-if="loadingReport" class="py-20 text-center text-gray-400">
        <i class="bi bi-arrow-clockwise animate-spin text-4xl text-purple-700"></i>
        <p class="mt-3 font-bold">Đang tải báo cáo...</p>
      </div>

      <div v-else-if="filteredAppointments.length === 0" class="py-20 text-center text-gray-400">
        <div class="mx-auto flex h-16 w-16 items-center justify-center rounded-3xl bg-gray-100"><i class="bi bi-calendar-x text-2xl"></i></div>
        <p class="mt-4 font-black text-gray-600">Không có dữ liệu lịch khám</p>
        <p class="mt-1 text-sm">Hãy thay đổi bộ lọc hoặc kiểm tra lại dữ liệu.</p>
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full min-w-[1100px]">
          <thead class="bg-gray-50/80">
            <tr>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">STT</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Bệnh nhân</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Bác sĩ phụ trách</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Chuyên khoa</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Ngày & giờ</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Trạng thái</th>
              <th class="px-5 py-4 text-left text-[11px] font-black uppercase tracking-wider text-gray-500">Nguồn tạo</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100">
            <tr v-for="(item, index) in filteredAppointments" :key="item.id" class="transition hover:bg-purple-50/40">
              <td class="px-5 py-4 text-sm font-bold text-gray-400">{{ index + 1 }}</td>
              <td class="px-5 py-4"><div class="flex items-center gap-3"><div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-purple-100 font-black text-purple-700">{{ (item.tenBenhNhan || 'B').charAt(0).toUpperCase() }}</div><div><p class="text-sm font-black text-gray-800">{{ item.tenBenhNhan || 'Chưa cập nhật' }}</p><p class="text-xs text-gray-400">Mã lịch: #{{ item.id }}</p></div></div></td>
              <td class="px-5 py-4 text-sm font-bold text-gray-700">{{ item.tenBacSi || 'Chưa cập nhật' }}</td>
              <td class="px-5 py-4"><span class="rounded-xl bg-indigo-50 px-3 py-1.5 text-xs font-black text-indigo-700">{{ item.tenKhoa || 'Chưa cập nhật' }}</span></td>
              <td class="px-5 py-4"><p class="text-sm font-black text-gray-700">{{ formatDate(item.ngayHen) }}</p><p class="mt-1 text-xs text-gray-400"><i class="bi bi-clock mr-1"></i>{{ item.khungGio || 'Chưa cập nhật' }}</p></td>
              <td class="px-5 py-4"><span class="inline-flex rounded-full border px-3 py-1.5 text-xs font-black" :class="getStatusClass(item.trangThai)">{{ getStatusLabel(item.trangThai) }}</span></td>
              <td class="px-5 py-4 text-sm font-semibold text-gray-600"><i class="bi mr-2" :class="item.nguonTao === 'ONLINE' ? 'bi-globe2 text-cyan-600' : 'bi-building text-purple-600'"></i>{{ getSourceLabel(item.nguonTao) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
