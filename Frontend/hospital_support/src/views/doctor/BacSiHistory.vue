<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  medicalHistory: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['reload'])

const historySearchQuery = ref('')
const filterLane = ref('all') // all, lan1, lan2, today

const todayStr = computed(() => {
  const d = new Date()
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${day}/${month}/${year}`
})

const filteredHistory = computed(() => {
  let list = props.medicalHistory || []
  
  if (filterLane.value === 'lan1') {
    list = list.filter(h => h.lane === 'Làn 1' || (h.lane && h.lane.includes('1')))
  } else if (filterLane.value === 'lan2') {
    list = list.filter(h => h.lane === 'Làn 2' || (h.lane && h.lane.includes('2')))
  } else if (filterLane.value === 'today') {
    list = list.filter(h => h.date && h.date.includes(todayStr.value))
  }

  if (!historySearchQuery.value.trim()) return list
  const q = historySearchQuery.value.toLowerCase().trim()
  return list.filter(h =>
    (h.patient && h.patient.toLowerCase().includes(q)) ||
    (h.diagnose && h.diagnose.toLowerCase().includes(q)) ||
    (h.treatment && h.treatment.toLowerCase().includes(q)) ||
    (h.doctor && h.doctor.toLowerCase().includes(q))
  )
})
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)] overflow-y-auto">
    <!-- Header Area -->
    <div class="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-100 text-blue-800 text-xs font-bold mb-2">
          <i class="bi bi-journal-medical text-blue-600"></i> Hồ Sơ Khám Bệnh & Bệnh Án
        </div>
        <h2 class="text-2xl font-black text-gray-800 flex items-center gap-2">
          Lịch sử bệnh án
          <span class="text-xs font-bold px-2.5 py-1 rounded-full bg-sky-100 text-sky-700">
            {{ medicalHistory.length }} hồ sơ
          </span>
        </h2>
        <p class="text-xs md:text-sm text-gray-400 mt-0.5">Tra cứu hồ sơ khám bệnh, kết quả chẩn đoán và đơn thuốc đã điều trị.</p>
      </div>

      <div class="flex items-center gap-2 self-stretch sm:self-auto">
        <div class="relative flex-1 sm:w-80">
          <input 
            v-model="historySearchQuery" 
            type="text" 
            placeholder="Tìm theo tên BN, chẩn đoán, điều trị..." 
            class="w-full pl-10 pr-3 py-2 text-xs md:text-sm rounded-xl border border-gray-200 bg-white focus:outline-none focus:ring-2 focus:ring-sky-500 shadow-2xs" 
          />
          <i class="bi bi-search absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400 text-xs"></i>
        </div>

        <button 
          @click="emit('reload')"
          class="px-3 py-2 bg-white border border-gray-200 hover:bg-gray-50 active:bg-gray-100 text-gray-700 text-xs font-bold rounded-xl shadow-2xs transition-all flex items-center gap-1.5 flex-shrink-0"
          title="Tải lại danh sách"
        >
          <i class="bi bi-arrow-clockwise text-sm"></i>
          <span class="hidden sm:inline">Làm mới</span>
        </button>
      </div>
    </div>

    <!-- Filter Buttons -->
    <div class="flex items-center gap-2">
      <button 
        v-for="btn in [
          { id: 'all', label: 'Tất cả' },
          { id: 'today', label: 'Hôm nay' },
          { id: 'lan1', label: 'Khám mới (Làn 1)' },
          { id: 'lan2', label: 'Tái khám / Đọc KQ (Làn 2)' }
        ]"
        :key="btn.id"
        type="button"
        @click="filterLane = btn.id"
        class="px-3 py-1.5 rounded-xl text-xs font-bold border transition-all"
        :class="filterLane === btn.id 
          ? 'bg-sky-600 text-white border-sky-600 shadow-2xs' 
          : 'bg-white text-gray-600 border-gray-200 hover:bg-gray-50'"
      >
        {{ btn.label }}
      </button>
    </div>
    
    <!-- Table of Medical Records -->
    <div class="bg-white rounded-3xl border border-gray-200/80 shadow-xs overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs md:text-sm">
          <thead>
            <tr class="bg-slate-50/80 border-b border-gray-100 font-bold text-gray-400 uppercase text-[10px] tracking-wider">
              <th class="py-3.5 px-5">Thời gian khám</th>
              <th class="py-3.5 px-5">Bệnh nhân</th>
              <th class="py-3.5 px-5">Bác sĩ phụ trách</th>
              <th class="py-3.5 px-5">Phân luồng</th>
              <th class="py-3.5 px-5">Chẩn đoán bệnh</th>
              <th class="py-3.5 px-5">Kết luận & Điều trị</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="h in filteredHistory" :key="h.id || (h.date + h.patient)" class="hover:bg-slate-50/50 transition-colors">
              <!-- Date -->
              <td class="py-3.5 px-5 font-mono text-xs text-gray-500 whitespace-nowrap">
                <i class="bi bi-clock text-gray-400 mr-1"></i>
                {{ h.date }}
              </td>

              <!-- Patient -->
              <td class="py-3.5 px-5">
                <div class="font-bold text-gray-900 flex items-center gap-1.5">
                  <div class="w-6 h-6 rounded-full bg-blue-100 text-blue-700 text-[10px] font-black flex items-center justify-center flex-shrink-0">
                    {{ (h.patient || 'B').charAt(0) }}
                  </div>
                  <span>{{ h.patient }}</span>
                </div>
              </td>

              <!-- Doctor -->
              <td class="py-3.5 px-5 text-sky-800 font-semibold text-xs whitespace-nowrap">
                {{ h.doctor }}
              </td>

              <!-- Lane -->
              <td class="py-3.5 px-5 whitespace-nowrap">
                <span class="text-[10px] font-bold px-2.5 py-1 rounded-lg inline-flex items-center gap-1" 
                      :class="h.lane === 'Làn 2' ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-blue-50 text-blue-700 border border-blue-200'">
                  <i class="bi" :class="h.lane === 'Làn 2' ? 'bi-check2-circle' : 'bi-person-fill'"></i>
                  {{ h.lane }}
                </span>
              </td>

              <!-- Diagnosis -->
              <td class="py-3.5 px-5 text-gray-800 font-medium">
                {{ h.diagnose }}
              </td>

              <!-- Treatment / Conclusion -->
              <td class="py-3.5 px-5 text-gray-600 text-xs">
                <div class="max-w-md line-clamp-2" :title="h.treatment">
                  {{ h.treatment }}
                </div>
              </td>
            </tr>

            <!-- Empty State -->
            <tr v-if="filteredHistory.length === 0">
              <td colspan="6" class="py-12 text-center text-gray-400">
                <div class="w-12 h-12 rounded-2xl bg-gray-100 flex items-center justify-center mx-auto mb-2 text-xl text-gray-400">
                  <i class="bi bi-file-earmark-medical"></i>
                </div>
                <p class="font-bold text-gray-600">Chưa có lịch sử bệnh án nào</p>
                <p class="text-xs text-gray-400 mt-0.5">Hồ sơ bệnh án sau khi bạn hoàn thành khám và kê đơn sẽ tự động lưu và xuất hiện tại đây.</p>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
