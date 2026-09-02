<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../../services/api'
import { isSlotOpenAt } from '../../utils/bookingTime'

const router = useRouter()

// User state
const isLoggedIn = ref(false)
const currentUser = ref(null)

// Form state
const form = ref({
  fullName: '',
  gender: 'Nam',
  phone: '',
  email: '',
  address: '',
  ngaySinh: '',
  department: '',
  doctor: '',     // Doctor ID (Integer) or empty
  date: '',
  timeSlot: '',
  symptoms: '',
  bookingType: 'Khám mới',
  paymentMethod: 'Tại quầy',
  paymentStatus: 'Chưa thanh toán'
})

// Editing state
const isEditing = ref(false)
const editingBookingId = ref(null)

// AI Suggestion State
const aiSuggestedDept = ref('')
const aiConfidence = ref(0)

// UI state
const showConfirmModal = ref(false)
const showPaymentQRModal = ref(false)
const activeBookingResult = ref(null)
const bookingHistory = ref([])
const medicalHistory = ref([])
const selectedMedicalRecordId = ref('')

// Notification State (Floating Toast Alert)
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
  alertState.value = { show: false, type: 'error', message: '' }
}

const departmentList = ref([])
const allDoctorList = ref([])
const doctorList = ref([])
const doctorShifts = ref([])
const isLoadingShifts = ref(false)

const MAX_PATIENTS_PER_SLOT = 4

const timeSlots = [
  '07:30 - 08:30', '08:30 - 09:30', '09:30 - 10:30', '10:30 - 11:30',
  '13:30 - 14:30', '14:30 - 15:30', '15:30 - 16:30'
]

const bookedCountsMap = ref({})

const fetchBookedSlots = async () => {
  if (form.value.doctor && form.value.date) {
    try {
      const res = await axios.get(`/lich-hen/booked-slots?doctorId=${form.value.doctor}&ngayHen=${form.value.date}`)
      bookedCountsMap.value = res.data || {}
    } catch (err) {
      console.error('Lỗi khi tải số lượt đặt lịch:', err)
      bookedCountsMap.value = {}
    }
  } else {
    bookedCountsMap.value = {}
  }
}

const getTodayString = () => {
  const d = new Date()
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
const todayString = getTodayString()

const availableDoctorDates = computed(() => {
  if (!form.value.doctor || !doctorShifts.value || doctorShifts.value.length === 0) return []
  const todayStr = getTodayString()
  const map = new Map()
  doctorShifts.value.forEach(s => {
    if (s.ngayLam >= todayStr && !map.has(s.ngayLam)) {
      map.set(s.ngayLam, s)
    }
  })
  return Array.from(map.values()).sort((a, b) => a.ngayLam.localeCompare(b.ngayLam))
})

const availableTimeSlots = computed(() => {
  let baseSlots = timeSlots
  
  if (form.value.doctor && form.value.date) {
    const shift = doctorShifts.value.find(s => s.ngayLam === form.value.date)
    if (shift) {
      if (shift.caLam === 'SANG') {
        baseSlots = timeSlots.filter(s => {
          const hour = parseInt(s.split(':')[0])
          return hour < 12
        })
      } else if (shift.caLam === 'CHIEU') {
        baseSlots = timeSlots.filter(s => {
          const hour = parseInt(s.split(':')[0])
          return hour >= 12
        })
      }
    }
  }

  if (!form.value.date) return baseSlots
  
  const todayStr = getTodayString()
  if (form.value.date !== todayStr) return baseSlots

  const now = new Date()
  const currentHour = now.getHours()
  const currentMinute = now.getMinutes()

  return baseSlots.filter(slot => isSlotOpenAt(slot, currentHour, currentMinute))
})

onMounted(async () => {
  // Load user from localStorage
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    isLoggedIn.value = true
    
    // Autofill
    form.value.fullName = currentUser.value.fullName || ''
    form.value.gender = currentUser.value.gender || 'Nam'
    form.value.phone = currentUser.value.phone || ''
    form.value.email = currentUser.value.email || ''
    form.value.address = currentUser.value.address || ''
    form.value.ngaySinh = currentUser.value.ngaySinh || ''
  }
  
  // Load departments
  try {
    const res = await axios.get('/khoa')
    departmentList.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải danh mục khoa:', err)
  }

  // Load doctors
  try {
    const res = await axios.get('/bac-si')
    allDoctorList.value = res.data
    doctorList.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải danh sách bác sĩ:', err)
  }
  
  // Load bookings and medical history
  await loadBookings()
  await loadMedicalHistory()

  // Check query params for edit
  const urlParams = new URLSearchParams(window.location.search)
  const editId = urlParams.get('edit')
  if (editId) {
    setTimeout(() => {
      const b = bookingHistory.value.find(item => item.id == editId)
      if (b) {
        startReschedule(b)
      }
    }, 500)
  }
})

async function loadBookings() {
  if (!isLoggedIn.value || !currentUser.value) return
  try {
    const res = await axios.get(`/lich-hen/patient/${currentUser.value.id}`)
    bookingHistory.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải lịch sử đặt lịch:', err)
  }
}

const hasPendingBooking = computed(() => {
  if (!bookingHistory.value || bookingHistory.value.length === 0) return false
  return bookingHistory.value.some(b => 
    (b.trangThai === 'CHO_XAC_NHAN' || b.status === 'CHO_XAC_NHAN') && 
    (!isEditing.value || b.id !== editingBookingId.value)
  )
})

const pendingBooking = computed(() => {
  if (!bookingHistory.value || bookingHistory.value.length === 0) return null
  return bookingHistory.value.find(b => 
    b.trangThai === 'CHO_XAC_NHAN' || b.status === 'CHO_XAC_NHAN'
  ) || null
})

async function loadMedicalHistory() {
  if (!isLoggedIn.value || !currentUser.value) return
  try {
    const res = await axios.get(`/benh-an/patient/${currentUser.value.id}`)
    medicalHistory.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải lịch sử bệnh án:', err)
  }
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  if (typeof dateStr === 'string' && dateStr.includes('-')) {
    const parts = dateStr.split('T')[0].split('-')
    if (parts.length === 3) {
      const [year, month, day] = parts
      if (year.length === 4 && month.length === 2 && day.length === 2) {
        return `${day}/${month}/${year}`
      }
    }
  }
  const d = new Date(dateStr)
  if (isNaN(d.getTime())) return dateStr
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${day}/${month}/${year}`
}

function onMedicalRecordChange() {
  const record = medicalHistory.value.find(r => r.id === selectedMedicalRecordId.value)
  if (record && record.bacSi) {
    form.value.doctor = record.bacSi.id
    form.value.symptoms = `Tái khám theo bệnh án BA-${record.id}. Chẩn đoán cũ: ${record.chanDoan || 'Không rõ'}`
  } else {
    form.value.doctor = ''
    form.value.symptoms = ''
  }
}

watch(() => form.value.bookingType, () => {
  selectedMedicalRecordId.value = ''
  form.value.doctor = ''
  form.value.symptoms = ''
  form.value.department = ''
  doctorList.value = [...allDoctorList.value]
  doctorShifts.value = []
})

let _syncingFromDoctor = false
let _syncingFromDept = false

watch(() => form.value.doctor, async (newDocId) => {
  form.value.date = ''
  form.value.timeSlot = ''
  doctorShifts.value = []
  if (!newDocId) return

  if (!_syncingFromDept) {
    const doc = allDoctorList.value.find(d => d.id === newDocId)
    if (doc && doc.khoaList && doc.khoaList.length > 0) {
      _syncingFromDoctor = true
      form.value.department = doc.khoaList[0].id
      doctorList.value = allDoctorList.value.filter(d => 
        d.khoaList && d.khoaList.some(k => k.id === doc.khoaList[0].id)
      )
      _syncingFromDoctor = false
    }
  }

  isLoadingShifts.value = true
  try {
    const res = await axios.get(`/ca-lam-viec/doctor/${newDocId}`)
    doctorShifts.value = res.data || []
    if (availableDoctorDates.value.length > 0) {
      form.value.date = availableDoctorDates.value[0].ngayLam
    }
  } catch (err) {
    console.error('Lỗi khi tải lịch làm việc của bác sĩ:', err)
  } finally {
    isLoadingShifts.value = false
    if (form.value.date) {
      const shiftOnDate = doctorShifts.value.find(s => s.ngayLam === form.value.date)
      if (!shiftOnDate) {
        form.value.date = ''
        form.value.timeSlot = ''
      }
    }
  }
})

watch([() => form.value.doctor, () => form.value.date], () => {
  fetchBookedSlots()
})

watch(() => form.value.date, (newDate) => {
  if (!newDate) {
    form.value.timeSlot = ''
    return
  }
  const firstAvailable = availableTimeSlots.value.find(s => (bookedCountsMap.value[s] || 0) < MAX_PATIENTS_PER_SLOT)
  if (firstAvailable) {
    form.value.timeSlot = firstAvailable
  } else {
    form.value.timeSlot = ''
  }
})

async function onDepartmentChange() {
  if (_syncingFromDoctor) return
  _syncingFromDept = true
  form.value.doctor = ''
  doctorShifts.value = []
  if (!form.value.department) {
    doctorList.value = [...allDoctorList.value]
    _syncingFromDept = false
    return
  }
  doctorList.value = allDoctorList.value.filter(d =>
    d.khoaList && d.khoaList.some(k => k.id === form.value.department)
  )
  _syncingFromDept = false
}

function getDepartmentName(id) {
  const found = departmentList.value.find(d => d.id === id)
  return found ? found.tenKhoa : 'Chưa chọn'
}

const selectedDepartmentFee = computed(() => {
  const department = departmentList.value.find(d => d.id === form.value.department)
  return Number(department?.giaKham || 0)
})

function getDoctorName(id) {
  if (!id) return 'Chưa chọn'
  const found = doctorList.value.find(d => d.id === id)
  return found ? found.hoTen : 'Chưa chọn'
}

function mapStatusText(status) {
  if (status === 'CHO_XAC_NHAN') return 'Chờ xác nhận (Thanh toán tại quầy)'
  if (status === 'DA_XAC_NHAN') return 'Đã xác nhận (Đã thanh toán)'
  if (status === 'DA_HUY') return 'Đã hủy'
  return status
}

function startReschedule(b) {
  isEditing.value = true
  editingBookingId.value = b.id
  
  form.value.doctor = b.doctorId
  form.value.date = b.ngayHen
  form.value.timeSlot = b.khungGio
  form.value.bookingType = 'Tái khám'
  
  const element = document.getElementById('booking-form-section')
  if (element) {
    element.scrollIntoView({ behavior: 'smooth' })
  }
}

function cancelEditing() {
  isEditing.value = false
  editingBookingId.value = null
  form.value.doctor = ''
  form.value.date = ''
  form.value.timeSlot = ''
  form.value.department = ''
  form.value.symptoms = ''
  selectedMedicalRecordId.value = ''
}

// AI Symptom analysis
watch(() => form.value.symptoms, (newVal) => {
  if (form.value.bookingType !== 'Khám mới' || isEditing.value) return
  if (!newVal || newVal.trim().length < 5) {
    aiSuggestedDept.value = ''
    aiConfidence.value = 0
    return
  }
  
  const val = newVal.toLowerCase()
  let suggested = ''
  let confidence = 0
  
  if (val.includes('ngực') || val.includes('tim') || val.includes('huyết áp') || val.includes('mạch') || val.includes('hồi hộp')) {
    suggested = 'Tim mạch'
    confidence = 92
  }
  else if (val.includes('mắt') || val.includes('nhìn') || val.includes('mờ') || val.includes('cận') || val.includes('giác mạc')) {
    suggested = 'Mắt'
    confidence = 95
  }
  else if (val.includes('trẻ') || val.includes('bé') || val.includes('con tôi') || val.includes('cháu') || val.includes('sơ sinh')) {
    suggested = 'Nhi khoa'
    confidence = 88
  }
  else if (val.includes('thai') || val.includes('bầu') || val.includes('sinh') || val.includes('phụ khoa')) {
    suggested = 'Sản phụ khoa'
    confidence = 90
  }
  else if (val.includes('gãy') || val.includes('chấn thương') || val.includes('mổ') || val.includes('khớp') || val.includes('xương')) {
    suggested = 'Ngoại khoa'
    confidence = 85
  }
  else if (val.includes('dạ dày') || val.includes('bụng') || val.includes('tiêu hóa') || val.includes('ho') || val.includes('sốt')) {
    suggested = 'Nội tổng quát'
    confidence = 80
  }
  
  if (suggested) {
    aiSuggestedDept.value = suggested
    aiConfidence.value = confidence
    const found = departmentList.value.find(d => d.tenKhoa.toLowerCase().includes(suggested.toLowerCase()))
    if (found) {
      form.value.department = found.id
      onDepartmentChange()
    }
  } else {
    aiSuggestedDept.value = ''
    aiConfidence.value = 0
  }
})

function triggerSubmit() {
  hideAlert()
  if (!isLoggedIn.value) {
    showAlert('Vui lòng đăng nhập tài khoản trước khi đặt lịch khám!', 'warning')
    router.push('/dang-nhap')
    return
  }

  if (hasPendingBooking.value && !isEditing.value) {
    showAlert('Bạn đang có lịch hẹn chờ xác nhận. Vui lòng hoàn tất thanh toán hoặc hủy lịch hẹn cũ trước khi đặt lịch mới!', 'error')
    return
  }

  const f = form.value
  
  // const todayStr = getTodayString()
  // if (f.date < todayStr) {
  //   showAlert('Không thể chọn ngày khám ở quá khứ!', 'error')
  //   return
  // }
  
  // if (f.date === todayStr && f.timeSlot) {
  //   const startTimeStr = f.timeSlot.split(' - ')[0]
  //   const [hourStr, minuteStr] = startTimeStr.split(':')
  //   const startHour = parseInt(hourStr)
  //   const startMinute = parseInt(minuteStr)
    
  //   const now = new Date()
  //   const currentHour = now.getHours()
  //   const currentMinute = now.getMinutes()
    
  //   if (startHour < currentHour || (startHour === currentHour && startMinute <= currentMinute)) {
  //     showAlert('Khung giờ này đã trôi qua, vui lòng chọn khung giờ khác!', 'error')
  //     return
  //   }
  // }

  if (f.bookingType === 'Khám mới') {
    if (!f.fullName || !f.phone || !f.department || !f.date || !f.timeSlot) {
      showAlert('Vui lòng nhập đầy đủ các trường thông tin bắt buộc (*)!', 'error')
      return
    }
  } else {
    if (isEditing.value) {
      if (!f.fullName || !f.phone || !f.doctor || !f.date || !f.timeSlot) {
        showAlert('Vui lòng nhập đầy đủ các trường thông tin bắt buộc (*)!', 'error')
        return
      }
    } else {
      if (!f.fullName || !f.phone || !selectedMedicalRecordId.value || !f.doctor || !f.date || !f.timeSlot) {
        showAlert('Vui lòng chọn lịch sử khám và điền đầy đủ các thông tin bắt buộc (*)!', 'error')
        return
      }
    }
  }
  showConfirmModal.value = true
}

const isSubmitting = ref(false)
const tempBookingData = ref(null)
const isRedirectingToMomo = ref(false)

async function confirmBooking() {
  if (isSubmitting.value) return
  isSubmitting.value = true
  showConfirmModal.value = false
  hideAlert()
  
  let docId = form.value.doctor || null
  let symptomsText = form.value.bookingType === 'Khám mới' ? (form.value.symptoms || 'Khám tổng quát định kỳ') : 'Khám tổng quát định kỳ'
  
  if (!docId) {
    if (form.value.bookingType === 'Khám mới') {
      docId = null
      symptomsText += " | Bác sĩ bất kỳ (Lựa chọn hệ thống tự phân)"
    } else {
      showAlert('Vui lòng chọn bác sĩ khám khi tái khám!', 'error')
      isSubmitting.value = false
      return
    }
  }
  
  const requestBody = {
    patientId: currentUser.value.id,
    doctorId: docId,
    departmentId: form.value.department,
    ngayHen: form.value.date,
    khungGio: form.value.timeSlot,
    trieuChung: symptomsText,
    phuongThucThanhToan: form.value.paymentMethod === 'Online' ? 'ONLINE' : 'TAI_QUAY'
  }
  
  try {
    let res;
    if (isEditing.value) {
      res = await axios.put(`/lich-hen/${editingBookingId.value}`, requestBody)
      const updatedBooking = res.data
      activeBookingResult.value = updatedBooking
      showAlert('Cập nhật lịch hẹn khám thành công!', 'success')
      isEditing.value = false
      editingBookingId.value = null
      resetForm()
      await loadBookings()
    } else {
      res = await axios.post('/lich-hen', requestBody)
      const newBooking = res.data
      await loadBookings()
      
      if (form.value.paymentMethod === 'Online') {
        tempBookingData.value = newBooking
        showPaymentQRModal.value = true
        isRedirectingToMomo.value = true

        try {
          const doctorName = getDoctorName(form.value.doctor)
          const vnpayRes = await axios.post('/vnpay/create-payment', {
            lichHenId: newBooking.id,
            orderInfo: `Thanh toan tam ung kham benh - ${doctorName} - Ngay ${form.value.date}`
          })

          if ((vnpayRes.data.code === '00' || vnpayRes.data.code === 0) && vnpayRes.data.paymentUrl) {
            window.location.href = vnpayRes.data.paymentUrl
          } else {
            isRedirectingToMomo.value = false
            showPaymentQRModal.value = false
            showAlert('Không thể khởi tạo thanh toán VNPay: ' + (vnpayRes.data.message || 'Lỗi không xác định'), 'error')
          }
        } catch (vnpayErr) {
          isRedirectingToMomo.value = false
          showPaymentQRModal.value = false
          showAlert('Lỗi kết nối cổng thanh toán VNPay!', 'error')
        }
      } else {
        activeBookingResult.value = newBooking
        showAlert('Đặt lịch thành công! Vui lòng thanh toán viện phí tại quầy tiếp đón khi đến khám.', 'success')
      }
    }
  } catch (err) {
    showAlert(err.response?.data?.message || 'Đã xảy ra lỗi khi tạo lịch khám!', 'error')
  } finally {
    isSubmitting.value = false
  }
}

function resetForm() {
  activeBookingResult.value = null
  form.value.doctor = ''
  form.value.date = ''
  form.value.timeSlot = ''
  isEditing.value = false
  editingBookingId.value = null
  selectedMedicalRecordId.value = ''
  form.value.symptoms = ''
  form.value.department = ''
}
</script>

<template>
  <div class="bg-slate-50/70 min-h-[calc(100vh-140px)] pb-16">
    
    <!-- ==================== BANNER HEADER ==================== -->
    <div class="relative bg-gradient-to-r from-primary-900 via-primary-800 to-primary-700 text-white py-12 md:py-14 overflow-hidden shadow-md">
      <div class="absolute -right-10 -bottom-10 w-72 h-72 bg-white/5 rounded-full blur-2xl pointer-events-none"></div>
      <div class="max-w-4xl mx-auto px-4 sm:px-6 relative z-10 text-center">
        <div class="inline-flex items-center gap-2 px-3.5 py-1 rounded-full bg-white/10 text-primary-100 text-xs font-semibold backdrop-blur-md mb-3 border border-white/15">
          <i class="bi bi-calendar2-check text-emerald-300"></i> Đặt Lịch Khám Trực Tuyến
        </div>
        <h1 class="text-3xl md:text-4xl font-extrabold tracking-tight text-white mb-3">
          {{ isEditing ? 'Cập Nhật Lịch Hẹn Khám' : 'Đăng Ký Khám Bệnh Trực Tuyến' }}
        </h1>
        <p class="text-sm md:text-base text-primary-100/90 max-w-xl mx-auto leading-relaxed">
          Đăng ký lịch khám ưu tiên, chọn bác sĩ chuyên khoa và khung giờ linh hoạt mà không cần chờ đợi.
        </p>
      </div>
    </div>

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

    <!-- SUCCESSFUL BOOKING RECEIPT OVERLAY MODAL -->
    <div v-if="activeBookingResult" class="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-gradient-to-br from-primary-900 via-primary-800 to-primary-950 text-white p-6 md:p-8 rounded-3xl shadow-2xl space-y-6 max-w-lg w-full relative overflow-hidden border border-primary-700 animate-fade-in-up">
        <button 
          @click="resetForm" 
          class="absolute top-4 right-4 text-white/60 hover:text-white bg-white/10 hover:bg-white/20 w-8 h-8 rounded-full flex items-center justify-center transition-all"
          title="Đóng phiếu"
        >
          <i class="bi bi-x-lg text-sm"></i>
        </button>

        <div class="text-center border-b border-white/15 pb-4">
          <span class="text-xs bg-emerald-500/30 text-emerald-300 px-3.5 py-1 rounded-full font-bold border border-emerald-400/30 inline-flex items-center gap-1.5">
            <i class="bi bi-check-circle-fill"></i> ĐẶT LỊCH HẸN THÀNH CÔNG
          </span>
          <h3 class="text-3xl font-black mt-3 font-mono tracking-wider text-white">
            LH-{{ activeBookingResult.id }}
          </h3>
          <p class="text-primary-200 text-xs mt-1">Vui lòng đưa mã hẹn này cho nhân viên tiếp đón khi đến bệnh viện</p>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs md:text-sm">
          <div class="bg-white/10 backdrop-blur-md p-3.5 rounded-2xl border border-white/10 space-y-1">
            <span class="text-primary-200 text-xs">Họ tên người bệnh:</span>
            <p class="font-bold text-white text-sm">{{ activeBookingResult.patientName }}</p>
          </div>

          <div class="bg-white/10 backdrop-blur-md p-3.5 rounded-2xl border border-white/10 space-y-1">
            <span class="text-primary-200 text-xs">Bác sĩ phụ trách:</span>
            <p class="font-bold text-white text-sm">{{ activeBookingResult.doctorName }}</p>
          </div>

          <div class="bg-white/10 backdrop-blur-md p-3.5 rounded-2xl border border-white/10 space-y-1">
            <span class="text-primary-200 text-xs">Thời gian khám:</span>
            <p class="font-bold text-amber-300 text-xs md:text-sm">{{ activeBookingResult.khungGio }} — {{ formatDate(activeBookingResult.ngayHen) }}</p>
          </div>

          <div class="bg-white/10 backdrop-blur-md p-3.5 rounded-2xl border border-white/10 space-y-1">
            <span class="text-primary-200 text-xs">Phương thức thanh toán:</span>
            <p class="font-bold text-white text-xs md:text-sm">
              {{ form.paymentMethod }} 
              <span class="text-[10px] px-2 py-0.5 rounded-full ml-1 font-semibold bg-emerald-500/20 text-emerald-300 border border-emerald-400/20">
                {{ mapStatusText(activeBookingResult.trangThai) }}
              </span>
            </p>
          </div>
        </div>

        <div class="flex flex-col sm:flex-row gap-3 pt-2">
          <button @click="resetForm" class="flex-1 py-3 bg-white text-primary-900 font-bold rounded-xl hover:bg-slate-100 text-xs md:text-sm shadow-md transition-all">
            <i class="bi bi-plus-circle-fill mr-1.5"></i> Đặt thêm lịch khác
          </button>
          <RouterLink to="/ho-so?tab=bookings" class="flex-1 py-3 bg-primary-700 hover:bg-primary-600 text-white font-bold rounded-xl text-xs md:text-sm shadow-md transition-all text-center flex items-center justify-center gap-1.5 border border-white/20">
            <i class="bi bi-clock-history"></i> Xem quản lý lịch hẹn
          </RouterLink>
        </div>
      </div>
    </div>

    <!-- MAIN CONTAINER (CENTERED SINGLE-COLUMN CARD FOR MAXIMUM FOCUS) -->
    <div class="max-w-4xl mx-auto px-4 sm:px-6 mt-8">
      <!-- MAIN BOOKING FORM CARD -->
      <div id="booking-form-section" class="bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm space-y-6">
        
        <!-- Form Title Header -->
        <div class="flex justify-between items-center border-b border-slate-100 pb-4">
          <h2 v-if="!isEditing" class="text-xl font-bold text-slate-800 flex items-center gap-2">
            <div class="w-8 h-8 rounded-lg bg-primary-50 text-primary-700 flex items-center justify-center text-base">
              <i class="bi bi-calendar-plus"></i>
            </div>
            Thông Tin Đăng Ký Khám
          </h2>
          <h2 v-else class="text-xl font-bold text-indigo-700 flex items-center gap-2">
            <div class="w-8 h-8 rounded-lg bg-indigo-50 text-indigo-700 flex items-center justify-center text-base">
              <i class="bi bi-pencil-square"></i>
            </div>
            Sửa Lịch Hẹn (LH-{{ editingBookingId }})
          </h2>
        </div>

        <!-- Not Logged In Warning Banner -->
        <div v-if="!isLoggedIn" class="bg-amber-50/80 border border-amber-200/80 text-amber-900 p-4 rounded-2xl flex items-center gap-3 text-xs md:text-sm">
          <i class="bi bi-exclamation-triangle-fill text-amber-600 text-xl flex-shrink-0"></i>
          <div>
            Bạn chưa đăng nhập. Vui lòng <RouterLink to="/dang-nhap" class="font-bold underline text-primary-700">Đăng nhập tài khoản</RouterLink> để tự động điền thông tin và lưu lịch hẹn.
          </div>
        </div>

        <!-- Pending Booking Warning Banner -->
        <div v-if="hasPendingBooking && !isEditing" class="bg-gradient-to-r from-amber-50 to-orange-50 border border-amber-300/80 text-amber-950 p-4 sm:p-5 rounded-2xl flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-sm">
          <div class="flex items-start gap-3">
            <div class="w-9 h-9 rounded-xl bg-amber-500 text-white flex items-center justify-center flex-shrink-0 text-lg shadow-sm">
              <i class="bi bi-clock-history"></i>
            </div>
            <div>
              <h4 class="font-bold text-amber-900 text-sm">Bạn đang có lịch hẹn chờ xác nhận (LH-{{ pendingBooking?.id }})</h4>
              <p class="text-xs text-amber-800/90 mt-0.5">
                Vui lòng hoàn tất thanh toán hoặc hủy phiếu hẹn cũ để tiếp tục đăng ký lịch khám mới.
              </p>
            </div>
          </div>
          <div class="flex items-center gap-2 flex-shrink-0 self-end sm:self-center">
            <RouterLink 
              to="/ho-so?tab=bookings" 
              class="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white text-xs font-bold rounded-xl shadow transition-all flex items-center gap-1.5"
            >
              <i class="bi bi-eye"></i> Quản lý lịch hẹn
            </RouterLink>
          </div>
        </div>

        <!-- FORM START -->
        <form @submit.prevent="triggerSubmit" class="space-y-6">
          
          <!-- SECTION 1: THÔNG TIN BỆNH NHÂN -->
          <div class="space-y-4">
            <h3 class="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
              <span class="w-5 h-5 rounded-full bg-slate-100 text-slate-600 flex items-center justify-center text-[10px]">1</span>
              Thông tin cá nhân người bệnh
            </h3>

            <!-- Row 1: Name + Gender -->
            <div class="grid grid-cols-1 md:grid-cols-12 gap-4">
              <div class="md:col-span-7">
                <label for="booking-name" class="block text-xs font-bold text-slate-700 mb-1">
                  Họ và tên người bệnh <span class="text-red-500">*</span>
                </label>
                <input
                  id="booking-name"
                  v-model="form.fullName"
                  type="text"
                  required
                  placeholder="Ví dụ: Nguyễn Văn A"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-bold text-slate-900"
                />
              </div>

              <div class="md:col-span-5">
                <span class="block text-xs font-bold text-slate-700 mb-1">Giới tính <span class="text-red-500">*</span></span>
                <div class="flex gap-2">
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2 border rounded-xl cursor-pointer text-xs font-semibold transition-all"
                         :class="form.gender === 'Nam' ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold' : 'border-slate-200 text-slate-600'">
                    <input type="radio" value="Nam" v-model="form.gender" class="sr-only" />
                    <i class="bi bi-gender-male"></i> Nam
                  </label>
                  <label class="flex-1 flex items-center justify-center gap-1.5 py-2 border rounded-xl cursor-pointer text-xs font-semibold transition-all"
                         :class="form.gender === 'Nữ' ? 'bg-pink-50 border-pink-500 text-pink-700 font-bold' : 'border-slate-200 text-slate-600'">
                    <input type="radio" value="Nữ" v-model="form.gender" class="sr-only" />
                    <i class="bi bi-gender-female"></i> Nữ
                  </label>
                </div>
              </div>
            </div>

            <!-- Row 2: Phone + Date of birth -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="booking-phone" class="block text-xs font-bold text-slate-700 mb-1">
                  Số điện thoại liên hệ <span class="text-red-500">*</span>
                </label>
                <input
                  id="booking-phone"
                  v-model="form.phone"
                  type="tel"
                  required
                  placeholder="Ví dụ: 0901234567"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>

              <div>
                <label for="booking-dob" class="block text-xs font-bold text-slate-700 mb-1">Ngày sinh</label>
                <input
                  id="booking-dob"
                  v-model="form.ngaySinh"
                  type="date"
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
                />
              </div>
            </div>

            <!-- Row 3: Address -->
            <div>
              <label for="booking-address" class="block text-xs font-bold text-slate-700 mb-1">Địa chỉ thường trú</label>
              <input
                id="booking-address"
                v-model="form.address"
                type="text"
                placeholder="Nhập số nhà, tên đường, phường/xã..."
                class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50"
              />
            </div>
          </div>

          <hr class="border-slate-100" />

          <!-- SECTION 2: LOẠI HÌNH & KHOA KHÁM BỆNH -->
          <div class="space-y-4">
            <h3 class="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
              <span class="w-5 h-5 rounded-full bg-slate-100 text-slate-600 flex items-center justify-center text-[10px]">2</span>
              Lựa chọn dịch vụ khám & Chuyên khoa
            </h3>

            <!-- Booking Type & Payment Method Selectors -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4" v-if="!isEditing">
              <div>
                <span class="block text-xs font-bold text-slate-700 mb-1">Loại hình khám bệnh</span>
                <div class="flex gap-2">
                  <button
                    v-for="type in (isLoggedIn ? ['Khám mới', 'Tái khám'] : ['Khám mới'])"
                    :key="type"
                    type="button"
                    @click="form.bookingType = type; isEditing = false"
                    class="flex-1 py-2.5 border rounded-xl text-xs font-bold transition-all"
                    :class="form.bookingType === type 
                      ? 'bg-emerald-50 border-emerald-500 text-emerald-700 shadow-2xs' 
                      : 'border-slate-200 text-slate-500 hover:text-slate-700'"
                  >
                    {{ type }}
                  </button>
                </div>
              </div>

              <div>
                <span class="block text-xs font-bold text-slate-700 mb-1">Hình thức thanh toán</span>
                <div class="flex gap-2">
                  <button
                    v-for="method in ['Tại quầy', 'Online']"
                    :key="method"
                    type="button"
                    @click="form.paymentMethod = method"
                    class="flex-1 py-2.5 border rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5"
                    :class="form.paymentMethod === method 
                      ? 'bg-primary-50 border-primary-500 text-primary-700 shadow-2xs' 
                      : 'border-slate-200 text-slate-500 hover:text-slate-700'"
                  >
                    <i :class="method === 'Online' ? 'bi bi-qr-code-scan' : 'bi bi-cash-stack'"></i>
                    {{ method }}
                  </button>
                </div>
              </div>
            </div>

            <!-- Symptoms Input (AI Assistant) -->
            <div v-if="form.bookingType === 'Khám mới' && !isEditing">
              <label for="booking-symptoms" class="block text-xs font-bold text-slate-700 mb-1">
                Mô tả triệu chứng / Lý do đi khám <span class="text-slate-400 font-normal">(Trí tuệ AI sẽ tự gợi ý khoa)</span>
              </label>
              <textarea
                id="booking-symptoms"
                v-model="form.symptoms"
                rows="2"
                placeholder="Ví dụ: Đau tức ngực trái, mệt mỏi, sốt nhẹ về chiều..."
                class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 resize-none"
              ></textarea>

              <!-- AI Suggestion Badge -->
              <div v-if="aiSuggestedDept" class="mt-2 bg-gradient-to-r from-primary-50 to-blue-50 border border-primary-200/80 rounded-xl p-3 flex items-center justify-between animate-fade-in text-xs">
                <div class="flex items-center gap-2">
                  <span class="w-6 h-6 rounded-full bg-primary-700 text-white flex items-center justify-center text-xs font-bold">🤖</span>
                  <span class="text-slate-700">Gợi ý khoa khám phù hợp: <strong class="text-primary-800 text-sm font-bold underline">{{ aiSuggestedDept }}</strong></span>
                </div>
                <span class="text-[11px] text-primary-600 font-semibold">Độ tin cậy: {{ aiConfidence }}%</span>
              </div>
            </div>

            <!-- Department Select -->
            <div v-if="form.bookingType === 'Khám mới' && !isEditing">
              <label for="booking-dept" class="block text-xs font-bold text-slate-700 mb-1">
                Khoa khám chuyên khoa <span class="text-red-500">*</span>
              </label>
              <select
                id="booking-dept"
                v-model="form.department"
                required
                @change="onDepartmentChange"
                class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-medium text-slate-800"
              >
                <option value="" disabled>-- Chọn khoa khám bệnh --</option>
                <option v-for="d in departmentList" :key="d.id" :value="d.id">{{ d.tenKhoa }}</option>
              </select>
            </div>

            <!-- Medical Record Select for Re-examination -->
            <div v-if="form.bookingType === 'Tái khám' && !isEditing">
              <label for="medical-record" class="block text-xs font-bold text-slate-700 mb-1">
                Chọn bệnh án cũ để tái khám <span class="text-red-500">*</span>
              </label>
              <select
                id="medical-record"
                v-model="selectedMedicalRecordId"
                required
                @change="onMedicalRecordChange"
                class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-medium text-slate-800"
              >
                <option value="" disabled>-- Chọn bệnh án tái khám --</option>
                <option v-for="record in medicalHistory" :key="record.id" :value="record.id">
                  BA-{{ record.id }} - {{ formatDate(record.ngayTao) }} - {{ record.chanDoan || 'Khám tổng quát' }} (BS: {{ record.bacSi?.hoTen }})
                </option>
              </select>
            </div>

            <!-- Doctor Select -->
            <div v-if="form.bookingType === 'Khám mới' || (isEditing && form.bookingType !== 'Tái khám')">
              <label for="booking-doc" class="block text-xs font-bold text-slate-700 mb-1">
                Bác sĩ phụ trách <span v-if="isEditing" class="text-red-500">*</span>
              </label>
              <select
                id="booking-doc"
                v-model="form.doctor"
                :required="isEditing"
                class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-medium text-slate-800"
              >
                <option v-if="!isEditing" value="">-- Bác sĩ bất kỳ theo lịch trực --</option>
                <option v-else value="" disabled>-- Chọn bác sĩ --</option>
                <option v-for="doc in doctorList" :key="doc.id" :value="doc.id">
                  {{ doc.hoTen }}
                </option>
              </select>
            </div>
          </div>

          <hr class="border-slate-100" />

          <!-- SECTION 3: NGÀY KHÁM & KHUNG GIỜ -->
          <div class="space-y-4">
            <h3 class="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
              <span class="w-5 h-5 rounded-full bg-slate-100 text-slate-600 flex items-center justify-center text-[10px]">3</span>
              Chọn thời gian khám
            </h3>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <!-- Date picker -->
              <div>
                <label for="booking-date" class="block text-xs font-bold text-slate-700 mb-1">
                  Ngày đi khám <span class="text-red-500">*</span>
                </label>
                
                <select
                  v-if="form.doctor && availableDoctorDates.length > 0"
                  id="booking-date"
                  v-model="form.date"
                  required
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-bold text-slate-800"
                >
                  <option value="" disabled>-- Chọn ngày bác sĩ có ca trực --</option>
                  <option v-for="d in availableDoctorDates" :key="d.id || d.ngayLam" :value="d.ngayLam">
                    {{ formatDate(d.ngayLam) }}
                  </option>
                </select>

                <div v-else-if="form.doctor && availableDoctorDates.length === 0" class="px-4 py-2.5 text-xs rounded-xl border border-amber-200 bg-amber-50 text-amber-800 font-medium">
                  ⚠️ Bác sĩ chưa được phân ca trực nào gần đây
                </div>

                <div v-else class="relative">
                  <input
                    id="booking-date"
                    v-model="form.date"
                    type="date"
                    required
                    :min="todayString"
                    class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-medium text-slate-800"
                  />
                </div>
              </div>

              <!-- Time slots -->
              <div>
                <label for="booking-time" class="block text-xs font-bold text-slate-700 mb-1">
                  Khung giờ khám <span class="text-red-500">*</span>
                </label>
                <select
                  id="booking-time"
                  v-model="form.timeSlot"
                  required
                  class="w-full px-4 py-2.5 text-sm rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 bg-slate-50/50 font-medium text-slate-800"
                >
                  <option value="" disabled>-- Chọn khung giờ --</option>
                  <option 
                    v-for="t in availableTimeSlots" 
                    :key="t" 
                    :value="t"
                    :disabled="(bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT"
                  >
                    {{ t }} {{ (bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT ? '— ⛔ Hết chỗ' : ((bookedCountsMap[t] || 0) > 0 ? `(${bookedCountsMap[t]}/4 người)` : '') }}
                  </option>
                </select>
              </div>
            </div>
          </div>

          <!-- Submit Buttons -->
          <div class="pt-4 border-t border-slate-100 space-y-3">
            <button
              type="submit"
              :disabled="hasPendingBooking && !isEditing"
              class="w-full btn-primary !py-3.5 !text-sm !rounded-xl shadow-md flex items-center justify-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed disabled:bg-slate-400"
            >
              <i class="bi" :class="isEditing ? 'bi-check-circle-fill' : 'bi-calendar-check-fill'"></i>
              {{ isEditing ? 'Cập Nhật Lịch Hẹn' : (hasPendingBooking ? 'Đang có lịch hẹn chờ xác nhận' : 'Xác Nhận Đăng Ký Đặt Lịch') }}
            </button>

            <button
              v-if="isEditing"
              type="button"
              @click="cancelEditing"
              class="w-full py-2.5 border border-slate-200 text-slate-600 hover:bg-slate-50 font-bold rounded-xl text-xs transition-colors"
            >
              Hủy chỉnh sửa
            </button>
          </div>

        </form>
      </div>

    </div>

    <!-- ==================== REGISTRATION CONFIRMATION OVERLAY MODAL ==================== -->
    <div v-if="showConfirmModal" class="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-md w-full p-6 space-y-5 animate-fade-in-up">
        <div class="text-center">
          <div class="w-14 h-14 bg-primary-50 text-primary-700 rounded-2xl flex items-center justify-center mx-auto mb-2 text-2xl">
            <i class="bi bi-file-earmark-check-fill"></i>
          </div>
          <h3 class="text-xl font-extrabold text-slate-900">Xác Nhận Đặt Lịch Khám</h3>
          <p class="text-xs text-slate-400 mt-0.5">Vui lòng kiểm tra lại thông tin phiếu đăng ký:</p>
        </div>

        <div class="bg-slate-50 p-4 rounded-2xl border border-slate-200/60 text-xs space-y-2.5">
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Họ và tên:</span> <strong class="text-slate-900 font-bold">{{ form.fullName }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2" v-if="form.ngaySinh"><span class="text-slate-500">Ngày sinh:</span> <strong class="text-slate-800">{{ formatDate(form.ngaySinh) }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Số điện thoại:</span> <strong class="text-slate-800">{{ form.phone }}</strong></p>
          <p v-if="form.bookingType === 'Khám mới' && form.department" class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Khoa khám:</span> <strong class="text-primary-800 font-bold">{{ getDepartmentName(form.department) }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Bác sĩ khám:</span> <strong class="text-primary-800 font-bold">{{ getDoctorName(form.doctor) }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Khung giờ:</span> <strong class="text-slate-800 font-bold">{{ form.timeSlot }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Ngày khám:</span> <strong class="text-slate-800 font-bold">{{ formatDate(form.date) }}</strong></p>
          <p class="flex justify-between border-b border-slate-200/50 pb-2"><span class="text-slate-500">Thanh toán:</span> <strong class="text-blue-700 font-bold">{{ form.paymentMethod }}</strong></p>
          <p v-if="form.symptoms" class="text-slate-500 pt-1"><span class="font-bold text-slate-700">Triệu chứng/Lý do:</span> {{ form.symptoms }}</p>
        </div>

        <div class="flex gap-2.5">
          <button
            @click="showConfirmModal = false"
            class="flex-1 py-2.5 border border-slate-200 rounded-xl font-bold text-slate-600 hover:bg-slate-50 text-xs"
          >
            Hủy / Chỉnh sửa
          </button>
          <button
            @click="confirmBooking"
            :disabled="isSubmitting"
            class="flex-1 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl text-xs shadow-md disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-1.5"
          >
            <i v-if="isSubmitting" class="bi bi-arrow-repeat animate-spin"></i>
            <span>{{ isSubmitting ? 'Đang tạo lịch...' : 'Xác nhận đặt lịch' }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ==================== VNPAY PAYMENT REDIRECT MODAL ==================== -->
    <div v-if="showPaymentQRModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-3xl shadow-2xl max-w-sm w-full p-6 text-center space-y-5 border border-slate-100">
        
        <div class="flex flex-col items-center gap-3">
          <div class="w-16 h-16 bg-blue-600 rounded-2xl flex items-center justify-center shadow-md">
            <span class="text-white text-2xl font-black tracking-tighter">VNPAY</span>
          </div>
          <div>
            <h3 class="text-lg font-extrabold text-slate-800">Đang kết nối cổng VNPay</h3>
            <p class="text-xs text-slate-400 mt-0.5">Vui lòng chờ trong giây lát...</p>
          </div>
        </div>

        <div class="bg-blue-50 border border-blue-100 rounded-2xl p-3.5 text-xs text-left space-y-1.5">
          <p class="flex justify-between">
            <span class="text-slate-500">Tiền tạm ứng:</span>
            <strong class="text-blue-700 text-sm font-bold">{{ selectedDepartmentFee.toLocaleString('vi-VN') }} ₫</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-slate-500">Bệnh nhân:</span>
            <strong class="text-slate-700 font-bold">{{ tempBookingData?.patientName }}</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-slate-500">Bác sĩ:</span>
            <strong class="text-slate-700">{{ tempBookingData?.doctorName }}</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-slate-500">Ngày khám:</span>
            <strong class="text-slate-700">{{ formatDate(form.date) }}</strong>
          </p>
        </div>

        <div v-if="isRedirectingToMomo" class="flex flex-col items-center gap-2">
          <div class="w-8 h-8 border-3 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
          <p class="text-xs text-blue-600 font-semibold">Đang chuyển sang ứng dụng thanh toán...</p>
        </div>

        <button
          v-if="!isRedirectingToMomo"
          @click="showPaymentQRModal = false; tempBookingData = null"
          class="w-full py-2.5 border border-slate-200 rounded-xl font-bold text-slate-500 hover:bg-slate-50 text-xs"
        >
          Hủy thanh toán
        </button>
      </div>
    </div>

  </div>
</template>
