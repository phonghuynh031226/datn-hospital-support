<script setup>
import { computed } from 'vue'

const props = defineProps({
  bookings: {
    type: Array,
    required: true
  }
})

/* ========== COMPUTED STATS ========== */
const patientInRoom = computed(() => props.bookings.find(b => b.status === 'Đang khám' || b.status === 'Đang đọc KQ'))
const lane1Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 1'))
const lane2Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 2'))
const waitingPatients = computed(() => props.bookings.filter(b => b.status === 'Chờ khám'))
const atLabPatients = computed(() => props.bookings.filter(b => b.status === 'Đi xét nghiệm'))
const donePatients = computed(() => props.bookings.filter(b => b.status === 'Đã khám'))

const stats = computed(() => ({
  total: props.bookings.filter(b => b.status !== 'Đã hủy').length,
  lane1: lane1Queue.value.length,
  lane2: lane2Queue.value.length,
  inRoom: patientInRoom.value ? 1 : 0,
  done: donePatients.value.length,
  waiting: waitingPatients.value.length,
  atLab: atLabPatients.value.length
}))
</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Báo cáo thống kê lượt khám hôm nay</h2>
      <p class="text-sm text-gray-400">Biểu đồ tổng quan phân luồng và lưu lượng tiếp nhận.</p>
    </div>
    
    <div class="grid grid-cols-1 md:grid-cols-2 gap-8">
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm space-y-4">
        <h3 class="text-lg font-bold text-gray-850 border-b pb-2">Tổng kết phân luồng</h3>
        <div class="space-y-3 text-sm text-gray-700 pt-1">
          <div class="flex justify-between border-b pb-2 border-gray-100"><span>Tổng bệnh nhân hôm nay:</span><span class="font-bold text-gray-800">{{ stats.total }} ca</span></div>
          <div class="flex justify-between border-b pb-2 border-gray-100"><span>Đang chờ phân loại:</span><span class="font-bold text-amber-600">{{ stats.waiting }} ca</span></div>
          <div class="flex justify-between border-b pb-2 border-gray-100"><span>Làn 1 (Khám mới):</span><span class="font-bold text-blue-700">{{ stats.lane1 }} ca</span></div>
          <div class="flex justify-between border-b pb-2 border-gray-100"><span>Làn 2 (Có kết quả):</span><span class="font-bold text-emerald-600">{{ stats.lane2 }} ca</span></div>
          <div class="flex justify-between border-b pb-2 border-gray-100"><span>Đang xét nghiệm:</span><span class="font-bold text-purple-600">{{ stats.atLab }} ca</span></div>
          <div class="flex justify-between pb-2"><span>Đã khám xong:</span><span class="font-bold text-gray-800">{{ stats.done }} ca</span></div>
        </div>
      </div>
      
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
        <h3 class="text-lg font-bold text-gray-855 mb-4">Hiệu suất phân luồng</h3>
        <div class="space-y-4">
          <div class="space-y-1">
            <div class="flex justify-between text-sm"><span class="font-bold text-blue-700">Làn 1 — Khám mới</span><span class="text-gray-400">{{ stats.lane1 }} / {{ stats.total }}</span></div>
            <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden"><div class="bg-blue-500 h-full rounded-full transition-all duration-700" :style="{ width: stats.total ? `${(stats.lane1 / stats.total) * 100}%` : '0%' }"></div></div>
          </div>
          <div class="space-y-1">
            <div class="flex justify-between text-sm"><span class="font-bold text-emerald-600">Làn 2 — Có kết quả</span><span class="text-gray-400">{{ stats.lane2 }} / {{ stats.total }}</span></div>
            <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden"><div class="bg-emerald-500 h-full rounded-full transition-all duration-700" :style="{ width: stats.total ? `${(stats.lane2 / stats.total) * 100}%` : '0%' }"></div></div>
          </div>
          <div class="space-y-1">
            <div class="flex justify-between text-sm"><span class="font-bold text-gray-655">Hoàn thành</span><span class="text-gray-400">{{ stats.done }} / {{ stats.total }}</span></div>
            <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden"><div class="bg-gray-500 h-full rounded-full transition-all duration-700" :style="{ width: stats.total ? `${(stats.done / stats.total) * 100}%` : '0%' }"></div></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
