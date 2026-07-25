<script setup>
import { ref, computed, watch } from 'vue'
import axios from 'axios'

const props = defineProps({
  bookings: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-bookings'])

const activeFilter = ref('Tất cả')
const searchPhone = ref('')

const walkInForm = ref({
  fullName: '',
  gender: 'Nam',
  phone: '',
  address: '',
  department: 'Nội tổng quát',
  doctor: 'Bác sĩ bất kỳ',
  bookingType: 'Khám mới',
  symptoms: 'Đăng ký trực tiếp tại quầy'
})

const departmentOptions = [
  'Tim mạch', 'Nội tổng quát', 'Ngoại khoa',
  'Sản phụ khoa', 'Nhi khoa', 'Mắt'
]

const doctorsMap = {
  'Tim mạch': ['PGS.TS Nguyễn Văn An', 'Bác sĩ bất kỳ'],
  'Nội tổng quát': ['ThS.BS Trần Văn Bình', 'Bác sĩ bất kỳ'],
  'Ngoại khoa': ['GS.TS Lê Hoàng Minh', 'Bác sĩ bất kỳ'],
  'Sản phụ khoa': ['TS.BS Trần Thị Mai', 'Bác sĩ bất kỳ'],
  'Nhi khoa': ['ThS.BS Phạm Thùy Linh', 'Bác sĩ bất kỳ'],
  'Mắt': ['TS.BS Lê Thị Lan', 'Bác sĩ bất kỳ']
}

const walkInDoctors = computed(() => {
  return doctorsMap[walkInForm.value.department] || []
})

// Auto update default doctor when department changes
watch(() => walkInForm.value.department, (newDept) => {
  const list = doctorsMap[newDept] || []
  walkInForm.value.doctor = list.length > 0 ? list[0] : 'Bác sĩ bất kỳ'
})

const filteredCheckinList = computed(() => {
  return props.bookings.filter(item => {
    if (item.status !== 'Đặt lịch') return false
    if (activeFilter.value === 'Đã thanh toán' && item.paymentStatus !== 'Đã thanh toán') return false
    if (activeFilter.value === 'Chưa thanh toán' && item.paymentStatus !== 'Chưa thanh toán') return false
    if (searchPhone.value.trim() && !item.phone.includes(searchPhone.value.trim())) return false
    return true
  })
})

function getRoomByDept(dept) {
  switch (dept) {
    case 'Tim mạch': return 'Phòng 101'
    case 'Nội tổng quát': return 'Phòng 201'
    case 'Ngoại khoa': return 'Phòng 202'
    case 'Sản phụ khoa': return 'Phòng 203'
    case 'Nhi khoa': return 'Phòng 204'
    case 'Mắt': return 'Phòng 205'
    default: return 'Phòng 101'
  }
}

async function refreshAndEmitBookings() {
  try {
    const res = await axios.get('http://localhost:8080/api/lich-hen/today')
    const mapped = res.data.map(lh => {
      const isPaid = lh.soThuTu != null || lh.trangThai === 'DA_XAC_NHAN';
      const paymentStatus = isPaid ? 'Đã thanh toán' : 'Chưa thanh toán';

      let status = 'Đặt lịch';
      if (lh.trangThai === 'DA_HUY') {
        status = 'Đã hủy';
      } else if (lh.soThuTuTrangThai === 'CHO_GOI') {
        const localMatch = props.bookings.find(b => b.id === lh.id)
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
        testOrdered: props.bookings.find(b => b.id === lh.id)?.testOrdered || [],
        testSentAt: props.bookings.find(b => b.id === lh.id)?.testSentAt || null,
        testResults: props.bookings.find(b => b.id === lh.id)?.testResults || null
      }
    })
    emit('update-bookings', mapped)
  } catch (err) {
    console.error('Lỗi khi tải lại dữ liệu tiếp đón:', err)
  }
}

async function collectPayment(id) {
  try {
    await axios.put(`http://localhost:8080/api/lich-hen/${id}/pay`)
    alert('✅ Đã thu viện phí thành công!')
    await refreshAndEmitBookings()
  } catch (err) {
    alert(err.response?.data?.message || 'Có lỗi khi thực hiện thu phí!')
  }
}

async function checkInOnlinePatient(id) {
  try {
    const res = await axios.put(`http://localhost:8080/api/lich-hen/${id}/checkin`)
    alert(`✅ Tiếp nhận thành công! BN: ${res.data.patientName} - STT: ${res.data.soThuTu} - Phòng: ${res.data.phongKham}`)
    await refreshAndEmitBookings()
  } catch (err) {
    alert(err.response?.data?.message || 'Có lỗi khi tiếp nhận bệnh nhân!')
  }
}

async function collectPaymentAndCheckIn(id) {
  try {
    const res = await axios.put(`http://localhost:8080/api/lich-hen/${id}/checkin`)
    alert(`✅ Thu phí & Tiếp nhận thành công! BN: ${res.data.patientName} - STT: ${res.data.soThuTu} - Phòng: ${res.data.phongKham}`)
    await refreshAndEmitBookings()
  } catch (err) {
    alert(err.response?.data?.message || 'Có lỗi khi thu phí và tiếp nhận!')
  }
}

async function cancelAppointment(id) {
  if (confirm('Bạn có chắc chắn muốn hủy lịch khám này?')) {
    try {
      await axios.put(`http://localhost:8080/api/lich-hen/${id}/cancel`)
      alert('Đã hủy lịch khám thành công!')
      await refreshAndEmitBookings()
    } catch (err) {
      alert(err.response?.data?.message || 'Có lỗi khi hủy lịch khám!')
    }
  }
}

function handleWalkInSubmit() {
  const f = walkInForm.value
  if (!f.fullName || !f.phone || !f.department) {
    alert('Vui lòng điền các thông tin bắt buộc (*)!')
    return
  }
  
  const randomCode = 'BV-' + Math.floor(100000 + Math.random() * 900000)
  const room = getRoomByDept(f.department)
  
  const list = [...props.bookings]
  const deptBookings = list.filter(b => b.department === f.department && b.status !== 'Đặt lịch' && b.status !== 'Đã hủy')
  const maxSTT = deptBookings.reduce((max, b) => b.stt > max ? b.stt : max, 0)
  const stt = maxSTT + 1
  
  const newBooking = {
    id: Date.now(),
    code: randomCode,
    stt: stt,
    fullName: f.fullName,
    gender: f.gender,
    phone: f.phone,
    email: 'Không có (Tại quầy)',
    address: f.address || 'Không có',
    department: f.department,
    doctor: f.doctor || 'Bác sĩ bất kỳ',
    date: new Date().toISOString().split('T')[0],
    timeSlot: 'Hành chính (Tại quầy)',
    symptoms: f.symptoms || 'Khám tổng quát tại quầy',
    bookingType: f.bookingType,
    paymentMethod: 'Tại quầy',
    paymentStatus: 'Đã thanh toán',
    status: 'Chờ khám',
    room: room
  }
  
  const updatedList = [newBooking, ...props.bookings]
  emit('update-bookings', updatedList)
  alert(`✅ Đăng ký khám tại chỗ thành công!\nBệnh nhân: ${f.fullName}\nSTT: ${stt} — Phòng: ${room}`)
  
  // Reset form
  walkInForm.value = {
    fullName: '',
    gender: 'Nam',
    phone: '',
    address: '',
    department: 'Nội tổng quát',
    doctor: 'Bác sĩ bất kỳ',
    bookingType: 'Khám mới',
    symptoms: 'Đăng ký trực tiếp tại quầy'
  }
}
</script>

<template>
  <div class="grid grid-cols-1 xl:grid-cols-3 gap-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <!-- PENDING ONLINE BOOKINGS LIST -->
    <div class="xl:col-span-2 bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden flex flex-col">
      <div class="p-6 border-b border-gray-100 bg-gray-50/50">
        <h3 class="text-base font-black text-gray-800 flex items-center"><i class="bi bi-laptop mr-2 text-indigo-600"></i>Hàng đợi tiếp đón (Đăng ký trực tuyến)</h3>
        <p class="text-xs text-gray-400 mt-1">Xác nhận và cấp phòng khám/số thứ tự cho bệnh nhân đã đăng ký online.</p>
        
        <div class="mt-4 flex flex-col md:flex-row items-center justify-between gap-4">
          <div class="flex flex-wrap gap-2">
            <button v-for="filter in ['Tất cả', 'Đã thanh toán', 'Chưa thanh toán']" :key="filter" @click="activeFilter = filter" class="px-4 py-2 text-xs font-bold rounded-xl transition-all" :class="activeFilter === filter ? 'bg-indigo-700 text-white shadow-sm' : 'bg-white border text-gray-500 hover:text-gray-700'">{{ filter }}</button>
          </div>
          <div class="relative w-full md:w-72">
            <input v-model="searchPhone" type="text" placeholder="Tìm bằng số điện thoại..." class="w-full pl-10 pr-3 py-2 text-xs rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-indigo-200" />
            <i class="bi bi-search absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400"></i>
          </div>
        </div>
      </div>
      
      <div class="divide-y divide-gray-100 overflow-y-auto max-h-[600px] flex-1">
        <div v-for="b in filteredCheckinList" :key="b.id" class="p-5 flex flex-col lg:flex-row items-start lg:items-center justify-between gap-4 hover:bg-gray-50/30 transition-all">
          <div class="space-y-1.5">
            <div class="flex items-center gap-2 flex-wrap">
              <h4 class="text-sm font-bold text-gray-800">{{ b.fullName }}</h4>
              <span class="text-[10px] bg-gray-100 text-gray-500 font-bold px-2 py-0.5 rounded-full">{{ b.gender }}</span>
              <span class="text-[10px] bg-indigo-50 text-indigo-700 font-bold px-2 py-0.5 rounded">{{ b.code }}</span>
              <span class="text-[10px] font-bold px-2 py-0.5 rounded bg-blue-50 text-blue-700">Đăng ký trước</span>
            </div>
            <p class="text-[11px] text-gray-500">SĐT: <strong>{{ b.phone }}</strong> — Chuyên khoa: <strong>{{ b.department }}</strong></p>
            <p class="text-[11px] text-gray-500">Bác sĩ: {{ b.doctor }} — Hẹn lúc: {{ b.timeSlot }}</p>
            <div class="flex items-center gap-2 text-[11px] mt-1">
              <span class="font-bold flex items-center gap-1" :class="b.paymentStatus === 'Đã thanh toán' ? 'text-emerald-600' : 'text-rose-600'">
                <i class="bi" :class="b.paymentStatus === 'Đã thanh toán' ? 'bi-check-circle-fill' : 'bi-exclamation-circle-fill'"></i>
                {{ b.paymentStatus }}
              </span>
              <span class="text-gray-300">|</span>
              <span class="text-gray-400 italic">"{{ b.symptoms }}"</span>
            </div>
          </div>
          <div class="flex items-center gap-3">
            <div v-if="b.paymentStatus === 'Đã thanh toán'" class="flex flex-col gap-1">
              <button @click="checkInOnlinePatient(b.id)" class="py-2 px-4 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-md transition-all flex items-center gap-1.5">
                <i class="bi bi-check2-square text-sm"></i> Tiếp nhận & Cấp số
              </button>
            </div>
            <div v-else class="flex flex-col gap-1">
              <button @click="collectPaymentAndCheckIn(b.id)" class="py-2 px-4 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-xl shadow-md transition-all flex items-center gap-1.5">
                <i class="bi bi-wallet2 text-sm"></i> Thu phí & Nhận
              </button>
              <button @click="collectPayment(b.id)" class="text-[10px] text-gray-400 hover:text-indigo-650 underline font-semibold text-center mt-0.5">Chỉ thu phí</button>
            </div>
            <button v-if="b.status !== 'Đã hủy'" @click="cancelAppointment(b.id)" class="p-2.5 bg-rose-50 hover:bg-rose-100 text-rose-600 rounded-xl transition-colors" title="Hủy lịch"><i class="bi bi-trash"></i></button>
          </div>
        </div>
        
        <div v-if="filteredCheckinList.length === 0" class="text-center py-16 text-gray-400">
          <i class="bi bi-inbox text-4xl block mb-2 text-gray-300"></i>
          <p class="text-sm font-bold">Không có bệnh nhân đặt lịch chờ tiếp đón</p>
          <p class="text-xs text-gray-300 mt-1">Sử dụng thanh tìm kiếm hoặc thay đổi bộ lọc</p>
        </div>
      </div>
    </div>

    <!-- WALK-IN REGISTRATION FORM -->
    <div class="bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden flex flex-col">
      <div class="p-6 border-b border-gray-100 bg-gray-50/50">
        <h3 class="text-base font-black text-gray-800 flex items-center"><i class="bi bi-person-plus-fill mr-2 text-emerald-600"></i>Đăng ký khám tại quầy</h3>
        <p class="text-xs text-gray-400 mt-1">Nhập thông tin cho bệnh nhân đăng ký trực tiếp tại chỗ.</p>
      </div>
      
      <form @submit.prevent="handleWalkInSubmit" class="p-6 space-y-4 overflow-y-auto max-h-[600px] flex-1">
        <div>
          <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên (*)</label>
          <input v-model="walkInForm.fullName" required type="text" placeholder="Nhập họ và tên..." class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
        </div>
        
        <div class="grid grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <select v-model="walkInForm.gender" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200">
              <option>Nam</option>
              <option>Nữ</option>
            </select>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại (*)</label>
            <input v-model="walkInForm.phone" required type="tel" placeholder="Nhập số điện thoại..." class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
          </div>
        </div>
        
        <div>
          <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
          <input v-model="walkInForm.address" type="text" placeholder="Nhập địa chỉ của bệnh nhân..." class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200" />
        </div>
        
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Chuyên khoa khám (*)</label>
            <select v-model="walkInForm.department" required class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200">
              <option v-for="dept in departmentOptions" :key="dept" :value="dept">{{ dept }}</option>
            </select>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Bác sĩ yêu cầu</label>
            <select v-model="walkInForm.doctor" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200">
              <option v-for="doc in walkInDoctors" :key="doc" :value="doc">{{ doc }}</option>
            </select>
          </div>
        </div>
        
        <div>
          <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Triệu chứng lâm sàng / Lý do khám</label>
          <textarea v-model="walkInForm.symptoms" rows="3" placeholder="Ví dụ: Đau đầu kéo dài, nhức mỏi toàn thân..." class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-200"></textarea>
        </div>
        
        <button type="submit" class="w-full py-3 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl shadow-md transition-all flex items-center justify-center gap-2 mt-4 hover:scale-[1.01] active:scale-[0.99]">
          <i class="bi bi-plus-circle-fill text-lg"></i>
          Đăng ký & Cấp số khám
        </button>
      </form>
    </div>
  </div>
</template>
