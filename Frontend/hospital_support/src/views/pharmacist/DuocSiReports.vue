<script setup>
defineProps({
  summaryStats: {
    type: Object,
    default: () => ({
      totalDispensed: 0,
      todayRevenue: 0,
      totalDispensedValue: 0,
      topMedicines: []
    })
  }
})
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <!-- TIÊU ĐỀ -->
    <div>
      <h2 class="text-xl font-extrabold text-slate-800">
        Báo Cáo Hiệu Suất Cấp Phát Thuốc
      </h2>

      <p class="text-xs text-slate-500">
        Báo cáo số lượng thuốc phân phối, doanh thu bán kèm và tiến độ cấp phát thực tế.
      </p>
    </div>

    <!-- THỐNG KÊ -->
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">

      <!-- GIÁ TRỊ THUỐC -->
      <div
        class="bg-white p-6 rounded-3xl border border-blue-100 shadow-xs space-y-4"
      >
        <h3
          class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2"
        >
          Ước tính giá trị thuốc bàn giao
        </h3>

        <div class="space-y-3.5 pt-2 text-xs text-slate-700">

          <!-- SỐ TOA ĐÃ CẤP -->
          <div
            class="flex justify-between border-b border-blue-50 pb-2.5"
          >
            <span>
              Số toa thuốc đã cấp hoàn thành:
            </span>

            <span class="font-bold text-slate-900 font-mono">
              {{ summaryStats.totalDispensed || 0 }} đơn
            </span>
          </div>

          <!-- DOANH THU BÁN KÈM -->
          <div
            class="flex justify-between border-b border-blue-50 pb-2.5"
          >
            <span>
              Doanh thu ngoài từ bán kèm thuốc:
            </span>

            <span class="font-bold text-emerald-600 font-mono">
              {{ (summaryStats.todayRevenue || 0).toLocaleString('vi-VN') }}đ
            </span>
          </div>

          <!-- TỔNG GIÁ TRỊ -->
          <div class="flex justify-between items-center pt-2">

            <span
              class="font-bold text-blue-700 uppercase tracking-wider text-xs"
            >
              Tổng giá trị thuốc đã cấp phát:
            </span>

            <span
              class="font-black text-base text-blue-600 font-mono"
            >
              {{
                (summaryStats.totalDispensedValue || 0)
                  .toLocaleString('vi-VN')
              }}đ
            </span>

          </div>

        </div>
      </div>

      <!-- TOP THUỐC -->
      <div
        class="bg-white p-6 rounded-3xl border border-blue-100 shadow-xs space-y-4"
      >

        <h3
          class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2"
        >
          Top 4 thuốc cấp phát nhiều nhất ngày
        </h3>

        <!-- CÓ DỮ LIỆU -->
        <div
          v-if="
            summaryStats.topMedicines &&
            summaryStats.topMedicines.length > 0
          "
          class="space-y-4.5 pt-2 text-xs"
        >

          <div
            v-for="med in summaryStats.topMedicines"
            :key="med.name"
            class="space-y-1.5"
          >

            <!-- TÊN + SỐ LƯỢNG -->
            <div class="flex justify-between font-medium">

              <span class="text-slate-750 font-semibold">
                {{ med.name }}
              </span>

              <span class="text-blue-600 font-bold font-mono">
                {{ med.qty }} đơn vị ({{ med.percent }}%)
              </span>

            </div>

            <!-- THANH TIẾN ĐỘ -->
            <div
              class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden"
            >
              <div
                class="h-full bg-linear-to-r/srgb from-blue-600 to-blue-400 rounded-full transition-all duration-500"
                :style="{ width: med.percent + '%' }"
              ></div>
            </div>

          </div>

        </div>

        <!-- KHÔNG CÓ DỮ LIỆU -->
        <div
          v-else
          class="text-center py-10 text-slate-400 text-xs"
        >
          <i class="bi bi-inbox text-3xl block mb-2 opacity-50"></i>

          Chưa có dữ liệu cấp phát thuốc hoàn thành trong ngày.
        </div>

      </div>

    </div>
  </div>
</template>
```
