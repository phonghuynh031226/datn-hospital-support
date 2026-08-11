<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'

// Import components
import BacSiCheckup from './BacSiCheckup.vue'
import BacSiHistory from './BacSiHistory.vue'
import BacSiSchedule from './BacSiSchedule.vue'
import BacSiPerformance from './BacSiPerformance.vue'
import BacSiProfile from './BacSiProfile.vue'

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
const mockMedicalHistory = ref([])

const doctorSchedule = ref('Đang tải...')
const doctorRoom = ref('Đang tải...')
const currentDoctorName = ref('')

let pollTimer = null

onMounted(() => {
  loadPatients()
  loadDoctorSchedule()
  loadProfile()
  loadMedicalHistory()
  pollTimer = setInterval(() => { loadPatients() }, 2000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})

async function loadProfile() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''

    try {
      const resBS = await axios.get('https://datn-hospital-support-production.up.railway.app/api/bac-si')
      const doc = resBS.data.find(d => d.hoTen === userName || d.maTaiKhoan === user.id)
      
      if (doc) {
        profileData.value.name = doc.hoTen || currentDoctorName.value
        profileData.value.role = doc.chucVu || doc.vaiTro || 'Bác sĩ chuyên khoa'
        profileData.value.employeeId = doc.id ? `Mã nhân viên ${doc.id}` : ''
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
          const resBio = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/bio-bac-si/tai-khoan/${user.id}`)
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
      await axios.put(`https://datn-hospital-support-production.up.railway.app/api/bio-bac-si/tai-khoan/${user.id}`, {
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

async function loadDoctorSchedule() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const user = JSON.parse(userJson)
    const userName = user.hoTen || user.fullName || user.name || ''
    currentDoctorName.value = userName || currentDoctorName.value
    
    try {
      const resBS = await axios.get('https://datn-hospital-support-production.up.railway.app/api/bac-si')
      const doc = resBS.data.find(d => d.hoTen === userName || d.taiKhoan?.id === user.id)
      
      if (doc) {
        const docId = doc.id
        const resCa = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/ca-lam-viec/doctor/${docId}`)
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
      } else {
        const staffData = localStorage.getItem('hospitalStaff')
        if (staffData) {
          const staffList = JSON.parse(staffData)
          const found = staffList.find(s => s.name.includes(userName) || userName.includes(s.name))
          if (found) {
            doctorSchedule.value = found.schedule || doctorSchedule.value
            doctorRoom.value = found.room || doctorRoom.value
          }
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
    
    // 1. Tải danh sách lịch hẹn đặt trước từ API
    const resHen = await axios.get('https://datn-hospital-support-production.up.railway.app/api/dieu-duong/lich-hen')
    const mapped = resHen.data
      .filter(lh => lh.doctorName === userName)
      .map(lh => {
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
          if (lh.lanKham === 'KHAM_LAI') {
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

    // 2. Tải danh sách đơn thuốc có trạng thái yêu cầu sửa đổi
    const resPres = await axios.get('https://datn-hospital-support-production.up.railway.app/api/don-thuoc/all')
    const editPresList = resPres.data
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

    bookings.value = [...mapped, ...editPresList]
  } catch (err) {
    console.error('Lỗi tải danh sách bệnh nhân cho bác sĩ:', err)
  }
}

function loadMedicalHistory() {
  const saved = localStorage.getItem('hospitalMedicalHistory')
  if (saved) {
    mockMedicalHistory.value = JSON.parse(saved)
  } else {
    localStorage.setItem('hospitalMedicalHistory', JSON.stringify(mockMedicalHistory.value))
  }
}

function updateBookings(newBookings) {
  bookings.value = newBookings
}

function updateHistory(newHistory) {
  mockMedicalHistory.value = newHistory
  localStorage.setItem('hospitalMedicalHistory', JSON.stringify(newHistory))
}
</script>

<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="profileData.avatar" class="w-12 h-12 rounded-full shadow-sm border border-sky-100 overflow-hidden bg-white">
            <img :src="profileData.avatar" alt="Doctor Avatar" class="w-full h-full object-cover" />
          </div>
          <div v-else class="w-12 h-12 rounded-full shadow-sm border border-sky-100 bg-gradient-to-br from-sky-400 to-blue-600 flex items-center justify-center text-white text-xl font-bold">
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
            :class="activeMenu === 'checkup' ? 'bg-sky-50 text-sky-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-person-workspace text-lg"></i>
            Phòng khám bệnh
          </button>
          
          <button 
            @click="activeMenu = 'history'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'history' ? 'bg-sky-50 text-sky-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-clock-history text-lg"></i>
            Lịch sử bệnh án
          </button>

          <button 
            @click="activeMenu = 'schedule'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'schedule' ? 'bg-sky-50 text-sky-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar3 text-lg"></i>
            Lịch trực cá nhân
          </button>

          <button 
            @click="activeMenu = 'performance'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'performance' ? 'bg-sky-50 text-sky-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
          >
            <i class="bi bi-bar-chart-line text-lg"></i>
            Hiệu suất công việc
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-sky-50 text-sky-850 shadow-sm' : 'text-gray-500 hover:text-gray-850 hover:bg-gray-50'"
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
        :mockMedicalHistory="mockMedicalHistory"
        :currentDoctorName="currentDoctorName"
        @update-bookings="updateBookings"
        @update-history="updateHistory"
      />
      <BacSiHistory 
        v-else-if="activeMenu === 'history'" 
        :mockMedicalHistory="mockMedicalHistory" 
      />
      <BacSiSchedule 
        v-else-if="activeMenu === 'schedule'" 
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
