<script setup>
import { ref, computed, onMounted } from 'vue'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const activePeriod = ref('month')

// ===============================
// DỮ LIỆU TỔNG QUAN HIỆN TẠI
// ===============================

const analyticsData = {
  week: {
    revenue: 32400000,
    patients: 310,
    efficiency: [
      {
        name: 'Khoa Tim mạch',
        patients: 78,
        rate: 82,
        color: 'bg-indigo-600'
      },
      {
        name: 'Khoa Nội tổng quát',
        patients: 105,
        rate: 88,
        color: 'bg-emerald-600'
      },
      {
        name: 'Khoa Ngoại khoa',
        patients: 45,
        rate: 60,
        color: 'bg-amber-600'
      },
      {
        name: 'Khoa Sản phụ khoa',
        patients: 38,
        rate: 70,
        color: 'bg-rose-600'
      },
      {
        name: 'Khoa Mắt',
        patients: 44,
        rate: 75,
        color: 'bg-purple-600'
      }
    ]
  },

  month: {
    revenue: 154200000,
    patients: 1420,
    efficiency: [
      {
        name: 'Khoa Tim mạch',
        patients: 350,
        rate: 85,
        color: 'bg-indigo-600'
      },
      {
        name: 'Khoa Nội tổng quát',
        patients: 480,
        rate: 92,
        color: 'bg-emerald-600'
      },
      {
        name: 'Khoa Ngoại khoa',
        patients: 210,
        rate: 65,
        color: 'bg-amber-600'
      },
      {
        name: 'Khoa Sản phụ khoa',
        patients: 180,
        rate: 78,
        color: 'bg-rose-600'
      },
      {
        name: 'Khoa Mắt',
        patients: 200,
        rate: 80,
        color: 'bg-purple-600'
      }
    ]
  },

  quarter: {
    revenue: 462600000,
    patients: 4260,
    efficiency: [
      {
        name: 'Khoa Tim mạch',
        patients: 1050,
        rate: 87,
        color: 'bg-indigo-600'
      },
      {
        name: 'Khoa Nội tổng quát',
        patients: 1440,
        rate: 93,
        color: 'bg-emerald-600'
      },
      {
        name: 'Khoa Ngoại khoa',
        patients: 630,
        rate: 68,
        color: 'bg-amber-600'
      },
      {
        name: 'Khoa Sản phụ khoa',
        patients: 540,
        rate: 79,
        color: 'bg-rose-600'
      },
      {
        name: 'Khoa Mắt',
        patients: 600,
        rate: 82,
        color: 'bg-purple-600'
      }
    ]
  },

  year: {
    revenue: 1895000000,
    patients: 16800,
    efficiency: [
      {
        name: 'Khoa Tim mạch',
        patients: 4200,
        rate: 89,
        color: 'bg-indigo-600'
      },
      {
        name: 'Khoa Nội tổng quát',
        patients: 5600,
        rate: 94,
        color: 'bg-emerald-600'
      },
      {
        name: 'Khoa Ngoại khoa',
        patients: 2500,
        rate: 72,
        color: 'bg-amber-600'
      },
      {
        name: 'Khoa Sản phụ khoa',
        patients: 2100,
        rate: 81,
        color: 'bg-rose-600'
      },
      {
        name: 'Khoa Mắt',
        patients: 2400,
        rate: 84,
        color: 'bg-purple-600'
      }
    ]
  }
}

const currentRevenue = computed(
  () => analyticsData[activePeriod.value].revenue
)

const currentPatients = computed(
  () => analyticsData[activePeriod.value].patients
)

const currentEfficiency = computed(
  () => analyticsData[activePeriod.value].efficiency
)

const revenueChartData = {
  week: {
    labels: ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'],
    values: [3.8, 4.6, 4.1, 5.3, 4.7, 5.1, 4.8]
  },
  month: {
    labels: ['Tuần 1', 'Tuần 2', 'Tuần 3', 'Tuần 4'],
    values: [32.4, 36.8, 39.5, 45.5]
  },
  quarter: {
    labels: ['Tháng 1', 'Tháng 2', 'Tháng 3'],
    values: [142.8, 151.6, 168.2]
  },
  year: {
    labels: ['T1', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'T8', 'T9', 'T10', 'T11', 'T12'],
    values: [128, 136, 145, 151, 158, 164, 149, 172, 181, 176, 192, 243]
  }
}

const currentRevenueChart = computed(
  () => revenueChartData[activePeriod.value]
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
    ? `http://localhost:8080/api/giam-doc/bao-cao-kham-benh?${queryString}`
    : 'http://localhost:8080/api/giam-doc/bao-cao-kham-benh'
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
    <section class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-5">
      <article class="group relative overflow-hidden rounded-3xl border border-purple-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-purple-100/70"></div>
        <div class="relative flex items-start justify-between gap-4">
          <div>
            <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Tổng doanh thu</p>
            <h3 class="mt-2 text-2xl font-black text-gray-900">{{ currentRevenue.toLocaleString('vi-VN') }}đ</h3>
            <p class="mt-2 text-xs font-bold text-emerald-600"><i class="bi bi-arrow-up-right mr-1"></i>Tăng 12% so với kỳ trước</p>
          </div>
          <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-purple-700 text-white shadow-lg shadow-purple-200">
            <i class="bi bi-cash-stack text-xl"></i>
          </div>
        </div>
      </article>

      <article class="group relative overflow-hidden rounded-3xl border border-cyan-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-cyan-100/70"></div>
        <div class="relative flex items-start justify-between gap-4">
          <div>
            <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Lượt bệnh nhân</p>
            <h3 class="mt-2 text-2xl font-black text-gray-900">{{ currentPatients.toLocaleString('vi-VN') }} lượt</h3>
            <p class="mt-2 text-xs font-bold text-cyan-700"><i class="bi bi-people-fill mr-1"></i>Lưu lượng trong kỳ</p>
          </div>
          <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-cyan-600 text-white shadow-lg shadow-cyan-200">
            <i class="bi bi-person-heart text-xl"></i>
          </div>
        </div>
      </article>

      <article class="group relative overflow-hidden rounded-3xl border border-emerald-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-emerald-100/70"></div>
        <div class="relative flex items-start justify-between gap-4">
          <div>
            <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Lịch đã xác nhận</p>
            <h3 class="mt-2 text-2xl font-black text-gray-900">{{ medicalReport.daXacNhan }}</h3>
            <p class="mt-2 text-xs font-bold text-emerald-700"><i class="bi bi-check-circle-fill mr-1"></i>Đã sẵn sàng khám</p>
          </div>
          <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-600 text-white shadow-lg shadow-emerald-200">
            <i class="bi bi-calendar2-check text-xl"></i>
          </div>
        </div>
      </article>

      <article class="group relative overflow-hidden rounded-3xl border border-amber-100 bg-white p-5 shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
        <div class="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-amber-100/70"></div>
        <div class="relative flex items-start justify-between gap-4">
          <div>
            <p class="text-[11px] font-black uppercase tracking-wider text-gray-400">Chờ xác nhận</p>
            <h3 class="mt-2 text-2xl font-black text-gray-900">{{ medicalReport.choXacNhan }}</h3>
            <p class="mt-2 text-xs font-bold text-amber-700"><i class="bi bi-hourglass-split mr-1"></i>Cần xử lý sớm</p>
          </div>
          <div class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-amber-500 text-white shadow-lg shadow-amber-200">
            <i class="bi bi-hourglass-bottom text-xl"></i>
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
