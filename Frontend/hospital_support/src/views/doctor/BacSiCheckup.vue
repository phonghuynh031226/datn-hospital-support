<script setup>

import { notify as alert, confirmDialog as confirm } from '../../services/notification'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import axios from '../../services/api'

const props = defineProps({
  bookings: {
    type: Array,
    required: true
  },
  medicalHistory: {
    type: Array,
    required: true
  },
  currentDoctorName: {
    type: String,
    required: true
  }
})

const emit = defineEmits(['update-bookings'])

/* ========== STATE ========== */
const clinicalNotes = ref('')
const diagnose = ref('')
const selectedMedicine = ref('')
const medicineQty = ref(10)
const medicineUse = ref('')
const prescriptionList = ref([])
const subclinicals = ref({ bloodTest: false, xray: false, ultrasound: false, ctscan: false })
const clinicalServices = [
  { key: 'bloodTest', name: 'Xét nghiệm máu', description: 'Công thức máu, sinh hóa', icon: 'bi-droplet' },
  { key: 'xray', name: 'X-quang', description: 'Tim phổi, xương khớp', icon: 'bi-person-bounding-box' },
  { key: 'ultrasound', name: 'Siêu âm', description: 'Ổ bụng, tuyến giáp', icon: 'bi-soundwave' },
  { key: 'ctscan', name: 'CT-Scanner', description: 'Sọ não, ổ bụng', icon: 'bi-layers' }
]
const editingPrescriptionCode = ref('')

const medicineDirectory = ref([])
const shifts = ref([])
const shiftLoading = ref(true)
const shiftError = ref('')
const startingShift = ref(false)
const currentTime = ref(new Date())
const timeFormatter = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Ho_Chi_Minh', year: 'numeric', month: '2-digit', day: '2-digit',
  hour: '2-digit', minute: '2-digit', hourCycle: 'h23'
})
const localTime = computed(() => timeFormatter.format(currentTime.value))
const today = computed(() => localTime.value.slice(0, 10))
const clockTime = computed(() => localTime.value.slice(11, 16))
const shiftData = computed(() => {
  const available = shifts.value.filter(s => s.ngayLam === today.value && s.trangThai !== 'KET_THUC')
    .sort((a, b) => a.gioBatDau.localeCompare(b.gioBatDau))
  return available.find(s => clockTime.value >= s.gioBatDau && clockTime.value < s.gioKetThuc)
    || available.find(s => clockTime.value < s.gioBatDau) || null
})
const canStartShift = computed(() => !!shiftData.value && !shiftLoading.value && !shiftError.value
  && clockTime.value >= shiftData.value.gioBatDau && clockTime.value < shiftData.value.gioKetThuc)
const shiftStarted = computed(() => canStartShift.value && shiftData.value.trangThai === 'DANG_KHAM')
const shiftMessage = computed(() => {
  if (shiftLoading.value) return 'Đang kiểm tra lịch làm việc…'
  if (shiftError.value) return shiftError.value
  if (!shiftData.value) return 'Bạn không có ca làm việc còn hiệu lực trong hôm nay.'
  if (!canStartShift.value) return `Chưa đến giờ làm. ${shiftData.value.tenCa}: ${shiftData.value.gioBatDau} – ${shiftData.value.gioKetThuc}.`
  return 'Đã đến giờ làm. Xác nhận bắt đầu ca để tiếp nhận bệnh nhân.'
})
let shiftTimer
onMounted(async () => {
  shiftTimer = setInterval(() => { currentTime.value = new Date() }, 1000)
  axios.get('/thuoc').then(res => {
    medicineDirectory.value = res.data.map(t => ({ name: t.tenThuoc, unit: t.donViTinh, use: '', available: t.soLuongKhaDung }))
  }).catch(err => console.error('Lỗi tải danh sách thuốc:', err))
  try {
    const user = JSON.parse(localStorage.getItem('currentUser') || 'null')
    if (!user) throw new Error('Vui lòng đăng nhập lại để kiểm tra ca làm.')
    const res = await axios.get('/bac-si')
    const doctor = res.data.find(d => String(d.taiKhoan?.id ?? d.maTaiKhoan) === String(user.id))
    if (!doctor) throw new Error('Không tìm thấy lịch của tài khoản bác sĩ hiện tại.')
    const result = await axios.get(`/ca-lam-viec/doctor/${doctor.id}`)
    shifts.value = result.data
  } catch (error) {
    shiftError.value = error.response?.data?.message || error.message || 'Không tải được ca làm. Vui lòng tải lại trang.'
  } finally {
    shiftLoading.value = false
  }
})
onUnmounted(() => clearInterval(shiftTimer))

async function startShift() {
  currentTime.value = new Date()
  if (!canStartShift.value || startingShift.value) return
  const shift = shiftData.value
  startingShift.value = true
  try {
    const response = await axios.put(`/ca-lam-viec/${shift.id}`, {
      maBacSi: shift.maBacSi, ngayLam: shift.ngayLam, caLam: shift.caLam,
      maPhong: shift.maPhong, trangThai: 'DANG_KHAM'
    })
    Object.assign(shift, response.data)
    alert('Đã bắt đầu ca làm.')
  } catch (error) {
    alert(error.response?.data?.message || 'Không thể bắt đầu ca làm.')
  } finally {
    startingShift.value = false
  }
}


/* ========== QUEUE COMPUTED ========== */
const lane1Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 1').sort((a, b) => a.stt - b.stt))
const lane2Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 2').sort((a, b) => a.stt - b.stt))
const currentPatient = computed(() => props.bookings.find(b => b.status === 'Đang khám' || b.status === 'Đang đọc KQ'))
const doneToday = computed(() => props.bookings.filter(b => b.status === 'Đã khám').length)
const pendingEditPatients = computed(() => props.bookings.filter(b => b.status === 'Yêu cầu sửa đơn'))

const currentPatientHistory = computed(() => {
  if (!currentPatient.value) return []
  const name = currentPatient.value.fullName.toLowerCase().trim()
  return props.medicalHistory.filter(h => h.patient.toLowerCase().trim() === name)
})

const selectedMedAvailable = computed(() => {
  const found = medicineDirectory.value.find(m => m.name === selectedMedicine.value)
  return found ? (found.available ?? 999) : 999
})

/* ========== ACTIONS ========== */
function onMedicineChange() {
  const found = medicineDirectory.value.find(m => m.name === selectedMedicine.value)
  if (found) {
    medicineUse.value = found.use
    if (medicineQty.value > (found.available ?? 999)) {
      medicineQty.value = Math.max(1, found.available ?? 1)
    }
  }
}

function addMedicine() {
  if (!selectedMedicine.value) return
  const found = medicineDirectory.value.find(m => m.name === selectedMedicine.value)
  const unit = found ? found.unit : 'Viên'
  const maxAvailable = found ? (found.available ?? 9999) : 9999

  if (medicineQty.value <= 0) {
    alert('Số lượng thuốc phải lớn hơn 0!')
    return
  }

  if (medicineQty.value > maxAvailable) {
    alert(`❌ Thuốc "${selectedMedicine.value}" chỉ còn tồn khả dụng ${maxAvailable} ${unit}. Bác sĩ không thể kê quá số lượng này!`)
    return
  }

  const existing = prescriptionList.value.find(p => p.name === selectedMedicine.value)
  if (existing) {
    if (existing.qty + medicineQty.value > maxAvailable) {
      alert(`❌ Tổng số lượng thuốc "${selectedMedicine.value}" trong đơn (${existing.qty + medicineQty.value}) vượt quá tồn khả dụng (${maxAvailable} ${unit})!`)
      return
    }
    existing.qty += medicineQty.value
    existing.use = medicineUse.value || existing.use
  } else {
    prescriptionList.value.push({
      name: selectedMedicine.value,
      qty: medicineQty.value,
      unit: unit,
      use: medicineUse.value
    })
  }

  selectedMedicine.value = ''
  medicineQty.value = 10
  medicineUse.value = ''
}

function removeMedicine(index) {
  prescriptionList.value.splice(index, 1)
}

function resetExamState() {
  diagnose.value = ''
  clinicalNotes.value = ''
  prescriptionList.value = []
  subclinicals.value = { bloodTest: false, xray: false, ultrasound: false, ctscan: false }
  editingPrescriptionCode.value = ''
}

async function callPatient(p) {
  if (currentPatient.value) {
    if (!await confirm(`Bác sĩ đang khám cho bệnh nhân ${currentPatient.value.fullName}. Bạn có chắc chắn muốn tạm dừng và khám bệnh nhân ${p.fullName}?`)) {
      return
    }
  }

  try {
    await axios.put(`/dieu-duong/chuyen-lan-kham/${p.id}?trangThai=DANG_KHAM`);
    
    const updatedBookings = props.bookings.map(b => {
      if (b.id === p.id) {
        return { ...b, status: b.status === 'Làn 2' ? 'Đang đọc KQ' : 'Đang khám' }
      }
      if (b.status === 'Đang khám') {
        return { ...b, status: 'Làn 1' }
      }
      if (b.status === 'Đang đọc KQ') {
        return { ...b, status: 'Làn 2' }
      }
      return b
    })
    emit('update-bookings', updatedBookings)
    resetExamState()
  } catch (err) {
    console.error('Lỗi khi gọi khám bệnh nhân:', err)
    alert('Không thể gọi khám bệnh nhân. Vui lòng thử lại.')
  }
}

function sendForTests() {
  if (!currentPatient.value) return
  const anySelected = subclinicals.value.bloodTest || subclinicals.value.xray || subclinicals.value.ultrasound || subclinicals.value.ctscan
  if (!anySelected) {
    alert('Vui lòng chọn ít nhất một chỉ định cận lâm sàng!')
    return
  }

  const ordered = []
  if (subclinicals.value.bloodTest) ordered.push('bloodTest')
  if (subclinicals.value.xray) ordered.push('xray')
  if (subclinicals.value.ultrasound) ordered.push('ultrasound')
  if (subclinicals.value.ctscan) ordered.push('ctscan')

  const serviceNames = ordered.map(t => getTestName(t)).join(',')
  axios.put(`/dieu-duong/chuyen-lan-kham/${currentPatient.value.id}?trangThai=DANG_XET_NGHIEM&lanKham=DANG_XET_NGHIEM&danhSachDichVu=${encodeURIComponent(serviceNames)}`)
    .then(() => {
      const updatedBookings = props.bookings.map(b => {
        if (b.id === currentPatient.value.id) {
          return {
            ...b,
            status: 'Đi xét nghiệm',
            testOrdered: ordered,
            testSentAt: Date.now()
          }
        }
        return b
      })
      emit('update-bookings', updatedBookings)
      alert(`📋 Đã gửi bệnh nhân ${currentPatient.value.fullName} đi xét nghiệm: ${ordered.map(t => getTestName(t)).join(', ')}.\nBN đã được chuyển vào mục "Bệnh nhân đang đi xét nghiệm". Khi có kết quả, Điều dưỡng sẽ bấm chuyển lên Làn 2.`)
      resetExamState()
    })
    .catch(err => {
      console.error('Lỗi chỉ định xét nghiệm:', err)
      alert(err.response?.data?.message || 'Không thể cập nhật trạng thái chỉ định xét nghiệm!')
    })
}

function getTestName(key) {
  const map = { bloodTest: 'Xét nghiệm máu', xray: 'X-Quang', ultrasound: 'Siêu âm', ctscan: 'CT-Scanner' }
  return map[key] || key
}

async function loadPrescriptionForEdit(p) {
  if (currentPatient.value) {
    if (!await confirm(`Bác sĩ đang khám cho bệnh nhân ${currentPatient.value.fullName}. Bạn có muốn tạm dừng để sửa đơn cho bệnh nhân ${p.fullName} không?`)) {
      return
    }
  }

  // Tải chi tiết đơn thuốc từ Backend database
  editingPrescriptionCode.value = p.prescriptionCode
  try {
    const resDetails = await axios.get(`/don-thuoc/${p.prescriptionCode}/chi-tiet`)
    prescriptionList.value = resDetails.data.map(d => ({
      id: d.id,
      name: d.medicine?.tenThuoc || d.medicine?.name || '',
      qty: d.soLuong || 0,
      unit: d.medicine?.donViTinh || 'Viên',
      use: d.lieuDung || ''
    }))
  } catch (err) {
    console.error('Lỗi tải chi tiết đơn thuốc:', err)
  }

  const updatedBookings = props.bookings.map(b => {
    if (b.id === p.id) {
      return { ...b, status: 'Đang khám' }
    }
    if (b.status === 'Đang khám') {
      return { ...b, status: 'Làn 1' }
    }
    if (b.status === 'Đang đọc KQ') {
      return { ...b, status: 'Làn 2' }
    }
    return b
  })

  emit('update-bookings', updatedBookings)
  alert(`📂 Đã tải đơn thuốc của bệnh nhân ${p.fullName} (Đơn thuốc: ${editingPrescriptionCode.value}) vào bảng làm việc. Vui lòng điều chỉnh đơn thuốc và lưu lại.`)
}

function finishDirect() {
  if (!diagnose.value.trim()) {
    alert('Vui lòng nhập chẩn đoán bệnh!')
    return
  }
  completeExamination()
}

function finishWithResults() {
  if (!diagnose.value.trim()) {
    alert('Vui lòng nhập chẩn đoán bệnh!')
    return
  }
  completeExamination()
}

async function completeExamination() {
  const patient = currentPatient.value
  if (!patient) return

  try {
    if (patient.isPrescriptionEdit) {
      // 1. Cập nhật trạng thái đơn về 'CHO_PHAT_THUOC' trên API
      await axios.put(`/don-thuoc/${patient.prescriptionCode}/trang-thai`, {
        trangThai: 'CHO_PHAT_THUOC'
      })
      alert(`✅ Đã cập nhật và sửa đơn thuốc thành công cho bệnh nhân: ${patient.fullName}.\nTrạng thái đơn: Chờ phát thuốc.`)
    } else {
      const payload = {
        lichHenId: patient.id,
        chanDoan: diagnose.value,
        ghiChu: clinicalNotes.value,
        danhSachThuoc: prescriptionList.value.map(m => ({
          name: m.name,
          qty: m.qty,
          unit: m.unit,
          use: m.use
        }))
      }
      // Gọi API hoàn thành khám
      await axios.post('/lich-hen/hoan-thanh-kham', payload)
      alert(`✅ Đã khám và hoàn thành kê đơn cho bệnh nhân: ${patient.fullName}.`)
    }

    const updatedBookings = props.bookings.map(b => {
      if (b.id === patient.id) {
        return {
          ...b,
          status: 'Đã khám',
          prescriptionCode: patient.prescriptionCode || 'N/A'
        }
      }
      return b
    })

    emit('update-bookings', updatedBookings)
    resetExamState()
  } catch (err) {
    console.error('Lỗi khi hoàn thành khám:', err)
    if (err.response && err.response.data && err.response.data.message) {
      alert(`❌ Lỗi: ${err.response.data.message}`)
    } else {
      alert('❌ Có lỗi xảy ra khi hoàn thành khám/kê đơn!')
    }
  }
}
</script>

<template>
  <div v-if="!shiftStarted" class="p-6 md:p-8 flex flex-col items-center justify-center min-h-[calc(100vh-112px)] bg-white text-center">
    <div class="w-24 h-24 bg-sky-100 text-sky-500 rounded-full flex items-center justify-center mb-6">
      <i class="bi bi-play-circle text-4xl"></i>
    </div>
    <h2 class="text-2xl font-bold text-gray-800 mb-2">Bắt đầu ca làm việc</h2>
    <p class="text-gray-500 mb-8 max-w-md">{{ shiftMessage }}</p>
    <button @click="startShift" :disabled="!canStartShift || startingShift" class="disabled:opacity-50 disabled:cursor-not-allowed px-8 py-3 bg-sky-600 text-white font-bold rounded-xl hover:bg-sky-700 shadow-lg transition-all flex items-center gap-2">
      <i class="bi bi-power"></i> Bắt đầu ca làm ngay
    </button>
  </div>

  <div v-else class="flex flex-col md:flex-row min-h-[calc(100vh-112px)] bg-gray-50">
    <!-- CỘT 1: HÀNG ĐỢI BỆNH NHÂN -->
    <div class="w-72 bg-white border-r border-gray-150 flex flex-col shrink-0">
      <div class="p-4 border-b border-gray-100 flex items-center justify-between">
        <h3 class="font-bold text-gray-800 flex items-center gap-1.5 text-xs uppercase tracking-wider">
          <i class="bi bi-people-fill text-blue-600"></i>
          Hàng đợi bệnh nhân
        </h3>
        <span class="bg-blue-50 text-blue-600 text-[10px] font-bold px-2 py-0.5 rounded-full">
          {{ lane1Queue.length + lane2Queue.length }} đợi
        </span>
      </div>

      <div class="flex-1 overflow-y-auto p-3 space-y-4">
        <!-- Lane 1 Mini -->
        <div>
          <div class="flex items-center gap-1.5 mb-2">
            <span class="w-5 h-5 rounded-md bg-blue-600 text-white flex items-center justify-center text-[10px] font-black">1</span>
            <span class="text-[11px] font-bold text-blue-700">Khám mới ({{ lane1Queue.length }})</span>
          </div>
          <div class="space-y-1.5">
            <div v-for="p in lane1Queue" :key="p.id" @click="callPatient(p)" class="p-2.5 bg-blue-50 rounded-xl border border-blue-100 text-[11px] cursor-pointer hover:bg-blue-100 hover:border-blue-300 transition-colors">
              <div class="font-bold text-gray-800">{{ p.fullName }}</div>
              <div class="text-blue-500 text-[10px]">STT {{ p.stt }} • {{ p.department }}</div>
            </div>
            <div v-if="lane1Queue.length === 0" class="text-center py-3 text-[10px] text-gray-300">Trống</div>
          </div>
        </div>

        <!-- Lane 2 Mini -->
        <div>
          <div class="flex items-center gap-1.5 mb-2">
            <span class="w-5 h-5 rounded-md bg-emerald-600 text-white flex items-center justify-center text-[10px] font-black">2</span>
            <span class="text-[11px] font-bold text-emerald-700">Có kết quả ({{ lane2Queue.length }})</span>
          </div>
          <div class="space-y-1.5">
            <div v-for="p in lane2Queue" :key="p.id" @click="callPatient(p)" class="p-2.5 bg-emerald-50 rounded-xl border border-emerald-100 text-[11px] cursor-pointer hover:bg-emerald-100 hover:border-emerald-300 transition-colors">
              <div class="font-bold text-gray-800">{{ p.fullName }}</div>
              <div class="text-emerald-500 text-[10px]">STT {{ p.stt }} • Có KQ XN</div>
            </div>
            <div v-if="lane2Queue.length === 0" class="text-center py-3 text-[10px] text-gray-300">Trống</div>
          </div>
        </div>
      </div>

      <!-- Done count -->
      <div class="p-3 border-t border-gray-100 bg-gray-50/50">
        <div class="text-center">
          <span class="text-[10px] text-gray-400 font-bold uppercase">Đã khám hôm nay</span>
          <span class="text-xl font-black text-gray-600 block">{{ doneToday }}</span>
        </div>
      </div>
    </div>

    <!-- EXAMINATION WORKSPACE -->
    <div class="flex-1 p-6 md:p-8 overflow-y-auto bg-gray-50">

      <!-- PENDING EDIT REQUESTS BANNER -->
      <div v-if="pendingEditPatients.length > 0" class="bg-rose-50 border border-rose-200 rounded-3xl p-5 mb-6 animate-pulse">
        <h3 class="text-sm font-bold text-rose-800 mb-3 flex items-center gap-2">
          <i class="bi bi-exclamation-triangle-fill text-rose-600"></i>
          Có {{ pendingEditPatients.length }} đơn thuốc bị Dược sĩ trả về yêu cầu sửa lại (do thiếu thuốc thực tế):
        </h3>
        <div class="space-y-2">
          <div v-for="p in pendingEditPatients" :key="p.id" class="p-3.5 bg-white rounded-2xl border border-rose-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs">
            <div>
              <p class="font-bold text-gray-855">{{ p.fullName }} <span class="font-mono text-blue-600 font-bold bg-blue-50 px-2 py-0.5 rounded-sm ml-1">({{ p.prescriptionCode }})</span></p>
              <p class="text-rose-600 font-semibold mt-1"><i class="bi bi-exclamation-circle mr-1"></i>Lý do trả: {{ p.needEditReason || 'Thiếu thuốc thực tế tại quầy' }}</p>
              <p class="text-gray-400 text-[10px] mt-0.5">Triệu chứng ban đầu: {{ p.symptoms }}</p>
            </div>
            <button @click="loadPrescriptionForEdit(p)" class="py-1.5 px-3.5 bg-rose-600 hover:bg-rose-700 text-white font-bold rounded-xl transition-colors flex items-center gap-1 shrink-0">
              <i class="bi bi-pencil-square"></i> Tiến hành sửa đơn
            </button>
          </div>
        </div>
      </div>

      <!-- NO PATIENT -->
      <div v-if="!currentPatient" class="flex flex-col items-center justify-center h-full text-center py-20">
        <div class="w-28 h-28 bg-gray-100 rounded-full flex items-center justify-center mb-6">
          <i class="bi bi-person-workspace text-5xl text-gray-300"></i>
        </div>
        <h2 class="text-2xl font-black text-gray-300">Chưa có bệnh nhân</h2>
        <p class="text-sm text-gray-400 mt-2 max-w-md">Điều dưỡng sẽ gọi bệnh nhân tiếp theo vào phòng khám.<br/>Hàng đợi hiện tại: <strong class="text-blue-600">{{ lane1Queue.length }} Làn 1</strong> • <strong class="text-emerald-600">{{ lane2Queue.length }} Làn 2</strong></p>
      </div>

      <!-- HAS PATIENT -->
      <div v-else class="space-y-6">

        <!-- Patient Info Banner -->
        <div class="rounded-3xl p-6 shadow-lg text-white" :class="currentPatient.status === 'Đang đọc KQ' ? 'bg-linear-to-r/srgb from-emerald-600 to-teal-700' : 'bg-linear-to-r/srgb from-blue-600 to-indigo-700'">
          <div class="flex items-start justify-between">
            <div>
              <span class="text-xs font-bold uppercase opacity-80 tracking-wider flex items-center gap-1.5">
                <span class="w-5 h-5 rounded-md bg-white/20 flex items-center justify-center text-[10px] font-black">{{ currentPatient.status === 'Đang đọc KQ' ? '2' : '1' }}</span>
                {{ currentPatient.status === 'Đang đọc KQ' ? 'Làn 2 — Đọc kết quả & Kê đơn' : 'Làn 1 — Khám lâm sàng mới' }}
              </span>
              <h2 class="text-2xl font-black mt-2">{{ currentPatient.fullName }}</h2>
              <div class="flex flex-wrap gap-2 mt-2 text-xs">
                <span class="bg-white/20 px-2.5 py-1 rounded-lg font-bold">STT: {{ currentPatient.stt }}</span>
                <span class="bg-white/20 px-2.5 py-1 rounded-lg font-bold">{{ currentPatient.gender }}</span>
                <span class="bg-white/20 px-2.5 py-1 rounded-lg font-bold">{{ currentPatient.department }}</span>
                <span class="bg-white/20 px-2.5 py-1 rounded-lg font-bold">{{ currentPatient.code }}</span>
              </div>
            </div>
            <div class="text-right shrink-0">
              <div class="text-xs opacity-70">Giờ khám</div>
              <div class="text-lg font-black">{{ currentPatient.timeSlot }}</div>
            </div>
          </div>
          <div class="mt-4 p-3 bg-white/10 rounded-xl">
            <span class="text-[10px] uppercase font-bold opacity-60 block mb-1">Lý do khám / Triệu chứng</span>
            <p class="text-sm font-semibold leading-relaxed">{{ currentPatient.symptoms }}</p>
          </div>
        </div>

        <!-- Workspaces and Patient History Layout -->
        <div class="grid grid-cols-1 xl:grid-cols-3 gap-6 items-start">
          
          <!-- Left Column: Current Exam Workspace (Takes 2/3 width) -->
          <div class="xl:col-span-2 space-y-6">
            <!-- ===== LANE 1 WORKSPACE: KHÁM MỚI ===== -->
            <div v-if="currentPatient.status === 'Đang khám'" class="space-y-6">

              <!-- Clinical Notes -->
              <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs">
                <h3 class="text-base font-bold text-gray-800 mb-3 flex items-center gap-2"><i class="bi bi-clipboard2-pulse text-blue-600"></i>Ghi chú lâm sàng</h3>
                <textarea v-model="clinicalNotes" rows="3" placeholder="Ghi chú khám lâm sàng: huyết áp, nhịp tim, nghe phổi, khám bụng..." class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-blue-200 text-sm resize-none"></textarea>
              </div>

              <!-- Subclinical Orders -->
              <section class="rounded-3xl border border-slate-200 bg-white p-5 shadow-xs sm:p-6" aria-labelledby="clinical-orders-title">
                <div class="mb-5 flex flex-wrap items-center justify-between gap-3">
                  <h3 id="clinical-orders-title" class="flex items-center gap-2 text-base font-bold text-slate-800">
                    <i class="bi bi-clipboard2-pulse text-sky-600" aria-hidden="true"></i> Chỉ định cận lâm sàng
                  </h3>
                  <span class="rounded-full bg-sky-50 px-3 py-1 text-xs font-semibold text-sky-700" aria-live="polite">
                    Đã chọn {{ Object.values(subclinicals).filter(Boolean).length }}/4
                  </span>
                </div>
                <div class="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <label v-for="service in clinicalServices" :key="service.key"
                    class="flex cursor-pointer items-center gap-3 rounded-2xl border p-4 transition-colors focus-within:ring-2 focus-within:ring-sky-400 focus-within:ring-offset-2"
                    :class="subclinicals[service.key] ? 'border-sky-500 bg-sky-50' : 'border-slate-200 bg-white hover:border-sky-300 hover:bg-slate-50'">
                    <span class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-lg"
                      :class="subclinicals[service.key] ? 'bg-sky-600 text-white' : 'bg-slate-100 text-slate-500'">
                      <i :class="['bi', service.icon]" aria-hidden="true"></i>
                    </span>
                    <span class="min-w-0 flex-1">
                      <span class="block text-sm font-semibold text-slate-800">{{ service.name }}</span>
                      <span class="mt-1 block text-xs leading-5 text-slate-500">{{ service.description }}</span>
                    </span>
                    <input type="checkbox" v-model="subclinicals[service.key]" :aria-label="service.name"
                      class="h-4 w-4 shrink-0 accent-sky-600" />
                  </label>x
                </div>
                <div class="mt-5 flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 pt-4">
                  <p class="max-w-xs text-xs leading-5 text-slate-500">Bệnh nhân chuyển sang thực hiện dịch vụ và trở lại hàng đợi khi có kết quả.</p>
                  <button type="button" @click="sendForTests"
                    class="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-sky-600 px-5 py-3 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-sky-700 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-sky-600 sm:w-auto">
                    <i class="bi bi-send" aria-hidden="true"></i> Gửi chỉ định
                  </button>
                </div>
              </section>
              <!-- OR: Diagnose directly (no tests) -->
              <div class="bg-white p-6 rounded-3xl border-2 border-dashed border-sky-200 shadow-xs">
                <h3 class="text-base font-bold text-gray-800 mb-1 flex items-center gap-2"><i class="bi bi-lightning text-amber-500"></i>Hoặc: Chẩn đoán trực tiếp (không cần XN)</h3>
                <p class="text-xs text-gray-400 mb-4">Nếu triệu chứng rõ ràng, bác sĩ có thể chẩn đoán và kê đơn ngay mà không cần gửi đi xét nghiệm.</p>

                <div class="space-y-4">
                  <div>
                    <label class="block text-sm font-semibold text-gray-700 mb-1.5">Chẩn đoán bệnh *</label>
                    <textarea v-model="diagnose" rows="2" placeholder="VD: Tăng huyết áp vô căn độ 1, suy nhược cơ thể..." class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-sky-200 text-sm resize-none"></textarea>
                  </div>
                  <!-- Prescription -->
                  <div>
                    <label class="block text-sm font-semibold text-gray-700 mb-1.5">Kê đơn thuốc</label>
                    <div class="flex gap-2 flex-wrap items-center">
                      <select v-model="selectedMedicine" @change="onMedicineChange" class="flex-1 min-w-[200px] px-3 py-2 rounded-xl border border-gray-200 text-sm focus:outline-hidden">
                        <option value="">-- Chọn thuốc --</option>
                        <option v-for="m in medicineDirectory" :key="m.name" :value="m.name" :disabled="m.available <= 0">
                          {{ m.name }} (Tồn khả dụng: {{ m.available }} {{ m.unit }}) {{ m.available <= 0 ? '— ⛔ Hết hàng' : '' }}
                        </option>
                      </select>
                      <input v-model.number="medicineQty" type="number" min="1" :max="selectedMedAvailable" class="w-20 px-3 py-2 rounded-xl border border-gray-200 text-sm text-center focus:outline-hidden" />
                      <input v-model="medicineUse" type="text" placeholder="Cách dùng..." class="flex-1 min-w-[200px] px-3 py-2 rounded-xl border border-gray-200 text-sm focus:outline-hidden" />
                      <button @click="addMedicine" class="py-2 px-4 bg-sky-600 hover:bg-sky-700 text-white text-sm font-bold rounded-xl">+ Thêm</button>
                    </div>
                  </div>
                  <div v-if="prescriptionList.length" class="bg-gray-50 p-4 rounded-xl border space-y-2">
                    <div v-for="(m, i) in prescriptionList" :key="i" class="flex items-center justify-between text-sm">
                      <span class="font-semibold text-gray-700">{{ i + 1 }}. {{ m.name }} — {{ m.qty }} {{ m.unit }}</span>
                      <div class="flex items-center gap-2">
                        <span class="text-xs text-gray-400 italic">{{ m.use }}</span>
                        <button @click="removeMedicine(i)" class="text-rose-500 hover:text-rose-700"><i class="bi bi-x-circle"></i></button>
                      </div>
                    </div>
                  </div>
                  <button @click="finishDirect" class="py-3 px-6 bg-sky-700 hover:bg-sky-800 text-white font-bold text-sm rounded-xl shadow-sm transition-all flex items-center gap-2">
                    <i class="bi bi-check-circle"></i> Hoàn thành khám & Kê đơn
                  </button>
                </div>
              </div>
            </div>

            <!-- ===== LANE 2 WORKSPACE: ĐỌC KẾT QUẢ & KÊ ĐƠN ===== -->
            <div v-else-if="currentPatient.status === 'Đang đọc KQ'" class="space-y-6">

              <!-- Test Results -->
              <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs">
                <h3 class="text-base font-bold text-gray-800 mb-4 flex items-center gap-2"><i class="bi bi-file-earmark-medical text-emerald-600"></i>Kết quả cận lâm sàng</h3>
                <div class="space-y-3" v-if="currentPatient.testResults">
                  <div v-if="currentPatient.testResults.bloodTest" class="p-4 bg-red-50 rounded-2xl border border-red-100">
                    <h4 class="text-sm font-bold text-red-800 mb-1">🩸 Xét nghiệm máu</h4>
                    <p class="text-sm text-gray-700 leading-relaxed">{{ currentPatient.testResults.bloodTest }}</p>
                  </div>
                  <div v-if="currentPatient.testResults.xray" class="p-4 bg-blue-50 rounded-2xl border border-blue-100">
                    <h4 class="text-sm font-bold text-blue-800 mb-1">📷 X-Quang / Điện tim</h4>
                    <p class="text-sm text-gray-700 leading-relaxed">{{ currentPatient.testResults.xray }}</p>
                  </div>
                  <div v-if="currentPatient.testResults.ultrasound" class="p-4 bg-amber-50 rounded-2xl border border-amber-100">
                    <h4 class="text-sm font-bold text-amber-800 mb-1">🔊 Siêu âm</h4>
                    <p class="text-sm text-gray-700 leading-relaxed">{{ currentPatient.testResults.ultrasound }}</p>
                  </div>
                  <div v-if="currentPatient.testResults.ctscan" class="p-4 bg-purple-50 rounded-2xl border border-purple-100">
                    <h4 class="text-sm font-bold text-purple-800 mb-1">🧠 CT-Scanner</h4>
                    <p class="text-sm text-gray-700 leading-relaxed">{{ currentPatient.testResults.ctscan }}</p>
                  </div>
                </div>
                <div v-else class="p-4 bg-gray-50 rounded-xl text-center text-sm text-gray-400">Không có kết quả cận lâm sàng đính kèm.</div>
              </div>

              <!-- Diagnose & Prescribe -->
              <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-xs space-y-4">
                <h3 class="text-base font-bold text-gray-800 flex items-center gap-2"><i class="bi bi-prescription2 text-emerald-600"></i>Chẩn đoán & Kê đơn thuốc</h3>
                <div>
                  <label class="block text-sm font-semibold text-gray-700 mb-1.5">Chẩn đoán bệnh *</label>
                  <textarea v-model="diagnose" rows="3" placeholder="VD: Rối loạn lipid máu, tăng huyết áp. Cần theo dõi định kỳ..." class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-emerald-200 text-sm resize-none"></textarea>
                </div>
                <div>
                  <label class="block text-sm font-semibold text-gray-700 mb-1.5">Ghi chú thêm</label>
                  <textarea v-model="clinicalNotes" rows="2" placeholder="Lời dặn bệnh nhân, chế độ ăn uống, tái khám..." class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-emerald-200 text-sm resize-none"></textarea>
                </div>
                <div>
                  <label class="block text-sm font-semibold text-gray-700 mb-1.5">Kê đơn thuốc</label>
                  <div class="flex gap-2 flex-wrap items-center">
                    <select v-model="selectedMedicine" @change="onMedicineChange" class="flex-1 min-w-[200px] px-3 py-2 rounded-xl border border-gray-200 text-sm focus:outline-hidden">
                      <option value="">-- Chọn thuốc --</option>
                      <option v-for="m in medicineDirectory" :key="m.name" :value="m.name" :disabled="m.available <= 0">
                        {{ m.name }} (Tồn khả dụng: {{ m.available }} {{ m.unit }}) {{ m.available <= 0 ? '— ⛔ Hết hàng' : '' }}
                      </option>
                    </select>
                    <input v-model.number="medicineQty" type="number" min="1" :max="selectedMedAvailable" class="w-20 px-3 py-2 rounded-xl border border-gray-200 text-sm text-center focus:outline-hidden" />
                    <input v-model="medicineUse" type="text" placeholder="Cách dùng..." class="flex-1 min-w-[200px] px-3 py-2 rounded-xl border border-gray-200 text-sm focus:outline-hidden" />
                    <button @click="addMedicine" class="py-2 px-4 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-bold rounded-xl">+ Thêm</button>
                  </div>
                </div>
                <div v-if="prescriptionList.length" class="bg-gray-50 p-4 rounded-xl border space-y-2">
                  <div v-for="(m, i) in prescriptionList" :key="i" class="flex items-center justify-between text-sm">
                    <span class="font-semibold text-gray-700">{{ i + 1 }}. {{ m.name }} — {{ m.qty }} {{ m.unit }}</span>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-400 italic">{{ m.use }}</span>
                      <button @click="removeMedicine(i)" class="text-rose-500 hover:text-rose-700"><i class="bi bi-x-circle"></i></button>
                    </div>
                  </div>
                </div>
                <button @click="finishWithResults" class="py-3 px-6 bg-emerald-700 hover:bg-emerald-800 text-white font-bold text-sm rounded-xl shadow-sm transition-all flex items-center gap-2">
                  <i class="bi bi-check-circle"></i> Hoàn thành khám & Kê đơn
                </button>
              </div>
            </div>
          </div>

          <!-- Right Column: Medical History of Current Patient (Takes 1/3 width) -->
          <div class="space-y-6">
            <div class="bg-white p-6 rounded-3xl border border-gray-150 shadow-xs flex flex-col">
              <div class="flex items-center justify-between pb-4 border-b border-gray-100 mb-4">
                <h3 class="text-sm font-bold text-gray-800 flex items-center gap-2">
                  <i class="bi bi-clock-history text-sky-650 text-base"></i>
                  Lịch sử khám bệnh nhân
                </h3>
                <span class="text-[10px] font-bold px-2 py-0.5 bg-sky-50 text-sky-700 rounded-lg">
                  {{ currentPatientHistory.length }} lần khám
                </span>
              </div>

              <!-- History Timeline -->
              <div class="overflow-y-auto max-h-[500px] space-y-4 pr-1">
                <div v-for="(h, idx) in currentPatientHistory" :key="idx" class="relative pl-6 pb-2 border-l border-gray-150 last:pb-0">
                  <!-- Timeline dot -->
                  <span class="absolute left-[-5px] top-1.5 w-2.5 h-2.5 rounded-full bg-sky-500 border border-white"></span>
                  
                  <div class="text-[11px] text-gray-400 font-mono flex items-center justify-between mb-1">
                    <span>{{ h.date }}</span>
                    <span class="font-bold px-1.5 py-0.5 rounded-sm text-[9px]" :class="h.lane === 'Làn 2' ? 'bg-emerald-50 text-emerald-700' : 'bg-blue-50 text-blue-700'">
                      {{ h.lane || 'Làn 1' }}
                    </span>
                  </div>
                  
                  <h4 class="text-xs font-bold text-gray-800">Chẩn đoán: {{ h.diagnose }}</h4>
                  <p class="text-[11px] text-gray-500 mt-1">
                    <strong class="text-gray-655">Bác sĩ:</strong> {{ h.doctor }}
                  </p>
                  <p class="text-[11px] text-gray-650 mt-0.5 italic">
                    <strong class="text-gray-655">Điều trị:</strong> {{ h.treatment }}
                  </p>
                </div>

                <div v-if="currentPatientHistory.length === 0" class="text-center py-8 text-gray-400">
                  <i class="bi bi-file-earmark-medical text-3xl text-gray-300 block mb-2"></i>
                  <p class="text-xs">Chưa có lịch sử khám trước đó trên hệ thống</p>
                </div>
              </div>
            </div>
          </div>

        </div>

      </div>
    </div>
  </div>
</template>
