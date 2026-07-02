<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  profileData: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['save-profile'])

const isEditingProfile = ref(false)
const localProfile = ref(JSON.parse(JSON.stringify(props.profileData)))

watch(() => props.profileData, (newVal) => {
  localProfile.value = JSON.parse(JSON.stringify(newVal))
}, { deep: true })

function saveProfile() {
  emit('save-profile', localProfile.value)
  isEditingProfile.value = false
}
</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Thông tin cá nhân</h2>
        <p class="text-sm text-gray-400">Hồ sơ nhân sự và thông tin liên hệ của bạn.</p>
      </div>
      <button v-if="!isEditingProfile" @click="isEditingProfile = true" class="py-2.5 px-5 bg-indigo-700 hover:bg-indigo-800 text-white text-sm font-bold rounded-xl shadow transition-all flex items-center gap-2">
        <i class="bi bi-pencil-square"></i> Chỉnh sửa
      </button>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Avatar & Summary Card -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm text-center">
        <div class="w-24 h-24 rounded-full bg-gradient-to-br from-indigo-400 to-purple-500 mx-auto flex items-center justify-center text-white text-3xl font-black shadow-lg">
          {{ localProfile.name.charAt(0) }}
        </div>
        <h3 class="text-lg font-black text-gray-800 mt-4">{{ localProfile.name }}</h3>
        <span class="text-xs bg-indigo-100 text-indigo-700 font-bold px-3 py-1 rounded-full">{{ localProfile.role }}</span>
        <div class="mt-4 space-y-2 text-sm text-gray-500">
          <p><i class="bi bi-hash text-indigo-400 mr-1.5"></i>{{ localProfile.employeeId }}</p>
          <p><i class="bi bi-building text-indigo-400 mr-1.5"></i>{{ localProfile.department }}</p>
          <p><i class="bi bi-mortarboard text-indigo-400 mr-1.5"></i>{{ localProfile.qualification }}</p>
        </div>
      </div>

      <!-- Detail Fields -->
      <div class="lg:col-span-2 bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
        <h3 class="text-base font-bold text-gray-800 mb-5 flex items-center gap-2"><i class="bi bi-person-vcard text-indigo-600"></i>Chi tiết hồ sơ</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên</label>
            <input v-if="isEditingProfile" v-model="localProfile.name" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.name }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <select v-if="isEditingProfile" v-model="localProfile.gender" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none">
              <option>Nam</option><option>Nữ</option>
            </select>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.gender }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày sinh</label>
            <input v-if="isEditingProfile" v-model="localProfile.dob" type="date" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ new Date(localProfile.dob).toLocaleDateString('vi-VN') }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại</label>
            <input v-if="isEditingProfile" v-model="localProfile.phone" type="tel" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.phone }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Email</label>
            <input v-if="isEditingProfile" v-model="localProfile.email" type="email" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.email }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày vào làm</label>
            <input v-if="isEditingProfile" v-model="localProfile.startDate" type="date" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ new Date(localProfile.startDate).toLocaleDateString('vi-VN') }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
            <input v-if="isEditingProfile" v-model="localProfile.address" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.address }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Bằng cấp / Chứng chỉ</label>
            <input v-if="isEditingProfile" v-model="localProfile.qualification" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ localProfile.qualification }}</p>
          </div>
        </div>
        <div v-if="isEditingProfile" class="flex gap-3 mt-6 pt-4 border-t border-gray-100">
          <button @click="isEditingProfile = false" class="py-2.5 px-5 border border-gray-200 rounded-xl text-sm font-bold text-gray-600 hover:bg-gray-50">Hủy</button>
          <button @click="saveProfile" class="py-2.5 px-5 bg-indigo-700 hover:bg-indigo-800 text-white text-sm font-bold rounded-xl shadow">Lưu thay đổi</button>
        </div>
      </div>
    </div>
  </div>
</template>
