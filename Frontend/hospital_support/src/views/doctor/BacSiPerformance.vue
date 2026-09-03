<script setup>
import { computed } from 'vue'

const props = defineProps({
  bookings: {
    type: Array,
    required: true
  }
})

const lane1Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 1').sort((a, b) => a.stt - b.stt))
const lane2Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 2').sort((a, b) => a.stt - b.stt))
const doneToday = computed(() => props.bookings.filter(b => b.status === 'Đã khám').length)
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Hiệu suất & Thống kê</h2>
      <p class="text-sm text-gray-400">Tổng quan số ca khám theo luồng.</p>
    </div>
    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs text-center">
        <span class="text-3xl">🆕</span>
        <h4 class="text-3xl font-black text-blue-700 mt-2">{{ lane1Queue.length }}</h4>
        <span class="text-xs text-gray-400 font-bold uppercase">Chờ khám mới (Làn 1)</span>
      </div>
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs text-center">
        <span class="text-3xl">🔄</span>
        <h4 class="text-3xl font-black text-emerald-600 mt-2">{{ lane2Queue.length }}</h4>
        <span class="text-xs text-gray-400 font-bold uppercase">Chờ đọc KQ (Làn 2)</span>
      </div>
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs text-center">
        <span class="text-3xl">✅</span>
        <h4 class="text-3xl font-black text-gray-700 mt-2">{{ doneToday }}</h4>
        <span class="text-xs text-gray-400 font-bold uppercase">Đã khám hôm nay</span>
      </div>
    </div>

    <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs">
      <h3 class="text-lg font-bold text-gray-800 mb-4">Tỷ lệ phân luồng</h3>
      <div class="space-y-4">
        <div class="space-y-1">
          <div class="flex justify-between text-sm">
            <span class="font-bold text-blue-700">Làn 1 — Khám mới</span>
            <span class="text-gray-400">{{ lane1Queue.length }}</span>
          </div>
          <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden">
            <div class="bg-blue-500 h-full rounded-full transition-all duration-700" :style="{ width: (lane1Queue.length + lane2Queue.length) ? `${(lane1Queue.length / (lane1Queue.length + lane2Queue.length)) * 100}%` : '0%' }"></div>
          </div>
        </div>
        <div class="space-y-1">
          <div class="flex justify-between text-sm">
            <span class="font-bold text-emerald-600">Làn 2 — Có kết quả</span>
            <span class="text-gray-400">{{ lane2Queue.length }}</span>
          </div>
          <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden">
            <div class="bg-emerald-500 h-full rounded-full transition-all duration-700" :style="{ width: (lane1Queue.length + lane2Queue.length) ? `${(lane2Queue.length / (lane1Queue.length + lane2Queue.length)) * 100}%` : '0%' }"></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
