<script setup>
import { ref, watch } from 'vue'
import axios from 'axios'

const props = defineProps({
  systemConfig: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['save-config'])

// Deep copy systemConfig prop to edit locally
const localConfig = ref(JSON.parse(JSON.stringify(props.systemConfig)))

// Keep local copy in sync with prop updates
watch(() => props.systemConfig, (newVal) => {
  localConfig.value = JSON.parse(JSON.stringify(newVal))
}, { deep: true })

async function handleBannerFile(event, key) {
  const file = event.target.files[0]
  if (file) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('type', 'banner')
    try {
      const response = await axios.post('http://localhost:8080/api/cai-dat/upload', formData, {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      })
      if (response.data && response.data.url) {
        localConfig.value[key] = response.data.url
      }
    } catch (error) {
      console.error('Lỗi khi tải ảnh banner lên server:', error)
      alert('Không thể tải ảnh banner lên server! Vui lòng thử lại.')
    }
  }
}

async function handleLogoFile(event) {
  const file = event.target.files[0]
  if (file) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('type', 'logo')
    try {
      const response = await axios.post('http://localhost:8080/api/cai-dat/upload', formData, {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      })
      if (response.data && response.data.url) {
        localConfig.value.duongDanLogo = response.data.url
      }
    } catch (error) {
      console.error('Lỗi khi tải ảnh logo lên server:', error)
      alert('Không thể tải ảnh logo lên server! Vui lòng thử lại.')
    }
  }
}

function submitForm() {
  emit('save-config', localConfig.value)
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Cài đặt hệ thống cổng bệnh viện</h2>
      <p class="text-sm text-gray-400">Chỉnh sửa tên bệnh viện, logo và các banner hiển thị trên website.</p>
    </div>

    <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-6">
      <form @submit.prevent="submitForm" class="space-y-6 text-sm">
        
        <!-- Hospital Name and Logo Configuration -->
        <h3 class="text-base font-bold text-purple-800 border-b pb-2">🏥 Thông tin cơ bản bệnh viện</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div class="space-y-2">
            <label for="hospital-name-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Tên bệnh viện</label>
            <input 
              id="hospital-name-in" 
              type="text" 
              v-model="localConfig.tenBenhVien" 
              class="w-full px-3 py-2.5 rounded-xl border border-gray-250 focus:border-purple-500 focus:ring-1 focus:ring-purple-500 outline-none transition-all text-sm" 
              placeholder="Nhập tên bệnh viện hiển thị..." 
              required
            />
          </div>
          
          <div class="space-y-2">
            <label for="logo-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Logo bệnh viện (Đường dẫn hoặc tải lên)</label>
            <input 
              id="logo-in" 
              type="text" 
              v-model="localConfig.duongDanLogo" 
              class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500 transition-all" 
              placeholder="Nhập liên kết logo..." 
            />
            <input 
              type="file" 
              @change="handleLogoFile($event)" 
              class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" 
              accept="image/*" 
            />
            <div v-if="localConfig.duongDanLogo" class="mt-2 h-20 w-20 overflow-hidden border border-gray-150 rounded-xl bg-gray-50 flex items-center justify-center p-2">
              <img :src="localConfig.duongDanLogo" class="max-w-full max-h-full object-contain" />
            </div>
          </div>
        </div>

        <!-- Banner Configuration -->
        <h3 class="text-base font-bold text-purple-800 border-b pb-2 pt-4">🖼️ Cấu hình slide banner trang chủ (Gắn link ảnh hoặc chọn file)</h3>
        <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div class="space-y-2">
            <label for="banner1-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 1 (Đường dẫn hoặc tải lên)</label>
            <input id="banner1-in" type="text" v-model="localConfig.banner1" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500" placeholder="Nhập liên kết ảnh..." />
            <input type="file" @change="handleBannerFile($event, 'banner1')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
            <div v-if="localConfig.banner1" class="mt-2 h-20 w-full overflow-hidden border border-gray-150 rounded-xl bg-gray-50">
              <img :src="localConfig.banner1" class="w-full h-full object-cover" />
            </div>
          </div>
          
          <div class="space-y-2">
            <label for="banner2-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 2 (Đường dẫn hoặc tải lên)</label>
            <input id="banner2-in" type="text" v-model="localConfig.banner2" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500" placeholder="Nhập liên kết ảnh..." />
            <input type="file" @change="handleBannerFile($event, 'banner2')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
            <div v-if="localConfig.banner2" class="mt-2 h-20 w-full overflow-hidden border border-gray-150 rounded-xl bg-gray-50">
              <img :src="localConfig.banner2" class="w-full h-full object-cover" />
            </div>
          </div>
          
          <div class="space-y-2">
            <label for="banner3-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 3 (Đường dẫn hoặc tải lên)</label>
            <input id="banner3-in" type="text" v-model="localConfig.banner3" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500" placeholder="Nhập liên kết ảnh..." />
            <input type="file" @change="handleBannerFile($event, 'banner3')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
            <div v-if="localConfig.banner3" class="mt-2 h-20 w-full overflow-hidden border border-gray-150 rounded-xl bg-gray-50">
              <img :src="localConfig.banner3" class="w-full h-full object-cover" />
            </div>
          </div>
        </div>

        <div class="pt-4 flex justify-end">
          <button type="submit" class="py-3 px-6 bg-purple-700 hover:bg-purple-850 text-white font-bold rounded-2xl text-base shadow transition-all duration-200">
            Lưu cấu hình hệ thống
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
