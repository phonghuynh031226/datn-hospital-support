<script setup>
const props = defineProps({
  doctorSchedule: {
    type: String,
    required: true
  },
  doctorRoom: {
    type: String,
    required: true
  }
})
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Lịch trực bác sĩ</h2>
      <p class="text-sm text-gray-400">Thông tin ca trực và phòng khám được phân công.</p>
    </div>
    <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-6 text-sm text-gray-700">
        <div class="p-4 bg-gray-50 rounded-2xl border border-gray-100">
          <h4 class="font-bold text-sky-800 mb-2">Lịch trực Tuần này</h4>
          <p class="text-xs text-gray-600 leading-relaxed font-semibold">{{ doctorSchedule }}</p>
        </div>
        <div class="p-4 bg-gray-50 rounded-2xl border border-gray-100">
          <h4 class="font-bold text-sky-800 mb-2">Phòng khám được phân công</h4>
          <p class="text-xs text-gray-600 leading-relaxed font-semibold"><i class="bi bi-geo-alt text-sky-600 mr-1"></i>{{ doctorRoom }}</p>
        </div>
        <div class="p-4 bg-gray-50 rounded-2xl border border-gray-100">
          <h4 class="font-bold text-sky-800 mb-2">Quy tắc phân luồng</h4>
          <p class="text-xs text-gray-600 leading-relaxed">ĐD gọi BN so le: 1 Làn 1 → 1 Làn 2 → luân phiên liên tục.</p>
        </div>
      </div>
    </div>
  </div>
</template>
