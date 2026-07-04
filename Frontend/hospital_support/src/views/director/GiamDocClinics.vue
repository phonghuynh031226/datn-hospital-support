<script setup>
import { ref } from 'vue'

const props = defineProps({
  clinics: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-clinics'])

const showAddClinicModal = ref(false)
const clinicForm = ref({ 
  name: '', 
  price: 150000, 
  headDoctor: 'PGS.TS Nguyễn Văn An' 
})

function addClinic() {
  const f = clinicForm.value
  if (!f.name || !f.price) {
    alert('Vui lòng nhập đầy đủ thông tin!')
    return
  }
  
  const newClinic = {
    name: f.name,
    price: Number(f.price),
    headDoctor: f.headDoctor
  }
  
  const updatedClinics = [...props.clinics, newClinic]
  emit('update-clinics', updatedClinics)
  
  clinicForm.value = { name: '', price: 150000, headDoctor: 'PGS.TS Nguyễn Văn An' }
  showAddClinicModal.value = false
  alert('Đã mở thêm khoa khám bệnh thành công!')
}

function removeClinic(name) {
  if (confirm('Đóng khoa chuyên môn này?')) {
    const updatedClinics = props.clinics.filter(c => c.name !== name)
    emit('update-clinics', updatedClinics)
  }
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div class="flex justify-between items-center">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Quản lý chuyên khoa & Giá khám</h2>
        <p class="text-sm text-gray-400">Danh sách chuyên khoa lâm sàng, trưởng khoa và định giá khám chữa bệnh.</p>
      </div>
      <button 
        @click="showAddClinicModal = true"
        class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1"
      >
        <i class="bi bi-plus-circle"></i> Mở thêm chuyên khoa
      </button>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3.5 px-6">Tên chuyên khoa</th>
              <th class="py-3.5 px-6">Bác sĩ Trưởng khoa phụ trách</th>
              <th class="py-3.5 px-6 text-right">Giá khám dịch vụ</th>
              <th class="py-3.5 px-6 text-center">Xóa bỏ</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="c in clinics" :key="c.name" class="hover:bg-gray-50/20">
              <td class="py-4 px-6 font-bold text-gray-850">Khoa {{ c.name }}</td>
              <td class="py-4 px-6 text-gray-600 font-medium">{{ c.headDoctor }}</td>
              <td class="py-4 px-6 text-right font-bold text-purple-700">{{ c.price.toLocaleString('vi-VN') }}đ</td>
              <td class="py-4 px-6 text-center">
                <button @click="removeClinic(c.name)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors">
                  <i class="bi bi-trash"></i>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ==================== ADD CLINIC MODAL ==================== -->
    <div v-if="showAddClinicModal" class="fixed inset-0 bg-black/55 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-md w-full p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="flex justify-between items-center border-b pb-4">
          <h3 class="text-2xl font-black text-gray-800">Mở Thêm Khoa Lâm Sàng</h3>
          <button @click="showAddClinicModal = false" class="text-gray-400 hover:text-gray-600 text-2xl">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form @submit.prevent="addClinic" class="space-y-4 text-sm">
          <div>
            <label for="clinic-name" class="block text-sm font-semibold text-gray-700 mb-1.5">Tên chuyên khoa khám bệnh mới:</label>
            <input 
              id="clinic-name"
              v-model="clinicForm.name" 
              type="text" 
              required 
              placeholder="Ví dụ: Da liễu, Tai Mũi Họng..." 
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            />
          </div>

          <div>
            <label for="clinic-price" class="block text-sm font-semibold text-gray-700 mb-1.5">Giá khám dịch vụ (VNĐ):</label>
            <input 
              id="clinic-price"
              v-model="clinicForm.price" 
              type="number" 
              required 
              placeholder="Ví dụ: 120000" 
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            />
          </div>

          <div>
            <label for="clinic-headDoctor" class="block text-sm font-semibold text-gray-700 mb-1.5">Bác sĩ phụ trách Trưởng khoa:</label>
            <input 
              id="clinic-headDoctor"
              v-model="clinicForm.headDoctor" 
              type="text" 
              required 
              placeholder="Nhập tên bác sĩ..." 
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            />
          </div>

          <div class="flex gap-3 pt-3">
            <button 
              type="button" 
              @click="showAddClinicModal = false" 
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-650 hover:bg-gray-50 text-sm"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              class="flex-1 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-sm shadow animate-all"
            >
              Mở chuyên khoa
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
