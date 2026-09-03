<script setup>

import { notify as alert } from '../services/notification'
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../services/api'

const router = useRouter()
const currentUser = ref(null)
const currentTime = ref('')
const logoUrl = ref('')
const hospitalName = ref('HỆ THỐNG NỘI BỘ BỆNH VIỆN')

function checkUser() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
  } else {
    currentUser.value = null
  }
}

async function loadConfig() {
  try {
    const response = await axios.get('/cai-dat')
    applyHospitalConfig(response.data)
  } catch (error) {
    console.error(
      'Lỗi tải cài đặt hệ thống ở Header nhân viên:',
      error
    )
  }
}

function applyHospitalConfig(config) {
  if (!config) {
    return
  }

  hospitalName.value =
    config.tenBenhVien?.trim()
      ? config.tenBenhVien.trim().toUpperCase()
      : 'HỆ THỐNG NỘI BỘ BỆNH VIỆN'

  logoUrl.value = config.duongDanLogo || ''
}

function handleHospitalConfigUpdated(event) {
  applyHospitalConfig(event.detail)
}

function goToHome() {
  router.push('/')
}

async function handleLogout() {
  try {
    await axios.post('/auth/logout')
  } catch (error) {
    console.error('Không thể kết nối API đăng xuất:', error)
  }
  localStorage.removeItem('currentUser')
  alert('Đã đăng xuất khỏi tài khoản nhân viên!')
  router.push('/')
}

let timer = null
function updateTime() {
  const now = new Date()
  currentTime.value = now.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', second: '2-digit' }) + ' - ' + now.toLocaleDateString('vi-VN')
}

onMounted(() => {
  checkUser()
  loadConfig()
  updateTime()

  window.addEventListener(
    'hospital-config-updated',
    handleHospitalConfigUpdated
  )

  timer = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  window.removeEventListener(
    'hospital-config-updated',
    handleHospitalConfigUpdated
  )

  if (timer) clearInterval(timer)
})
</script>

<template>
  <header class="h-16 bg-white border-b border-blue-100 text-gray-800 flex items-center justify-between px-6 z-40 relative shadow-xs">
    <button
      type="button"
      @click="goToHome"
      class="flex items-center gap-3 text-left rounded-xl hover:bg-blue-50 px-2 py-1.5 -ml-2 transition-colors cursor-pointer"
      title="Về trang chủ"
    >
      <img
        v-if="logoUrl"
        :src="logoUrl"
        alt="Logo bệnh viện"
        class="w-9 h-9 object-contain bg-white rounded-lg p-0.5 border border-blue-50"
      />

      <div
        v-else
        class="w-9 h-9 rounded-lg bg-blue-50 border border-blue-100 flex items-center justify-center text-blue-600"
        aria-label="Chưa có logo"
      >
        <i class="bi bi-hospital text-lg"></i>
      </div>

      <div>
        <h1 class="text-sm font-black tracking-wider text-blue-700">
          {{ hospitalName }}
        </h1>
        <p class="text-[10px] text-gray-400 -mt-0.5">
          Dành cho Cán bộ & Nhân viên Y tế
        </p>
      </div>
    </button>

    <div class="hidden md:flex items-center gap-2 text-xs font-semibold text-gray-500">
      <i class="bi bi-clock text-blue-500"></i>
      <span>{{ currentTime }}</span>
    </div>

    <div class="flex items-center gap-4">
      <div class="flex items-center gap-2">
        <button 
          @click="handleLogout" 
          class="text-xs font-bold px-3.5 py-2 rounded-xl bg-red-50 hover:bg-red-100 text-red-600 transition-colors flex items-center gap-1.5 shadow-xs"
          title="Đăng xuất khỏi hệ thống"
        >
          <i class="bi bi-box-arrow-right"></i>
          <span>Đăng xuất</span>
        </button>
      </div>
    </div>
  </header>
</template>
