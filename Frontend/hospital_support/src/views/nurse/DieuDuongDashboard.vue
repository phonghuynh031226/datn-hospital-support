<script setup>

import { notify as alert } from '../../services/notification'
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../../services/api'

// Import components
import DieuDuongCheckin from './DieuDuongCheckin.vue'
import DieuDuongQueue from './DieuDuongQueue.vue'
import DieuDuongProfile from './DieuDuongProfile.vue'

import wsService from '../../services/websocket'

const router = useRouter()

const activeMenu = ref('checkin') // checkin (tra cứu & tiếp đón), queue (phân luồng), profile

/* ========== PROFILE STATE ========== */
const profileData = ref({
  name: 'Nguyễn Thị Mai',
  role: 'Điều dưỡng',
  employeeId: 'NV-2024-018',
  department: 'Quầy tiếp đón — Phân luồng',
  phone: '0901 234 567',
  email: 'mai.nguyen@hospital.vn',
  address: '121/4a Trung Mỹ Tây, Quận 12, TP.HCM',
  dob: '1995-03-15',
  gender: 'Nữ',
  startDate: '2020-06-01',
  qualification: 'Cử nhân Điều dưỡng — Đại học Y Dược TP.HCM',
  avatar: ''
})

const avatarUrl = computed(() => {
  const path = profileData.value?.avatar
  if (!path) return null
  if (path.startsWith('http')) return path
  return `${path}`
})

const bookings = ref([])
const lastCalledLane = ref(localStorage.getItem('lastCalledLane') || 'lane2')
let wsUnsubs = []

/* ========== LIFECYCLE ========== */
onMounted(() => {
  loadBookings()
  loadProfile()
  wsUnsubs.push(wsService.subscribe('/topic/dieu-duong', () => { loadBookings() }))
  wsUnsubs.push(wsService.subscribe('/topic/xet-nghiem', () => { loadBookings() }))
})

onUnmounted(() => {
  wsUnsubs.forEach(unsub => unsub())
})

/* ========== DATA LOADING & SYNC ========== */
async function loadProfile() {
  const user = localStorage.getItem('currentUser')
  if (user) {
    const u = JSON.parse(user)
    try {
      const res = await axios.get(`/bac-si/profile/${u.id}`)
      const d = res.data
      profileData.value = {
        name: d.hoTen || u.fullName || '',
        role: d.vaiTro === 'DIEU_DUONG' ? 'Điều dưỡng' : d.vaiTro,
        employeeId: d.id ? String(d.id) : '',
        department: d.tenKhoa || 'Quầy tiếp đón — Phân luồng',
        phone: d.soDienThoai || '',
        email: d.email || '',
        address: d.diaChi || '',
        dob: d.ngaySinh || '1995-03-15',
        gender: d.gioiTinh || 'Nữ',
        startDate: d.ngayLam || '2020-06-01',
        qualification: 'Cử nhân Điều dưỡng',
        avatar: d.anhNhanVien || '',
        id: d.id,
        taiKhoanId: u.id
      }
    } catch (err) {
      console.error('Không thể tải thông tin điều dưỡng:', err)
    }
  }
}

async function handleSaveProfile(updatedProfile) {
  try {
    const user = JSON.parse(localStorage.getItem('currentUser') || '{}')
    const payload = {
      fullName: updatedProfile.name,
      phone: updatedProfile.phone,
      email: updatedProfile.email,
      address: updatedProfile.address,
      gender: updatedProfile.gender,
      ngaySinh: updatedProfile.dob
    }
    await axios.put(`/auth/update-profile/${user.id}`, payload)
    profileData.value = updatedProfile
    alert('✅ Đã lưu thông tin cá nhân lên hệ thống thành công!')
  } catch (err) {
    console.error(err)
    alert('Không thể cập nhật thông tin cá nhân lên hệ thống!')
  }
}

async function loadBookings() {
  try {
    const res = await axios.get('/dieu-duong/lich-hen')
    const mapped = res.data.map(lh => {
      const isPaid = lh.soThuTu != null || lh.trangThai === 'DA_XAC_NHAN';
      const paymentStatus = isPaid ? 'Đã thanh toán' : 'Chưa thanh toán';

      let status = 'Chờ khám';
      if (lh.trangThai === 'DA_HUY') {
        status = 'Đã hủy';
      } else if (lh.soThuTuTrangThai === 'DANG_KHAM') {
        status = 'Đang khám';
      } else if (lh.soThuTuTrangThai === 'HOAN_THANH') {
        status = 'Đã khám';
      } else if (
        lh.soThuTuTrangThai === 'DANG_XET_NGHIEM' || 
        lh.soThuTuTrangThai === 'CHO_XET_NGHIEM' || 
        lh.lanKham === 'DANG_XET_NGHIEM' || 
        lh.lanKham === 'XET_NGHIEM' ||
        lh.lanKham === 'CHO_XET_NGHIEM'
      ) {
        status = 'Đi xét nghiệm';
      } else if (lh.soThuTuTrangThai === 'CHO_GOI' || (isPaid && lh.soThuTu != null && lh.soThuTu > 0)) {
        if (lh.lanKham === 'TAI_KHAM' || lh.lanKham === 'DOC_KQ' || lh.lanKham === 'LAN_2') {
          status = 'Làn 2';
        } else {
          status = 'Làn 1';
        }
      }

      return {
        id: lh.id,
        code: 'BV-' + (30000 + lh.id),
        stt: lh.soThuTu || 0,
        fullName: lh.patientName,
        gender: lh.gender || 'Nam',
        phone: lh.phone || '',
        email: lh.email || '',
        address: lh.address || '',
        department: lh.departmentName || 'Nội tổng quát',
        doctor: lh.doctorName,
        date: lh.ngayHen,
        timeSlot: lh.khungGio,
        symptoms: lh.trieuChung,
        paymentMethod: lh.phuongThucThanhToan === 'ONLINE' ? 'Online' : 'Tại quầy',
        paymentStatus: paymentStatus,
        status: status,
        room: lh.phongKham || 'Chờ xếp phòng'
      }
    })

    bookings.value = mapped
  } catch (err) {
    console.error('Lỗi tải danh sách lịch khám từ backend:', err)
  }
}

function updateBookings(newBookings) {
  bookings.value = newBookings
}

function updateLastCalledLane(lane) {
  lastCalledLane.value = lane
  localStorage.setItem('lastCalledLane', lane)
}
</script>

<template>
  <div class="h-full bg-gray-50 flex overflow-hidden">
    <!-- Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0 h-full overflow-y-auto">
      <div class="space-y-6">
        <!-- Profile Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="avatarUrl" class="w-10 h-10 rounded-full shadow-sm border border-indigo-100 overflow-hidden bg-white flex-shrink-0">
            <img :src="avatarUrl" alt="Avatar" class="w-full h-full object-cover" />
          </div>
          <div v-else class="w-10 h-10 rounded-full shadow-sm border border-indigo-100 bg-gradient-to-br from-indigo-400 to-indigo-600 flex items-center justify-center text-white text-base font-bold flex-shrink-0">
            {{ (profileData.name || 'N').charAt(0).toUpperCase() }}
          </div>
          <div>
            <h4 class="text-sm font-bold text-gray-800">Cổng Điều Dưỡng</h4>
            <span class="text-xs text-indigo-700 font-semibold">{{ profileData.name }}</span>
          </div>
        </div>

        <!-- Sidebar Navigation Menu (Khớp 4 thẻ trong ảnh) -->
        <nav class="space-y-1.5">
          <button 
            @click="activeMenu = 'checkin'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-xs font-bold transition-all text-left"
            :class="activeMenu === 'checkin' ? 'bg-indigo-600 text-white shadow-md' : 'text-gray-600 hover:bg-gray-100'"
          >
            <i class="bi bi-search text-base"></i>
            Tra cứu & Thu phí tiếp đón
          </button>

          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-xs font-bold transition-all text-left"
            :class="activeMenu === 'queue' ? 'bg-indigo-600 text-white shadow-md' : 'text-gray-600 hover:bg-gray-100'"
          >
            <i class="bi bi-people-fill text-base"></i>
            Hàng đợi & Gọi khám
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-xs font-bold transition-all text-left"
            :class="activeMenu === 'profile' ? 'bg-indigo-600 text-white shadow-md' : 'text-gray-600 hover:bg-gray-100'"
          >
            <i class="bi bi-person-badge text-base"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>


    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 overflow-y-auto flex flex-col bg-gray-50 pb-12">
      <DieuDuongCheckin 
        v-if="activeMenu === 'checkin'" 
        :bookings="bookings" 
        @update-bookings="updateBookings"
      />
      <DieuDuongQueue 
        v-else-if="activeMenu === 'queue'" 
        :bookings="bookings" 
        :lastCalledLane="lastCalledLane"
        @update-bookings="updateBookings"
        @update-last-called-lane="updateLastCalledLane"
        @reload-bookings="loadBookings"
      />
      <DieuDuongProfile 
        v-else-if="activeMenu === 'profile'" 
        :profileData="profileData" 
        @save-profile="handleSaveProfile" 
      />
    </main>
  </div>
</template>
