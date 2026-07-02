<script setup>
const props = defineProps({
  weeklySchedule: {
    type: Array,
    required: true
  }
})
</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <div>
      <h2 class="text-xl font-extrabold text-slate-800">Lịch Trực Tuần Dược Sĩ</h2>
      <p class="text-xs text-slate-500">Xem và theo dõi lịch trực quầy cấp phát thuốc cùng quầy thuốc tự nguyện.</p>
    </div>

    <div class="bg-white rounded-3xl border border-blue-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-blue-50 border-b border-blue-100 text-slate-655 font-bold uppercase tracking-wider">
              <th class="py-4 px-6">Ngày trực</th>
              <th class="py-4 px-4">Ca trực</th>
              <th class="py-4 px-4">Khung giờ</th>
              <th class="py-4 px-6">Quầy / Địa điểm</th>
              <th class="py-4 px-6">Nghiệp vụ chi tiết</th>
              <th class="py-4 px-6 text-center">Trạng thái</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
            <tr 
              v-for="s in weeklySchedule" 
              :key="s.day"
              class="hover:bg-slate-50 transition-colors"
              :class="s.status === 'Đang hoạt động' ? 'bg-blue-50/40' : ''"
            >
              <td class="py-4.5 px-6">
                <span class="font-bold text-slate-800 text-xs block">{{ s.day }}</span>
                <span class="text-[10px] text-slate-450 block font-medium mt-0.5">{{ s.date }}</span>
              </td>
              <td class="py-4.5 px-4 font-bold" :class="s.shift === 'Nghỉ' ? 'text-slate-400' : 'text-slate-800'">{{ s.shift }}</td>
              <td class="py-4.5 px-4 font-mono font-semibold text-slate-650">{{ s.time }}</td>
              <td class="py-4.5 px-6 font-semibold text-slate-800">
                <span v-if="s.location !== '-'">📍 {{ s.location }}</span>
                <span v-else class="text-slate-400">-</span>
              </td>
              <td class="py-4.5 px-6 text-slate-600 font-medium">
                {{ s.role }}
              </td>
              <td class="py-4.5 px-6 text-center">
                <span class="text-[10px] font-bold px-2.5 py-1 rounded-full border uppercase animate-all"
                      :class="s.status === 'Đang hoạt động' 
                        ? 'bg-blue-100 text-blue-800 border-blue-200' 
                        : s.status === 'Sắp diễn ra'
                          ? 'bg-blue-50 text-blue-600 border-blue-100'
                          : 'bg-gray-100 text-gray-550 border-gray-200'">
                  {{ s.status }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
