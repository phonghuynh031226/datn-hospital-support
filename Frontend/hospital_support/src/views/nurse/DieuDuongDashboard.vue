<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'

// Import components
import DieuDuongQueue from './DieuDuongQueue.vue'
import DieuDuongCheckin from './DieuDuongCheckin.vue'
import DieuDuongGuide from './DieuDuongGuide.vue'
import DieuDuongStats from './DieuDuongStats.vue'
import DieuDuongProfile from './DieuDuongProfile.vue'

const activeMenu = ref('queue') // queue, checkin, guide, stats, profile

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
  pollTimer = setInterval(() => { loadBookings() }, 2000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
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
    const res = await axios.get('http://localhost:8080/api/lich-hen/today')
    const mapped = res.data.map(lh => {
      const isPaid = lh.soThuTu != null || lh.trangThai === 'DA_XAC_NHAN';
      const paymentStatus = isPaid ? 'Đã thanh toán' : 'Chưa thanh toán';

      let status = 'Đặt lịch';
      if (lh.trangThai === 'DA_HUY') {
        status = 'Đã hủy';
      } else if (lh.soThuTuTrangThai === 'CHO_GOI') {
        const localList = JSON.parse(localStorage.getItem('patientBookings') || '[]')
        const localMatch = localList.find(b => b.id === lh.id)
        if (localMatch && ['Làn 1', 'Làn 2', 'Chờ khám'].includes(localMatch.status)) {
          status = localMatch.status;
        } else {
          status = 'Chờ khám';
        }
      } else if (lh.soThuTuTrangThai === 'DANG_KHAM') {
        status = 'Đang khám';
      } else if (lh.soThuTuTrangThai === 'HOAN_THANH') {
        status = 'Đã khám';
      } else {
        status = 'Đặt lịch';
      }

      const localList = JSON.parse(localStorage.getItem('patientBookings') || '[]')
      const localMatch = localList.find(b => b.id === lh.id)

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
        bookingType: lh.trieuChung?.includes('Tái khám') ? 'Tái khám' : 'Khám mới',
        paymentMethod: lh.phuongThucThanhToan === 'ONLINE' ? 'Online' : 'Tại quầy',
        paymentStatus: paymentStatus,
        status: status,
        room: lh.phongKham || 'Chờ xếp phòng',
        testOrdered: localMatch?.testOrdered || [],
        testSentAt: localMatch?.testSentAt || null,
        testResults: localMatch?.testResults || null
      }
    })

    bookings.value = mapped
    localStorage.setItem('patientBookings', JSON.stringify(mapped))
    checkLabResults()
  } catch (err) {
    console.error('Lỗi tải danh sách lịch khám từ backend:', err)
  }
}

function checkLabResults() {
  let changed = false
  const list = [...bookings.value]
  list.forEach((b, idx) => {
    if (b.status === 'Đi xét nghiệm' && b.testSentAt && (Date.now() - b.testSentAt > 15000)) {
      list[idx].status = 'Làn 2'
      changed = true
    }
  })
  if (changed) {
    bookings.value = list
    localStorage.setItem('patientBookings', JSON.stringify(list))
    // Đồng bộ trạng thái Làn 2 lên backend
    list.forEach(b => {
      if (b.status === 'Làn 2') {
        axios.put(`http://localhost:8080/api/lich-hen/${b.id}/status?status=CHO_GOI`).catch(err => {
          console.error('Lỗi khi đồng bộ Làn 2 lên backend:', err)
        })
      }
    })
  }
}

async function updateBookings(newBookings) {
  const oldBookings = bookings.value
  bookings.value = newBookings
  localStorage.setItem('patientBookings', JSON.stringify(newBookings))

  for (const newB of newBookings) {
    const oldB = oldBookings.find(o => o.id === newB.id)
    if (oldB && oldB.status !== newB.status) {
      try {
        let beStatus = newB.status
        if (newB.status === 'Đang khám' || newB.status === 'Đang đọc KQ') {
          beStatus = 'DANG_KHAM'
        } else if (newB.status === 'Đã khám' || newB.status === 'Hoàn thành') {
          beStatus = 'HOAN_THANH'
        } else if (newB.status === 'Làn 1' || newB.status === 'Làn 2' || newB.status === 'Chờ khám') {
          beStatus = 'CHO_GOI'
        } else if (newB.status === 'Đã hủy') {
          beStatus = 'DA_HUY'
        }
        await axios.put(`http://localhost:8080/api/lich-hen/${newB.id}/status?status=${beStatus}`)
      } catch (err) {
        console.error(`Lỗi đồng bộ trạng thái bệnh nhân ${newB.id} lên backend:`, err)
      }
    }
  }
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
          <img 
            src="https://i.ibb.co/4gXZ9qs4/z7939748517288-6fea6e7a88629fd0c0ef6ce9326fd25f.png" 
            alt="Logo" 
            class="w-10 h-10 object-contain rounded-lg bg-gray-50 p-0.5 shadow-sm"
          />
          <div>
            <h4 class="text-sm font-bold text-gray-800">Điều Phối Viên</h4>
            <span class="text-xs text-indigo-700 font-semibold">{{ profileData.name }}</span>
          </div>
        </div>

        <!-- Sidebar Navigation Menu -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'queue' ? 'bg-indigo-50 text-indigo-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-people-fill text-lg"></i>
            Phân luồng & Gọi khám
          </button>
          
          <button 
            @click="activeMenu = 'checkin'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'checkin' ? 'bg-indigo-50 text-indigo-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-person-plus-fill text-lg"></i>
            Tiếp đón & Thu phí
          </button>

          <button 
            @click="activeMenu = 'guide'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'guide' ? 'bg-indigo-50 text-indigo-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-signpost-split text-lg"></i>
            Hướng dẫn phân luồng
          </button>

          <button 
            @click="activeMenu = 'stats'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'stats' ? 'bg-indigo-50 text-indigo-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-bar-chart text-lg"></i>
            Thống kê lượt khám
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-indigo-50 text-indigo-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Nurse Portal v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 overflow-hidden flex flex-col bg-gray-50">
      <DieuDuongQueue 
        v-if="activeMenu === 'queue'" 
        :bookings="bookings" 
        :lastCalledLane="lastCalledLane"
        @update-bookings="updateBookings"
        @update-last-called-lane="updateLastCalledLane"
      />
      <DieuDuongCheckin 
        v-else-if="activeMenu === 'checkin'" 
        :bookings="bookings" 
        @update-bookings="updateBookings"
      />
      <DieuDuongGuide 
        v-else-if="activeMenu === 'guide'" 
      />
      <DieuDuongStats 
        v-else-if="activeMenu === 'stats'" 
        :bookings="bookings" 
      />
      <DieuDuongProfile 
        v-else-if="activeMenu === 'profile'" 
        :profileData="profileData" 
        @save-profile="handleSaveProfile" 
      />
    </main>
  </div>
</template>
