<script setup>
const props = defineProps({
  summaryStats: {
    type: Object,
    required: true
  }
})
</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <div>
      <h2 class="text-xl font-extrabold text-slate-800">Báo Cáo Hiệu Suất Quầy Dược</h2>
      <p class="text-xs text-slate-550">Báo cáo số lượng thuốc phân phối, doanh thu ngoài dịch vụ kê đơn và yêu cầu đổi thuốc.</p>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-4">
        <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Ước tính giá trị thuốc bàn giao</h3>
        <div class="space-y-3.5 pt-2 text-xs text-slate-700">
          <div class="flex justify-between border-b border-blue-50 pb-2.5">
            <span>Số toa thuốc đã cấp hoàn thành:</span>
            <span class="font-bold text-slate-900 font-mono">{{ summaryStats.totalDispensed }} đơn</span>
          </div>
          <div class="flex justify-between border-b border-blue-50 pb-2.5">
            <span>Số yêu cầu đổi thuốc được duyệt:</span>
            <span class="font-bold text-slate-900 font-mono">{{ summaryStats.replacedRequests }} yêu cầu</span>
          </div>
          <div class="flex justify-between border-b border-blue-50 pb-2.5">
            <span>Doanh thu ngoài từ bán kèm thuốc:</span>
            <span class="font-bold text-emerald-600 font-mono">{{ summaryStats.todayRevenue.toLocaleString('vi-VN') }}đ</span>
          </div>
          <div class="flex justify-between items-center pt-2">
            <span class="font-bold text-blue-700 uppercase tracking-wider text-xs">Tổng giá trị thuốc đã soạn và phát:</span>
            <span class="font-black text-base text-blue-600 font-mono">
              ~{{ ((summaryStats.totalDispensed * 85000) + summaryStats.todayRevenue).toLocaleString('vi-VN') }}đ
            </span>
          </div>
        </div>
      </div>

      <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-4">
        <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Top 4 thuốc cấp phát chạy nhất ngày</h3>
        
        <div class="space-y-4.5 pt-2 text-xs">
          <div class="space-y-1.5">
            <div class="flex justify-between font-medium">
              <span class="text-slate-750">Panadol Extra 500mg</span>
              <span class="text-blue-600 font-bold font-mono">68 đơn vị (72%)</span>
            </div>
            <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
              <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 72%"></div>
            </div>
          </div>

          <div class="space-y-1.5">
            <div class="flex justify-between font-medium">
              <span class="text-slate-755">Concor 2.5mg (Bisoprolol fumarate)</span>
              <span class="text-blue-600 font-bold font-mono">42 đơn vị (45%)</span>
            </div>
            <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
              <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 45%"></div>
            </div>
          </div>

          <div class="space-y-1.5">
            <div class="flex justify-between font-medium">
              <span class="text-slate-755">Nexium mups 20mg</span>
              <span class="text-blue-600 font-bold font-mono">31 đơn vị (33%)</span>
            </div>
            <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
              <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 33%"></div>
            </div>
          </div>

          <div class="space-y-1.5">
            <div class="flex justify-between font-medium">
              <span class="text-slate-755">Phosphalugel (Thuốc chữ P)</span>
              <span class="text-blue-600 font-bold font-mono">20 đơn vị (21%)</span>
            </div>
            <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
              <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 21%"></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
