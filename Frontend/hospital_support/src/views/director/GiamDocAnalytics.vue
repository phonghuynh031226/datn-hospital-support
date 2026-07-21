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
  <div class="space-y-8 animate-fade-in">

    <!-- ========================= -->
    <!-- PHẦN TỔNG QUAN HIỆN TẠI -->
    <!-- ========================= -->

    <div
      class="flex flex-col md:flex-row md:items-end md:justify-between gap-4"
    >
      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Tổng quan báo cáo & Doanh thu
        </h2>

        <p class="text-sm text-gray-400">
          Xem trực quan biểu đồ doanh số đóng viện phí,
          lưu lượng bệnh nhân và hiệu suất buồng bệnh.
        </p>
      </div>

      <div class="flex gap-1 bg-gray-100 p-1 rounded-2xl">
        <button
          @click="activePeriod = 'week'"
          class="px-4 py-2 rounded-xl text-xs font-bold transition-all"
          :class="
            activePeriod === 'week'
              ? 'bg-purple-700 text-white shadow-sm'
              : 'text-gray-500 hover:text-gray-800'
          "
        >
          Tuần này
        </button>

        <button
          @click="activePeriod = 'month'"
          class="px-4 py-2 rounded-xl text-xs font-bold transition-all"
          :class="
            activePeriod === 'month'
              ? 'bg-purple-700 text-white shadow-sm'
              : 'text-gray-500 hover:text-gray-800'
          "
        >
          Tháng này
        </button>

        <button
          @click="activePeriod = 'quarter'"
          class="px-4 py-2 rounded-xl text-xs font-bold transition-all"
          :class="
            activePeriod === 'quarter'
              ? 'bg-purple-700 text-white shadow-sm'
              : 'text-gray-500 hover:text-gray-800'
          "
        >
          Quý này
        </button>

        <button
          @click="activePeriod = 'year'"
          class="px-4 py-2 rounded-xl text-xs font-bold transition-all"
          :class="
            activePeriod === 'year'
              ? 'bg-purple-700 text-white shadow-sm'
              : 'text-gray-500 hover:text-gray-800'
          "
        >
          Năm nay
        </button>
      </div>
    </div>

    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div
        class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between"
      >
        <div>
          <span
            class="text-xs text-gray-400 font-bold uppercase"
          >
            Tổng doanh thu viện phí
          </span>

          <h4
            class="text-3xl font-black text-purple-700 mt-1"
          >
            {{ currentRevenue.toLocaleString('vi-VN') }}đ
          </h4>

          <span
            class="text-xs text-emerald-600 font-semibold mt-1 block"
          >
            <i class="bi bi-graph-up mr-1"></i>
            Tăng 12% so với kỳ trước
          </span>
        </div>

        <span class="text-3xl bg-purple-50 p-3 rounded-2xl">
          💰
        </span>
      </div>

      <div
        class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between"
      >
        <div>
          <span
            class="text-xs text-gray-400 font-bold uppercase"
          >
            Lưu lượng bệnh nhân
          </span>

          <h4
            class="text-3xl font-black text-gray-800 mt-1"
          >
            {{ currentPatients }} lượt
          </h4>

          <span
            class="text-xs text-emerald-600 font-semibold mt-1 block"
          >
            <i class="bi bi-people-fill mr-1"></i>
            Số lượt khám kỳ hiện tại
          </span>
        </div>

        <span class="text-3xl bg-emerald-50 p-3 rounded-2xl">
          🤒
        </span>
      </div>

      <div
        class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between"
      >
        <div>
          <span
            class="text-xs text-gray-400 font-bold uppercase"
          >
            Tổng số nhân sự
          </span>

          <h4
            class="text-3xl font-black text-purple-700 mt-1"
          >
            {{ staff.length }} nhân sự
          </h4>

          <span
            class="text-xs text-purple-600 font-semibold mt-1 block"
          >
            <i class="bi bi-shield-check mr-1"></i>
            Hoạt động trực xoay ca
          </span>
        </div>

        <span class="text-3xl bg-purple-50 p-3 rounded-2xl">
          🧑‍⚕️
        </span>
      </div>
    </div>

    <div
      class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm"
    >
      <h3
        class="text-lg font-bold text-gray-800 mb-6 flex items-center gap-2"
      >
        <i class="bi bi-activity text-purple-700"></i>
        Tỷ lệ đăng ký khám & Công suất hoạt động các khoa
      </h3>

      <div class="space-y-5">
        <div
          v-for="item in currentEfficiency"
          :key="item.name"
          class="space-y-1"
        >
          <div class="flex justify-between text-sm">
            <span class="font-bold text-gray-700">
              {{ item.name }}
            </span>

            <span class="text-gray-400 font-semibold">
              {{ item.patients }} ca
              (Hiệu suất: {{ item.rate }}%)
            </span>
          </div>

          <div
            class="w-full bg-gray-100 h-3 rounded-full overflow-hidden"
          >
            <div
              :class="[
                item.color,
                'h-full rounded-full transition-all duration-1000'
              ]"
              :style="{ width: `${item.rate}%` }"
            ></div>
          </div>
        </div>
      </div>
    </div>

    <!-- ========================= -->
    <!-- BÁO CÁO KHÁM BỆNH -->
    <!-- ========================= -->

    <div class="pt-3">
      <div
        class="flex flex-col md:flex-row md:items-end md:justify-between gap-4"
      >
        <div>
          <h2 class="text-2xl font-black text-gray-800">
            Báo cáo khám bệnh
          </h2>

          <p class="text-sm text-gray-400">
            Theo dõi số lượng lịch khám và tình trạng xác nhận.
          </p>
        </div>

        <button
          type="button"
          @click="loadMedicalReport"
          :disabled="loadingReport"
          class="px-5 py-2.5 rounded-2xl bg-purple-700 text-white text-sm font-bold hover:bg-purple-800 disabled:opacity-50 transition-all"
        >
          <i
            class="bi bi-arrow-clockwise mr-2"
            :class="{ 'animate-spin': loadingReport }"
          ></i>

          Làm mới
        </button>
      </div>
    </div>

    <!-- Thẻ thống kê báo cáo khám bệnh -->

    <div
      class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-5"
    >
      <div
        class="bg-white p-5 rounded-3xl border border-gray-100 shadow-sm"
      >
        <div class="flex items-center justify-between">
          <div>
            <p
              class="text-xs font-bold uppercase text-gray-400"
            >
              Tổng lịch hẹn
            </p>

            <h3
              class="mt-2 text-3xl font-black text-purple-700"
            >
              {{ medicalReport.tongLichHen }}
            </h3>
          </div>

          <div
            class="w-12 h-12 rounded-2xl bg-purple-50 flex items-center justify-center text-purple-700"
          >
            <i class="bi bi-calendar2-check text-xl"></i>
          </div>
        </div>
      </div>

      <div
        class="bg-white p-5 rounded-3xl border border-gray-100 shadow-sm"
      >
        <div class="flex items-center justify-between">
          <div>
            <p
              class="text-xs font-bold uppercase text-gray-400"
            >
              Chờ xác nhận
            </p>

            <h3
              class="mt-2 text-3xl font-black text-amber-600"
            >
              {{ medicalReport.choXacNhan }}
            </h3>
          </div>

          <div
            class="w-12 h-12 rounded-2xl bg-amber-50 flex items-center justify-center text-amber-600"
          >
            <i class="bi bi-hourglass-split text-xl"></i>
          </div>
        </div>
      </div>

      <div
        class="bg-white p-5 rounded-3xl border border-gray-100 shadow-sm"
      >
        <div class="flex items-center justify-between">
          <div>
            <p
              class="text-xs font-bold uppercase text-gray-400"
            >
              Đã xác nhận
            </p>

            <h3
              class="mt-2 text-3xl font-black text-emerald-600"
            >
              {{ medicalReport.daXacNhan }}
            </h3>
          </div>

          <div
            class="w-12 h-12 rounded-2xl bg-emerald-50 flex items-center justify-center text-emerald-600"
          >
            <i class="bi bi-check-circle text-xl"></i>
          </div>
        </div>
      </div>

      <div
        class="bg-white p-5 rounded-3xl border border-gray-100 shadow-sm"
      >
        <div class="flex items-center justify-between">
          <div>
            <p
              class="text-xs font-bold uppercase text-gray-400"
            >
              Đã hủy
            </p>

            <h3
              class="mt-2 text-3xl font-black text-rose-600"
            >
              {{ medicalReport.daHuy }}
            </h3>
          </div>

          <div
            class="w-12 h-12 rounded-2xl bg-rose-50 flex items-center justify-center text-rose-600"
          >
            <i class="bi bi-x-circle text-xl"></i>
          </div>
        </div>
      </div>
    </div>

    <!-- Bộ lọc -->

    <div
      class="bg-white p-5 md:p-6 rounded-3xl border border-gray-100 shadow-sm"
    >
      <div
        class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-5 gap-4"
      >
        <div>
          <label
            class="block text-xs font-bold text-gray-500 mb-2"
          >
            Từ ngày
          </label>

          <input
            v-model="filters.tuNgay"
            type="date"
            class="w-full px-4 py-3 rounded-2xl border border-gray-200 outline-none focus:border-purple-600"
          />
        </div>

        <div>
          <label
            class="block text-xs font-bold text-gray-500 mb-2"
          >
            Đến ngày
          </label>

          <input
            v-model="filters.denNgay"
            type="date"
            class="w-full px-4 py-3 rounded-2xl border border-gray-200 outline-none focus:border-purple-600"
          />
        </div>

        <div>
          <label
            class="block text-xs font-bold text-gray-500 mb-2"
          >
            Trạng thái
          </label>

          <select
            v-model="filters.trangThai"
            class="w-full px-4 py-3 rounded-2xl border border-gray-200 outline-none focus:border-purple-600 bg-white"
          >
            <option value="">Tất cả trạng thái</option>
            <option value="CHO_XAC_NHAN">
              Chờ xác nhận
            </option>
            <option value="DA_XAC_NHAN">
              Đã xác nhận
            </option>
            <option value="DA_HUY">
              Đã hủy
            </option>
          </select>
        </div>

        <div>
          <label
            class="block text-xs font-bold text-gray-500 mb-2"
          >
            Tìm kiếm
          </label>

          <input
            v-model="searchKeyword"
            type="text"
            placeholder="Tên bệnh nhân, bác sĩ..."
            class="w-full px-4 py-3 rounded-2xl border border-gray-200 outline-none focus:border-purple-600"
          />
        </div>

        <div class="flex items-end gap-2">
          <button
            type="button"
            @click="loadMedicalReport"
            :disabled="loadingReport"
            class="flex-1 px-4 py-3 rounded-2xl bg-purple-700 text-white text-sm font-bold hover:bg-purple-800 disabled:opacity-50"
          >
            Lọc
          </button>

          <button
            type="button"
            @click="resetFilters"
            class="px-4 py-3 rounded-2xl bg-gray-100 text-gray-600 text-sm font-bold hover:bg-gray-200"
          >
            Đặt lại
          </button>
        </div>
      </div>
    </div>

    <!-- Thông báo lỗi -->

    <div
      v-if="reportError"
      class="p-4 rounded-2xl border border-rose-200 bg-rose-50 text-rose-700 text-sm font-semibold"
    >
      <i class="bi bi-exclamation-triangle mr-2"></i>
      {{ reportError }}
    </div>

    <!-- Bảng báo cáo -->

    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden"
    >
      <div
        class="px-6 py-5 border-b border-gray-100 flex items-center justify-between"
      >
        <div>
          <h3 class="font-black text-gray-800">
            Danh sách lịch khám
          </h3>

          <p class="text-xs text-gray-400 mt-1">
            Có {{ filteredAppointments.length }} lịch khám
          </p>
        </div>
      </div>

      <div
        v-if="loadingReport"
        class="py-16 text-center text-gray-400"
      >
        <i
          class="bi bi-arrow-clockwise animate-spin text-3xl text-purple-700"
        ></i>

        <p class="mt-3 font-semibold">
          Đang tải báo cáo...
        </p>
      </div>

      <div
        v-else-if="filteredAppointments.length === 0"
        class="py-16 text-center text-gray-400"
      >
        <i class="bi bi-calendar-x text-4xl"></i>

        <p class="mt-3 font-semibold">
          Không có dữ liệu lịch khám
        </p>
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full min-w-[1050px]">
          <thead class="bg-gray-50">
            <tr>
              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                STT
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Bệnh nhân
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Bác sĩ
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Khoa
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Ngày hẹn
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Khung giờ
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Trạng thái
              </th>

              <th
                class="px-5 py-4 text-left text-xs font-black uppercase text-gray-500"
              >
                Nguồn tạo
              </th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">
            <tr
              v-for="(item, index) in filteredAppointments"
              :key="item.id"
              class="hover:bg-purple-50/30 transition-colors"
            >
              <td
                class="px-5 py-4 text-sm font-semibold text-gray-400"
              >
                {{ index + 1 }}
              </td>

              <td
                class="px-5 py-4 text-sm font-bold text-gray-800"
              >
                {{ item.tenBenhNhan || 'Chưa cập nhật' }}
              </td>

              <td
                class="px-5 py-4 text-sm font-semibold text-gray-700"
              >
                {{ item.tenBacSi || 'Chưa cập nhật' }}
              </td>

              <td
                class="px-5 py-4 text-sm text-gray-600"
              >
                {{ item.tenKhoa || 'Chưa cập nhật' }}
              </td>

              <td
                class="px-5 py-4 text-sm font-semibold text-gray-700"
              >
                {{ formatDate(item.ngayHen) }}
              </td>

              <td
                class="px-5 py-4 text-sm text-gray-600"
              >
                {{ item.khungGio || 'Chưa cập nhật' }}
              </td>

              <td class="px-5 py-4">
                <span
                  class="inline-flex px-3 py-1.5 rounded-full border text-xs font-bold"
                  :class="getStatusClass(item.trangThai)"
                >
                  {{ getStatusLabel(item.trangThai) }}
                </span>
              </td>

              <td
                class="px-5 py-4 text-sm text-gray-600"
              >
                {{ getSourceLabel(item.nguonTao) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

  </div>
</template>