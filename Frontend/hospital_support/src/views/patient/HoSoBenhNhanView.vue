<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'

const route = useRoute()
const router = useRouter()

const isLoggedIn = ref(false)
const currentUser = ref(null)

// Active Tab: 'profile', 'bookings', 'history'
const activeTab = ref(route.query.tab || 'profile')

// Notification Banner State (Floating Toast)
const alertState = ref({
  show: false,
  type: 'error',
  message: ''
})

let alertTimer = null
function showAlert(message, type = 'error') {
  alertState.value = { show: true, type, message }
  if (alertTimer) clearTimeout(alertTimer)
  alertTimer = setTimeout(() => {
    hideAlert()
  }, 4000)
}

function hideAlert() {
  alertState.value.show = false
}

// Cancel Booking Custom Modal State
const showCancelModal = ref(false)
const cancelTargetId = ref(null)

function openCancelModal(id) {
  cancelTargetId.value = id
  showCancelModal.value = true
}

watch(() => route.query.tab, (newTab) => {
  if (newTab && ['profile', 'bookings', 'history', 'prescriptions'].includes(newTab)) {
    activeTab.value = newTab === 'prescriptions' ? 'history' : newTab
    hideAlert()
  }
})

function switchTab(tab) {
  activeTab.value = tab
  hideAlert()
  router.replace({ query: { ...route.query, tab } })
}

/* ==========================================
   TAB 1: HỒ SƠ & BẢO MẬT
========================================== */
const profileForm = ref({
  fullName: '',
  gender: 'Nam',
  phone: '',
  email: '',
  address: '',
  ngaySinh: ''
})

const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const showOldPassword = ref(false)
const showNewPassword = ref(false)
const showConfirmPassword = ref(false)

async function handleUpdateProfile() {
  hideAlert()
  if (!profileForm.value.fullName || !profileForm.value.phone) {
    showAlert('Họ tên và Số điện thoại là bắt buộc!', 'error')
    return
  }
  
  try {
    const res = await axios.put(`https://datn-hospital-support-production.up.railway.app/api/auth/update-profile/${currentUser.value.id}`, {
      fullName: profileForm.value.fullName,
      gender: profileForm.value.gender,
      phone: profileForm.value.phone,
      email: profileForm.value.email || null,
      address: profileForm.value.address || null,
      ngaySinh: profileForm.value.ngaySinh || null,
      password: 'dummy'
    })
    
    const user = res.data
    const roleMap = {
      'BENH_NHAN': 'patient',
      'DIEU_DUONG': 'nurse',
      'BAC_SI': 'doctor',
      'DUOC_SI': 'pharmacist',
      'THU_KHO': 'warehouse',
      'GIAM_DOC': 'director'
    }
    const updatedUser = {
      id: user.id,
      fullName: user.fullName,
      gender: user.gender,
      phone: user.phone,
      email: user.email,
      address: user.address,
      ngaySinh: user.ngaySinh,
      role: roleMap[user.role] || 'patient'
    }
    
    currentUser.value = updatedUser
    localStorage.setItem('currentUser', JSON.stringify(updatedUser))
    showAlert('Cập nhật thông tin cá nhân thành công!', 'success')
  } catch (err) {
    showAlert(err.response?.data?.message || 'Cập nhật thông tin cá nhân thất bại!', 'error')
  }
}

async function handleChangePassword() {
  hideAlert()
  const p = passwordForm.value
  if (!p.oldPassword || !p.newPassword || !p.confirmPassword) {
    showAlert('Vui lòng điền đầy đủ thông tin đổi mật khẩu!', 'error')
    return
  }
  
  if (p.newPassword !== p.confirmPassword) {
    showAlert('Mật khẩu xác nhận không khớp!', 'error')
    return
  }
  
  try {
    await axios.post(`https://datn-hospital-support-production.up.railway.app/api/auth/change-password/${currentUser.value.id}`, {
      oldPassword: p.oldPassword,
      newPassword: p.newPassword
    })
    
    showAlert('Đổi mật khẩu thành công!', 'success')
    passwordForm.value = {
      oldPassword: '',
      newPassword: '',
      confirmPassword: ''
    }
  } catch (err) {
    showAlert(err.response?.data?.message || 'Đổi mật khẩu thất bại!', 'error')
  }
}

/* ==========================================
   TAB 2: LỊCH ĐĂNG KÝ KHÁM
========================================== */
const bookingHistory = ref([])

async function loadBookings() {
  if (!currentUser.value?.id) return
  try {
    const res = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/lich-hen/patient/${currentUser.value.id}`)
    bookingHistory.value = res.data.map(b => ({
      id: b.id,
      code: 'LH-' + b.id,
      stt: b.soThuTu ? b.soThuTu : null,
      phongKham: b.phongKham || (b.departmentName ? 'Phòng khám ' + b.departmentName : 'Phòng khám tổng quát'),
      doctor: b.doctorName,
      date: b.ngayHen ? new Date(b.ngayHen).toLocaleDateString('vi-VN') : '',
      timeSlot: b.khungGio || 'Cả ngày',
      status: b.trangThai,
      paymentMethod: b.phuongThucThanhToan
    }))
  } catch (err) {
    console.error('Không tải được danh sách lịch hẹn', err)
  }
}

async function confirmCancelBooking() {
  if (!cancelTargetId.value) return
  const id = cancelTargetId.value
  showCancelModal.value = false
  cancelTargetId.value = null
  
  try {
    await axios.put(`https://datn-hospital-support-production.up.railway.app/api/lich-hen/${id}/cancel`)
    showAlert('Đã hủy lịch hẹn khám thành công.', 'success')
    await loadBookings()
  } catch (err) {
    showAlert(err.response?.data?.message || 'Hủy lịch hẹn khám thất bại!', 'error')
  }
}

/* ==========================================
   TAB 3: LỊCH SỬ KHÁM & ĐƠN THUỐC
========================================== */
const medicalVisits = ref([])
const selectedPrescriptionModal = ref(null)

async function loadMedicalHistoryAndPrescriptions() {
  if (!currentUser.value?.id) return
  try {
    const examRes = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/benh-an/patient/${currentUser.value.id}`)
    const exams = examRes.data || []

    let prescriptionsList = []
    try {
      const presRes = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/don-thuoc/patient/${currentUser.value.id}`)
      prescriptionsList = presRes.data || []
    } catch (e) {
      console.warn('Không tải được danh sách đơn thuốc', e)
    }

    const presMap = {}
    prescriptionsList.forEach(dt => {
      if (dt.benhAnId) presMap[dt.benhAnId] = dt
    })

    medicalVisits.value = exams.map(item => {
      const dt = presMap[item.id] || null
      return {
        id: item.id,
        code: 'BA-' + String(item.id).padStart(4, '0'),
        date: item.ngayTao ? new Date(item.ngayTao).toLocaleDateString('vi-VN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '',
        department: 'Phòng khám chuyên khoa',
        doctor: item.bacSi ? item.bacSi.hoTen : 'Bác sĩ điều trị',
        disease: item.chanDoan || 'Chưa chẩn đoán xong',
        diagnosis: item.trieuChung || 'Không có ghi nhận triệu chứng',
        prescription: dt ? {
          id: dt.id,
          code: 'DT-' + String(dt.id).padStart(4, '0'),
          status: dt.trangThai === 'DA_PHAT_THUOC' ? 'Đã nhận thuốc' : 'Chờ nhận thuốc',
          statusCode: dt.trangThai,
          totalPrice: dt.tongTien || 0,
          medicines: (dt.details || []).map(m => ({
            name: m.tenThuoc,
            qty: m.soLuongThucPhat || m.soLuong || 1,
            unit: m.donViTinh || 'Viên',
            use: m.huongDanSuDung || 'Uống theo chỉ dẫn bác sĩ'
          }))
        } : null
      }
    })
  } catch (err) {
    console.error('Không tải được lịch sử khám bệnh', err)
  }
}

function downloadPrescriptionPdfById(prescriptionId) {
  if (!prescriptionId) return
  window.open(`https://datn-hospital-support-production.up.railway.app/api/don-thuoc/${prescriptionId}/pdf`, '_blank')
}

/* ==========================================
   INITIALIZATION
========================================== */
onMounted(async () => {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    isLoggedIn.value = true
    
    profileForm.value.fullName = currentUser.value.fullName || ''
    profileForm.value.gender = currentUser.value.gender || 'Nam'
    profileForm.value.phone = currentUser.value.phone || ''
    profileForm.value.email = currentUser.value.email || ''
    profileForm.value.address = currentUser.value.address || ''
    profileForm.value.ngaySinh = currentUser.value.ngaySinh || ''

    await Promise.all([
      loadBookings(),
      loadMedicalHistoryAndPrescriptions()
    ])
  }
})
</script>

<template>
  <div class="bg-slate-50/70 min-h-[calc(100vh-140px)] pb-16">
    
    <!-- FLOATING TOAST NOTIFICATION OVERLAY (TOP RIGHT) -->
    <div 
      v-if="alertState.show" 
      class="fixed top-6 right-6 z-50 max-w-md w-auto px-5 py-3.5 rounded-2xl border shadow-2xl flex items-center justify-between gap-3 text-sm font-bold bg-white/95 backdrop-blur-md animate-fade-in transition-all duration-300"
      :class="[
        alertState.type === 'error' ? 'border-red-200 text-red-900 shadow-red-500/10' :
        alertState.type === 'success' ? 'border-emerald-200 text-emerald-900 shadow-emerald-500/10' :
        alertState.type === 'warning' ? 'border-amber-200 text-amber-900 shadow-amber-500/10' :
        'border-blue-200 text-blue-900 shadow-blue-500/10'
      ]"
    >
      <div class="flex items-center gap-3">
        <div 
          class="w-8 h-8 rounded-xl flex items-center justify-center text-base flex-shrink-0"
          :class="[
            alertState.type === 'error' ? 'bg-red-100 text-red-600' :
            alertState.type === 'success' ? 'bg-emerald-100 text-emerald-600' :
            alertState.type === 'warning' ? 'bg-amber-100 text-amber-600' :
            'bg-blue-100 text-blue-600'
          ]"
        >
          <i 
            class="bi" 
            :class="[
              alertState.type === 'error' ? 'bi-x-circle-fill' :
              alertState.type === 'success' ? 'bi-check-circle-fill' :
              alertState.type === 'warning' ? 'bi-exclamation-triangle-fill' :
              'bi-info-circle-fill'
            ]"
          ></i>
        </div>
        <p class="text-xs md:text-sm font-bold leading-tight">{{ alertState.message }}</p>
      </div>
      <button type="button" @click="hideAlert" class="text-slate-400 hover:text-slate-600 p-1 flex-shrink-0 ml-2">
        <i class="bi bi-x-lg text-xs"></i>
      </button>
    </div>
    
    <!-- ==================== BANNER HEADER ==================== -->
    <div class="relative bg-gradient-to-r from-primary-900 via-primary-800 to-primary-700 text-white py-10 md:py-12 overflow-hidden shadow-md">
      <div class="absolute -right-10 -bottom-10 w-72 h-72 bg-white/5 rounded-full blur-2xl pointer-events-none"></div>
      <div class="max-w-7xl mx-auto px-4 sm:px-6 relative z-10">
        <div class="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div class="flex items-center gap-4">
            <div class="w-16 h-16 rounded-2xl bg-white/10 backdrop-blur-md border border-white/20 text-white flex items-center justify-center font-bold text-2xl shadow-inner">
              {{ currentUser?.fullName ? currentUser.fullName.charAt(0).toUpperCase() : 'P' }}
            </div>
            <div>
              <div class="inline-flex items-center gap-1.5 px-3 py-0.5 rounded-full bg-white/10 text-primary-100 text-xs font-semibold backdrop-blur-md mb-1 border border-white/15">
                <i class="bi bi-shield-check text-emerald-300"></i> Cổng Bệnh Nhân Điện Tử
              </div>
              <h1 class="text-2xl md:text-3xl font-extrabold text-white">
                {{ currentUser?.fullName || 'Hồ sơ bệnh nhân' }}
              </h1>
              <p class="text-xs md:text-sm text-primary-100/80">
                SĐT: {{ currentUser?.phone || 'Chưa cập nhật' }} • Mã bệnh nhân: #{{ currentUser?.id || '---' }}
              </p>
            </div>
          </div>

          <RouterLink 
            to="/dat-lich" 
            class="px-5 py-2.5 bg-emerald-500 hover:bg-emerald-600 active:bg-emerald-700 text-white font-bold text-xs md:text-sm rounded-xl shadow-md transition-all inline-flex items-center gap-2 self-start md:self-auto"
          >
            <i class="bi bi-calendar2-check-fill text-base"></i> Đặt Lịch Khám Mới
          </RouterLink>
        </div>
      </div>
    </div>

    <!-- LOGIN REQUIRED CHECK -->
    <div v-if="!isLoggedIn" class="max-w-md mx-auto px-4 mt-16 text-center animate-fade-in space-y-6">
      <div class="bg-white p-8 rounded-3xl border border-slate-200/80 shadow-sm">
        <div class="w-16 h-16 bg-amber-50 text-amber-600 rounded-2xl flex items-center justify-center mx-auto mb-4 text-3xl">
          <i class="bi bi-lock-fill"></i>
        </div>
        <h3 class="text-xl font-bold text-slate-800">Yêu cầu đăng nhập</h3>
        <p class="text-slate-500 text-sm mt-1">Bạn cần đăng nhập tài khoản bệnh nhân để quản lý hồ sơ và lịch sử y tế.</p>
        <RouterLink to="/dang-nhap" class="w-full btn-primary !py-3.5 !text-sm !rounded-xl shadow-md mt-6 inline-flex items-center justify-center gap-2">
          <i class="bi bi-box-arrow-in-right"></i> Đăng nhập ngay
        </RouterLink>
      </div>
    </div>

    <!-- MAIN DASHBOARD CONTENT -->
    <div v-else class="max-w-7xl mx-auto px-4 sm:px-6 mt-6">

      <!-- MAIN TAB NAVIGATION BAR -->
      <div class="bg-white rounded-2xl p-1.5 border border-slate-200/80 shadow-sm grid grid-cols-1 sm:grid-cols-3 gap-1.5 mb-8">
        
        <button
          @click="switchTab('profile')"
          class="py-3 px-4 rounded-xl text-xs md:text-sm font-bold transition-all duration-200 flex items-center justify-center gap-2"
          :class="activeTab === 'profile'
            ? 'bg-primary-700 text-white shadow-md'
            : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
        >
          <i class="bi bi-person-badge-fill text-base"></i>
          Hồ Sơ & Bảo Mật
        </button>

        <button
          @click="switchTab('bookings')"
          class="py-3 px-4 rounded-xl text-xs md:text-sm font-bold transition-all duration-200 flex items-center justify-center gap-2"
          :class="activeTab === 'bookings'
            ? 'bg-primary-700 text-white shadow-md'
            : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
        >
          <i class="bi bi-calendar-check-fill text-base"></i>
          Lịch Đăng Ký Khám
          <span v-if="bookingHistory.length > 0" class="px-2 py-0.5 text-[10px] rounded-full font-bold"
            :class="activeTab === 'bookings' ? 'bg-white/20 text-white' : 'bg-primary-100 text-primary-800'">
            {{ bookingHistory.length }}
          </span>
        </button>

        <button
          @click="switchTab('history')"
          class="py-3 px-4 rounded-xl text-xs md:text-sm font-bold transition-all duration-200 flex items-center justify-center gap-2"
          :class="activeTab === 'history'
            ? 'bg-primary-700 text-white shadow-md'
            : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
        >
          <i class="bi bi-journal-medical text-base"></i>
          Lịch Sử Khám & Đơn Thuốc
          <span v-if="medicalVisits.length > 0" class="px-2 py-0.5 text-[10px] rounded-full font-bold"
            :class="activeTab === 'history' ? 'bg-white/20 text-white' : 'bg-primary-100 text-primary-800'">
            {{ medicalVisits.length }}
          </span>
        </button>

      </div>

      <!-- TAB 1: HỒ SƠ & BẢO MẬT -->
      <div v-if="activeTab === 'profile'" class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start animate-fade-in">
        
        <div class="lg:col-span-7 bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm space-y-6">
          <div class="flex justify-between items-center border-b border-slate-100 pb-4">
            <h2 class="text-xl font-bold text-slate-800 flex items-center gap-2">
              <div class="w-8 h-8 rounded-lg bg-primary-50 text-primary-700 flex items-center justify-center text-base">
                <i class="bi bi-person-lines-fill"></i>
              </div>
              Thông Tin Bệnh Nhân
            </h2>
          </div>

          <form @submit.prevent="handleUpdateProfile" class="space-y-4">
            <div class="grid grid-cols-1 md:grid-cols-12 gap-4">
              <div class="md:col-span-7">
                <label for="profile-name" class="block text-sm font-bold text-slate-700 mb-1">Họ và tên bệnh nhân <span class="text-red-500">*</span></label>
                <input
                  id="profile-name"
                  v-model="profileForm.fullName"
                  type="text"
                  required
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-bold text-slate-900"
                />
              </div>

              <div class="md:col-span-5">
                <span class="block text-sm font-bold text-slate-700 mb-1">Giới tính</span>
                <div class="flex gap-2">
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2 border rounded-xl cursor-pointer text-xs font-semibold transition-all"
                         :class="profileForm.gender === 'Nam' ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold' : 'border-slate-200 text-slate-600'">
                    <input type="radio" value="Nam" v-model="profileForm.gender" class="sr-only" />
                    <i class="bi bi-gender-male"></i> Nam
                  </label>
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2 border rounded-xl cursor-pointer text-xs font-semibold transition-all"
                         :class="profileForm.gender === 'Nữ' ? 'bg-pink-50 border-pink-500 text-pink-700 font-bold' : 'border-slate-200 text-slate-600'">
                    <input type="radio" value="Nữ" v-model="profileForm.gender" class="sr-only" />
                    <i class="bi bi-gender-female"></i> Nữ
                  </label>
                </div>
              </div>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="profile-phone" class="block text-sm font-bold text-slate-700 mb-1">Số điện thoại <span class="text-red-500">*</span></label>
                <input
                  id="profile-phone"
                  v-model="profileForm.phone"
                  type="tel"
                  required
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>

              <div>
                <label for="profile-email" class="block text-sm font-bold text-slate-700 mb-1">Địa chỉ Email</label>
                <input
                  id="profile-email"
                  v-model="profileForm.email"
                  type="email"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-12 gap-4">
              <div class="md:col-span-5">
                <label for="profile-dob" class="block text-sm font-bold text-slate-700 mb-1">Ngày sinh</label>
                <input
                  id="profile-dob"
                  v-model="profileForm.ngaySinh"
                  type="date"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>

              <div class="md:col-span-7">
                <label for="profile-address" class="block text-sm font-bold text-slate-700 mb-1">Địa chỉ thường trú</label>
                <input
                  id="profile-address"
                  v-model="profileForm.address"
                  type="text"
                  placeholder="Nhập địa chỉ nhà..."
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>
            </div>

            <button
              type="submit"
              class="w-full btn-primary !py-3 !text-sm !rounded-xl shadow-md mt-2 inline-flex items-center justify-center gap-2"
            >
              <i class="bi bi-floppy-fill"></i> Lưu Thay Đổi Thông Tin
            </button>
          </form>
        </div>

        <div class="lg:col-span-5 bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm space-y-6">
          <div class="flex justify-between items-center border-b border-slate-100 pb-4">
            <h2 class="text-xl font-bold text-slate-800 flex items-center gap-2">
              <div class="w-8 h-8 rounded-lg bg-amber-50 text-amber-700 flex items-center justify-center text-base">
                <i class="bi bi-shield-lock-fill"></i>
              </div>
              Bảo Mật & Mật Khẩu
            </h2>
          </div>

          <form @submit.prevent="handleChangePassword" class="space-y-4">
            <div>
              <label for="old-pass" class="block text-xs font-bold text-slate-700 mb-1">Mật khẩu hiện tại:</label>
              <div class="relative">
                <input
                  id="old-pass"
                  v-model="passwordForm.oldPassword"
                  :type="showOldPassword ? 'text' : 'password'"
                  required
                  placeholder="Nhập mật khẩu đang dùng"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
                <button
                  type="button"
                  @click="showOldPassword = !showOldPassword"
                  class="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
                >
                  <i :class="showOldPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                </button>
              </div>
            </div>

            <div>
              <label for="new-pass-profile" class="block text-xs font-bold text-slate-700 mb-1">Mật khẩu mới:</label>
              <div class="relative">
                <input
                  id="new-pass-profile"
                  v-model="passwordForm.newPassword"
                  :type="showNewPassword ? 'text' : 'password'"
                  required
                  placeholder="Nhập mật khẩu mới"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
                <button
                  type="button"
                  @click="showNewPassword = !showNewPassword"
                  class="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
                >
                  <i :class="showNewPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                </button>
              </div>
            </div>

            <div>
              <label for="confirm-pass-profile" class="block text-xs font-bold text-slate-700 mb-1">Xác nhận mật khẩu mới:</label>
              <div class="relative">
                <input
                  id="confirm-pass-profile"
                  v-model="passwordForm.confirmPassword"
                  :type="showConfirmPassword ? 'text' : 'password'"
                  required
                  placeholder="Nhập lại mật khẩu mới"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
                <button
                  type="button"
                  @click="showConfirmPassword = !showConfirmPassword"
                  class="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
                >
                  <i :class="showConfirmPassword ? 'bi bi-eye-slash-fill' : 'bi bi-eye-fill'"></i>
                </button>
              </div>
            </div>

            <button
              type="submit"
              class="w-full btn-primary !py-3 !text-sm !rounded-xl shadow-md mt-2 inline-flex items-center justify-center gap-2"
            >
              <i class="bi bi-key-fill"></i> Đổi Mật Khẩu
            </button>
          </form>
        </div>

      </div>

      <!-- TAB 2: LỊCH ĐĂNG KÝ KHÁM -->
      <div v-else-if="activeTab === 'bookings'" class="bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm space-y-4 animate-fade-in">
        <div class="flex justify-between items-center border-b border-slate-100 pb-3">
          <h2 class="text-lg font-bold text-slate-800 flex items-center gap-2">
            <div class="w-8 h-8 rounded-lg bg-primary-50 text-primary-700 flex items-center justify-center text-base">
              <i class="bi bi-calendar-check-fill"></i>
            </div>
            Lịch hẹn đăng ký khám trực tuyến
          </h2>
          <span class="text-xs font-semibold px-3 py-1 bg-slate-100 text-slate-600 rounded-full">
            Tổng: {{ bookingHistory.length }} lịch
          </span>
        </div>
        
        <div v-if="bookingHistory.length > 0" class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div
            v-for="b in bookingHistory"
            :key="b.id"
            class="p-5 border border-slate-200/80 bg-slate-50/50 rounded-2xl flex flex-col justify-between gap-4 hover:shadow-md transition-shadow"
          >
            <div>
              <div class="flex items-center justify-between gap-2 mb-2">
                <span class="font-bold text-base text-primary-900 font-mono tracking-tight">{{ b.code }}</span>
                <div class="flex items-center gap-1.5">
                  <span v-if="b.stt" class="text-xs bg-emerald-100 text-emerald-800 font-extrabold px-2.5 py-0.5 rounded-full border border-emerald-300">
                    STT: #{{ b.stt }}
                  </span>
                  <span v-else class="text-xs bg-amber-50 text-amber-700 font-semibold px-2 py-0.5 rounded-full border border-amber-200">
                    Chưa cấp STT
                  </span>
                  <span class="text-xs font-semibold px-2 py-0.5 rounded-full" :class="b.status === 'DA_XAC_NHAN' ? 'bg-green-100 text-green-800' : b.status === 'DA_HUY' ? 'bg-red-100 text-red-800' : 'bg-amber-100 text-amber-800'">
                    {{ b.status === 'DA_XAC_NHAN' ? 'Đã xác nhận' : b.status === 'DA_HUY' ? 'Đã hủy' : 'Chờ xác nhận' }}
                  </span>
                </div>
              </div>
              <p class="text-sm text-slate-700 mt-1">
                <i class="bi bi-person-fill text-primary-600 mr-1"></i> Bác sĩ: <strong>{{ b.doctor }}</strong>
              </p>
              <p class="text-xs font-bold text-emerald-700 mt-1">
                <i class="bi bi-door-open-fill text-emerald-600 mr-1"></i> {{ b.phongKham }}
              </p>
              <p class="text-xs text-slate-500 mt-1">
                <i class="bi bi-clock-fill text-primary-600 mr-1"></i> {{ b.timeSlot }} — {{ b.date }}
              </p>
            </div>

            <div v-if="b.status !== 'DA_HUY'" class="flex gap-2 pt-2 border-t border-slate-200/60">
              <button
                @click="router.push(`/dat-lich?edit=${b.id}`)"
                class="flex-1 px-3 py-1.5 bg-indigo-50 text-indigo-700 border border-indigo-200 font-bold text-xs rounded-xl hover:bg-indigo-600 hover:text-white transition-all flex items-center justify-center gap-1"
              >
                <i class="bi bi-arrow-repeat"></i> Tái khám
              </button>
              <button
                v-if="b.status === 'CHO_XAC_NHAN'"
                @click="openCancelModal(b.id)"
                class="flex-1 px-3 py-1.5 bg-red-50 text-red-700 border border-red-200 font-bold text-xs rounded-xl hover:bg-red-600 hover:text-white transition-all flex items-center justify-center gap-1"
              >
                <i class="bi bi-x-circle"></i> Hủy lịch
              </button>
            </div>
          </div>
        </div>
        
        <div v-else class="text-center py-12 text-slate-400">
          <i class="bi bi-calendar-x text-4xl block mb-2 opacity-50"></i>
          <p class="text-sm font-medium">Bạn chưa có lịch đăng ký khám nào.</p>
        </div>
      </div>

      <!-- TAB 3: LỊCH SỬ KHÁM & ĐƠN THUỐC -->
      <div v-else-if="activeTab === 'history'" class="bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm space-y-6 animate-fade-in">
        <div class="flex justify-between items-center border-b border-slate-100 pb-3">
          <div>
            <h2 class="text-lg font-bold text-slate-800 flex items-center gap-2">
              <div class="w-8 h-8 rounded-lg bg-primary-50 text-primary-700 flex items-center justify-center text-base">
                <i class="bi bi-journal-medical"></i>
              </div>
              Lịch Sử Khám & Đơn Thuốc
            </h2>
            <p class="text-xs text-slate-400 mt-0.5">Tra cứu chẩn đoán bệnh và danh mục đơn thuốc đi kèm trong mỗi lần khám</p>
          </div>
          <span class="text-xs font-semibold px-3 py-1 bg-slate-100 text-slate-600 rounded-full">
            {{ medicalVisits.length }} lượt khám
          </span>
        </div>
        
        <div v-if="medicalVisits.length > 0" class="space-y-6">
          <div
            v-for="visit in medicalVisits"
            :key="visit.id"
            class="p-6 border border-slate-200/80 rounded-3xl bg-white shadow-xs hover:shadow-md transition-all space-y-4"
          >
            <div class="flex flex-col sm:flex-row sm:items-center justify-between pb-3 border-b border-slate-100 gap-2">
              <div class="flex items-center gap-3">
                <span class="font-bold text-sm text-primary-900 font-mono tracking-tight bg-primary-50 border border-primary-200/60 px-3 py-1 rounded-xl">
                  {{ visit.code }}
                </span>
                <span class="text-sm font-bold text-slate-800">
                  <i class="bi bi-person-fill text-primary-600 mr-1"></i> BS. {{ visit.doctor }}
                </span>
              </div>
              <span class="text-xs font-medium text-slate-400 flex items-center gap-1">
                <i class="bi bi-calendar3"></i> Ngày khám: {{ visit.date }}
              </span>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-12 gap-3 text-xs md:text-sm">
              <div class="md:col-span-5 p-3.5 bg-red-50/60 rounded-2xl border border-red-100">
                <h4 class="font-bold text-red-800 text-xs mb-1 flex items-center gap-1.5">
                  <i class="bi bi-bookmark-heart-fill text-red-600"></i> Bệnh lý chẩn đoán:
                </h4>
                <p class="font-extrabold text-slate-900 text-sm leading-snug">{{ visit.disease }}</p>
              </div>

              <div class="md:col-span-7 p-3.5 bg-slate-50 rounded-2xl border border-slate-200/60">
                <h4 class="font-bold text-slate-700 text-xs mb-1 flex items-center gap-1.5">
                  <i class="bi bi-clipboard2-pulse-fill text-primary-600"></i> Ghi chú triệu chứng / Kết luận:
                </h4>
                <p class="text-slate-600 leading-relaxed text-xs md:text-sm">{{ visit.diagnosis }}</p>
              </div>
            </div>

            <div v-if="visit.prescription" class="bg-slate-50/80 rounded-2xl p-4 border border-slate-200/80 space-y-3">
              <div class="flex justify-between items-center flex-wrap gap-2">
                <div class="flex items-center gap-2">
                  <span class="font-bold text-xs text-slate-800 flex items-center gap-1.5">
                    <i class="bi bi-capsule text-primary-600 text-base"></i>
                    Đơn thuốc: <strong class="font-mono text-primary-700">{{ visit.prescription.code }}</strong>
                  </span>
                  <span 
                    class="text-[10px] px-2 py-0.5 rounded-full font-bold"
                    :class="visit.prescription.statusCode === 'DA_PHAT_THUOC' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'"
                  >
                    {{ visit.prescription.status }}
                  </span>
                </div>

                <button 
                  @click="downloadPrescriptionPdfById(visit.prescription.id)"
                  class="px-3 py-1.5 bg-primary-700 hover:bg-primary-800 text-white rounded-xl text-xs font-bold shadow-xs transition-all flex items-center gap-1.5"
                >
                  <i class="bi bi-file-earmark-pdf-fill"></i> Tải PDF Đơn Thuốc
                </button>
              </div>

              <div class="border border-slate-200/80 rounded-xl overflow-hidden bg-white text-xs">
                <table class="w-full text-left border-collapse">
                  <thead>
                    <tr class="bg-slate-100/70 border-b border-slate-200/80 text-[11px] font-bold text-slate-500 uppercase">
                      <th class="py-2 px-3 w-10 text-center">STT</th>
                      <th class="py-2 px-3">Tên thuốc</th>
                      <th class="py-2 px-3 text-center">SL</th>
                      <th class="py-2 px-3">Đơn vị</th>
                      <th class="py-2 px-3">Hướng dẫn sử dụng</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-slate-100 text-slate-700">
                    <tr v-for="(m, idx) in visit.prescription.medicines" :key="idx" class="hover:bg-slate-50/60">
                      <td class="py-2 px-3 text-center font-bold text-slate-400">{{ idx + 1 }}</td>
                      <td class="py-2 px-3 font-bold text-slate-900">{{ m.name }}</td>
                      <td class="py-2 px-3 text-center">
                        <span class="inline-block px-2 py-0.5 bg-primary-50 text-primary-700 font-bold rounded border border-primary-200/50">
                          {{ m.qty }}
                        </span>
                      </td>
                      <td class="py-2 px-3 text-slate-500">{{ m.unit }}</td>
                      <td class="py-2 px-3 font-medium text-slate-600">{{ m.use }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <div v-else class="text-xs text-slate-400 italic bg-slate-50 p-3 rounded-xl border border-slate-100 flex items-center gap-2">
              <i class="bi bi-info-circle"></i> Chưa ghi nhận đơn thuốc cho ca khám này.
            </div>
          </div>
        </div>

        <div v-else class="text-center py-12 text-slate-400">
          <i class="bi bi-journal-x text-4xl block mb-2 opacity-50"></i>
          <p class="text-sm font-medium">Bạn chưa có lịch sử khám bệnh nào.</p>
        </div>
      </div>

    </div>

    <!-- ==================== CANCEL BOOKING CUSTOM CONFIRM MODAL ==================== -->
    <div v-if="showCancelModal" class="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-sm w-full p-6 text-center space-y-5 animate-fade-in-up">
        <div class="w-14 h-14 bg-red-50 text-red-600 rounded-2xl flex items-center justify-center mx-auto text-2xl">
          <i class="bi bi-exclamation-triangle-fill"></i>
        </div>
        <div>
          <h3 class="text-lg font-extrabold text-slate-900">Xác Nhận Hủy Lịch Hẹn</h3>
          <p class="text-xs text-slate-500 mt-1">
            Bạn có chắc chắn muốn hủy lịch hẹn khám <strong class="text-red-600 font-mono">LH-{{ cancelTargetId }}</strong> này không?
          </p>
        </div>

        <div class="flex gap-2.5 pt-1">
          <button
            @click="showCancelModal = false; cancelTargetId = null"
            class="flex-1 py-2.5 border border-slate-200 rounded-xl font-bold text-slate-600 hover:bg-slate-50 text-xs"
          >
            Quay lại
          </button>
          <button
            @click="confirmCancelBooking"
            class="flex-1 py-2.5 bg-red-600 hover:bg-red-700 text-white font-bold rounded-xl text-xs shadow-md"
          >
            Đồng ý Hủy Lịch
          </button>
        </div>
      </div>
    </div>

  </div>
</template>
