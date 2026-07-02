<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  mockMedicalHistory: {
    type: Array,
    required: true
  }
})

const historySearchQuery = ref('')

const filteredHistory = computed(() => {
  if (!historySearchQuery.value.trim()) return props.mockMedicalHistory
  const q = historySearchQuery.value.toLowerCase()
  return props.mockMedicalHistory.filter(h =>
    h.patient.toLowerCase().includes(q) || h.diagnose.toLowerCase().includes(q)
  )
})
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Lịch sử bệnh án</h2>
        <p class="text-sm text-gray-400">Tra cứu hồ sơ khám bệnh và đơn thuốc đã kê.</p>
      </div>
      <div class="relative w-80">
        <input v-model="historySearchQuery" type="text" placeholder="Tìm theo tên BN hoặc chẩn đoán..." class="w-full pl-10 pr-3 py-2.5 text-sm rounded-xl border border-gray-200 focus:outline-none" />
        <i class="bi bi-search absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400"></i>
      </div>
    </div>
    
    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <table class="w-full text-left border-collapse text-sm">
        <thead>
          <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
            <th class="py-3 px-5">Ngày</th>
            <th class="py-3 px-5">Bệnh nhân</th>
            <th class="py-3 px-5">Bác sĩ</th>
            <th class="py-3 px-5">Luồng</th>
            <th class="py-3 px-5">Chẩn đoán</th>
            <th class="py-3 px-5">Điều trị</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-100 text-gray-700">
          <tr v-for="h in filteredHistory" :key="h.date + h.patient" class="hover:bg-gray-50/20">
            <td class="py-3.5 px-5 font-mono text-xs text-gray-500">{{ h.date }}</td>
            <td class="py-3.5 px-5 font-bold">{{ h.patient }}</td>
            <td class="py-3.5 px-5 text-sky-700 font-semibold text-xs">{{ h.doctor }}</td>
            <td class="py-3.5 px-5">
              <span class="text-[10px] font-bold px-2 py-0.5 rounded-full" :class="h.lane === 'Làn 2' ? 'bg-emerald-100 text-emerald-700' : 'bg-blue-100 text-blue-700'">{{ h.lane }}</span>
            </td>
            <td class="py-3.5 px-5 text-gray-600 text-xs">{{ h.diagnose }}</td>
            <td class="py-3.5 px-5 text-gray-500 text-xs italic">{{ h.treatment }}</td>
          </tr>
          <tr v-if="filteredHistory.length === 0">
            <td colspan="6" class="py-8 text-center text-gray-300 text-sm">Không tìm thấy hồ sơ</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
