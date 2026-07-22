<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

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
  department: '', // Restored
  doctor: '',     // Doctor ID (Integer) or empty
  date: '',
  timeSlot: '',
  symptoms: '',   // Restored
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
      const res = await axios.get(`http://localhost:8080/api/lich-hen/booked-slots?doctorId=${form.value.doctor}&ngayHen=${form.value.date}`)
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

  return baseSlots.filter(slot => {
    const startTimeStr = slot.split(' - ')[0]
    const [hourStr, minuteStr] = startTimeStr.split(':')
    const startHour = parseInt(hourStr)
    const startMinute = parseInt(minuteStr)

    if (startHour > currentHour) return true
    if (startHour === currentHour) {
      return startMinute > currentMinute
    }
    return false
  })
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
    const res = await axios.get('http://localhost:8080/api/khoa')
    departmentList.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải danh mục khoa:', err)
  }

  // Load doctors
  try {
    const res = await axios.get('http://localhost:8080/api/bac-si')
    allDoctorList.value = res.data
    doctorList.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải danh sách bác sĩ:', err)
  }
  
  // Load bookings list
  await loadBookings()
  await loadMedicalHistory()

  // Check if we need to edit from query param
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
    const res = await axios.get(`http://localhost:8080/api/lich-hen/patient/${currentUser.value.id}`)
    bookingHistory.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải lịch sử đặt lịch:', err)
  }
}

async function loadMedicalHistory() {
  if (!isLoggedIn.value || !currentUser.value) return
  try {
    const res = await axios.get(`http://localhost:8080/api/benh-an/patient/${currentUser.value.id}`)
    medicalHistory.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải lịch sử bệnh án:', err)
  }
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  // If it's an ISO date string like YYYY-MM-DD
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

watch(() => form.value.bookingType, (newVal) => {
  selectedMedicalRecordId.value = ''
  form.value.doctor = ''
  form.value.symptoms = ''
  form.value.department = ''
  doctorList.value = [...allDoctorList.value]
  doctorShifts.value = []
})

// Flag để tránh vòng lặp khi auto-sync department <-> doctor
let _syncingFromDoctor = false
let _syncingFromDept = false

watch(() => form.value.doctor, async (newDocId) => {
  form.value.date = ''
  form.value.timeSlot = ''
  doctorShifts.value = []
  if (!newDocId) return

  // Tự động chọn khoa của bác sĩ được chọn
  if (!_syncingFromDept) {
    const doc = allDoctorList.value.find(d => d.id === newDocId)
    if (doc && doc.khoaList && doc.khoaList.length > 0) {
      _syncingFromDoctor = true
      form.value.department = doc.khoaList[0].id
      // Cập nhật danh sách bác sĩ theo khoa vừa chọn
      doctorList.value = allDoctorList.value.filter(d => 
        d.khoaList && d.khoaList.some(k => k.id === doc.khoaList[0].id)
      )
      _syncingFromDoctor = false
    }
  }

  isLoadingShifts.value = true
  try {
    const res = await axios.get(`http://localhost:8080/api/ca-lam-viec/doctor/${newDocId}`)
    doctorShifts.value = res.data || []
    // Tự động chọn ngày làm việc đầu tiên của bác sĩ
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
  // Lọc bác sĩ theo khoa từ allDoctorList (không cần gọi API)
  doctorList.value = allDoctorList.value.filter(d =>
    d.khoaList && d.khoaList.some(k => k.id === form.value.department)
  )
  _syncingFromDept = false
}

function getDepartmentName(id) {
  const found = departmentList.value.find(d => d.id === id)
  return found ? found.tenKhoa : 'Chưa chọn'
}

function getDoctorName(id) {
  if (!id) return 'Chưa chọn'
  const found = doctorList.value.find(d => d.id === id)
  return found ? `${found.hoTen} - ${found.chuyenKhoa}` : 'Chưa chọn'
}

function mapStatusText(status) {
  if (status === 'CHO_XAC_NHAN') return 'Chờ xác nhận (Thanh toán tại quầy)'
  if (status === 'DA_XAC_NHAN') return 'Đã xác nhận (Đã thanh toán)'
  if (status === 'DA_HUY') return 'Đã hủy'
  return status
}

// Rescheduling actions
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

// AI logic triggered by symptoms input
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
  
  if (val.includes('ngực') || val.includes('tim') || val.includes('huyết áp') || val.includes('mạch') || val.includes('hồi hộp') || val.includes('xơ vữa')) {
    suggested = 'Tim mạch'
    confidence = 92
  }
  else if (val.includes('mắt') || val.includes('nhìn') || val.includes('mờ') || val.includes('cận') || val.includes('viễn') || val.includes('giác mạc') || val.includes('cườm')) {
    suggested = 'Mắt'
    confidence = 95
  }
  else if (val.includes('trẻ') || val.includes('bé') || val.includes('con tôi') || val.includes('cháu nhà') || val.includes('sơ sinh') || val.includes('nhi')) {
    suggested = 'Nhi khoa'
    confidence = 88
  }
  else if (val.includes('thai') || val.includes('bầu') || val.includes('sinh') || val.includes('đẻ') || val.includes('phụ khoa') || val.includes('tử cung') || val.includes('buồng trứng')) {
    suggested = 'Sản phụ khoa'
    confidence = 90
  }
  else if (val.includes('gãy') || val.includes('chấn thương') || val.includes('mổ') || val.includes('phẫu thuật') || val.includes('ruột thừa') || val.includes('khớp') || val.includes('xương')) {
    suggested = 'Ngoại khoa'
    confidence = 85
  }
  else if (val.includes('dạ dày') || val.includes('bụng') || val.includes('tiêu hóa') || val.includes('tiểu đường') || val.includes('gan') || val.includes('mật') || val.includes('ho') || val.includes('sốt')) {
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

// Submit button -> triggers confirmation modal
function triggerSubmit() {
  if (!isLoggedIn.value) {
    alert('Vui lòng đăng nhập tài khoản trước khi đặt lịch khám!')
    router.push('/dang-nhap')
    return
  }
  const f = form.value
  
  // Kiểm tra ngày khám hợp lệ
  const todayStr = getTodayString()
  if (f.date < todayStr) {
    alert('Không thể chọn ngày khám ở quá khứ!')
    return
  }
  
  // Nếu là ngày hôm nay, kiểm tra giờ khám hợp lệ
  if (f.date === todayStr && f.timeSlot) {
    const startTimeStr = f.timeSlot.split(' - ')[0]
    const [hourStr, minuteStr] = startTimeStr.split(':')
    const startHour = parseInt(hourStr)
    const startMinute = parseInt(minuteStr)
    
    const now = new Date()
    const currentHour = now.getHours()
    const currentMinute = now.getMinutes()
    
    if (startHour < currentHour || (startHour === currentHour && startMinute <= currentMinute)) {
      alert('Khung giờ này đã trôi qua, vui lòng chọn khung giờ khác!')
      return
    }
  }

  if (f.bookingType === 'Khám mới') {
    if (!f.fullName || !f.phone || !f.department || !f.date || !f.timeSlot) {
      alert('Vui lòng nhập đầy đủ các trường thông tin bắt buộc (*)!')
      return
    }
  } else {
    if (isEditing.value) {
      if (!f.fullName || !f.phone || !f.doctor || !f.date || !f.timeSlot) {
        alert('Vui lòng nhập đầy đủ các trường thông tin bắt buộc (*)!')
        return
      }
    } else {
      if (!f.fullName || !f.phone || !selectedMedicalRecordId.value || !f.doctor || !f.date || !f.timeSlot) {
        alert('Vui lòng chọn lịch sử khám và điền đầy đủ các thông tin bắt buộc (*)!')
        return
      }
    }
  }
  showConfirmModal.value = true
}

// Temp storage for booking during payment
const tempBookingData = ref(null)
const isRedirectingToMomo = ref(false)

// Confirm booking -> goi MoMo neu chon Online, tai quay thi hoan thanh luon
async function confirmBooking() {
  showConfirmModal.value = false
  
  let docId = form.value.doctor
  let symptomsText = form.value.bookingType === 'Khám mới' ? (form.value.symptoms || 'Khám tổng quát định kỳ') : 'Khám tổng quát định kỳ'
  
  if (!docId) {
    if (form.value.bookingType === 'Khám mới' && doctorList.value.length > 0) {
      docId = doctorList.value[0].id
      symptomsText += " | Bác sĩ bất kỳ"
    } else {
      alert('Vui lòng chọn bác sĩ khám!')
      return
    }
  }
  
  const requestBody = {
    patientId: currentUser.value.id,
    doctorId: docId,
    ngayHen: form.value.date,
    khungGio: form.value.timeSlot,
    trieuChung: symptomsText,
    phuongThucThanhToan: form.value.paymentMethod === 'Online' ? 'ONLINE' : 'TAI_QUAY'
  }
  
  try {
    let res;
    if (isEditing.value) {
      // Cap nhat lich hen
      res = await axios.put(`http://localhost:8080/api/lich-hen/${editingBookingId.value}`, requestBody)
      const updatedBooking = res.data
      activeBookingResult.value = updatedBooking
      alert('Cập nhật lịch hẹn khám thành công!')
      isEditing.value = false
      editingBookingId.value = null
      resetForm()
    } else {
      // Tao lich hen moi
      res = await axios.post('http://localhost:8080/api/lich-hen', requestBody)
      const newBooking = res.data
      
      if (form.value.paymentMethod === 'Online') {
        // Gọi VNPay API để lấy URL thanh toán
        tempBookingData.value = newBooking
        showPaymentQRModal.value = true
        isRedirectingToMomo.value = true

        try {
          const doctorName = getDoctorName(form.value.doctor)
          const vnpayRes = await axios.post('http://localhost:8080/api/vnpay/create-payment', {
            lichHenId: newBooking.id,
            amount: 200000,  // Tiền tạm ứng 200.000 VNĐ
            orderInfo: `Thanh toan tam ung kham benh - ${doctorName} - Ngay ${form.value.date}`
          })

          if ((vnpayRes.data.code === '00' || vnpayRes.data.code === 0) && vnpayRes.data.paymentUrl) {
            // Redirect sang trang thanh toán VNPay
            window.location.href = vnpayRes.data.paymentUrl
          } else {
            isRedirectingToMomo.value = false
            showPaymentQRModal.value = false
            alert('Không thể khởi tạo thanh toán VNPay: ' + (vnpayRes.data.message || 'Lỗi không xác định'))
          }
        } catch (vnpayErr) {
          isRedirectingToMomo.value = false
          showPaymentQRModal.value = false
          alert('Lỗi kết nối cổng thanh toán VNPay: ' + (vnpayErr.response?.data?.message || vnpayErr.message))
        }
      } else {
        // Thanh toan tai quay - hoan thanh luon
        activeBookingResult.value = newBooking
        alert('Đặt lịch thành công! Vui lòng thanh toán viện phí tại quầy tiếp đón khi đến khám.')
      }
    }
    await loadBookings()
  } catch (err) {
    alert(err.response?.data?.message || 'Đã xảy ra lỗi khi tạo lịch khám!')
  }
}

// Cancel registration in history
async function cancelBooking(id) {
  const confirmCancel = confirm('Bạn có chắc chắn muốn hủy lịch hẹn khám này không?')
  if (!confirmCancel) return
  
  try {
    await axios.put(`http://localhost:8080/api/lich-hen/${id}/cancel`)
    if (activeBookingResult.value && activeBookingResult.value.id === id) {
      activeBookingResult.value = null
    }
    alert('Đã hủy lịch hẹn khám thành công.')
    await loadBookings()
  } catch (err) {
    alert(err.response?.data?.message || 'Lỗi khi hủy lịch khám!')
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
  <div class="bg-gray-50 min-h-[calc(100vh-140px)] pb-16">
    <!-- ==================== BANNER ==================== -->
    <div class="bg-gradient-to-r from-primary-700 via-primary-600 to-primary-800 text-white py-12">
      <div class="max-w-7xl mx-auto px-4 text-center">
        <h1 class="text-4xl md:text-5xl font-bold mb-4">Đăng Ký Đặt Lịch Khám</h1>
        <p class="text-xl text-blue-100 max-w-2xl mx-auto leading-relaxed">
          Chọn bác sĩ, ngày khám và khung giờ mong muốn để đặt lịch hẹn trực tuyến nhanh chóng.
        </p>
      </div>
    </div>

    <div class="max-w-6xl mx-auto px-4 mt-8">
      <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        
        <!-- ==================== BOOKING FORM ==================== -->
        <div id="booking-form-section" class="lg:col-span-7 bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm animate-slide-in-left space-y-6">
          <div class="flex justify-between items-center border-b border-gray-100 pb-3">
            <h2 v-if="!isEditing" class="text-2xl font-bold text-gray-800"><i class="bi bi-calendar-plus text-primary-700 mr-2"></i>Phiếu Đăng Ký</h2>
            <h2 v-else class="text-2xl font-bold text-indigo-700"><i class="bi bi-pencil-square text-indigo-700 mr-2"></i>Sửa Lịch Khám (LH-{{ editingBookingId }})</h2>
            <span v-if="isLoggedIn" class="text-xs bg-emerald-100 text-emerald-700 font-bold px-3 py-1 rounded-full">
              Đã tự điền hồ sơ
            </span>
          </div>

          <div v-if="!isLoggedIn" class="bg-amber-50 border border-amber-200 text-amber-800 p-4 rounded-2xl flex items-center gap-3 text-base">
            <i class="bi bi-exclamation-triangle-fill text-amber-600 text-xl"></i>
            <div>
              Bạn chưa đăng nhập. Vui lòng <RouterLink to="/dang-nhap" class="font-bold underline text-primary-700">Đăng nhập</RouterLink> để có thể tiến hành đặt lịch khám.
            </div>
          </div>

          <form @submit.prevent="triggerSubmit" class="space-y-5">
            <!-- Full Name -->
            <div>
              <label for="booking-name" class="block text-lg font-semibold text-gray-700 mb-2">
                Họ và tên người bệnh <span class="text-red-500">*</span>
              </label>
              <input
                id="booking-name"
                v-model="form.fullName"
                type="text"
                required
                placeholder="Ví dụ: Nguyễn Văn Hùng"
                class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
              />
            </div>

            <!-- Gender & Phone -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <span class="block text-lg font-semibold text-gray-700 mb-2">Giới tính <span class="text-red-500">*</span></span>
                <div class="flex gap-3">
                  <label class="flex-1 flex items-center justify-center gap-2 p-3 border rounded-2xl cursor-pointer text-base font-semibold transition-all"
                         :class="form.gender === 'Nam' ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold' : 'border-gray-200 text-gray-600'">
                    <input type="radio" value="Nam" v-model="form.gender" class="sr-only" />
                    Nam
                  </label>
                  <label class="flex-1 flex items-center justify-center gap-2 p-3 border rounded-2xl cursor-pointer text-base font-semibold transition-all"
                         :class="form.gender === 'Nữ' ? 'bg-pink-50 border-pink-500 text-pink-700 font-bold' : 'border-gray-200 text-gray-600'">
                    <input type="radio" value="Nữ" v-model="form.gender" class="sr-only" />
                    Nữ
                  </label>
                </div>
              </div>

              <div>
                <label for="booking-phone" class="block text-lg font-semibold text-gray-700 mb-2">
                  Số điện thoại <span class="text-red-500">*</span>
                </label>
                <input
                  id="booking-phone"
                  v-model="form.phone"
                  type="tel"
                  required
                  placeholder="VD: 0901234567"
                  class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                />
              </div>
            </div>

            <!-- Address & Date of Birth -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="booking-address" class="block text-lg font-semibold text-gray-700 mb-2">Địa chỉ cư trú</label>
                <input
                  id="booking-address"
                  v-model="form.address"
                  type="text"
                  placeholder="Nhập địa chỉ nhà của bạn"
                  class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                />
              </div>

              <div>
                <label for="booking-dob" class="block text-lg font-semibold text-gray-700 mb-2">Ngày sinh</label>
                <div class="relative">
                  <input
                    id="booking-dob"
                    v-model="form.ngaySinh"
                    type="date"
                    @click="$event.target.showPicker()"
                    class="peer absolute inset-0 w-full h-full opacity-0 cursor-pointer z-10"
                  />
                  <div class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 bg-gray-50/50 text-gray-700 flex items-center justify-between peer-focus:ring-2 peer-focus:ring-primary-300 peer-focus:border-primary-600 transition-all">
                    <span :class="form.ngaySinh ? 'text-gray-700' : 'text-gray-400'">{{ form.ngaySinh ? formatDate(form.ngaySinh) : 'dd/mm/yyyy' }}</span>
                    <i class="bi bi-calendar3 text-gray-400"></i>
                  </div>
                </div>
              </div>
            </div>

            <!-- Booking Type & Payment Method Selection (Only show booking type if not editing) -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4" v-if="!isEditing">
              <div>
                <span class="block text-lg font-semibold text-gray-700 mb-2">Loại hình khám bệnh</span>
                <div class="flex gap-2.5">
                  <button
                    v-for="type in (isLoggedIn ? ['Khám mới', 'Tái khám'] : ['Khám mới'])"
                    :key="type"
                    type="button"
                    @click="form.bookingType = type; isEditing = false"
                    class="flex-1 py-3 border rounded-2xl text-base font-semibold transition-all"
                    :class="form.bookingType === type 
                      ? 'bg-emerald-50 border-emerald-500 text-emerald-700 font-bold shadow-sm' 
                      : 'border-gray-200 text-gray-500 hover:text-gray-700'"
                  >
                    {{ type }}
                  </button>
                </div>
              </div>

              <div>
                <span class="block text-lg font-semibold text-gray-700 mb-2">Hình thức thanh toán</span>
                <div class="flex gap-2.5">
                  <button
                    v-for="method in ['Tại quầy', 'Online']"
                    :key="method"
                    type="button"
                    @click="form.paymentMethod = method"
                    class="flex-1 py-3 border rounded-2xl text-base font-semibold transition-all flex items-center justify-center gap-1.5"
                    :class="form.paymentMethod === method 
                      ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold shadow-sm' 
                      : 'border-gray-200 text-gray-500 hover:text-gray-700'"
                  >
                    <i :class="method === 'Online' ? 'bi bi-qr-code-scan' : 'bi bi-cash'"></i>
                    {{ method }}
                  </button>
                </div>
              </div>
            </div>

            <!-- Single column Payment Method selector when editing -->
            <div v-else>
              <span class="block text-lg font-semibold text-gray-700 mb-2">Hình thức thanh toán</span>
              <div class="flex gap-4">
                <button
                  v-for="method in ['Tại quầy', 'Online']"
                  :key="method"
                  type="button"
                  @click="form.paymentMethod = method"
                  class="flex-1 py-3.5 border rounded-2xl text-base font-semibold transition-all flex items-center justify-center gap-1.5"
                  :class="form.paymentMethod === method 
                    ? 'bg-primary-50 border-primary-500 text-primary-700 font-bold shadow-sm' 
                    : 'border-gray-200 text-gray-500 hover:text-gray-700'"
                >
                  <i :class="method === 'Online' ? 'bi bi-qr-code-scan' : 'bi bi-cash'"></i>
                  {{ method }}
                </button>
              </div>
            </div>

            <!-- Booking inputs (Always visible for booking and editing) -->
            <div class="space-y-5">
              
              <!-- Symptoms Input (Only for new bookings) -->
              <div v-if="form.bookingType === 'Khám mới' && !isEditing">
                <label for="booking-symptoms" class="block text-lg font-semibold text-gray-700 mb-2">
                  Triệu chứng sức khỏe / Lý do đi khám <span class="text-gray-400 text-sm">(Để AI tự chọn khoa khám hộ)</span>
                </label>
                <textarea
                  id="booking-symptoms"
                  v-model="form.symptoms"
                  rows="3"
                  placeholder="Ví dụ: Bạn cảm thấy bị đau thắt ngực, mệt mỏi, khó thở khi leo cầu thang..."
                  class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 resize-none bg-gray-50/50"
                ></textarea>

                <!-- AI SUGGESTION ALERT BOX -->
                <div v-if="aiSuggestedDept" class="mt-3 bg-gradient-to-r from-primary-50 to-blue-100 border border-primary-200 rounded-2xl p-4 flex items-center justify-between animate-fade-in text-base text-primary-900">
                  <div class="flex items-center gap-3">
                    <div class="w-10 h-10 rounded-full bg-white flex items-center justify-center text-primary-700 text-xl shadow-sm">
                      🤖
                    </div>
                    <div>
                      <span class="font-bold text-sm bg-primary-700 text-white px-2 py-0.5 rounded-full mr-2">Trí tuệ AI gợi ý</span>
                      Bạn nên khám khoa: <strong class="text-lg underline">{{ aiSuggestedDept }}</strong>
                    </div>
                  </div>
                  <span class="text-xs text-gray-400 font-bold">Độ chính xác: {{ aiConfidence }}%</span>
                </div>
              </div>

              <!-- Department Select (Only for new bookings) -->
              <div v-if="form.bookingType === 'Khám mới' && !isEditing">
                <label for="booking-dept" class="block text-lg font-semibold text-gray-700 mb-2">
                  Khoa khám chuyên khoa <span class="text-red-500">*</span>
                </label>
                <select
                  id="booking-dept"
                  v-model="form.department"
                  required
                  @change="onDepartmentChange"
                  class="w-full px-4 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 appearance-none bg-no-repeat bg-right text-gray-700"
                  style="background-image: url('data:image/svg+xml,%3Csvg xmlns=%27http://www.w3.org/2000/svg%27 width=%2712%27 height=%2712%27 viewBox=%270 0 12 12%27%3E%3Cpath fill=%27%236b7280%27 d=%27M2 4l4 4 4-4%27/%3E%3C/svg%3E'); background-position: right 16px center;"
                >
                  <option value="" disabled>-- Chọn khoa khám --</option>
                  <option v-for="d in departmentList" :key="d.id" :value="d.id">{{ d.tenKhoa }}</option>
                </select>
              </div>

              <!-- Medical Record Select (Only for re-examination) -->
              <div v-if="form.bookingType === 'Tái khám' && !isEditing">
                <label for="medical-record" class="block text-lg font-semibold text-gray-700 mb-2">
                  Chọn lịch sử khám để tái khám <span class="text-red-500">*</span>
                </label>
                <select
                  id="medical-record"
                  v-model="selectedMedicalRecordId"
                  required
                  @change="onMedicalRecordChange"
                  class="w-full px-4 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 appearance-none bg-no-repeat bg-right text-gray-700"
                  style="background-image: url('data:image/svg+xml,%3Csvg xmlns=%27http://www.w3.org/2000/svg%27 width=%2712%27 height=%2712%27 viewBox=%270 0 12 12%27%3E%3Cpath fill=%27%236b7280%27 d=%27M2 4l4 4 4-4%27/%3E%3C/svg%3E'); background-position: right 16px center;"
                >
                  <option value="" disabled>-- Chọn lịch sử khám --</option>
                  <option v-for="record in medicalHistory" :key="record.id" :value="record.id">
                    BA-{{ record.id }} - Ngày: {{ formatDate(record.ngayTao) }} - {{ record.chanDoan || 'Khám sức khỏe' }} (Bác sĩ: {{ record.bacSi?.hoTen }})
                  </option>
                </select>
                <div v-if="medicalHistory.length === 0" class="text-sm text-red-500 mt-1.5">
                  Bạn chưa có lịch sử khám bệnh nào để thực hiện tái khám.
                </div>
              </div>

              <!-- Doctor Select (Only for new booking or editing that is NOT Tái khám) -->
              <div v-if="form.bookingType === 'Khám mới' || (isEditing && form.bookingType !== 'Tái khám')">
                <label for="booking-doc" class="block text-lg font-semibold text-gray-700 mb-2">
                  Bác sĩ khám <span v-if="isEditing" class="text-red-500">*</span>
                </label>
                <select
                  id="booking-doc"
                  v-model="form.doctor"
                  :required="isEditing"
                  class="w-full px-4 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 appearance-none bg-no-repeat bg-right text-gray-700"
                  style="background-image: url('data:image/svg+xml,%3Csvg xmlns=%27http://www.w3.org/2000/svg%27 width=%2712%27 height=%2712%27 viewBox=%270 0 12 12%27%3E%3Cpath fill=%27%236b7280%27 d=%27M2 4l4 4 4-4%27/%3E%3C/svg%3E'); background-position: right 16px center;"
                >
                  <option v-if="!isEditing" value="">-- Bác sĩ bất kỳ --</option>
                  <option v-else value="" disabled>-- Chọn bác sĩ khám --</option>
                  <option v-for="doc in doctorList" :key="doc.id" :value="doc.id">
                    {{ doc.hoTen }} - {{ doc.chuyenKhoa }}
                  </option>
                </select>


                <div v-if="form.doctor && doctorShifts.length === 0" class="mt-3 text-sm text-amber-600 bg-amber-50/50 border border-amber-100 rounded-2xl p-4 flex items-center gap-1.5">
                  <i class="bi bi-exclamation-triangle"></i> Bác sĩ chưa được phân ca trực. Vui lòng chọn ngày khám khác hoặc đổi bác sĩ.
                </div>
              </div>

              <!-- Read-only doctor display for Tái khám -->
              <div v-else-if="form.bookingType === 'Tái khám'">
                <label class="block text-lg font-semibold text-gray-700 mb-2">
                  Bác sĩ khám <span class="text-red-500">*</span>
                </label>
                <div v-if="form.doctor" class="px-5 py-4 text-lg rounded-2xl border border-emerald-200 bg-emerald-50/50 text-emerald-900 font-bold flex items-center justify-between">
                  <span>{{ getDoctorName(form.doctor) }}</span>
                  <span class="text-xs bg-emerald-600 text-white px-2 py-0.5 rounded-full font-normal">
                    {{ isEditing ? 'Bác sĩ đã chọn' : 'Chỉ định từ bệnh án cũ' }}
                  </span>
                </div>
                <div v-else class="px-5 py-4 text-lg rounded-2xl border border-gray-200 bg-gray-50 text-gray-400 italic">
                  Vui lòng chọn lịch sử khám ở trên để xác định bác sĩ
                </div>
              </div>

              <!-- Date & Time slot -->
              <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label for="booking-date" class="block text-lg font-semibold text-gray-700 mb-2">
                    Chọn ngày đi khám <span class="text-red-500">*</span>
                  </label>
                  
                  <!-- Đã chọn bác sĩ và bác sĩ có ca trực -->
                  <select
                    v-if="form.doctor && availableDoctorDates.length > 0"
                    id="booking-date"
                    v-model="form.date"
                    required
                    class="w-full px-4 py-3.5 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 appearance-none bg-no-repeat bg-right text-gray-700 font-semibold"
                    style="background-image: url('data:image/svg+xml,%3Csvg xmlns=%27http://www.w3.org/2000/svg%27 width=%2712%27 height=%2712%27 viewBox=%270 0 12 12%27%3E%3Cpath fill=%27%236b7280%27 d=%27M2 4l4 4 4-4%27/%3E%3C/svg%3E'); background-position: right 16px center;"
                  >
                    <option value="" disabled>-- Chọn ngày trực của bác sĩ --</option>
                    <option v-for="d in availableDoctorDates" :key="d.id || d.ngayLam" :value="d.ngayLam">
                      {{ formatDate(d.ngayLam) }}
                    </option>
                  </select>

                  <!-- Đã chọn bác sĩ nhưng bác sĩ chưa có ca trực -->
                  <div v-else-if="form.doctor && availableDoctorDates.length === 0" class="px-5 py-3.5 text-sm rounded-2xl border border-amber-200 bg-amber-50 text-amber-800 font-medium">
                    ⚠️ Bác sĩ chưa được phân ca trực nào
                  </div>

                  <!-- Chưa chọn bác sĩ cụ thể -->
                  <div v-else class="relative">
                    <input
                      id="booking-date"
                      v-model="form.date"
                      type="date"
                      required
                      :min="todayString"
                      @click="$event.target.showPicker()"
                      class="peer absolute inset-0 w-full h-full opacity-0 cursor-pointer z-10"
                    />
                    <div class="w-full px-5 py-3.5 text-lg rounded-2xl border border-gray-200 bg-gray-50/50 text-gray-700 flex items-center justify-between peer-focus:ring-2 peer-focus:ring-primary-300 peer-focus:border-primary-600 transition-all">
                      <span :class="form.date ? 'text-gray-700' : 'text-gray-400'">{{ form.date ? formatDate(form.date) : 'dd/mm/yyyy' }}</span>
                      <i class="bi bi-calendar3 text-gray-400"></i>
                    </div>
                  </div>
                </div>

                <div>
                  <label for="booking-time" class="block text-lg font-semibold text-gray-700 mb-2">
                    Khung giờ mong muốn <span class="text-red-500">*</span>
                  </label>
                  <select
                    id="booking-time"
                    v-model="form.timeSlot"
                    required
                    class="w-full px-4 py-3 text-lg rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 appearance-none bg-no-repeat bg-right"
                    style="background-image: url('data:image/svg+xml,%3Csvg xmlns=%27http://www.w3.org/2000/svg%27 width=%2712%27 height=%2712%27 viewBox=%270 0 12 12%27%3E%3Cpath fill=%27%236b7280%27 d=%27M2 4l4 4 4-4%27/%3E%3C/svg%3E'); background-position: right 16px center;"
                  >
                    <option value="" disabled>-- Chọn khung giờ --</option>
                    <option 
                      v-for="t in availableTimeSlots" 
                      :key="t" 
                      :value="t"
                      :disabled="(bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT"
                      :class="(bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT ? 'text-red-500 bg-gray-100 font-bold' : ''"
                    >
                      {{ t }} {{ (bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT ? '— ⛔ Ca đạt giới hạn số lượng (4/4)' : ((bookedCountsMap[t] || 0) > 0 ? `(${bookedCountsMap[t]}/4 người)` : '') }}
                    </option>
                  </select>

                  <!-- Danh sách Badge khung giờ trực quan -->
                  <div v-if="form.doctor && form.date" class="mt-3 grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <div 
                      v-for="t in availableTimeSlots" 
                      :key="t"
                      @click="(bookedCountsMap[t] || 0) < MAX_PATIENTS_PER_SLOT && (form.timeSlot = t)"
                      class="p-2.5 rounded-xl border text-sm font-semibold cursor-pointer transition-all flex items-center justify-between"
                      :class="[
                        (bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT 
                          ? 'bg-gray-100 border-gray-300 text-red-500 cursor-not-allowed opacity-90' 
                          : (form.timeSlot === t 
                              ? 'bg-primary-50 border-primary-500 text-primary-700 ring-2 ring-primary-300 font-bold shadow-sm' 
                              : 'bg-white border-gray-200 text-gray-700 hover:border-primary-300')
                      ]"
                    >
                      <span>{{ t }}</span>
                      <span v-if="(bookedCountsMap[t] || 0) >= MAX_PATIENTS_PER_SLOT" class="text-xs text-red-600 font-bold bg-red-100 px-2 py-0.5 rounded-md">
                        ⛔ Đã đủ 4/4 người (Đạt giới hạn)
                      </span>
                      <span v-else class="text-xs text-emerald-600 font-medium bg-emerald-50 px-2 py-0.5 rounded-md">
                        {{ (bookedCountsMap[t] || 0) }}/4 người
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              <div class="space-y-3 mt-4">
                <button
                  type="submit"
                  class="w-full btn-primary !py-4.5 !text-xl !rounded-2xl shadow-lg"
                >
                  <i class="bi" :class="isEditing ? 'bi-check-circle' : 'bi-calendar-check'"></i>
                  {{ isEditing ? 'Cập Nhật Lịch Hẹn' : 'Tiến Hành Đăng Ký' }}
                </button>

                <button
                  v-if="isEditing"
                  type="button"
                  @click="cancelEditing"
                  class="w-full py-3.5 border border-gray-200 text-gray-500 hover:text-gray-700 hover:bg-gray-50 font-bold rounded-2xl text-base transition-colors"
                >
                  Quay lại danh sách
                </button>
              </div>
            </div>
          </form>
        </div>

        <!-- ==================== BOOKING RESULTS / SIDEBAR ==================== -->
        <div class="lg:col-span-5 space-y-6">
          
          <!-- Successful booking receipt -->
          <div v-if="activeBookingResult" class="bg-gradient-to-br from-primary-600 to-primary-800 text-white p-6 md:p-8 rounded-3xl shadow-xl animate-fade-in space-y-6 relative overflow-hidden border border-primary-700">
            <!-- Decorative circle -->
            <div class="absolute -right-10 -bottom-10 w-40 h-40 bg-white/10 rounded-full"></div>
            
            <div class="text-center border-b border-white/20 pb-4">
              <span class="text-sm bg-white/20 px-3 py-1 rounded-full font-bold">PHIẾU ĐẶT LỊCH THÀNH CÔNG</span>
              <h3 class="text-3xl font-extrabold mt-3 tracking-widest">LH-{{ activeBookingResult.id }}</h3>
              <p class="text-blue-100 text-sm mt-1">Trình mã này khi tới quầy tiếp đón</p>
            </div>

            <div class="space-y-4 text-base">
              <div class="flex justify-between border-b border-white/10 pb-2">
                <span class="text-blue-100">Bệnh nhân:</span>
                <span class="font-bold text-lg">{{ activeBookingResult.patientName }}</span>
              </div>
              <div class="flex justify-between border-b border-white/10 pb-2">
                <span class="text-blue-100">Bác sĩ:</span>
                <span class="font-bold">{{ activeBookingResult.doctorName }}</span>
              </div>
              <div class="flex justify-between border-b border-white/10 pb-2">
                <span class="text-blue-100">Khung giờ:</span>
                <span class="font-bold text-yellow-300">{{ activeBookingResult.khungGio }}</span>
              </div>
              <div class="flex justify-between border-b border-white/10 pb-2">
                <span class="text-blue-100">Ngày khám:</span>
                <span class="font-bold">{{ formatDate(activeBookingResult.ngayHen) }}</span>
              </div>
              <div class="flex justify-between border-b border-white/10 pb-2">
                <span class="text-blue-100">Thanh toán:</span>
                <span class="font-bold">
                  {{ form.paymentMethod }} 
                  <span class="text-xs px-2 py-0.5 rounded-full ml-1 font-bold" 
                        :class="activeBookingResult.trangThai === 'DA_XAC_NHAN' ? 'bg-emerald-500/30 text-emerald-300' : 'bg-amber-500/30 text-amber-300'">
                    ({{ mapStatusText(activeBookingResult.trangThai) }})
                  </span>
                </span>
              </div>

              <!-- Queue STT -->
              <div class="p-4 bg-white text-primary-900 rounded-2xl flex items-center justify-between shadow-sm">
                <div>
                  <span class="text-xs text-gray-400 font-bold uppercase">Số thứ tự khám</span>
                  <h4 v-if="activeBookingResult.soThuTu" class="text-4xl font-extrabold text-primary-800 mt-1">
                    {{ activeBookingResult.soThuTu }}
                  </h4>
                  <p v-else class="text-xs text-amber-600 font-bold mt-1.5 leading-tight">
                    ⏳ Sẽ cấp STT sau khi thanh toán tại quầy tiếp đón
                  </p>
                </div>
                <div class="text-right text-xs text-gray-400">
                  <p>Phòng khám</p>
                  <p class="font-bold text-primary-800 mt-1 text-sm bg-primary-50 px-2 py-1 rounded-lg border border-primary-100">
                    {{ activeBookingResult.phongKham || 'Chờ xếp phòng' }}
                  </p>
                </div>
              </div>
            </div>

            <div class="flex gap-3">
              <button @click="resetForm" class="flex-1 py-3 bg-white text-primary-800 font-bold rounded-xl hover:bg-blue-50 text-base shadow transition-colors">
                Đặt lịch mới
              </button>
              <button @click="cancelBooking(activeBookingResult.id)" class="py-3 px-4 bg-red-600 text-white font-bold rounded-xl hover:bg-red-700 text-base transition-colors flex items-center gap-1.5">
                <i class="bi bi-trash"></i> Hủy lịch
              </button>
            </div>
          </div>

          <!-- BOOKING HISTORY (Cancellation support) -->
          <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm space-y-4">
            <h3 class="text-xl font-bold text-gray-800 border-b border-gray-50 pb-2"><i class="bi bi-clock-history mr-2 text-primary-700"></i>Lịch Sử Đăng Ký Gần Đây</h3>
            
            <div v-if="bookingHistory.length > 0" class="divide-y divide-gray-100 max-h-80 overflow-y-auto pr-1">
              <div v-for="b in bookingHistory" :key="b.id" class="py-4 first:pt-0 last:pb-0 flex items-center justify-between text-base">
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-bold text-gray-800">Bác sĩ: {{ b.doctorName }}</span>
                    <span class="text-xs bg-primary-100 text-primary-800 px-2 py-0.5 rounded font-bold">LH-{{ b.id }}</span>
                  </div>
                  <p class="text-sm text-gray-500 mt-0.5">Giờ khám: <strong class="text-gray-700">{{ b.khungGio }}</strong> - Ngày: {{ formatDate(b.ngayHen) }}</p>
                  <p class="text-xs text-gray-400">
                    STT: <span class="font-bold text-primary-700 mr-2">{{ b.soThuTu || 'Chờ thanh toán' }}</span> 
                    Trạng thái: <span class="font-semibold" :class="b.trangThai === 'DA_XAC_NHAN' ? 'text-emerald-600' : b.trangThai === 'DA_HUY' ? 'text-red-500' : 'text-amber-600'">
                      {{ mapStatusText(b.trangThai) }}
                    </span>
                  </p>
                </div>

                <div class="flex gap-1.5">
                  <button
                    v-if="b.trangThai !== 'DA_HUY'"
                    @click="startReschedule(b)"
                    class="p-2 text-indigo-600 hover:bg-indigo-50 rounded-lg text-lg transition-colors"
                    title="Sửa lịch khám"
                  >
                    <i class="bi bi-pencil-square"></i>
                  </button>
                  <button
                    v-if="b.trangThai !== 'DA_HUY'"
                    @click="cancelBooking(b.id)"
                    class="p-2 text-red-500 hover:bg-red-50 rounded-lg text-lg transition-colors"
                    title="Hủy lịch hẹn"
                  >
                    <i class="bi bi-trash"></i>
                  </button>
                </div>
              </div>
            </div>
            <div v-else class="text-center py-6 text-gray-400 text-base">
              Bạn chưa có lịch hẹn khám nào được đăng ký gần đây.
            </div>
          </div>

        </div>

      </div>
    </div>

    <!-- ==================== REGISTRATION CONFIRMATION OVERLAY MODAL ==================== -->
    <div v-if="showConfirmModal" class="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-md w-full p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="text-center">
          <div class="w-16 h-16 bg-primary-100 text-primary-700 rounded-full flex items-center justify-center mx-auto mb-3 text-3xl">
            📋
          </div>
          <h3 class="text-2xl font-extrabold text-gray-800">Xác Nhận Đăng Ký Khám</h3>
          <p class="text-base text-gray-400 mt-1">Bạn vui lòng soát lại thông tin trước khi xác nhận:</p>
        </div>

        <div class="bg-gray-50 p-5 rounded-2xl border border-gray-100 text-base space-y-3">
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Họ và tên:</span> <strong class="text-gray-800">{{ form.fullName }}</strong></p>
          <p class="flex justify-between border-b pb-1.5" v-if="form.ngaySinh"><span class="text-gray-500">Ngày sinh:</span> <strong class="text-gray-800">{{ formatDate(form.ngaySinh) }}</strong></p>
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Số điện thoại:</span> <strong class="text-gray-800">{{ form.phone }}</strong></p>
          <p v-if="form.bookingType === 'Khám mới' && form.department" class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Khoa khám:</span> <strong class="text-primary-800 font-bold">{{ getDepartmentName(form.department) }}</strong></p>
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Bác sĩ khám:</span> <strong class="text-primary-800 font-bold">{{ getDoctorName(form.doctor) }}</strong></p>
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Khung giờ:</span> <strong class="text-gray-800">{{ form.timeSlot }}</strong></p>
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Ngày khám:</span> <strong class="text-gray-800">{{ formatDate(form.date) }}</strong></p>
          <p class="flex justify-between border-b pb-1.5"><span class="text-gray-500">Thanh toán:</span> <strong class="text-blue-700">{{ form.paymentMethod }}</strong></p>
          <p v-if="form.symptoms" class="text-sm text-gray-500 mt-2"><span class="font-bold">Ghi chú/Lý do:</span> {{ form.symptoms }}</p>
        </div>

        <div class="flex gap-3">
          <button
            @click="showConfirmModal = false"
            class="flex-1 py-3.5 border border-gray-200 rounded-xl font-bold text-gray-600 hover:bg-gray-50 text-base"
          >
            Hủy / Sửa lại
          </button>
          <button
            @click="confirmBooking"
            class="flex-1 py-3.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl text-base shadow"
          >
            Xác nhận đặt lịch
          </button>
        </div>
      </div>
    </div>

    <!-- ==================== VNPAY PAYMENT REDIRECT MODAL ==================== -->
    <div v-if="showPaymentQRModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-3xl shadow-2xl max-w-sm w-full p-8 text-center space-y-6 border border-gray-100">
        
        <!-- VNPay logo + loading -->
        <div class="flex flex-col items-center gap-4">
          <div class="w-20 h-20 bg-blue-600 rounded-2xl flex items-center justify-center shadow-lg">
            <span class="text-white text-3xl font-black tracking-tighter">VNPAY</span>
          </div>
          <div>
            <h3 class="text-xl font-extrabold text-gray-800">Đang chuyển đến VNPay</h3>
            <p class="text-sm text-gray-500 mt-1">Vui lòng chờ trong giây lát...</p>
          </div>
        </div>

        <!-- Thong tin thanh toan -->
        <div class="bg-blue-50 border border-blue-100 rounded-2xl p-4 text-sm text-left space-y-2">
          <p class="flex justify-between">
            <span class="text-gray-500">Tiền tạm ứng:</span>
            <strong class="text-blue-700 text-base">200.000 ₫</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">Bệnh nhân:</span>
            <strong class="text-gray-700">{{ tempBookingData?.patientName }}</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">Bác sĩ:</span>
            <strong class="text-gray-700">{{ tempBookingData?.doctorName }}</strong>
          </p>
          <p class="flex justify-between">
            <span class="text-gray-500">Ngày khám:</span>
            <strong class="text-gray-700">{{ formatDate(form.date) }}</strong>
          </p>
        </div>

        <!-- Spinner khi redirect -->
        <div v-if="isRedirectingToMomo" class="flex flex-col items-center gap-3">
          <div class="w-10 h-10 border-4 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
          <p class="text-sm text-blue-600 font-semibold">Đang kết nối cổng thanh toán VNPay...</p>
        </div>

        <!-- Nut huy -->
        <button
          v-if="!isRedirectingToMomo"
          @click="showPaymentQRModal = false; tempBookingData = null"
          class="w-full py-3 border border-gray-200 rounded-xl font-bold text-gray-500 hover:bg-gray-50 text-sm"
        >
          Hủy thanh toán
        </button>
        <p v-else class="text-xs text-gray-400">Đừng đóng trang này. Bạn sẽ được chuyển hướng tự động.</p>
      </div>
    </div>

  </div>
</template>
