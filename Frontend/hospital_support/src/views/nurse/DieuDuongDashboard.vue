<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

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

function loadBookings() {
  const data = localStorage.getItem('patientBookings')
  if (data && JSON.parse(data).length >= 4) {
    bookings.value = JSON.parse(data)
    checkLabResults()
  } else {
    seedMockData()
  }
}

function seedMockData() {
  const today = new Date().toISOString().split('T')[0]
  const mock = [
    { id: 2001, code: 'BV-30001', stt: 1, fullName: 'Nguyễn Minh Tuấn', gender: 'Nam', phone: '0901234567', email: 'tuan@email.com', address: 'Quận 1, TP.HCM', department: 'Tim mạch', doctor: 'PGS.TS Nguyễn Văn An', date: today, timeSlot: '08:00 - 08:30', symptoms: 'Đau tức ngực trái khi gắng sức, khó thở leo cầu thang', bookingType: 'Khám mới', paymentMethod: 'Online', paymentStatus: 'Đã thanh toán', status: 'Làn 1', room: 'Phòng 101' },
    { id: 2002, code: 'BV-30002', stt: 2, fullName: 'Phạm Thị Hoa', gender: 'Nữ', phone: '0912345678', email: 'hoa@email.com', address: 'Bình Thạnh, TP.HCM', department: 'Nội tổng quát', doctor: 'ThS.BS Trần Văn Bình', date: today, timeSlot: '08:30 - 09:00', symptoms: 'Đau đầu dữ dội 3 ngày, buồn nôn, chóng mặt liên tục', bookingType: 'Khám mới', paymentMethod: 'Tại quầy', paymentStatus: 'Đã thanh toán', status: 'Làn 1', room: 'Phòng 201' },
    { id: 2003, code: 'BV-30003', stt: 3, fullName: 'Võ Văn Đức', gender: 'Nam', phone: '0923456789', email: 'duc@email.com', address: 'Quận 12, TP.HCM', department: 'Tim mạch', doctor: 'PGS.TS Nguyễn Văn An', date: today, timeSlot: '09:00 - 09:30', symptoms: 'Tái khám tim mạch — đã có kết quả xét nghiệm máu và điện tim', bookingType: 'Tái khám', paymentMethod: 'Online', paymentStatus: 'Đã thanh toán', status: 'Làn 2', room: 'Phòng 101', testResults: { bloodTest: 'Cholesterol tổng: 6.2 mmol/l (Cao). LDL: 4.1 mmol/l (Cao). HDL: 1.0 mmol/l (Thấp). Triglyceride: 2.8 mmol/l (Cao nhẹ).', xray: 'Điện tâm đồ: Nhịp xoang đều 78 lần/phút. Trục QRS bình thường. Không ST chênh.' } },
    { id: 2004, code: 'BV-30004', stt: 4, fullName: 'Trần Văn Hoàng', gender: 'Nam', phone: '0934567890', email: 'hoang@email.com', address: 'Hóc Môn, TP.HCM', department: 'Tim mạch', doctor: 'PGS.TS Nguyễn Văn An', date: today, timeSlot: '09:30 - 10:00', symptoms: 'Nhức mỏi toàn thân, sốt nhẹ 37.5°C kéo dài 5 ngày', bookingType: 'Khám mới', paymentMethod: 'Tại quầy', paymentStatus: 'Đã thanh toán', status: 'Chờ khám', room: 'Phòng 101' },
    { id: 2005, code: 'BV-30005', stt: 5, fullName: 'Lê Thị Thu', gender: 'Nữ', phone: '0945678901', email: 'thu@email.com', address: 'Thủ Đức, TP.HCM', department: 'Mắt', doctor: 'TS.BS Lê Thị Lan', date: today, timeSlot: '10:00 - 10:30', symptoms: 'Mắt phải nhìn mờ dần, mỏi mắt nhiều khi đọc sách', bookingType: 'Khám mới', paymentMethod: 'Online', paymentStatus: 'Đã thanh toán', status: 'Chờ khám', room: 'Phòng 204' },
    { id: 2006, code: 'BV-30006', stt: 6, fullName: 'Trần Thị Lan', gender: 'Nữ', phone: '0956789012', email: 'lan@email.com', address: 'Gò Vấp, TP.HCM', department: 'Nội tổng quát', doctor: 'ThS.BS Trần Văn Bình', date: today, timeSlot: '08:00 - 08:30', symptoms: 'Đau bụng âm ỉ vùng thượng vị, ợ chua, chướng bụng sau ăn', bookingType: 'Khám mới', paymentMethod: 'Tại quầy', paymentStatus: 'Đã thanh toán', status: 'Đi xét nghiệm', room: 'Phòng 201', testOrdered: ['bloodTest', 'ultrasound'], testSentAt: Date.now() - 3000 },
    // Mock pending online checkins
    { id: 2007, code: 'BV-30007', stt: 0, fullName: 'Nguyễn Văn Hùng', gender: 'Nam', phone: '0967890123', email: 'hung.nguyen@email.com', address: 'Quận 3, TP.HCM', department: 'Ngoại khoa', doctor: 'GS.TS Lê Hoàng Minh', date: today, timeSlot: '11:00 - 11:30', symptoms: 'Đau khớp gối trái âm ỉ sau khi chơi thể thao', bookingType: 'Khám mới', paymentMethod: 'Online', paymentStatus: 'Đã thanh toán', status: 'Đặt lịch', room: '' },
    { id: 2008, code: 'BV-30008', stt: 0, fullName: 'Trần Thị Hương', gender: 'Nữ', phone: '0978901234', email: 'huong.tran@email.com', address: 'Quận 10, TP.HCM', department: 'Sản phụ khoa', doctor: 'TS.BS Trần Thị Mai', date: today, timeSlot: '13:30 - 14:00', symptoms: 'Khám thai định kỳ tuần thứ 24', bookingType: 'Tái khám', paymentMethod: 'Tại quầy', paymentStatus: 'Chưa thanh toán', status: 'Đặt lịch', room: '' },
    { id: 2009, code: 'BV-30009', stt: 0, fullName: 'Lê Hoàng Nam', gender: 'Nam', phone: '0989012345', email: 'nam.le@email.com', address: 'Tân Bình, TP.HCM', department: 'Nhi khoa', doctor: 'ThS.BS Phạm Thùy Linh', date: today, timeSlot: '14:00 - 14:30', symptoms: 'Sốt cao 38.5 độ kèm ho khan', bookingType: 'Khám mới', paymentMethod: 'Online', paymentStatus: 'Chưa thanh toán', status: 'Đặt lịch', room: '' }
  ]
  bookings.value = mock
  localStorage.setItem('patientBookings', JSON.stringify(mock))
}

function checkLabResults() {
  let changed = false
  const list = [...bookings.value]
  list.forEach((b, idx) => {
    if (b.status === 'Đi xét nghiệm' && b.testSentAt && (Date.now() - b.testSentAt > 15000)) {
      list[idx].status = 'Làn 2'
      list[idx].testResults = generateMockResults(b.testOrdered || ['bloodTest'])
      changed = true
    }
  })
  if (changed) {
    bookings.value = list
    localStorage.setItem('patientBookings', JSON.stringify(list))
  }
}

function generateMockResults(tests) {
  const results = {}
  if (tests.includes('bloodTest')) results.bloodTest = 'Hồng cầu: 4.5 T/l (BT). Bạch cầu: 7.2 G/l (BT). Glucose: 5.6 mmol/l (BT). Creatinin: 88 µmol/l (BT).'
  if (tests.includes('xray')) results.xray = 'X-Quang tim phổi thẳng: Không tổn thương nhu mô phổi. Bóng tim không to. Vòm hoành đều.'
  if (tests.includes('ultrasound')) results.ultrasound = 'Siêu âm ổ bụng: Gan, mật, tụy, lách bình thường. Dạ dày tăng co bóp nhẹ. Không dịch ổ bụng.'
  if (tests.includes('ctscan')) results.ctscan = 'CT-Scanner sọ não: Không ổ xuất huyết hay u não. Hệ thống não thất bình thường.'
  return results
}

function updateBookings(newBookings) {
  bookings.value = newBookings
  localStorage.setItem('patientBookings', JSON.stringify(newBookings))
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
