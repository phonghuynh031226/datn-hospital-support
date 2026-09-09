<template>
  <div class="lg:col-span-4 bg-white p-4 rounded-3xl border border-blue-100 shadow-xs space-y-4">
    <div class="flex justify-between items-center border-b border-blue-50 pb-2">
      <h2 class="text-sm font-bold text-slate-800">Đơn Thuốc Bác Sĩ Gửi Về</h2>
      <span class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded-sm font-mono">
        {{ selectedTimeRange === 'all' ? 'Tất cả' :
           selectedTimeRange === 'today' ? 'Hôm nay' :
           selectedTimeRange === 'week' ? 'Tuần này' :
           selectedTimeRange === 'month' ? 'Tháng này' :
           (customFilterDate ? new Date(customFilterDate).toLocaleDateString('vi-VN') : '') }}
      </span>
    </div>

    <!-- Search & Filter controls -->
    <div class="space-y-3">
      <div class="relative">
        <input 
          :value="searchPrescriptionQuery"
          @input="$emit('update:search', $event.target.value)"
          type="text" 
          placeholder="Tìm mã đơn, tên bệnh nhân..." 
          class="w-full text-xs bg-slate-55 border border-blue-100/80 rounded-xl px-9 py-2 text-slate-800 focus:outline-hidden focus:border-blue-500 focus:ring-1 focus:ring-blue-500/30 placeholder:text-slate-450"
        />
        <i class="bi bi-search absolute left-3 top-2.5 text-slate-400 text-xs"></i>
      </div>

      <!-- Quick time filters -->
      <div class="flex flex-wrap gap-1.5">
        <button 
          @click="$emit('set-time-filter', 'all')" 
          class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
          :class="selectedTimeRange === 'all' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
        >
          Tất cả
        </button>
        <button 
          @click="$emit('set-time-filter', 'today')" 
          class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
          :class="selectedTimeRange === 'today' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
        >
          Hôm nay
        </button>
        <button 
          @click="$emit('set-time-filter', 'week')" 
          class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
          :class="selectedTimeRange === 'week' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
        >
          Tuần
        </button>
        <button 
          @click="$emit('set-time-filter', 'month')" 
          class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
          :class="selectedTimeRange === 'month' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
        >
          Tháng
        </button>
      </div>

      <!-- lọc theo ngày -->
      <div class="flex items-center gap-2">
        <span class="text-[10px] text-slate-400 font-bold uppercase whitespace-nowrap">Chọn ngày:</span>
        <input 
          type="date" 
          :value="customFilterDate"
          @input="$emit('update:custom-date', $event.target.value)"
          @change="$emit('custom-date-change')"
          class="flex-1 text-xs bg-slate-55 border border-blue-100/80 rounded-xl px-3 py-1.5 text-slate-800 focus:outline-hidden focus:border-blue-500"
        />
      </div>
    </div>

    <!-- Prescription Item list -->
    <div class="space-y-2 max-h-[500px] overflow-y-auto pr-1">
      <div 
        v-for="p in filteredPrescriptions" 
        :key="p.id"
        @click="$emit('select', p)"
        class="p-3.5 rounded-2xl border transition-all cursor-pointer group"
        :class="activePrescription?.id === p.id 
          ? 'bg-blue-50/80 border-blue-400/60 shadow-xs'
          : 'border-slate-100 bg-slate-50/50 hover:bg-white hover:border-blue-200 hover:shadow-xs'"
      >
        <div class="flex justify-between items-center mb-1.5">
          <span class="font-bold text-xs font-mono text-blue-600 group-hover:text-blue-700">{{ p.code }}</span>
          <span class="text-[9px] font-extrabold px-2 py-0.5 rounded-sm uppercase tracking-wider"
                :class="p.status === 'Đã nhận thuốc' 
                  ? 'bg-emerald-100 text-emerald-800 border border-emerald-200' 
                  : p.status === 'Đang soạn thuốc'
                    ? 'bg-blue-100 text-blue-800 border border-blue-200'
                    : 'bg-amber-100 text-amber-800 border border-amber-200'">
            {{ p.status }}
          </span>
        </div>
        <div class="flex justify-between text-[11px] text-slate-600">
          <span class="font-semibold text-slate-800">{{ p.patientName }} ({{ p.patientAge }}t)</span>
          <span class="font-mono text-[9px] text-slate-450">{{ p.date }}</span>
        </div>
        <p class="text-[10px] text-slate-500 mt-1 italic truncate">Chẩn đoán: {{ p.diagnose }}</p>
      </div>

      <div v-if="filteredPrescriptions.length === 0" class="text-center py-12 text-slate-400 text-xs">
        <span class="text-2xl block mb-2">🔍</span>
        Không tìm thấy đơn thuốc phù hợp.
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  filteredPrescriptions: { type: Array, default: () => [] },
  activePrescription: { type: Object, default: null },
  selectedTimeRange: { type: String, default: 'all' },
  customFilterDate: { type: String, default: '' },
  searchPrescriptionQuery: { type: String, default: '' }
})

defineEmits([
  'select',
  'update:search',
  'set-time-filter',
  'update:custom-date',
  'custom-date-change'
])
</script>