<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const activePeriod = ref('month') // week, month, quarter, year

const analyticsData = {
  week: {
    revenue: 32400000,
    patients: 310,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 78, rate: 82, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 105, rate: 88, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 45, rate: 60, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 38, rate: 70, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 44, rate: 75, color: 'bg-purple-600' }
    ]
  },
  month: {
    revenue: 154200000,
    patients: 1420,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 350, rate: 85, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 480, rate: 92, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 210, rate: 65, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 180, rate: 78, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 200, rate: 80, color: 'bg-purple-600' }
    ]
  },
  quarter: {
    revenue: 462600000,
    patients: 4260,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 1050, rate: 87, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 1440, rate: 93, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 630, rate: 68, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 540, rate: 79, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 600, rate: 82, color: 'bg-purple-600' }
    ]
  },
  year: {
    revenue: 1895000000,
    patients: 16800,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 4200, rate: 89, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 5600, rate: 94, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 2500, rate: 72, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 2100, rate: 81, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 2400, rate: 84, color: 'bg-purple-600' }
    ]
  }
}

const currentRevenue = computed(() => analyticsData[activePeriod.value].revenue)
const currentPatients = computed(() => analyticsData[activePeriod.value].patients)
const currentEfficiency = computed(() => analyticsData[activePeriod.value].efficiency)
</script>

<template>
  <div class="space-y-8 animate-fade-in">
    <div class="flex flex-col md:flex-row md:items-end md:justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Tổng quan báo cáo & Doanh thu</h2>
        <p class="text-sm text-gray-400">Xem trực quan biểu đồ doanh số đóng viện phí, lưu lượng bệnh nhân và hiệu suất buồng bệnh.</p>
      </div>
      <!-- Period Filter Tabs -->
      <div class="flex gap-1 bg-gray-100 p-1 rounded-2xl">
        <button @click="activePeriod = 'week'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'week' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Tuần này</button>
        <button @click="activePeriod = 'month'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'month' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Tháng này</button>
        <button @click="activePeriod = 'quarter'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'quarter' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Quý này</button>
        <button @click="activePeriod = 'year'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'year' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Năm nay</button>
      </div>
    </div>

    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div>
          <span class="text-xs text-gray-400 font-bold uppercase">Tổng Doanh Thu Viện Phí</span>
          <h4 class="text-3xl font-black text-purple-700 mt-1">{{ currentRevenue.toLocaleString('vi-VN') }}đ</h4>
          <span class="text-xs text-emerald-600 font-semibold mt-1 block"><i class="bi bi-graph-up mr-1"></i> Tăng 12% so với kỳ trước</span>
        </div>
        <span class="text-3xl bg-purple-50 p-3 rounded-2xl">💰</span>
      </div>

      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div>
          <span class="text-xs text-gray-400 font-bold uppercase">Lưu Lượng Bệnh Nhân</span>
          <h4 class="text-3xl font-black text-gray-800 mt-1">{{ currentPatients }} lượt</h4>
          <span class="text-xs text-emerald-600 font-semibold mt-1 block"><i class="bi bi-people-fill mr-1"></i> Số lượt khám kỳ hiện tại</span>
        </div>
        <span class="text-3xl bg-emerald-50 p-3 rounded-2xl">🤒</span>
      </div>

      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div>
          <span class="text-xs text-gray-400 font-bold uppercase">Tổng Số Nhân Sự</span>
          <h4 class="text-3xl font-black text-purple-700 mt-1">{{ staff.length }} nhân sự</h4>
          <span class="text-xs text-purple-650 font-semibold mt-1 block"><i class="bi bi-shield-check mr-1"></i> Hoạt động trực xoay ca</span>
        </div>
        <span class="text-3xl bg-purple-50 p-3 rounded-2xl">🧑‍⚕️</span>
      </div>
    </div>

    <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm">
      <h3 class="text-lg font-bold text-gray-850 mb-6 flex items-center gap-2">
        <i class="bi bi-activity text-purple-700"></i>
        Tỷ Lệ Đăng Ký Khám & Công Suất Hoạt Động Các Khoa
      </h3>

      <div class="space-y-5">
        <div v-for="item in currentEfficiency" :key="item.name" class="space-y-1">
          <div class="flex justify-between text-sm">
            <span class="font-bold text-gray-750">{{ item.name }}</span>
            <span class="text-gray-400 font-semibold">{{ item.patients }} ca (Hiệu suất: {{ item.rate }}%)</span>
          </div>
          <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden">
            <div :class="[item.color, 'h-full rounded-full transition-all duration-1000']" :style="{ width: `${item.rate}%` }"></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
