<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['quick-restock'])

const searchQuery = ref('')
const selectedCategoryFilter = ref('Tất cả')

const categories = computed(() => {
  const cats = new Set(props.stock.map(s => s.category || 'Khác'))
  return ['Tất cả', ...Array.from(cats)]
})

const filteredStock = computed(() => {
  return props.stock.filter(s => {
    const matchSearch = s.name.toLowerCase().includes(searchQuery.value.toLowerCase())
    const matchCat = selectedCategoryFilter.value === 'Tất cả' || (s.category || 'Khác') === selectedCategoryFilter.value
    return matchSearch && matchCat
  })
})

function quickRestock(name) {
  emit('quick-restock', name)
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Tồn kho dược phẩm thực tế</h2>
        <p class="text-sm text-gray-400">Xem tồn kho vật lý, hàng giữ chỗ khả dụng và hạn dùng.</p>
      </div>
      
      <!-- Search & Filter Controls -->
      <div class="flex items-center gap-2 flex-wrap text-xs">
        <div class="relative w-64">
          <input 
            v-model="searchQuery" 
            type="text" 
            placeholder="Tìm tên thuốc..." 
            class="w-full pl-9 pr-3 py-2 rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200" 
          />
          <i class="bi bi-search absolute left-3 top-2.5 text-gray-400"></i>
        </div>
        <select 
          v-model="selectedCategoryFilter" 
          class="px-3 py-2 rounded-xl border border-gray-200 focus:outline-none bg-white"
        >
          <option v-for="cat in categories" :key="cat" :value="cat">{{ cat }}</option>
        </select>
      </div>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3.5 px-6">Tên thuốc</th>
              <th class="py-3.5 px-6">Nhóm phân loại</th>
              <th class="py-3.5 px-6 text-center">Tồn kho vật lý</th>
              <th class="py-3.5 px-6 text-center">Khả dụng (Để kê)</th>
              <th class="py-3.5 px-6">Đơn vị</th>
              <th class="py-3.5 px-6">Hạn dùng (HSD)</th>
              <th class="py-3.5 px-6 text-center">Bổ sung nhanh</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="item in filteredStock" :key="item.name" class="hover:bg-gray-50/30">
              <td class="py-4 px-6 font-bold text-gray-850">{{ item.name }}</td>
              <td class="py-4 px-6">
                <span class="px-2.5 py-1 bg-gray-100 text-gray-700 text-xs font-semibold rounded-lg">
                  {{ item.category || 'Khác' }}
                </span>
              </td>
              <td class="py-4 px-6 text-center">
                <span class="font-bold text-gray-800">{{ item.qty }}</span>
                <span class="text-[10px] text-gray-400 block font-normal mt-0.5">(Giữ chỗ: {{ item.heldQty || 0 }})</span>
              </td>
              <td class="py-4 px-6 text-center text-amber-800 font-black bg-amber-50/20">
                {{ item.qty - (item.heldQty || 0) }}
              </td>
              <td class="py-4 px-6 text-gray-500 font-semibold">{{ item.unit }}</td>
              <td class="py-4 px-6 font-mono text-xs">{{ item.expiryDate }}</td>
              <td class="py-4 px-6 text-center">
                <button @click="quickRestock(item.name)" class="py-1.5 px-3 bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 rounded-xl text-xs font-bold transition-all">
                  +100 bổ sung
                </button>
              </td>
            </tr>
            <tr v-if="filteredStock.length === 0">
              <td colspan="7" class="py-8 text-center text-gray-400 text-xs">Không tìm thấy thuốc nào khớp bộ lọc</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
