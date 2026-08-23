<script setup>
import { ref, onMounted } from 'vue'
import axios from '../services/api'

const currentYear = new Date().getFullYear()

const hospitalName = ref('')
const logoUrl = ref('')

// Thông tin liên hệ từ database
const diaChi = ref('')
const soDienThoai = ref('')
const email = ref('')
const gioLamViec = ref('')

const quickLinks = [
  { name: 'Trang chủ', to: '/' },
  { name: 'Giới thiệu', to: '/gioi-thieu' },
  { name: 'Hướng dẫn', to: '/huong-dan' },
  { name: 'Tin tức', to: '/tin-tuc' },
  { name: 'Liên hệ', to: '/lien-he' },
]

// Chuyên khoa từ database
const departments = ref([])

async function loadConfig() {
  // Load cài đặt hệ thống (tên bệnh viện, logo)
  try {
    const response = await axios.get("/cai-dat")
    if (response.data) {
      if (response.data.tenBenhVien) {
        hospitalName.value = response.data.tenBenhVien
      }
      if (response.data.duongDanLogo) {
        logoUrl.value = response.data.duongDanLogo
      }
    }
  } catch (error) {
    console.error("Lỗi tải cài đặt ở Footer:", error)
  }

  // Load thông tin liên hệ từ database
  try {
    const response = await axios.get("/thong-tin-lien-he")
    if (response.data) {
      if (response.data.diaChi) diaChi.value = response.data.diaChi
      if (response.data.soDienThoai) soDienThoai.value = response.data.soDienThoai
      if (response.data.email) email.value = response.data.email
      if (response.data.gioLamViec) gioLamViec.value = response.data.gioLamViec
    }
  } catch (error) {
    console.error("Lỗi tải thông tin liên hệ ở Footer:", error)
  }

  // Load danh sách chuyên khoa từ database
  try {
    const response = await axios.get("/khoa")
    const data = response.data
    const list = Array.isArray(data) ? data : (data?.content || [])
    if (list.length > 0) {
      departments.value = list
        .sort((a, b) => (a.id || 0) - (b.id || 0))
        .slice(0, 6)
    }
  } catch (error) {
    console.error("Lỗi tải danh sách khoa ở Footer:", error)
  }
}

onMounted(() => {
  loadConfig()
})
</script>

<template>
  <footer class="bg-gray-900 text-gray-300">
    <!-- Main Footer -->
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-12 lg:py-16">
      <div class="grid grid-cols-1 md:grid-cols-3 gap-8 lg:gap-8">

        <!-- Quick Links -->
        <div>
          <h4 class="text-white font-semibold text-base mb-4 sm:mb-5 relative pl-3 before:absolute before:left-0 before:top-0 before:bottom-0 before:w-1 before:bg-primary-500 before:rounded-full">
            Liên kết nhanh
          </h4>
          <ul class="space-y-2.5 sm:space-y-3">
            <li v-for="link in quickLinks" :key="link.to">
              <RouterLink
                :to="link.to"
                class="text-sm text-gray-400 hover:text-primary-400 hover:pl-1 transition-all duration-200 flex items-center gap-2"
              >
                <i class="bi bi-chevron-right text-xs text-primary-500"></i>
                {{ link.name }}
              </RouterLink>
            </li>
            <li>
              <RouterLink
                to="/dat-lich"
                class="text-sm text-gray-400 hover:text-primary-400 hover:pl-1 transition-all duration-200 flex items-center gap-2"
              >
                <i class="bi bi-chevron-right text-xs text-primary-500"></i>
                Đặt lịch khám
              </RouterLink>
            </li>
          </ul>
        </div>

        <!-- Departments -->
        <div>
          <h4 class="text-white font-semibold text-base mb-4 sm:mb-5 relative pl-3 before:absolute before:left-0 before:top-0 before:bottom-0 before:w-1 before:bg-primary-500 before:rounded-full">
            Chuyên khoa
          </h4>
          <ul class="space-y-2.5 sm:space-y-3">
            <li v-for="dept in departments" :key="dept.id">
              <span class="text-sm text-gray-400 flex items-center gap-2">
                <i class="bi bi-chevron-right text-xs text-primary-500"></i>
                {{ dept.tenKhoa }}
              </span>
            </li>
          </ul>
        </div>

        <!-- Contact Info -->
        <div>
          <h4 class="text-white font-semibold text-base mb-4 sm:mb-5 relative pl-3 before:absolute before:left-0 before:top-0 before:bottom-0 before:w-1 before:bg-primary-500 before:rounded-full">
            Thông tin liên hệ
          </h4>
          <ul class="space-y-3.5 sm:space-y-4">
            <li v-if="diaChi" class="flex items-start gap-3">
              <div class="w-8 h-8 rounded-lg bg-gray-800 flex items-center justify-center flex-shrink-0 mt-0.5">
                <i class="bi bi-geo-alt text-primary-400 text-sm"></i>
              </div>
              <span class="text-sm text-gray-400 leading-relaxed">
                {{ diaChi }}
              </span>
            </li>
            <li v-if="soDienThoai" class="flex items-center gap-3">
              <div class="w-8 h-8 rounded-lg bg-gray-800 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-telephone text-primary-400 text-sm"></i>
              </div>
              <div>
                <a :href="`tel:${soDienThoai.replace(/\s+/g, '')}`" class="text-sm text-gray-400 hover:text-primary-400 transition-colors font-medium">
                  Hotline: {{ soDienThoai }}
                </a>
              </div>
            </li>
            <li v-if="email" class="flex items-center gap-3">
              <div class="w-8 h-8 rounded-lg bg-gray-800 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-envelope text-primary-400 text-sm"></i>
              </div>
              <a :href="`mailto:${email}`" class="text-sm text-gray-400 hover:text-primary-400 transition-colors break-all">
                {{ email }}
              </a>
            </li>
            <li v-if="gioLamViec" class="flex items-center gap-3">
              <div class="w-8 h-8 rounded-lg bg-gray-800 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-clock text-primary-400 text-sm"></i>
              </div>
              <span class="text-sm text-gray-400">{{ gioLamViec }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>

    <!-- Bottom Bar -->
    <div class="border-t border-gray-800">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-5">
        <div class="flex flex-col sm:flex-row items-center justify-between gap-3 sm:gap-4 text-center sm:text-left">
          <RouterLink to="/" class="flex items-center gap-2.5 sm:gap-3 group">
            <img 
              v-if="logoUrl"
              :src="logoUrl" 
              alt="Logo" 
              class="w-8 h-8 sm:w-9 sm:h-9 object-contain rounded-lg shadow-md group-hover:shadow-lg transition-shadow duration-300 bg-white p-0.5" 
            />
            <span class="text-white font-semibold text-xs sm:text-sm truncate max-w-[220px] sm:max-w-none">{{ hospitalName }}</span>
          </RouterLink>
          <p class="text-xs sm:text-sm text-gray-500 text-center">
            &copy; {{ currentYear }} {{ hospitalName }}. All rights reserved.
          </p>
          <div class="flex gap-4 text-xs sm:text-sm text-gray-500">
            <a href="#" class="hover:text-primary-400 transition-colors">Chính sách bảo mật</a>
            <a href="#" class="hover:text-primary-400 transition-colors">Điều khoản sử dụng</a>
          </div>
        </div>
      </div>
    </div>
  </footer>
</template>
