<script setup>
import { ref, onMounted } from 'vue'

// Import components
import DuocSiPrescriptions from './DuocSiPrescriptions.vue'
import DuocSiQueue from './DuocSiQueue.vue'
import DuocSiSchedule from './DuocSiSchedule.vue'
import DuocSiProfile from './DuocSiProfile.vue'
import DuocSiReports from './DuocSiReports.vue'

const activeMenu = ref('prescriptions') // prescriptions, queue, schedule, profile, reports
const prescriptions = ref([])
const stock = ref([])
const currentCallingPatient = ref(null)
const queueList = ref([])

const currentUser = ref({
  fullName: 'Dược sĩ Trần Thanh Thủy',
  gender: 'Nữ',
  phone: '0908887777',
  email: 'pharmacy.thuy@hospital.com',
  role: 'pharmacist',
  staffId: 'NV-DS-041',
  specialty: 'Dược sĩ Đại học - Chuyên khoa Dược lâm sàng',
  department: 'Khoa Dược - Quầy cấp phát số 2',
  joinDate: '12/04/2021',
  avatar: 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&q=80&w=200'
})

const summaryStats = ref({
  totalDispensed: 0,
  pendingDispense: 0,
  todayRevenue: 0,
  replacedRequests: 0,
  alertStockCount: 0
})

const alternativeSuggestions = {
  'Panadol Extra 500mg': ['Pharmaton Essential', 'Amoxicillin 500mg'],
  'Nexium mups 20mg': ['Phosphalugel (Thuốc chữ P)'],
  'Concor 2.5mg (Bisoprolol fumarate)': ['Pharmaton Essential'],
  'Amoxicillin 500mg': ['Nexium mups 20mg'],
  'Phosphalugel (Thuốc chữ P)': ['Nexium mups 20mg']
}

const weeklySchedule = ref([
  { day: 'Thứ Hai', date: 'Hôm nay', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Đang hoạt động' },
  { day: 'Thứ Ba', date: 'Ngày mai', shift: 'Ca Chiều', time: '13:00 - 17:00', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Sắp diễn ra' },
  { day: 'Thứ Tư', date: 'Kia', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Kho trung tâm', role: 'Kiểm kê và nhập hàng', status: 'Sắp diễn ra' },
  { day: 'Thứ Năm', date: 'Tuần này', shift: 'Nghỉ', time: '-', location: '-', role: '-', status: 'Nghỉ trực' },
  { day: 'Thứ Sáu', date: 'Tuần này', shift: 'Ca Tối', time: '17:00 - 21:00', location: 'Quầy tự nguyện số 4', role: 'Bán thuốc kê đơn dịch vụ', status: 'Sắp diễn ra' },
  { day: 'Thứ Bảy', date: 'Tuần này', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Sắp diễn ra' },
  { day: 'Chủ Nhật', date: 'Tuần này', shift: 'Nghỉ', time: '-', location: '-', role: '-', status: 'Nghỉ trực' }
])

onMounted(() => {
  loadUser()
  loadStock()
  loadPrescriptions()
  syncQueueList()
})

function loadUser() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const data = JSON.parse(userJson)
    currentUser.value = {
      ...currentUser.value,
      ...data
    }
  }
}

function loadStock() {
  const mockStock = [
    { name: 'Panadol Extra 500mg', qty: 120, heldQty: 0, unit: 'Viên', expiryDate: '2027-06-30', minStock: 20, price: 2000 },
    { name: 'Concor 2.5mg (Bisoprolol fumarate)', qty: 85, heldQty: 0, unit: 'Viên', expiryDate: '2026-09-15', minStock: 25, price: 8000 },
    { name: 'Nexium mups 20mg', qty: 15, heldQty: 0, unit: 'Viên', expiryDate: '2027-11-20', minStock: 30, price: 15000 },
    { name: 'Phosphalugel (Thuốc chữ P)', qty: 60, heldQty: 0, unit: 'Gói', expiryDate: '2026-08-01', minStock: 15, price: 6000 },
    { name: 'Pharmaton Essential', qty: 45, heldQty: 0, unit: 'Viên', expiryDate: '2027-04-10', minStock: 20, price: 5000 },
    { name: 'Amoxicillin 500mg', qty: 9, heldQty: 0, unit: 'Viên', expiryDate: '2027-09-30', minStock: 25, price: 3000 },
    { name: 'Siro ho Prospan (Chai)', qty: 30, heldQty: 0, unit: 'Chai', expiryDate: '2027-10-15', minStock: 5, price: 75000 }
  ]
  const data = localStorage.getItem('warehouseStock')
  if (data) {
    const parsed = JSON.parse(data)
    stock.value = parsed.map(item => {
      const match = mockStock.find(m => m.name.toLowerCase() === item.name.toLowerCase())
      return {
        heldQty: 0,
        price: 5000,
        ...match,
        ...item
      }
    })
    if (!stock.value.some(s => s.name.toLowerCase().includes('siro ho'))) {
      const siro = mockStock.find(m => m.name.includes('Siro ho'))
      if (siro) {
        stock.value.push(siro)
        localStorage.setItem('warehouseStock', JSON.stringify(stock.value))
      }
    }
  } else {
    stock.value = mockStock
    localStorage.setItem('warehouseStock', JSON.stringify(mockStock))
  }
}

function loadPrescriptions() {
  const data = localStorage.getItem('patientPrescriptions')
  let list = []
  if (data) {
    list = JSON.parse(data)
  } else {
    list = [
      {
        id: 201,
        code: 'DT-88271',
        date: new Date().toLocaleDateString('vi-VN'),
        doctor: 'PGS.TS Nguyễn Văn An',
        diagnose: 'Suy nhược cơ thể, Rối loạn nhịp tim nhẹ',
        status: 'Chờ gọi tên',
        patientName: 'Lê Hoàng Long',
        patientAge: 45,
        patientGender: 'Nam',
        medicines: [
          { name: 'Panadol Extra 500mg', qty: 10, unit: 'Viên', use: 'Uống sáng 1 viên, chiều 1 viên sau ăn' },
          { name: 'Concor 2.5mg (Bisoprolol fumarate)', qty: 30, unit: 'Viên', use: 'Uống sáng 1 viên trước ăn' }
        ],
        extraMedicines: [],
        replacementRequests: []
      },
      {
        id: 202,
        code: 'DT-44281',
        date: new Date().toLocaleDateString('vi-VN'),
        doctor: 'TS.BS Trần Thị Mai',
        diagnose: 'Đau dạ dày cấp tính, viêm loét hang vị',
        status: 'Chờ gọi tên',
        patientName: 'Nguyễn Thị Hoa',
        patientAge: 32,
        patientGender: 'Nữ',
        medicines: [
          { name: 'Nexium mups 20mg', qty: 25, unit: 'Viên', use: 'Uống sáng 1 viên trước ăn 30 phút' },
          { name: 'Phosphalugel (Thuốc chữ P)', qty: 15, unit: 'Gói', use: 'Uống 1 gói khi đau hoặc sau ăn 2 tiếng' }
        ],
        extraMedicines: [],
        replacementRequests: []
      },
      {
        id: 203,
        code: 'DT-11029',
        date: new Date().toLocaleDateString('vi-VN'),
        doctor: 'BSCKII. Lê Văn Dũng',
        diagnose: 'Viêm họng cấp tính, sốt siêu vi',
        status: 'Chờ gọi tên',
        patientName: 'Trần Văn Tú',
        patientAge: 28,
        patientGender: 'Nam',
        medicines: [
          { name: 'Amoxicillin 500mg', qty: 15, unit: 'Viên', use: 'Uống sáng 1 viên, tối 1 viên sau ăn' }
        ],
        extraMedicines: [],
        replacementRequests: []
      }
    ]
    localStorage.setItem('patientPrescriptions', JSON.stringify(list))
  }

  prescriptions.value = list.map(p => ({
    extraMedicines: [],
    replacementRequests: [],
    patientAge: p.patientAge || 35,
    patientGender: p.patientGender || 'Chưa rõ',
    patientName: p.patientName || 'Bệnh nhân ẩn danh',
    ...p
  }))
  calculateStats()
}

function calculateStats() {
  const list = prescriptions.value
  summaryStats.value.totalDispensed = list.filter(p => p.status === 'Đã nhận thuốc').length
  summaryStats.value.pendingDispense = list.filter(p => p.status === 'Chờ gọi tên' || p.status === 'Chờ lấy thuốc' || p.status === 'Đang soạn thuốc').length
  summaryStats.value.alertStockCount = stock.value.filter(item => item.qty <= item.minStock).length

  let revenue = 0
  let replacementCount = 0
  list.forEach(p => {
    if (p.status === 'Đã nhận thuốc') {
      if (p.extraMedicines) {
        p.extraMedicines.forEach(em => {
          revenue += em.qty * em.price
        })
      }
    }
    if (p.replacementRequests) {
      replacementCount += p.replacementRequests.length
    }
  })
  summaryStats.value.todayRevenue = revenue
  summaryStats.value.replacedRequests = replacementCount
}

function updatePrescriptions(newPres) {
  prescriptions.value = newPres
  localStorage.setItem('patientPrescriptions', JSON.stringify(newPres))
  calculateStats()
  syncQueueList()
}

function updateStock(newStock) {
  stock.value = newStock
  localStorage.setItem('warehouseStock', JSON.stringify(newStock))
  calculateStats()
}

function updateCallingPatient(patient) {
  currentCallingPatient.value = patient
}

function handleSaveProfile(updatedProfile) {
  currentUser.value = updatedProfile
  localStorage.setItem('currentUser', JSON.stringify(updatedProfile))
  
  // Update staff in hospitalStaff if exists
  const staffData = localStorage.getItem('hospitalStaff')
  if (staffData) {
    let staffList = JSON.parse(staffData)
    const idx = staffList.findIndex(s => s.name.includes(updatedProfile.fullName) || updatedProfile.fullName.includes(s.name))
    if (idx !== -1) {
      staffList[idx].phone = updatedProfile.phone
      localStorage.setItem('hospitalStaff', JSON.stringify(staffList))
    }
  }
  
  alert('✅ Đã lưu thông tin cá nhân thành công!')
}

function syncQueueList() {
  queueList.value = prescriptions.value
    .filter(p => p.status === 'Chờ gọi tên' || p.status === 'Đang soạn thuốc')
    .map((p, idx) => ({
      code: p.code,
      name: p.patientName,
      status: p.status,
      stt: 100 + idx
    }))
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
            <h4 class="text-sm font-bold text-gray-800">Dược Sĩ Cấp Phát</h4>
            <span class="text-xs text-blue-600 font-semibold">{{ currentUser.fullName }}</span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'prescriptions'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'prescriptions' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-receipt-cutoff text-lg"></i>
            Xử lý đơn thuốc
          </button>
          
          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'queue' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-megaphone text-lg"></i>
            Màn hình gọi tên
          </button>

          <button 
            @click="activeMenu = 'schedule'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'schedule' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar3 text-lg"></i>
            Lịch trực tuần này
          </button>

          <button 
            @click="activeMenu = 'reports'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'reports' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-graph-up-arrow text-lg"></i>
            Báo cáo hiệu suất
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-blue-50 text-blue-855 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Pharmacist Portal v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 overflow-hidden flex flex-col bg-gray-50">
      <DuocSiPrescriptions 
        v-if="activeMenu === 'prescriptions'"
        :prescriptions="prescriptions"
        :stock="stock"
        :currentUser="currentUser"
        :alternativeSuggestions="alternativeSuggestions"
        :summaryStats="summaryStats"
        @update-prescriptions="updatePrescriptions"
        @update-stock="updateStock"
        @update-calling-patient="updateCallingPatient"
      />
      <DuocSiQueue 
        v-else-if="activeMenu === 'queue'"
        :currentCallingPatient="currentCallingPatient"
        :queueList="queueList"
      />
      <DuocSiSchedule 
        v-else-if="activeMenu === 'schedule'"
        :weeklySchedule="weeklySchedule"
      />
      <DuocSiReports 
        v-else-if="activeMenu === 'reports'"
        :summaryStats="summaryStats"
      />
      <DuocSiProfile 
        v-else-if="activeMenu === 'profile'"
        :currentUser="currentUser"
        @save-profile="handleSaveProfile"
      />
    </main>
  </div>
</template>
