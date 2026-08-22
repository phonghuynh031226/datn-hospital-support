<script setup>

import { notify as alert } from '../../services/notification'
import {
  ref,
  computed,
  onMounted,
  watch
} from 'vue'

import {
  useRoute,
  useRouter
} from 'vue-router'

import axios from '../../services/api'

import GiamDocAnalytics
  from './GiamDocAnalytics.vue'
import GiamDocStaff
  from './GiamDocStaff.vue'
import GiamDocClinics
  from './GiamDocClinics.vue'
import GiamDocAccounts
  from './GiamDocAccounts.vue'
import GiamDocNews
  from './GiamDocNews.vue'
import GiamDocConfig
  from './GiamDocConfig.vue'
import GiamDocDoctorBio
  from './GiamDocDoctorBio.vue'
import GiamDocDoctorSchedule
  from './GiamDocDoctorSchedule.vue'
import GiamDocProfile
  from './GiamDocProfile.vue'
import GiamDocMap
  from './GiamDocMap.vue'
import GiamDocGuides
  from './GiamDocGuides.vue'


const route = useRoute()
const router = useRouter()

const API_GIAM_DOC =
  '/v1/giam-doc'

const API_TIN_TUC =
  `${API_GIAM_DOC}/tin-tuc`

const API_NHAN_VIEN =
  '/bac-si/giam-doc/nhan-vien'

const API_TAI_KHOAN =
  '/giam-doc/tai-khoan'

const activeMenu = ref('analytics')
const staff = ref([])
const clinics = ref([])
const accounts = ref([])
const newsList = ref([])

const directorProfile = ref({
  hoTen: '',
  email: '',
  anhNhanVien: ''
})

function getCurrentUser() {
  try {
    return JSON.parse(
      localStorage.getItem('currentUser') || 'null'
    )
  } catch {
    return null
  }
}

function applyDirectorProfile(profile = {}) {
  directorProfile.value = {
    hoTen:
      profile.hoTen ||
      profile.fullName ||
      profile.name ||
      'Giám đốc',
    email: profile.email || '',
    anhNhanVien:
      profile.anhNhanVien ||
      profile.avatar ||
      ''
  }
}

async function loadDirectorProfile() {
  const currentUser = getCurrentUser()

  if (!currentUser?.id) {
    applyDirectorProfile(currentUser || {})
    return
  }

  try {
    const response = await axios.get(
      `/bac-si/giam-doc/thong-tin-ca-nhan/${currentUser.id}`
    )

    applyDirectorProfile(response.data)
  } catch (error) {
    console.error(
      'Không thể tải thông tin giám đốc:',
      error
    )

    applyDirectorProfile(currentUser)
  }
}

function handleDirectorProfileUpdated(profile) {
  applyDirectorProfile(profile)
}

function getBackendImageUrl(imagePath) {
  if (!imagePath) {
    return ''
  }

  if (
    imagePath.startsWith('http://') ||
    imagePath.startsWith('https://') ||
    imagePath.startsWith('blob:') ||
    imagePath.startsWith('data:')
  ) {
    return imagePath
  }

  const normalizedPath = imagePath.startsWith('/')
    ? imagePath
    : `/${imagePath}`

  return `${normalizedPath}`
}

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

function showToast(message, type = 'success') {
  toast.value = {
    show: true,
    message,
    type
  }

  if (toastTimer) {
    clearTimeout(toastTimer)
  }

  toastTimer = setTimeout(() => {
    toast.value.show = false
  }, 3000)
}

const systemConfig = ref({
  tenBenhVien: '',
  duongDanLogo: '',
  banner1: '',
  banner2: '',
  banner3: ''
})

const doctorsList = computed(() => {
  return staff.value.filter(
    employee =>
      employee.role === 'Bác sĩ' || employee.role === 'Bác sĩ chuyên khoa'
  )
})

watch(activeMenu, newTab => {
  router.replace({
    query: {
      ...route.query,
      tab: newTab
    }
  }).catch(error => {
    console.error(
      'Không thể cập nhật tab:',
      error
    )
  })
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
  loadDirectorProfile()
})

function formatGender(gender) {
  if (!gender) return 'Chưa cập nhật'
  const g = String(gender).trim().toLowerCase()
  if (g === 'nu' || g === 'nữ') return 'Nữ'
  if (g === 'khac' || g === 'khác') return 'Khác'
  if (g === 'nam') return 'Nam'
  return gender
}

async function loadStaff() {
  try {
    const response = await axios.get(API_NHAN_VIEN)

    const data = response.data

    staff.value = data.map(item => ({
      id: item.id,
      maTaiKhoan: item.maTaiKhoan,

      name: item.hoTen || '',

      role:
        item.vaiTro === 'BAC_SI'
          ? 'Bác sĩ'
          : item.vaiTro === 'DIEU_DUONG'
            ? 'Điều dưỡng'
            : item.vaiTro === 'DUOC_SI'
              ? 'Dược sĩ'
              : item.vaiTro === 'THU_KHO'
                ? 'Thủ kho'
                : item.vaiTro,

      specialty:
        item.tenKhoa || 'Chưa phân khoa',

      phone: item.soDienThoai || '',
      email: item.email || '',
      gender: formatGender(item.gioiTinh),
      address: item.diaChi || '',

      ngaySinh: item.ngaySinh || '',
      ngayLam: item.ngayLam || '',

      anhNhanVien:
        item.anhNhanVien || '',

      schedule: 'Chưa phân công lịch',
      room: 'Chưa phân phòng',

      status:
        Number(item.trangThai) === 1
          ? 'Đang trực'
          : 'Ngoại tuyến',

      bio: ''
    }))
  } catch (error) {
    console.error(
      'Không thể tải danh sách nhân viên:',
      error
    )

    staff.value = []

    showToast(
      'Không thể tải danh sách nhân viên từ backend!',
      'error'
    )
  }
}


async function loadAccounts() {
  try {
    const response = await axios.get(API_TAI_KHOAN)

    const responseData = response.data

    const data = Array.isArray(responseData)
      ? responseData
      : Array.isArray(responseData?.content)
        ? responseData.content
        : []

    accounts.value = data.map(item => ({
      id: item.id,

      username:
        item.email ||
        item.soDienThoai ||
        `Tài khoản #${item.id}`,

      role:
        item.vaiTro === 'GIAM_DOC'
          ? 'Giám đốc'
          : item.vaiTro === 'BAC_SI'
            ? 'Bác sĩ'
            : item.vaiTro === 'DIEU_DUONG'
              ? 'Điều dưỡng'
              : item.vaiTro === 'DUOC_SI'
                ? 'Dược sĩ'
                : item.vaiTro === 'THU_KHO'
                  ? 'Thủ kho'
                  : item.vaiTro === 'BENH_NHAN'
                    ? 'Bệnh nhân'
                    : item.vaiTro || 'Chưa xác định',

      name:
        item.hoTen ||
        item.tenBenhNhan ||
        item.tenNhanVien ||
        item.email ||
        item.soDienThoai ||
        `Tài khoản #${item.id}`,

      email: item.email || '',
      phone: item.soDienThoai || '',

      status:
        Number(item.trangThai) === 1
          ? 'Hoạt động'
          : 'Bị Khóa'
    }))
  } catch (error) {
    console.error(
      'Không thể tải danh sách tài khoản:',
      error
    )

    accounts.value = []

    showToast(
      'Không tải được danh sách tài khoản',
      'error'
    )
  }
}

const API_KHOA =
  '/khoa'

async function loadClinics() {
  try {
    const response = await axios.get(API_KHOA)

    const data = Array.isArray(response.data)
      ? response.data
      : []

    clinics.value = data.map(item => ({
      id: item.id,

      name: item.tenKhoa || '',

      price: Number(
        item.giaKham || 0
      ),

      headDoctorId:
        item.truongKhoaId || null,

      headDoctor:
        item.truongKhoa || '',

      treatingDoctorIds:
        Array.isArray(item.bacSiDieuTriIds)
          ? item.bacSiDieuTriIds.map(Number)
          : [],

      treatingDoctors:
        Array.isArray(item.bacSiDieuTri)
          ? item.bacSiDieuTri
          : [],

      description:
        item.moTaNgan || '',

      status:
        Number(item.trangThai) === 1
          ? 'HOAT_DONG'
          : 'TAM_NGUNG',

      slug: item.slug || '',

      introduction:
        item.noiDungGioiThieu || '',

      order:
        item.thuTu ?? 0
    }))
  } catch (error) {
    console.error(
      'Không thể tải danh sách chuyên khoa:',
      error
    )

    clinics.value = []
  }
}

async function loadNews() {
  try {
    const res = await axios.get('/tin-tuc?size=1000')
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
    const response = await axios.get('/cai-dat')
    apiData = response.data
  } catch (err) {
    console.warn('Không thể tải cấu hình từ API, sử dụng dữ liệu mặc định.', err)
  }

  const finalConfig = {
    ...systemConfig.value
  }

  if (apiData) {
    if (apiData.tenBenhVien) finalConfig.tenBenhVien = apiData.tenBenhVien
    if (apiData.duongDanLogo) finalConfig.duongDanLogo = apiData.duongDanLogo
    if (apiData.banner1) finalConfig.banner1 = apiData.banner1
    if (apiData.banner2) finalConfig.banner2 = apiData.banner2
    if (apiData.banner3) finalConfig.banner3 = apiData.banner3
  }

  systemConfig.value = finalConfig
}

function updateClinics(newClinics) {
  clinics.value = Array.isArray(newClinics)
    ? newClinics
    : []
}


async function saveSystemConfig(newConfig) {
  const hospitalName =
    newConfig?.tenBenhVien?.trim() || ''

  if (!hospitalName) {
    alert('Tên bệnh viện không được để trống.')
    return
  }

  if (!/^[\p{L}\p{N}\s.\-–—]+$/u.test(hospitalName)) {
    alert('Tên bệnh viện chứa ký tự không hợp lệ.')
    return
  }

  try {
    const response = await axios.put('/cai-dat', {
      tenBenhVien: hospitalName,
      duongDanLogo: newConfig.duongDanLogo || '',
      banner1: newConfig.banner1 || '',
      banner2: newConfig.banner2 || '',
      banner3: newConfig.banner3 || ''
    })

    // Luôn dùng dữ liệu thật mà backend vừa lưu.
    const savedConfig = {
      ...newConfig,
      ...(response.data || {})
    }

    systemConfig.value = savedConfig

    // HeaderNhanVien/HeaderChung là component độc lập với trang cài đặt.
    // Phát sự kiện để header cập nhật ngay, không cần F5.
    window.dispatchEvent(
      new CustomEvent('hospital-config-updated', {
        detail: savedConfig
      })
    )

    alert('Đã lưu cấu hình hệ thống bệnh viện thành công!')
  } catch (err) {
    console.error('Lỗi khi lưu cấu hình lên server:', err)
    alert(
      err.response?.data?.message ||
      err.response?.data?.error ||
      'Lỗi khi lưu cấu hình lên server! Vui lòng thử lại.'
    )
  }
}

</script>

<template>
  <div class="h-full bg-gray-50 flex overflow-hidden">
    <div
      v-if="toast.show"
      class="fixed top-5 right-5 z-[9999] flex items-center gap-3 px-5 py-4 rounded-2xl shadow-2xl text-white font-semibold transition-all duration-300"
      :class="toast.type === 'success' ? 'bg-emerald-600' : 'bg-red-600'"
    >
      <span class="text-xl">{{ toast.type === 'success' ? '✅' : '⚠️' }}</span>
      <span>{{ toast.message }}</span>
    </div>

    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0 h-full overflow-y-auto">
      <div class="space-y-6">
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div
            class="w-11 h-11 rounded-xl overflow-hidden bg-primary-100 flex items-center justify-center shadow-sm flex-shrink-0"
          >
            <img
              v-if="directorProfile.anhNhanVien"
              :src="getBackendImageUrl(directorProfile.anhNhanVien)"
              alt="Ảnh giám đốc"
              class="w-full h-full object-cover"
            />

            <i
              v-else
              class="bi bi-person-circle text-3xl text-primary-700"
            ></i>
          </div>

          <div class="min-w-0">
            <h4 class="text-sm font-bold text-gray-800">
              Ban Điều Hành
            </h4>

            <span
              class="block text-xs text-primary-600 font-semibold truncate"
            >
              {{ directorProfile.hoTen || 'Chưa cập nhật' }}
            </span>
          </div>
        </div>

        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'analytics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'analytics' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-pie-chart text-lg"></i>
            Báo cáo thống kê
          </button>
          

          <button
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-person-vcard text-lg"></i>
            Thông tin cá nhân
          </button>

          <button 
            @click="activeMenu = 'staff'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'staff' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-people-fill text-lg"></i>
            Quản lý nhân viên
          </button>

          <button 
            @click="activeMenu = 'clinics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'clinics' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-hospital text-lg"></i>
            Quản lý chuyên khoa
          </button>

          <button 
            @click="activeMenu = 'accounts'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'accounts' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-shield-lock text-lg"></i>
            Danh sách tài khoản
          </button>

          <button 
            @click="activeMenu = 'news'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'news' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-newspaper text-lg"></i>
            Quản lý tin tức
          </button>

          <button 
            @click="activeMenu = 'settings'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'settings' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-gear text-lg"></i>
            Cấu hình hệ thống
          </button>

          <button 
            @click="activeMenu = 'doctor-bio'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'doctor-bio' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-journal-text text-lg"></i>
            Quản lý bio bác sĩ
          </button>

          <button
            @click="activeMenu = 'doctor-schedule'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'doctor-schedule' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <svg
              xmlns="http://www.w3.org/2000/svg"
              class="w-5 h-5 flex-shrink-0"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
              stroke-width="1.8"
            >
              <path
                stroke-linecap="round"
                stroke-linejoin="round"
                d="M6.75 3v2.25m10.5-2.25v2.25M3.75 8.25h16.5M5.25 5.25h13.5a1.5 1.5 0 0 1 1.5 1.5v12a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5v-12a1.5 1.5 0 0 1 1.5-1.5Z"
              />
              <path
                stroke-linecap="round"
                stroke-linejoin="round"
                d="M8.25 12h.008v.008H8.25V12Zm3.75 0h.008v.008H12V12Zm3.75 0h.008v.008h-.008V12Zm-7.5 3.75h.008v.008H8.25v-.008Zm3.75 0h.008v.008H12v-.008Z"
              />
            </svg>

            <span>Quản lý lịch bác sĩ</span>
          </button>

          <button 
            @click="activeMenu = 'map'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'map' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-map-fill text-lg"></i>
            Quản lý sơ đồ
          </button>

          <button 
            @click="activeMenu = 'guides'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'guides' ? 'bg-primary-50 text-primary-700 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-journal-text text-lg"></i>
            Quản lý hướng dẫn
          </button>
        </nav>
      </div>


    </aside>

<main class="flex-1 p-6 md:p-8 overflow-y-auto h-full">
  <GiamDocAnalytics
    v-if="activeMenu === 'analytics'"
    :staff="staff"
  />

  <GiamDocProfile
    v-else-if="activeMenu === 'profile'"
    @profile-updated="handleDirectorProfileUpdated"
  />

  <GiamDocStaff
    v-else-if="activeMenu === 'staff'"
    :staff="staff"
    @reload-staff="loadStaff"
  />

  <GiamDocClinics
    v-else-if="activeMenu === 'clinics'"
    :clinics="clinics"
    @update-clinics="updateClinics"
  />

  <GiamDocAccounts
  v-else-if="activeMenu === 'accounts'"
  :accounts="accounts"
  @reload-accounts="loadAccounts"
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
  />
  <GiamDocDoctorSchedule
  v-else-if="activeMenu === 'doctor-schedule'"
  />
  
  <GiamDocMap
    v-else-if="activeMenu === 'map'"
  />

  <GiamDocGuides
    v-else-if="activeMenu === 'guides'"
  />
</main>
  </div>
</template>
