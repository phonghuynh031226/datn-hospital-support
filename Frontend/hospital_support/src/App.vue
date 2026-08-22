<script setup>
import AppNotifications from './components/AppNotifications.vue'
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import HeaderChung from './components/HeaderChung.vue'
import FooterChung from './components/FooterChung.vue'
import HeaderNhanVien from './components/HeaderNhanVien.vue'
import FooterNhanVien from './components/FooterNhanVien.vue'

const route = useRoute()
const isStaffRoute = computed(() => {
  const staffPaths = ['/dieu-duong', '/bac-si-dashboard', '/duoc-si', '/kho-thuoc', '/giam-doc']
  return staffPaths.some(path => route.path === path || route.path.startsWith(path + '/'))
})
</script>

<template>
  <AppNotifications />
  <div class="h-screen flex flex-col bg-white overflow-hidden" v-if="isStaffRoute">
    <HeaderNhanVien class="flex-shrink-0" />
    
    <main class="flex-1 overflow-hidden relative">
      <RouterView />
    </main>
    
    <FooterNhanVien class="flex-shrink-0" />
  </div>

  <div class="min-h-screen flex flex-col bg-white" v-else>
    <HeaderChung />
    
    <main class="flex-1">
      <RouterView />
    </main>
    
    <FooterChung />
  </div>
</template>


