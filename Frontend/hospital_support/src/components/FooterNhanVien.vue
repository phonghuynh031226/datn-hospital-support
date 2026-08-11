<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'

const hospitalName = ref('Bệnh Viện Đa Khoa')

onMounted(async () => {
  try {
    const response = await axios.get("https://datn-hospital-support-production.up.railway.app/api/cai-dat")
    if (response.data && response.data.tenBenhVien) {
      hospitalName.value = response.data.tenBenhVien
    }
  } catch (error) {
    console.error("Lỗi tải cài đặt ở Footer:", error)
  }
})
</script>

<template>
  <footer class="h-12 bg-blue-50/40 border-t border-blue-100 text-blue-700/80 flex items-center justify-between px-6 text-[11px] z-40 relative shadow-sm">
    <div>
      © 2026 {{ hospitalName }} - Cổng Thông Tin Nghiệp Vụ Nội Bộ
    </div>
  </footer>
</template>
