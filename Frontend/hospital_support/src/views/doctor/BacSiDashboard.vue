<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

// Import components
import BacSiCheckup from './BacSiCheckup.vue'
import BacSiHistory from './BacSiHistory.vue'
import BacSiSchedule from './BacSiSchedule.vue'
import BacSiPerformance from './BacSiPerformance.vue'
import BacSiProfile from './BacSiProfile.vue'

  const activeMenu = ref('checkup') // checkup, history, schedule, performance, profile

/* ========== PROFILE STATE ========== */
const profileData = ref({
  name: 'PGS.TS Nguyễn Văn An',
  role: 'Bác sĩ chuyên khoa',
  employeeId: 'BS-2024-001',
  department: 'Khoa Tim mạch',
  phone: '0909 888 777',
  email: 'an.nguyen@hospital.vn',
  address: '121/4a Trung Mỹ Tây, Quận 12, TP.HCM',
  dob: '1975-08-20',
  gender: 'Nam',
  startDate: '2005-01-15',
  qualification: 'Phó Giáo sư, Tiến sĩ Y khoa — Đại học Y Hà Nội',
  bio: 'Nguyên Phó Giám đốc Bệnh viện Tim TP.HCM. Chuyên sâu về can thiệp tim mạch, điều trị suy tim và tăng huyết áp. Hơn 20 năm kinh nghiệm lâm sàng.',
  avatar: ''
})

const bookings = ref([])
const mockMedicalHistory = ref([
  { date: '15/06/2026', patient: 'Võ Văn Đức', doctor: 'PGS.TS Nguyễn Văn An', diagnose: 'Tăng huyết áp vô căn độ 1, rối loạn lipid máu', treatment: 'Concor 2.5mg sáng, Atorvastatin 20mg tối', lane: 'Làn 2' },
  { date: '14/06/2026', patient: 'Nguyễn Thị Hồng', doctor: 'PGS.TS Nguyễn Văn An', diagnose: 'Rối loạn dạ dày tá tràng dạng trào ngược (GERD)', treatment: 'Nexium mups 20mg sáng, Phosphalugel khi đau', lane: 'Làn 1' },
  { date: '13/06/2026', patient: 'Trần Minh Đạt', doctor: 'PGS.TS Nguyễn Văn An', diagnose: 'Viêm phế quản cấp, suy nhược cơ thể', treatment: 'Amoxicillin 500mg sáng tối, Pharmaton trưa', lane: 'Làn 1' }
])

const doctorSchedule = ref('Thứ 2 - Thứ 6 Ca sáng (08:00 - 12:00)')
const doctorRoom = ref('Phòng 101 (Tim mạch)')
const currentDoctorName = ref('PGS.TS Nguyễn Văn An')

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

function loadProfile() {
  const saved = localStorage.getItem('doctorProfile')
  if (saved) profileData.value = { ...profileData.value, ...JSON.parse(saved) }
  const user = localStorage.getItem('currentUser')
  if (user) {
    const u = JSON.parse(user)
    if (u.name) profileData.value.name = u.name
    if (u.email) profileData.value.email = u.email
    if (u.phone) profileData.value.phone = u.phone
  }
  const staffData = localStorage.getItem('hospitalStaff')
  if (staffData) {
    const staffList = JSON.parse(staffData)
    const found = staffList.find(s => s.name.includes(profileData.value.name) || profileData.value.name.includes(s.name))
    if (found) {
      if (found.bio) profileData.value.bio = found.bio
      if (found.specialty) profileData.value.department = 'Khoa ' + found.specialty
    }
  }
}

function handleSaveProfile(updatedProfile) {
  profileData.value = updatedProfile
  localStorage.setItem('doctorProfile', JSON.stringify(updatedProfile))
  
  // Also sync with hospitalStaff list if it exists
  const staffData = localStorage.getItem('hospitalStaff')
  if (staffData) {
    let staffList = JSON.parse(staffData)
    const idx = staffList.findIndex(s => s.name.includes(updatedProfile.name) || updatedProfile.name.includes(s.name))
    if (idx !== -1) {
      staffList[idx].bio = updatedProfile.bio
      localStorage.setItem('hospitalStaff', JSON.stringify(staffList))
    }
  }
  
  alert('✅ Đã lưu thông tin cá nhân thành công!')
}

  function loadDoctorSchedule() {
    const userJson = localStorage.getItem('currentUser')
    if (userJson) {
      const user = JSON.parse(userJson)
      currentDoctorName.value = user.fullName
      const staffData = localStorage.getItem('hospitalStaff')
      if (staffData) {
        const staffList = JSON.parse(staffData)
        const found = staffList.find(
    s => s.name?.includes(user.fullName) ||
        user.fullName?.includes(s.name)
  )
        if (found) {
          doctorSchedule.value = found.schedule || doctorSchedule.value
          doctorRoom.value = found.room || doctorRoom.value
        }
      }
    }
  }


  async function loadPatients() {
    const doctorId = currentDoctorId.value
    if (!doctorId) {
      const saved = localStorage.getItem('patientBookings')
      if (saved) {
        const all = JSON.parse(saved)
        const dept = doctorDepartment.value
        const doctorName = currentDoctorName.value.toLowerCase().trim()
        const filtered = all.filter(p =>
          ['Chờ khám','Làn 1','Làn 2','Đang khám','Đang đọc KQ','Yêu cầu sửa đơn'].includes(p.status) &&
          (p.department === dept || p.doctor?.toLowerCase().trim() === doctorName)
        )
        bookings.value = filtered
        selectedPatient.value = filtered.find(p => p.status === 'Đang khám' || p.status === 'Đang đọc KQ') || null
      }
      return
    }
    try {
      const [benhAns, queueData] = await Promise.all([
        axios.get(`${API_BASE}/benh-an/bac-si/${doctorId}`).then(r => r.data || []),
        axios.get(`${API_BASE}/so-thu-tu/bac-si/${doctorId}`, { params: { ngayKham: todayStr } }).then(r => r.data || [])
      ])
      const queueMap = {}
      queueData.forEach(q => { queueMap[q.lichHenId] = q })
      const mapped = benhAns.map(ba => {
        const q = queueMap[ba.lichHenId]
        return mapBenhAnToBooking(ba, q)
      })
      if (mapped.length > 0) {
        bookings.value = mapped
      }
      const active = mapped.find(p => p.status === 'Đang khám' || p.status === 'Đang đọc KQ')
      if (active) {
        selectedPatient.value = active
      }
    } catch (e) {
      console.warn('API loadPatients failed', e)
      const saved = localStorage.getItem('patientBookings')
      if (saved) {
        const all = JSON.parse(saved)
        const doctorName = currentDoctorName.value.toLowerCase().trim()
        bookings.value = all.filter(p =>
          ['Chờ khám','Làn 1','Làn 2','Đang khám','Đang đọc KQ','Yêu cầu sửa đơn'].includes(p.status) &&
          p.doctor?.toLowerCase().trim() === doctorName
        )
      }
    }
  }

  function mapBenhAnToBooking(ba, q) {
    let status = 'Chờ khám'
    switch (ba.trangThai) {
      case 'CHO_KHAM': status = 'Chờ khám'; break
      case 'DANG_KHAM': status = 'Đang khám'; break
      case 'CHO_XET_NGHIEM': status = 'Đi xét nghiệm'; break
      case 'CHO_KE_DON': status = 'Làn 2'; break
      case 'HOAN_THANH': status = 'Đã khám'; break
      default: status = 'Chờ khám'
    }
    return {
      id: ba.id,
      benhAnId: ba.id,
      soThuTuId: q?.id || null,
      lichHenId: ba.lichHenId,
      code: 'BA-' + String(ba.id).padStart(5, '0'),
      stt: q?.soThuTu || 0,
      fullName: ba.patientName || 'Chưa có tên',
      gender: '',
      phone: '',
      email: '',
      address: '',
      department: '',
      doctor: ba.doctorName || currentDoctorName.value,
      date: todayStr,
      timeSlot: '',
      symptoms: ba.trieuChung || '',
      bookingType: 'Khám mới',
      paymentMethod: '',
      paymentStatus: 'Đã thanh toán',
      status: status,
      room: ''
    }
  }

  // function loadPatients() {
    
  //   const data = localStorage.getItem('patientBookings')

  //   if (data) {
  //     const allPatients = JSON.parse(data)

  //     console.log('Tất cả bệnh nhân:', allPatients)

  //     bookings.value = allPatients.filter(
  //       p =>
  //         p.status === 'Chờ khám' ||
  //         p.status === 'Làn 1' ||
  //         p.status === 'Làn 2' ||
  //         p.status === 'Đang khám' ||
  //         p.status === 'Đang đọc KQ' ||
  //         p.status === 'Yêu cầu sửa đơn'
  //     )

  //     console.log('Sau khi lọc:', bookings.value)
  //   }
  // }



  // function loadPatients() {
  //   const data = localStorage.getItem('patientBookings')
  //   // const data = localStorage.getItem('patientData') // Use patientData for testing

  //   console.log('DATA:', data)

  //   if (data) {
  //     bookings.value = JSON.parse(data)
  //     console.log('BOOKINGS:', bookings.value)
  //   }
  // }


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
  localStorage.setItem('patientBookings', JSON.stringify(newBookings))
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
          <img 
            src="https://i.ibb.co/4gXZ9qs4/z7939748517288-6fea6e7a88629fd0c0ef6ce9326fd25f.png" 
            alt="Logo" 
            class="w-10 h-10 object-contain rounded-lg bg-gray-50 p-0.5 shadow-sm"
          />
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

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Doctor Portal v2.0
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
