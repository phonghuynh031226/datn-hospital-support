<script setup>
import { computed } from 'vue'

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})

const expiredList = computed(() => {
  const today = new Date()
  return props.stock.filter(item => {
    const exp = new Date(item.expiryDate)
    return exp <= today
  })
})

const nearExpiryList = computed(() => {
  const today = new Date()
  const limit = new Date()
  limit.setMonth(today.getMonth() + 6)
  return props.stock.filter(item => {
    const exp = new Date(item.expiryDate)
    return exp > today && exp <= limit
  })
})
</script>

<template>
  <div class="space-y-6 animate-fade-in text-xs">
    <div>
      <h2 class="text-2xl font-black text-rose-800">Báo cáo thuốc hết hạn & Cận hạn sử dụng</h2>
      <p class="text-sm text-gray-400">Danh mục thuốc đã quá hạn sử dụng cần hủy bỏ và thuốc cận hạn dưới 6 tháng cần ưu tiên phân phối.</p>
    </div>

    <div class="grid grid-cols-1 md:grid-cols-2 gap-8">
      
      <!-- Hết hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-red-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-red-700 border-b pb-2 flex items-center justify-between border-red-50">
          <span>🚨 ĐÃ HẾT HẠN SỬ DỤNG</span>
          <span class="text-xs font-black px-2 py-0.5 bg-red-100 rounded text-red-800">Cần xử lý hủy</span>
        </h3>
        
        <div class="divide-y divide-gray-50">
          <div v-for="med in expiredList" :key="med.name" class="py-3 flex justify-between items-center">
            <div>
              <h4 class="font-bold text-gray-850 text-xs">{{ med.name }}</h4>
              <p class="text-[10px] text-gray-450 mt-0.5">Nhóm: {{ med.category }}</p>
            </div>
            <div class="text-right">
              <span class="font-mono font-bold text-red-655 block">HSD: {{ med.expiryDate }}</span>
              <span class="text-[10px] text-red-500 font-bold">Số lượng tồn kho: {{ med.qty }} {{ med.unit }}</span>
            </div>
          </div>

          <div v-if="expiredList.length === 0" class="py-8 text-center text-gray-405 italic">
            Tuyệt vời! Hiện tại không có loại thuốc nào bị hết hạn sử dụng.
          </div>
        </div>
      </div>

      <!-- Cận hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-amber-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-amber-700 border-b pb-2 flex items-center justify-between border-amber-50">
          <span>⏳ CẬN HẠN SỬ DỤNG (DƯỚI 6 THÁNG)</span>
          <span class="text-xs font-black px-2 py-0.5 bg-amber-100 rounded text-amber-800">Ưu tiên xuất kê</span>
        </h3>
        
        <div class="divide-y divide-gray-50">
          <div v-for="med in nearExpiryList" :key="med.name" class="py-3 flex justify-between items-center">
            <div>
              <h4 class="font-bold text-gray-850 text-xs">{{ med.name }}</h4>
              <p class="text-[10px] text-gray-450 mt-0.5">Nhóm: {{ med.category }}</p>
            </div>
            <div class="text-right">
              <span class="font-mono font-bold text-amber-800 block">HSD: {{ med.expiryDate }}</span>
              <span class="text-[10px] text-gray-500">Số lượng tồn kho: {{ med.qty }} {{ med.unit }}</span>
            </div>
          </div>

          <div v-if="nearExpiryList.length === 0" class="py-8 text-center text-gray-405 italic">
            Không có thuốc cận hạn sử dụng nào dưới 6 tháng.
          </div>
        </div>
      </div>

    </div>
  </div>
</template>
