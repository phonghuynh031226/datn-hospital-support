<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'

// Import components
import DieuDuongCheckin from './DieuDuongCheckin.vue'
import DieuDuongCanLamSang from './DieuDuongCanLamSang.vue'
import DieuDuongQueue from './DieuDuongQueue.vue'
import DieuDuongProfile from './DieuDuongProfile.vue'

const activeMenu = ref('checkin') // checkin (tra cứu & tiếp đón), canlamsang (điều phối cận lâm sàng), queue (phân luồng), profile

/* ========== PROFILE STATE ========== */
const profileData = ref({
  name: 'Nguyễn Thị Mai',
  role: 'Điều dưỡng hành chính',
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

const bookings = ref([])
const lastCalledLane = ref(localStorage.getItem('lastCalledLane') || 'lane2')
let pollTimer = null

/* ========== LIFECYCLE ========== */
onMounted(() => {
  loadBookings()
  loadProfile()
})

onUnmounted(() => {
})

/* ========== DATA LOADING & SYNC ========== */
function loadProfile() {
  const saved = localStorage.getItem('nurseProfile')
  if (saved) profileData.value = { ...profileData.value, ...JSON.parse(saved) }
  const user = localStorage.getItem('currentUser')
  if (user) {
    const u = JSON.parse(user)
    if (u.name) profileData.value.name = u.name
    if (u.email) profileData.value.email = u.email
    if (u.phone) profileData.value.phone = u.phone
  }
}

function handleSaveProfile(updatedProfile) {
  profileData.value = updatedProfile
  localStorage.setItem('nurseProfile', JSON.stringify(updatedProfile))
  alert('✅ Đã lưu thông tin cá nhân thành công!')
}

async function loadBookings() {
  try {
    const res = await axios.get('http://localhost:8080/api/dieu-duong/lich-hen')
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
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Profile Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div class="w-10 h-10 rounded-xl bg-indigo-600 text-white flex items-center justify-center font-black text-lg shadow-sm">
            ĐD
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
            @click="activeMenu = 'canlamsang'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-xs font-bold transition-all text-left"
            :class="activeMenu === 'canlamsang' ? 'bg-indigo-600 text-white shadow-md' : 'text-gray-600 hover:bg-gray-100'"
          >
            <i class="bi bi-signpost-split text-base"></i>
            Điều phối cận lâm sàng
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

      <div class="p-2 border-t text-[11px] text-gray-400 text-center font-medium">
        Điều Dưỡng Hospital Support v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 overflow-hidden flex flex-col bg-gray-50">
      <DieuDuongCheckin 
        v-if="activeMenu === 'checkin'" 
        :bookings="bookings" 
        @update-bookings="updateBookings"
      />
      <DieuDuongCanLamSang 
        v-else-if="activeMenu === 'canlamsang'" 
      />
      <DieuDuongQueue 
        v-else-if="activeMenu === 'queue'" 
        :bookings="bookings" 
        :lastCalledLane="lastCalledLane"
        @update-bookings="updateBookings"
        @update-last-called-lane="updateLastCalledLane"
      />
      <DieuDuongProfile 
        v-else-if="activeMenu === 'profile'" 
        :profileData="profileData" 
        @save-profile="handleSaveProfile" 
      />
    </main>
  </div>
</template>
