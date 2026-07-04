<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-classification'])

const classMedName = ref('')
const classCategory = ref('')

const categoriesWithoutAll = computed(() => {
  const cats = new Set(props.stock.map(s => s.category || 'Khác'))
  return Array.from(cats)
})

function submitClassification() {
  if (!classMedName.value) {
    alert('Vui lòng chọn thuốc cần phân loại!')
    return
  }
  if (!classCategory.value.trim()) {
    alert('Vui lòng điền tên phân loại/nhóm thuốc!')
    return
  }
  emit('update-classification', {
    medName: classMedName.value,
    category: classCategory.value.trim()
  })
  classMedName.value = ''
  classCategory.value = ''
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Phân loại & Gán nhóm dược phẩm</h2>
      <p class="text-sm text-gray-400">Xếp các biệt dược vào nhóm lâm sàng tương ứng (Kháng sinh, Tim mạch, Giảm đau...).</p>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-8 items-start">
      
      <!-- Category list columns (Takes 2/3 width) -->
      <div class="lg:col-span-2 space-y-6">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div 
            v-for="cat in categoriesWithoutAll" 
            :key="cat" 
            class="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3"
          >
            <h3 class="font-black text-sm text-amber-800 border-b pb-2 flex items-center gap-1.5">
              <i class="bi bi-tag-fill text-amber-600"></i>
              {{ cat }}
              <span class="text-xs text-gray-455 font-normal ml-auto">({{ props.stock.filter(s => s.category === cat).length }} mặt hàng)</span>
            </h3>
            <ul class="space-y-1.5 text-xs text-gray-700">
              <li 
                v-for="med in props.stock.filter(s => s.category === cat)" 
                :key="med.name"
                class="flex justify-between items-center py-1 bg-gray-50 px-2 rounded-lg"
              >
                <span class="font-semibold text-gray-850">{{ med.name }}</span>
                <span class="text-gray-400 font-mono">{{ med.qty }} {{ med.unit }}</span>
              </li>
            </ul>
          </div>
        </div>
      </div>

      <!-- Adjust category form (Takes 1/3 width) -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm space-y-4 text-xs">
        <h3 class="text-base font-bold text-gray-800 border-b pb-2 flex items-center gap-1.5 border-gray-100">
          <i class="bi bi-pencil-square text-amber-600"></i> Cập nhật phân loại
        </h3>
        <form @submit.prevent="submitClassification" class="space-y-4">
          <div>
            <label for="class-med-select" class="block text-xs font-bold text-gray-400 uppercase mb-1.5">Chọn biệt dược</label>
            <select 
              id="class-med-select" 
              v-model="classMedName" 
              class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl bg-white text-slate-800"
            >
              <option value="">-- Chọn thuốc cần đổi nhóm --</option>
              <option v-for="item in props.stock" :key="item.name" :value="item.name">{{ item.name }} ({{ item.category }})</option>
            </select>
          </div>

          <div>
            <label for="class-cat-input" class="block text-xs font-bold text-gray-400 uppercase mb-1.5">Gán vào nhóm / Phân loại</label>
            <input 
              id="class-cat-input" 
              type="text" 
              v-model="classCategory" 
              placeholder="Gõ nhóm mới hoặc nhóm sẵn có..." 
              list="category-suggestions-list"
              class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl"
            />
            <datalist id="category-suggestions-list">
              <option v-for="cat in categoriesWithoutAll" :key="cat" :value="cat" />
            </datalist>
          </div>

          <button 
            type="submit" 
            class="w-full py-2.5 bg-amber-700 hover:bg-amber-850 text-white font-bold rounded-xl transition-all shadow"
          >
            Xác nhận đổi nhóm
          </button>
        </form>
      </div>

    </div>
  </div>
</template>
