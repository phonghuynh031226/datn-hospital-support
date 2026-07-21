<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'

const route = useRoute()
const router = useRouter()

// Import child components
import GiamDocAnalytics from './GiamDocAnalytics.vue'
import GiamDocStaff from './GiamDocStaff.vue'
import GiamDocClinics from './GiamDocClinics.vue'
import GiamDocAccounts from './GiamDocAccounts.vue'
import GiamDocNews from './GiamDocNews.vue'
import GiamDocConfig from './GiamDocConfig.vue'
import GiamDocDoctorBio from './GiamDocDoctorBio.vue'

const activeMenu = ref('analytics') // analytics, staff, clinics, accounts, settings, news, doctor-bio
const staff = ref([])
const clinics = ref([])
const accounts = ref([])
const newsList = ref([])

// System settings configuration
const systemConfig = ref({
  tenBenhVien: '',
  duongDanLogo: '',
  banner1: '',
  banner2: '',
  banner3: ''
})

const doctorsList = computed(() => {
  return staff.value.filter(s => s.role === 'Bác sĩ chuyên khoa')
})

// Sync tab query param with activeMenu
watch(activeMenu, (newTab) => {
  router.replace({ query: { ...route.query, tab: newTab } }).catch(() => {})
})

onMounted(() => {
  if (route.query.tab) {
    activeMenu.value = route.query.tab
  }
  loadStaff()
  loadClinics()
  loadAccounts()
  loadNews()
  loadSystemConfig()
})

function loadStaff() {
  const data = localStorage.getItem('hospitalStaff')
  if (data) {
    staff.value = JSON.parse(data)
  } else {
    staff.value = []
  }
}

function loadClinics() {
  const data = localStorage.getItem('hospitalClinics')
  if (data) {
    clinics.value = JSON.parse(data)
  } else {
    clinics.value = []
  }
}

function loadAccounts() {
  const data = localStorage.getItem('hospitalAccounts')
  if (data) {
    accounts.value = JSON.parse(data)
  } else {
    accounts.value = []
  }
}

async function loadNews() {
  try {
    const res = await axios.get('http://localhost:8080/api/tin-tuc?size=1000')
    const list = (res.data && res.data.content) || []
    newsList.value = list.map(item => ({
      id: item.id,
      title: item.tieuDe,
      content: item.noiDung || '',
      category: item.danhMuc ? item.danhMuc.tenDanhMuc : 'Tin tức',
      image: item.anhDaiDien || '',
      ghim: item.ghim || false,
      date: item.ngayTao ? new Date(item.ngayTao).toLocaleDateString('vi-VN') : '',
      author: 'Ban Giám Đốc'
    }))
  } catch (err) {
    console.error('Lỗi khi tải danh sách tin tức từ API:', err)
  }
}

async function loadSystemConfig() {
  let apiData = null
  try {
    const response = await axios.get('http://localhost:8080/api/cai-dat')
    apiData = response.data
  } catch (err) {
    console.warn('Không thể tải cấu hình từ API, sử dụng dữ liệu mặc định.', err)
  }

  const data = localStorage.getItem('hospitalConfig')
  let parsed = {}
  if (data) {
    try {
      parsed = JSON.parse(data)
    } catch (e) {
      console.error('Lỗi đọc cấu hình localstorage:', e)
    }
  }

  const finalConfig = {
    ...systemConfig.value,
    ...parsed
  }

  if (apiData) {
    if (apiData.tenBenhVien) finalConfig.tenBenhVien = apiData.tenBenhVien
    if (apiData.duongDanLogo) finalConfig.duongDanLogo = apiData.duongDanLogo
    if (apiData.banner1) finalConfig.banner1 = apiData.banner1
    if (apiData.banner2) finalConfig.banner2 = apiData.banner2
    if (apiData.banner3) finalConfig.banner3 = apiData.banner3
  }

  systemConfig.value = finalConfig
  localStorage.setItem('hospitalConfig', JSON.stringify(finalConfig))
}

function updateStaff(newStaff) {
  staff.value = newStaff
  localStorage.setItem('hospitalStaff', JSON.stringify(newStaff))
}

function updateClinics(newClinics) {
  clinics.value = newClinics
  localStorage.setItem('hospitalClinics', JSON.stringify(newClinics))
}

function updateAccounts(newAccounts) {
  accounts.value = newAccounts
  localStorage.setItem('hospitalAccounts', JSON.stringify(newAccounts))
}



async function saveSystemConfig(newConfig) {
  try {
    await axios.put('http://localhost:8080/api/cai-dat', {
      tenBenhVien: newConfig.tenBenhVien,
      duongDanLogo: newConfig.duongDanLogo,
      banner1: newConfig.banner1,
      banner2: newConfig.banner2,
      banner3: newConfig.banner3
    })
  } catch (err) {
    console.error('Lỗi khi lưu cấu hình lên server:', err)
    alert('Lỗi khi lưu cấu hình lên server! Vui lòng thử lại.')
    return
  }
  systemConfig.value = newConfig
  localStorage.setItem('hospitalConfig', JSON.stringify(newConfig))
  alert('Đã lưu cấu hình hệ thống bệnh viện thành công!')
}

function updateBio(bioUpdate) {
  const idx = staff.value.findIndex(s => s.id === bioUpdate.id)
  if (idx !== -1) {
    staff.value[idx].bio = bioUpdate.bio
    localStorage.setItem('hospitalStaff', JSON.stringify(staff.value))
    alert(`Đã cập nhật tiểu sử cho bác sĩ ${bioUpdate.name}!`)
  }
}
</script>

<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <img 
            src="https://i.ibb.co/4gXZ9qs4/z7939748517288-6fea6e7a88629fd0c0ef6ce9326fd25f.png" 
            alt="Logo" 
            class="w-10 h-10 object-contain rounded-lg bg-gray-50 p-0.5 shadow-sm"
          />
          <div>
            <h4 class="text-sm font-bold text-gray-800">Ban Điều Hành</h4>
            <span class="text-xs text-purple-650 font-semibold">Giám đốc Lê Hoàng Minh</span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'analytics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'analytics' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-pie-chart text-lg"></i>
            Báo cáo thống kê
          </button>
          
          <button 
            @click="activeMenu = 'staff'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'staff' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-people-fill text-lg"></i>
            Quản lý nhân viên
          </button>

          <button 
            @click="activeMenu = 'clinics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'clinics' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-hospital text-lg"></i>
            Quản lý chuyên khoa
          </button>

          <button 
            @click="activeMenu = 'accounts'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'accounts' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-shield-lock text-lg"></i>
            Danh sách tài khoản
          </button>

          <button 
            @click="activeMenu = 'news'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'news' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-newspaper text-lg"></i>
            Quản lý tin tức
          </button>

          <button 
            @click="activeMenu = 'settings'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'settings' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-gear text-lg"></i>
            Cấu hình hệ thống
          </button>

          <button 
            @click="activeMenu = 'doctor-bio'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'doctor-bio' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-journal-text text-lg"></i>
            Quản lý bio bác sĩ
          </button>
        </nav>
      </div>

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Hospital Admin Panel v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 p-6 md:p-8 overflow-y-auto">
      <GiamDocAnalytics 
        v-if="activeMenu === 'analytics'" 
        :staff="staff" 
      />
      <GiamDocStaff 
        v-else-if="activeMenu === 'staff'" 
        :staff="staff" 
        @update-staff="updateStaff" 
      />
      <GiamDocClinics 
        v-else-if="activeMenu === 'clinics'" 
        :clinics="clinics" 
        @update-clinics="updateClinics" 
      />
      <GiamDocAccounts 
        v-else-if="activeMenu === 'accounts'" 
        :accounts="accounts" 
        @update-accounts="updateAccounts" 
      />
      <GiamDocNews 
        v-else-if="activeMenu === 'news'" 
        :newsList="newsList" 
        @refresh-news="loadNews" 
      />
      <GiamDocConfig 
        v-else-if="activeMenu === 'settings'" 
        :systemConfig="systemConfig" 
        @save-config="saveSystemConfig" 
      />
      <GiamDocDoctorBio 
        v-else-if="activeMenu === 'doctor-bio'" 
        :doctorsList="doctorsList" 
        @update-bio="updateBio" 
      />
    </main>
  </div>
</template>
