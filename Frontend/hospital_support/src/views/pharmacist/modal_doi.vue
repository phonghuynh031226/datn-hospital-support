<template>
  <div class="fixed inset-0 bg-black/40 z-50 flex items-center justify-center p-4" @click.self="$emit('close')">
    <div class="bg-white rounded-3xl p-6 w-full max-w-md space-y-5 shadow-2xl">
      <div class="flex justify-between items-center border-b border-blue-50 pb-3">
        <h3 class="text-sm font-bold text-slate-800">Đổi thuốc thay thế</h3>
        <button @click="$emit('close')" class="text-slate-400 hover:text-slate-600">
          <i class="bi bi-x-lg"></i>
        </button>
      </div>

      <div class="text-xs space-y-3">
        <div class="bg-rose-50/60 border border-rose-100 p-3 rounded-2xl">
          <span class="text-[9px] text-rose-500 font-bold uppercase block mb-0.5">Thuốc đang thiếu:</span>
          <span class="font-bold text-slate-800">{{ replaceTargetMed?.name }}</span>
        </div>

        <div>
          <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Chọn thuốc thay thế tương đương</label>
          <select 
            :value="selectedReplaceWith" 
            @change="$emit('update:selected', $event.target.value)"
            class="w-full border border-blue-100 rounded-xl p-2.5"
          >
            <option value="" disabled>-- Chọn thuốc trong kho --</option>
            <option v-for="alt in availableAlternatives" :key="alt.name" :value="alt.name">
              {{ alt.name }} (Còn: {{ alt.qty }} {{ alt.unit }})
            </option>
          </select>
        </div>

        <div>
          <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Số lượng thay thế</label>
          <input 
            type="number" min="1" 
            :value="replaceQty"
            @input="$emit('update:qty', Number($event.target.value))"
            class="w-full border border-blue-100 rounded-xl p-2.5" 
          />
        </div>

        <div>
          <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Ghi chú / Lý do gửi bác sĩ</label>
          <textarea 
            :value="replaceNote"
            @input="$emit('update:note', $event.target.value)"
            rows="2" 
            class="w-full border border-blue-100 rounded-xl p-2.5"
          ></textarea>
        </div>
      </div>

      <div class="flex justify-end gap-2 pt-2">
        <button @click="$emit('close')" class="py-2 px-4 border border-slate-200 hover:bg-slate-50 rounded-xl text-slate-500 font-bold text-xs">
          Hủy
        </button>
        <button @click="$emit('submit')" class="py-2 px-4 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-xl text-xs">
          Gửi yêu cầu cho bác sĩ
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  replaceTargetMed: { type: Object, default: null },
  availableAlternatives: { type: Array, default: () => [] },
  selectedReplaceWith: { type: String, default: '' },
  replaceQty: { type: Number, default: 1 },
  replaceNote: { type: String, default: '' }
})

defineEmits(['close', 'update:selected', 'update:qty', 'update:note', 'submit'])
</script>