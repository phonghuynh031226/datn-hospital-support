<script setup>

import { notify as alert } from '../../services/notification'
import { ref, onMounted, onUnmounted, watch } from 'vue'
import axios from '../../services/api'

// Import components
import BacSiCheckup from './BacSiCheckup.vue'
import BacSiHistory from './BacSiHistory.vue'
import BacSiSchedule from './BacSiSchedule.vue'
import BacSiPerformance from './BacSiPerformance.vue'
import BacSiProfile from './BacSiProfile.vue'

import wsService from '../../services/websocket'

const activeMenu = ref('checkup') // checkup, history, schedule, performance, profile

/* ========== PROFILE STATE ========== */
const profileData = ref({
  name: '',
  role: '',
  employeeId: '',
  department: '',
  phone: '',
  email: '',
  address: '',
  dob: '',
  gender: '',
  startDate: '',
  bio: '',
  avatar: ''
})

const bookings = ref([])
const medicalHistory = ref([])

const doctorSchedule = ref('Đang tải...')
const doctorRoom = ref('Đang tải...')
const currentDoctorName = ref('')

let pollTimer = null
let wsUnsubs = []

onMounted(() => {
  loadPatients()
  loadDoctorSchedule()
  loadProfile()
  loadMedicalHistory()
  pollTimer = setInterval(() => { loadPatients() }, 5000)

  // Realtime WebSocket subscriptions
  wsUnsubs.push(wsService.subscribe('/topic/bac-si', () => { loadPatients() }))
  wsUnsubs.push(wsService.subscribe('/topic/xet-nghiem', () => { loadPatients() }))
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
  wsUnsubs.forEach(unsub => unsub())
})

async function loadProfile() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''

    try {
      const resBS = await axios.get('/bac-si')
      const doc = resBS.data.find(d => d.hoTen === userName || d.maTaiKhoan === user.id)
      
      if (doc) {
        profileData.value.name = doc.hoTen || currentDoctorName.value
        profileData.value.role = doc.chucVu || (doc.vaiTro === 'BAC_SI' ? 'Bác sĩ' : doc.vaiTro) || 'Bác sĩ'
        profileData.value.employeeId = doc.id ? String(doc.id) : ''
        profileData.value.department = doc.chuyenKhoa || doc.tenKhoa || ''
        profileData.value.phone = doc.soDienThoai || (doc.taiKhoan && doc.taiKhoan.soDienThoai) || ''
        profileData.value.email = doc.email || (doc.taiKhoan && doc.taiKhoan.email) || ''
        profileData.value.address = doc.diaChi || ''
        
        profileData.value.dob = doc.ngaySinh || ''
        const gender = (doc.gioiTinh || '').toLowerCase()
        profileData.value.gender = (gender === 'nu' || gender === 'nữ') ? 'Nữ' : (gender === 'nam' ? 'Nam' : 'Nam')
        profileData.value.startDate = doc.ngayLam || ''
        profileData.value.avatar = doc.anhNhanVien || ''
        
        try {
          const resBio = await axios.get(`/bio-bac-si/tai-khoan/${user.id}`)
          if (resBio.data) {
            profileData.value.bio = resBio.data.noiDung || ''
          }
        } catch (e) {
          profileData.value.bio = ''
        }
      }
    } catch (err) {
      console.error('Lỗi tải thông tin bác sĩ:', err)
    }
  }
}

async function handleSaveProfile(updatedProfile) {
  profileData.value = updatedProfile
  
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const user = JSON.parse(userJson)
    try {
      await axios.put(`/bio-bac-si/tai-khoan/${user.id}`, {
        maTaiKhoan: user.id,
        noiDung: updatedProfile.bio || ' '
      })
      alert('✅ Đã lưu thông tin cá nhân thành công!')
    } catch (err) {
      console.error(err)
      alert('❌ Lỗi khi lưu tiểu sử!')
    }
  } else {
    alert('✅ Đã lưu thông tin cá nhân thành công!')
  }
}

const doctorShiftsList = ref([])

async function loadDoctorSchedule() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''
    currentDoctorName.value = userName || currentDoctorName.value
    
    try {
      const resBS = await axios.get('/bac-si')
      const doc = resBS.data.find(d => d.hoTen === userName || d.taiKhoan?.id === user.id || d.maTaiKhoan === user.id)
      
      if (doc) {
        const docId = doc.id
        const resCa = await axios.get(`/ca-lam-viec/doctor/${docId}`)
        doctorShiftsList.value = resCa.data || []
        
        if (resCa.data && resCa.data.length > 0) {
          const shift = resCa.data[0]
          
          let ngayLamStr = shift.ngayLam
          if (ngayLamStr && ngayLamStr.includes('-')) {
             const p = ngayLamStr.split('-')
             if (p.length === 3) ngayLamStr = `${p[2]}/${p[1]}/${p[0]}`
          }
          
          doctorSchedule.value = `${shift.tenCa} - ${ngayLamStr} (${shift.gioBatDau} - ${shift.gioKetThuc})`
          doctorRoom.value = `Phòng ${shift.phongKham || 'chưa phân'}`
        } else {
          doctorSchedule.value = 'Chưa có lịch trực'
          doctorRoom.value = 'Chưa phân phòng'
        }
      }
    } catch (err) {
      console.error('Lỗi tải lịch trực bác sĩ:', err)
    }
  }
}

async function loadPatients() {
  try {
    const userJson = localStorage.getItem('currentUser')
    if (!userJson) return
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''
    
    // 0. Xác định ID bác sĩ từ tài khoản đang đăng nhập
    const now = new Date()
    const todayStr = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    const norm = s => (s || '').trim().toLowerCase()

    let doctorId = null
    try {
      const resBS = await axios.get('/bac-si')
      const doc = resBS.data.find(d =>
        String(d.taiKhoan?.id ?? d.maTaiKhoan) === String(user.id) ||
        norm(d.hoTen) === norm(userName)
      )
      doctorId = doc ? doc.id : null
    } catch (e) { /* ignore */ }

    if (!doctorId) {
      bookings.value = []
      return
    }

    // 1. Tải hàng đợi số thứ tự của bác sĩ trong ngày hôm nay từ API so-thu-tu
    const resHen = await axios.get(`/so-thu-tu/bac-si/${doctorId}`, { params: { ngayKham: todayStr } })
    const mapped = resHen.data.map(stt => {
      const isLane2 = stt.lanKham === 'KHAM_LAI';

      let status = 'Chờ khám';
      if (stt.trangThai === 'DANG_KHAM') {
        status = isLane2 ? 'Đang đọc KQ' : 'Đang khám';
      } else if (stt.trangThai === 'HOAN_THANH') {
        status = 'Đã khám';
      } else if (isLane2) {
        status = 'Làn 2';
      } else {
        status = 'Làn 1';
      }

      return {
        id: stt.lichHenId,
        soThuTuId: stt.id,
        code: 'BV-' + (30000 + stt.lichHenId),
        stt: stt.soThuTu || 0,
        fullName: stt.patientName || 'Bệnh nhân',
        gender: 'Nam',
        phone: '',
        email: '',
        address: '',
        department: 'Nội tổng quát',
        doctor: stt.doctorName,
        date: stt.ngayKham,
        timeSlot: 'Hàng đợi',
        symptoms: 'Đã check-in tại quầy',
        paymentMethod: 'Tại quầy',
        paymentStatus: 'Đã thanh toán',
        status: status,
        room: 'Chờ xếp phòng',
        soThuTuTrangThai: stt.trangThai,
        lanKham: stt.lanKham
      }
    })

    // 2. Tải danh sách đơn thuốc có trạng thái yêu cầu sửa đổi (tách riêng để lỗi không làm chết hàng đợi)
    let editPresList = []
    try {
      const resPres = await axios.get('/don-thuoc/all')
      editPresList = resPres.data
        .filter(p => p.trangThai === 'YEU_CAU_SUA_DON' && p.bacSi?.hoTen === userName)
        .map(p => ({
          id: p.id, // Dùng ID đơn thuốc làm ID hàng chờ tạm
          isPrescriptionEdit: true,
          code: 'DT-' + p.id,
          prescriptionCode: p.id,
          stt: 0,
          fullName: p.benhNhan?.hoTen || 'Bệnh nhân',
          gender: p.benhNhan?.gioiTinh || 'Nam',
          phone: p.benhNhan?.taiKhoan?.soDienThoai || '',
          email: p.benhNhan?.taiKhoan?.email || '',
          address: p.benhNhan?.diaChi || '',
          department: p.bacSi?.tenKhoa || 'Khoa Dược',
          doctor: p.bacSi?.hoTen,
          date: p.ngayTao,
          timeSlot: 'Hàng chờ sửa đơn',
          symptoms: 'Yêu cầu sửa đơn thuốc thực tế tại quầy',
          paymentMethod: 'Tiền mặt',
          paymentStatus: 'Đã thanh toán',
          status: 'Yêu cầu sửa đơn',
          room: 'Nhà thuốc'
        }))
    } catch (e) {
      console.error('Lỗi tải đơn thuốc yêu cầu sửa (không ảnh hưởng hàng đợi):', e)
    }

    bookings.value = [...mapped, ...editPresList]
  } catch (err) {
    console.error('Lỗi tải danh sách bệnh nhân cho bác sĩ:', err)
  }
}

async function loadMedicalHistory() {
  try {
    const userJson = localStorage.getItem('currentUser')
    if (!userJson) return
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''

    const resBS = await axios.get('/bac-si')
    const doc = resBS.data.find(d => d.hoTen === userName || d.taiKhoan?.id === user.id || d.maTaiKhoan === user.id)
    
    let resRecords
    if (doc && doc.id) {
      resRecords = await axios.get(`/benh-an/doctor/${doc.id}`)
    } else {
      resRecords = await axios.get('/benh-an/all')
    }

    const records = resRecords.data || []

    medicalHistory.value = records.map(ba => {
      let dateStr = ''
      if (ba.ngayTao) {
        const d = new Date(ba.ngayTao)
        if (!isNaN(d.getTime())) {
          dateStr = d.toLocaleDateString('vi-VN', { 
            year: 'numeric', 
            month: '2-digit', 
            day: '2-digit', 
            hour: '2-digit', 
            minute: '2-digit' 
          })
        }
      }

      return {
        id: ba.id,
        date: dateStr || 'Vừa xong',
        patient: ba.benhNhan?.hoTen || 'Bệnh nhân',
        patientId: ba.benhNhan?.id,
        doctor: ba.bacSi?.hoTen || userName || 'Bác sĩ điều trị',
        lane: (ba.trieuChung && ba.trieuChung.includes('Làn 2')) ? 'Làn 2' : 'Làn 1',
        diagnose: ba.chanDoan || 'Chưa có chẩn đoán',
        treatment: ba.ketLuan || 'Đã kê đơn thuốc & hướng dẫn điều trị'
      }
    })
  } catch (err) {
    console.error('Lỗi khi tải lịch sử bệnh án cho bác sĩ:', err)
  }
}

function updateBookings(newBookings) {
  bookings.value = newBookings
  loadMedicalHistory()
}

watch(activeMenu, (newVal) => {
  if (newVal === 'history') {
    loadMedicalHistory()
  } else if (newVal === 'schedule') {
    loadDoctorSchedule()
  }
})

</script>

<template>
  <div class="h-full bg-gray-50 flex overflow-hidden">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 shrink-0 h-full overflow-y-auto">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="profileData.avatar" class="w-12 h-12 rounded-full shadow-xs border border-sky-100 overflow-hidden bg-white">
            <img :src="profileData.avatar" alt="Doctor Avatar" class="w-full h-full object-cover" />
          </div>
          <div v-else class="w-12 h-12 rounded-full shadow-xs border border-sky-100 bg-linear-to-br/srgb from-sky-400 to-blue-600 flex items-center justify-center text-white text-xl font-bold">
            {{ currentDoctorName.replace(/^(GS\.TS|PGS\.TS|TS\.BS|ThS\.BS|BS)\s*/, '').charAt(0) || 'U' }}
          </div>
          <div>
            <h4 class="text-sm font-bold text-gray-800">Bác Sĩ Điều Trị</h4>
            <span class="text-xs text-sky-600 font-semibold">{{ currentDoctorName }}</span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'checkup'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'checkup' ? 'bg-sky-50 text-sky-850 shadow-xs' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-person-workspace text-lg"></i>
            Phòng khám bệnh
          </button>
          
          <button 
            @click="activeMenu = 'history'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'history' ? 'bg-sky-50 text-sky-850 shadow-xs' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-clock-history text-lg"></i>
            Lịch sử bệnh án
          </button>

          <button 
            @click="activeMenu = 'schedule'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'schedule' ? 'bg-sky-50 text-sky-850 shadow-xs' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar3 text-lg"></i>
            Lịch trực cá nhân
          </button>

          <button 
            @click="activeMenu = 'performance'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'performance' ? 'bg-sky-50 text-sky-850 shadow-xs' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-bar-chart-line text-lg"></i>
            Hiệu suất công việc
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-sky-50 text-sky-850 shadow-xs' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Hồ sơ cá nhân
          </button>
        </nav>
      </div>


    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 overflow-hidden flex flex-col bg-gray-50">
      <BacSiCheckup 
        v-if="activeMenu === 'checkup'" 
        :bookings="bookings" 
        :medicalHistory="medicalHistory"
        :currentDoctorName="currentDoctorName"
        @update-bookings="updateBookings"
      />
      <BacSiHistory 
        v-else-if="activeMenu === 'history'" 
        :medicalHistory="medicalHistory"
        @reload="loadMedicalHistory"
      />
      <BacSiSchedule 
        v-else-if="activeMenu === 'schedule'" 
        :shifts="doctorShiftsList" 
        :currentDoctorName="currentDoctorName"
        :doctorSchedule="doctorSchedule" 
        :doctorRoom="doctorRoom" 
      />
      <BacSiPerformance 
        v-else-if="activeMenu === 'performance'" 
        :bookings="bookings" 
      />
      <BacSiProfile 
        v-else-if="activeMenu === 'profile'" 
        :profileData="profileData" 
        @save-profile="handleSaveProfile" 
      />
    </main>
  </div>
</template>
