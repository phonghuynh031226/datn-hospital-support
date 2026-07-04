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
  const mockStaff = [
    { id: 1, name: 'PGS.TS Nguyễn Văn An', role: 'Bác sĩ chuyên khoa', specialty: 'Tim mạch', phone: '0909998888', schedule: 'Thứ 2, Thứ 4, Thứ 6 Ca sáng (08:00 - 12:00)', room: 'Phòng 101 (Tim mạch)', status: 'Đang trực', bio: 'Nguyên Phó Giám đốc Bệnh viện Tim, Giáo sư thỉnh giảng Đại học Y Hà Nội. Chuyên sâu về can thiệp tim mạch, điều trị suy tim và tăng huyết áp.' },
    { id: 2, name: 'TS.BS Trần Thị Mai', role: 'Bác sĩ chuyên khoa', specialty: 'Sản phụ khoa', phone: '0908887777', schedule: 'Thứ 3, Thứ 5 Ca sáng (08:00 - 12:00)', room: 'Phòng 102 (Sản phụ khoa)', status: 'Đang trực', bio: 'Tốt nghiệp Tiến sĩ tại Pháp. Hơn 20 năm kinh nghiệm trong chẩn đoán trước sinh và phẫu thuật phụ khoa nội soi phức tạp.' },
    { id: 3, name: 'GS.TS Lê Hoàng Minh', role: 'Bác sĩ chuyên khoa', specialty: 'Ngoại khoa', phone: '0907773333', schedule: 'Thứ 2, Thứ 5 Ca sáng (08:00 - 12:00)', room: 'Phòng 202 (Ngoại khoa)', status: 'Đang trực', bio: 'Giáo sư đầu ngành ngoại khoa Việt Nam. Đã trực tiếp phẫu thuật thành công hàng ngàn ca ngoại tiêu hóa và chấn thương nặng.' },
    { id: 4, name: 'ThS.BS Phạm Thùy Linh', role: 'Bác sĩ chuyên khoa', specialty: 'Nhi khoa', phone: '0906662222', schedule: 'Thứ 2, Thứ 3, Thứ 4, Thứ 5, Thứ 6, Thứ 7 Ca sáng (08:00 - 12:00)', room: 'Phòng 203 (Nhi khoa)', status: 'Đang trực', bio: 'Thạc sĩ Nhi khoa Đại học Y Hà Nội. Yêu trẻ em, có kinh nghiệm chuyên sâu về dinh dưỡng, hô hấp và tiêm chủng trẻ em.' },
    { id: 5, name: 'TS.BS Lê Thị Lan', role: 'Bác sĩ chuyên khoa', specialty: 'Mắt', phone: '0905551111', schedule: 'Thứ 3, Thứ 6 Ca chiều (13:00 - 17:00)', room: 'Phòng 204 (Mắt)', status: 'Đang trực', bio: 'Chuyên gia hàng đầu về phẫu thuật Phaco điều trị đục thủy tinh thể (cườm khô) ở người cao tuổi. Thành viên Hội Nhãn khoa Việt Nam.' },
    { id: 6, name: 'ThS.BS Trần Văn Bình', role: 'Bác sĩ chuyên khoa', specialty: 'Nội tổng quát', phone: '0904440000', schedule: 'Thứ 2, Thứ 3, Thứ 4, Thứ 5, Thứ 6, Thứ 7 Ca sáng (08:00 - 12:00)', room: 'Phòng 201 (Nội tổng quát)', status: 'Đang trực', bio: 'Chuyên gia khám điều trị các bệnh lão khoa, xương khớp, tiểu đường và các bệnh chuyển hóa mãn tính ở người lớn tuổi.' },
    { id: 7, name: 'Điều dưỡng Nguyễn Thị Mai', role: 'Điều dưỡng hành chính', specialty: 'Tiếp đón', phone: '0907654321', schedule: 'Thứ 2 - Thứ 7 Ca sáng (08:00 - 12:00)', room: 'Quầy tiếp đón', status: 'Đang trực', bio: 'Hơn 5 năm làm việc tại bộ phận tiếp nhận bệnh nhân. Nhiệt tình, chu đáo.' },
    { id: 8, name: 'Dược sĩ Trần Thanh Thủy', role: 'Dược sĩ cấp phát', specialty: 'Nhà thuốc', phone: '0908886666', schedule: 'Thứ 2 - Thứ 7 Ca chiều (13:00 - 17:00)', room: 'Quầy dược phẩm', status: 'Đang trực', bio: 'Dược sĩ đại học, có chứng chỉ hành nghề dược lâm sàng.' },
    { id: 9, name: 'Thủ kho Phạm Minh Tuấn', role: 'Thủ kho dược phẩm', specialty: 'Kho thuốc', phone: '0907775555', schedule: 'Thứ 2 - Thứ 6 Ca sáng (08:00 - 12:00)', room: 'Kho dược phẩm', status: 'Ngoại tuyến', bio: 'Quản lý kho dược phẩm bệnh viện, chịu trách nhiệm nhập xuất và kiểm kê hàng hóa.' }
  ]
  const data = localStorage.getItem('hospitalStaff')
  if (data && JSON.parse(data).length >= 6) {
    staff.value = JSON.parse(data)
  } else {
    staff.value = mockStaff
    localStorage.setItem('hospitalStaff', JSON.stringify(mockStaff))
  }
}

function loadClinics() {
  const mockClinics = [
    { name: 'Tim mạch', price: 150000, headDoctor: 'PGS.TS Nguyễn Văn An' },
    { name: 'Sản phụ khoa', price: 180000, headDoctor: 'TS.BS Trần Thị Mai' },
    { name: 'Ngoại khoa', price: 200000, headDoctor: 'GS.TS Lê Hoàng Minh' },
    { name: 'Nhi khoa', price: 120000, headDoctor: 'ThS.BS Phạm Thùy Linh' },
    { name: 'Mắt', price: 100000, headDoctor: 'TS.BS Lê Thị Lan' }
  ]
  const data = localStorage.getItem('hospitalClinics')
  if (data) {
    clinics.value = JSON.parse(data)
  } else {
    clinics.value = mockClinics
    localStorage.setItem('hospitalClinics', JSON.stringify(mockClinics))
  }
}

function loadAccounts() {
  const mockAccounts = [
    { id: 1, username: 'patient', role: 'Bệnh nhân', name: 'Nguyễn Văn A', status: 'Hoạt động' },
    { id: 2, username: 'nurse', role: 'Điều dưỡng', name: 'Nguyễn Thị Mai', status: 'Hoạt động' },
    { id: 3, username: 'doctor', role: 'Bác sĩ', name: 'Nguyễn Văn An', status: 'Hoạt động' },
    { id: 4, username: 'pharmacist', role: 'Dược sĩ', name: 'Trần Thanh Thủy', status: 'Hoạt động' },
    { id: 5, username: 'warehouse', role: 'Thủ kho', name: 'Phạm Minh Tuấn', status: 'Hoạt động' }
  ]
  const data = localStorage.getItem('hospitalAccounts')
  if (data) {
    accounts.value = JSON.parse(data)
  } else {
    accounts.value = mockAccounts
    localStorage.setItem('hospitalAccounts', JSON.stringify(mockAccounts))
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
