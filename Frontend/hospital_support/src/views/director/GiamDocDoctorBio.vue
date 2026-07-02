<script setup>
import { ref } from 'vue'

const props = defineProps({
  doctorsList: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-bio'])

const showEditBioModal = ref(false)
const selectedDoctorForBio = ref(null)
const bioForm = ref({
  id: null,
  name: '',
  bio: ''
})

function openEditBioModal(doctor) {
  selectedDoctorForBio.value = doctor
  bioForm.value = {
    id: doctor.id,
    name: doctor.name,
    bio: doctor.bio || ''
  }
  showEditBioModal.value = true
}

function saveDoctorBio() {
  emit('update-bio', {
    id: bioForm.value.id,
    bio: bioForm.value.bio,
    name: bioForm.value.name
  })
  showEditBioModal.value = false
  selectedDoctorForBio.value = null
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Quản lý tiểu sử (Bio) Bác sĩ</h2>
      <p class="text-sm text-gray-400">Xem và cập nhật thông tin giới thiệu, học hàm học vị, kinh nghiệm của đội ngũ bác sĩ chuyên khoa.</p>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3.5 px-6">Họ và tên</th>
              <th class="py-3.5 px-6">Chuyên khoa</th>
              <th class="py-3.5 px-6">Tiểu sử / Bio bác sĩ</th>
              <th class="py-3.5 px-6 text-center">Hành động</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="doc in doctorsList" :key="doc.id" class="hover:bg-gray-50/20">
              <td class="py-4 px-6 font-bold text-gray-850">{{ doc.name }}</td>
              <td class="py-4 px-6 text-purple-750 font-semibold">{{ doc.specialty }}</td>
              <td class="py-4 px-6 text-gray-600 max-w-lg">
                <p class="line-clamp-3 text-xs leading-relaxed">{{ doc.bio || 'Chưa cập nhật tiểu sử.' }}</p>
              </td>
              <td class="py-4 px-6 text-center">
                <button 
                  @click="openEditBioModal(doc)" 
                  class="px-3 py-1.5 bg-purple-50 text-purple-750 font-bold rounded-xl text-xs hover:bg-purple-100 transition-colors flex items-center gap-1 mx-auto"
                >
                  <i class="bi bi-pencil-square"></i> Cập nhật Bio
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ==================== EDIT BIO MODAL ==================== -->
    <div v-if="showEditBioModal" class="fixed inset-0 bg-black/55 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-lg w-full p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="text-center border-b pb-4">
          <h3 class="text-2xl font-black text-gray-800">Cập nhật Bio Bác sĩ</h3>
          <p class="text-sm text-gray-500 mt-1">Cập nhật học vị, kinh nghiệm cho bác sĩ <strong class="text-purple-700">{{ bioForm.name }}</strong></p>
        </div>

        <form @submit.prevent="saveDoctorBio" class="space-y-4 text-sm">
          <div>
            <label for="edit-doctor-bio" class="block text-sm font-semibold text-gray-700 mb-1.5">Nội dung tiểu sử / Bio</label>
            <textarea
              id="edit-doctor-bio"
              v-model="bioForm.bio"
              rows="8"
              required
              placeholder="Nhập chi tiết quá trình học tập, công tác, chuyên sâu lâm sàng..."
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-purple-300 resize-none text-gray-700 leading-relaxed text-sm"
            ></textarea>
          </div>

          <div class="flex gap-3 pt-3">
            <button 
              type="button"
              @click="showEditBioModal = false; selectedDoctorForBio = null"
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-650 hover:bg-gray-50 text-sm"
            >
              Hủy
            </button>
            <button 
              type="submit"
              class="flex-1 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-sm shadow"
            >
              Lưu thay đổi
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
