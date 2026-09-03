<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import axios from '../../services/api'
import wsService from '../../services/websocket'
import { formatVietnameseDate as formatDate } from '../../utils/dateFormat'

const localBookings = ref([])
const activeFilter = ref('Tất cả')
const searchPhone = ref('')
const selectedDate = ref(new Date().toISOString().split('T')[0])
const loading = ref(false)
let checkinPollTimer = null
let wsUnsubs = []
let bookingRequestSequence = 0

// Toast notification state
const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

function showToast(msg, type = 'success') {
  toast.value = {
    show: true,
    message: msg,
    type: type
  }
  setTimeout(() => {
    toast.value.show = false
  }, 5000)
}

// State phiếu in
const showPrintModal = ref(false)
const printData = ref(null)

const walkInForm = ref({
  fullName: '',
  gender: 'Nam',
  phone: '',
  address: '',
  department: '',
  doctor: 'Bác sĩ bất kỳ',
  bookingType: 'Khám mới',
  symptoms: 'Đăng ký trực tiếp tại quầy'
})

const departmentList = ref([])
const allDoctorList = ref([])

const walkInDoctors = computed(() => {
  let docs = allDoctorList.value
  if (walkInForm.value.department) {
    const selectedDept = departmentList.value.find(d => d.tenKhoa === walkInForm.value.department)
    if (selectedDept) {
      docs = docs.filter(doc => doc.chuyenKhoa === selectedDept.tenKhoa || doc.tenKhoa === selectedDept.tenKhoa)
    }
  }
  return [{ id: 'any', hoTen: 'Bác sĩ bất kỳ theo lịch trực' }, ...docs]
})

onMounted(async () => {
  // Load departments
  try {
    const resKhoa = await axios.get('/khoa')
    departmentList.value = resKhoa.data
    if (departmentList.value.length > 0) {
      walkInForm.value.department = departmentList.value[0].tenKhoa
    }
  } catch (err) {
    console.error('Lỗi khi tải danh mục khoa:', err)
  }

  // Load doctors
  try {
    const resBS = await axios.get('/bac-si')
    allDoctorList.value = resBS.data
  } catch (err) {
    console.error('Lỗi khi tải danh sách bác sĩ:', err)
  }

  loadDieuDuongBookings(true)
  checkinPollTimer = setInterval(() => {
    loadDieuDuongBookings(false)
  }, 5000)

  // Realtime WebSocket subscriptions
  wsUnsubs.push(wsService.subscribe('/topic/dieu-duong', () => { loadDieuDuongBookings(false) }))
  wsUnsubs.push(wsService.subscribe('/topic/xet-nghiem', () => { loadDieuDuongBookings(false) }))
})

onUnmounted(() => {
  if (checkinPollTimer) clearInterval(checkinPollTimer)
  wsUnsubs.forEach(unsub => unsub())
})

// Tra cứu và kiểm tra lịch hẹn đặt trước từ API backend
async function loadDieuDuongBookings(showLoadingIndicator = false) {
  const requestId = ++bookingRequestSequence
  if (showLoadingIndicator) {
    loading.value = true
  }
  try {
    const params = {
      keyword: searchPhone.value.trim() || null,
      ngayHen: selectedDate.value || null
    }
    const res = await axios.get('/dieu-duong/lich-hen', {
      params,
      timeout: 10000
    })
    const mapped = res.data.map(lh => {
      const isPaid = lh.trangThaiThanhToan ? lh.trangThaiThanhToan === 'DA_THANH_TOAN' : (lh.soThuTu != null || lh.trangThai === 'DA_XAC_NHAN');
      const paymentStatus = isPaid ? 'Đã thanh toán' : 'Chưa thanh toán';

      let status = 'Chờ khám';
      if (lh.trangThai === 'DA_HUY') {
        status = 'Đã hủy';
      } else if (lh.soThuTuTrangThai === 'DANG_KHAM') {
        status = 'Đang khám';
      } else if (lh.soThuTuTrangThai === 'HOAN_THANH') {
        status = 'Đã khám';
      } else if (
        lh.soThuTuTrangThai === 'DANG_XET_NGHIEM' || 
        lh.soThuTuTrangThai === 'CHO_XET_NGHIEM' || 
        lh.lanKham === 'DANG_XET_NGHIEM' || 
        lh.lanKham === 'XET_NGHIEM' ||
        lh.lanKham === 'CHO_XET_NGHIEM'
      ) {
        status = 'Đi xét nghiệm';
      } else if (lh.soThuTuTrangThai === 'CHO_GOI') {
        if (lh.lanKham === 'TAI_KHAM' || lh.lanKham === 'DOC_KQ' || lh.lanKham === 'LAN_2') {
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
        isFuture: lh.ngayHen ? lh.ngayHen > new Date().toISOString().split('T')[0] : false,
        room: lh.phongKham || 'Chờ xếp phòng'
      }
    })
    if (requestId === bookingRequestSequence) {
      localBookings.value = mapped
    }
  } catch (err) {
    console.error('Lỗi khi tra cứu danh sách lịch hẹn:', err)
    if (err.response?.status === 401) {
      showToast('Phiên đăng nhập đã hết sau khi backend khởi động lại. Vui lòng đăng nhập lại.', 'error')
    } else if (err.code === 'ECONNABORTED') {
      showToast('Backend phản hồi quá lâu. Vui lòng kiểm tra lại cổng 8080.', 'error')
    } else {
      showToast(err.response?.data?.message || 'Không thể tải lịch hẹn từ backend.', 'error')
    }
  } finally {
    // Polling và WebSocket có thể chạy xen kẽ với thao tác tải tay.
    // Bất kỳ request nào hoàn tất cũng phải giải phóng spinner.
    loading.value = false
  }
}

watch(selectedDate, () => {
  loadDieuDuongBookings(true)
})

const filteredCheckinList = computed(() => {
  return localBookings.value.filter(item => {
    // 0. Bỏ qua các lịch hẹn đã bị hủy
    if (item.status === 'Đã hủy') return false

    // 1. Chỉ hiển thị lịch đúng ngày đang tra cứu
    if (selectedDate.value && item.date !== selectedDate.value) return false

    // 2. Lọc theo trạng thái thanh toán
    if (activeFilter.value === 'Đã thanh toán' && item.paymentStatus !== 'Đã thanh toán') return false
    if (activeFilter.value === 'Chưa thanh toán' && item.paymentStatus !== 'Chưa thanh toán') return false

    // 3. Lọc theo từ khóa tìm kiếm. Tab "Tất cả" vẫn phải hiển thị
    // các lịch đã vào hàng đợi/đang khám/đã khám của ngày được chọn.
    if (searchPhone.value.trim()) {
      const kw = searchPhone.value.trim().toLowerCase()
      const matchesPhone = item.phone.includes(kw)
      const matchesName = item.fullName.toLowerCase().includes(kw)
      const matchesCode = item.code.toLowerCase().includes(kw)
      if (!matchesPhone && !matchesName && !matchesCode) return false
    }
    return true
  })
})

// Chức năng 2: Thu phí khám trực tiếp tại quầy -> Bắt thanh toán mới cấp số & cấp phòng
async function collectPaymentAtCounter(id) {
  try {
    const res = await axios.post(`/dieu-duong/thu-phi/${id}`)
    const data = res.data
    showToast(`✅ Thu phí tại quầy thành công!\nBN: ${data.patientName}\nSTT đã cấp: ${data.soThuTu}\nPhòng khám: ${data.phongKham}`, 'success')
    await loadDieuDuongBookings()
  } catch (err) {
    showToast(err.response?.data?.message || 'Có lỗi khi thu phí tại quầy!', 'error')
  }
}

// Chức năng 3: Xác nhận bệnh nhân có lịch hẹn trước
async function checkInPatient(id) {
  try {
    const res = await axios.put(`/dieu-duong/xac-nhan-checkin/${id}`)
    const data = res.data
    showToast(`✅ Xác nhận check-in & chuyển vào ${data.phongKham} thành công!\nBN: ${data.patientName} (STT: ${data.soThuTu})`, 'success')
    await loadDieuDuongBookings()
  } catch (err) {
    showToast(err.response?.data?.message || 'Có lỗi khi xác nhận check-in!', 'error')
  }
}

// In phiếu số đã cấp từ trước
async function openPrintTicket(id) {
  try {
    const res = await axios.get(`/dieu-duong/in-phieu/${id}`)
    printData.value = res.data
    showPrintModal.value = true
  } catch (err) {
    showToast(err.response?.data?.message || 'Không thể tải phiếu khám để in!', 'error')
  }
}

function printTicketContent() {
  window.print()
}

// Chức năng 1: Đăng ký khám trực tiếp tại quầy cho BN walk-in
async function registerWalkInAtCounter() {
  const f = walkInForm.value
  if (!f.fullName || !f.phone) {
    showToast('Vui lòng nhập đầy đủ Họ tên và Số điện thoại!', 'error')
    return
  }

  try {
    const todayStr = new Date().toISOString().split('T')[0]
    const createRes = await axios.post('/dieu-duong/dang-ky-truoc-tiep', {
      hoTen: f.fullName,
      gioiTinh: f.gender,
      soDienThoai: f.phone,
      diaChi: f.address,
      tenKhoa: f.department,
      tenBacSi: f.doctor,
      ngayHen: todayStr,
      khungGio: '08:00 - 11:30',
      trieuChung: f.symptoms + (f.doctor ? ` (BS: ${f.doctor})` : ''),
      phuongThucThanhToan: 'TAI_QUAY'
    })

    const newAppointmentId = createRes.data.id
    const payRes = await axios.post(`/dieu-duong/thu-phi/${newAppointmentId}`)
    const data = payRes.data

    showToast(`✅ Đăng ký & Thu phí tại quầy thành công!\nBN: ${f.fullName}\nSTT: ${data.soThuTu}\nPhòng: ${data.phongKham}`, 'success')

    walkInForm.value = {
      fullName: '',
      gender: 'Nam',
      phone: '',
      address: '',
      department: departmentList.value[0]?.tenKhoa || '',
      doctor: 'Bác sĩ bất kỳ',
      bookingType: 'Khám mới',
      symptoms: 'Đăng ký trực tiếp tại quầy'
    }

    await loadDieuDuongBookings()
  } catch (err) {
    console.error('Lỗi đăng ký khám tại quầy:', err)
    showToast(err.response?.data?.message || 'Có lỗi khi đăng ký khám tại quầy!', 'error')
  }
}
</script>

<template>
  <div class="grid grid-cols-1 xl:grid-cols-3 gap-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)] relative pb-24">

    <!-- FLOATING TOAST NOTIFICATION -->
    <transition name="fade">
      <div 
        v-if="toast.show" 
        class="fixed top-24 right-6 z-999 max-w-md bg-white border shadow-2xl rounded-2xl p-4 flex items-start gap-3 border-l-4 animate-bounce-short"
        :class="toast.type === 'error' ? 'border-rose-200 border-l-rose-500' : 'border-emerald-200 border-l-emerald-500'"
      >
        <div 
          class="w-9 h-9 rounded-xl flex items-center justify-center font-bold text-lg shrink-0"
          :class="toast.type === 'error' ? 'bg-rose-100 text-rose-600' : 'bg-emerald-100 text-emerald-700'"
        >
          <i class="bi" :class="toast.type === 'error' ? 'bi-exclamation-triangle-fill' : 'bi-check-circle-fill'"></i>
        </div>
        <div class="flex-1 pr-2">
          <h5 class="text-xs font-black text-gray-800 uppercase tracking-wide">
            {{ toast.type === 'error' ? 'Cảnh báo hệ thống' : 'Thông báo hệ thống' }}
          </h5>
          <p class="text-xs font-semibold text-gray-600 mt-0.5 whitespace-pre-line">{{ toast.message }}</p>
        </div>
        <button @click="toast.show = false" class="text-gray-400 hover:text-gray-600 font-bold text-sm">
          <i class="bi bi-x-lg"></i>
        </button>
      </div>
    </transition>

    <!-- PENDING & PRE-BOOKED APPOINTMENTS LIST -->
    <div class="xl:col-span-2 bg-white rounded-3xl border border-gray-200 shadow-xs overflow-hidden flex flex-col">
      <!-- HEADER & SEARCH BAR -->
      <div class="p-6 border-b border-gray-100 bg-gray-50/50 space-y-4">
        <div class="flex items-center justify-between">
          <div>
            <h3 class="text-base font-black text-gray-800 flex items-center">
              <i class="bi bi-search mr-2 text-indigo-600"></i>Tra cứu & Kiểm tra lịch hẹn đặt trước
            </h3>
            <p class="text-xs text-gray-400 mt-1">Xác nhận lịch hẹn, thu phí tại quầy, cấp phòng và in phiếu số đã cấp từ trước.</p>
          </div>
          <button @click="loadDieuDuongBookings(true)" class="p-2 bg-white hover:bg-gray-100 border rounded-xl text-gray-600 transition-all text-xs font-bold flex items-center gap-1">
            <i class="bi bi-arrow-clockwise"></i> Làm mới
          </button>
        </div>

        <div class="flex flex-wrap items-center justify-between gap-4">
          <!-- FILTERS -->
          <div class="flex max-w-full shrink-0 gap-2 overflow-x-auto">
            <button 
              v-for="filter in ['Tất cả', 'Đã thanh toán', 'Chưa thanh toán']" 
              :key="filter" 
              @click="activeFilter = filter" 
              class="shrink-0 whitespace-nowrap px-3.5 py-1.5 text-xs font-bold rounded-xl transition-all"
              :class="activeFilter === filter ? 'bg-indigo-700 text-white shadow-xs' : 'bg-white border text-gray-500 hover:text-gray-700'"
            >
              {{ filter }}
            </button>
          </div>

          <!-- SEARCH INPUT -->
          <div class="flex min-w-0 flex-1 basis-full items-center gap-2 sm:basis-[22rem]">
            <input 
              v-model="selectedDate" 
              type="date" 
              class="px-3 py-2 bg-white border border-gray-200 rounded-xl text-xs font-bold text-gray-700 focus:outline-hidden focus:border-indigo-600"
            />
            <div class="relative min-w-0 flex-1">
              <i class="bi bi-search absolute left-3 top-2.5 text-gray-400 text-xs"></i>
              <input 
                v-model="searchPhone" 
                @keyup.enter="loadDieuDuongBookings(true)"
                type="text" 
                placeholder="Nhập SĐT, tên hoặc mã BV..." 
                class="w-full pl-8 pr-3 py-2 bg-white border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- APPOINTMENT CARDS -->
      <div class="divide-y divide-gray-100 overflow-y-auto max-h-[calc(100vh-280px)]">
        <div v-if="loading" class="text-center py-16 text-gray-400">
          <i class="bi bi-arrow-clockwise text-3xl animate-spin block mb-2 text-indigo-600"></i>
          <p class="text-xs font-bold">Đang tra cứu lịch hẹn...</p>
        </div>

        <div v-else-if="filteredCheckinList.length === 0" class="text-center py-16 text-gray-400">
          <i class="bi bi-inbox text-4xl block mb-2 text-gray-300"></i>
          <p class="text-sm font-bold">Không tìm thấy lịch hẹn phù hợp</p>
          <p class="text-xs text-gray-300 mt-1">Thử thay đổi từ khóa tìm kiếm hoặc chọn ngày khác</p>
        </div>

        <div v-for="b in filteredCheckinList" :key="b.id" class="p-5 flex flex-col lg:flex-row items-start lg:items-center justify-between gap-4 hover:bg-gray-50/50 transition-all">
          <div class="space-y-1.5 flex-1">
            <div class="flex items-center gap-2 flex-wrap">
              <h4 class="text-sm font-bold text-gray-800">{{ b.fullName }}</h4>
              <span class="text-[10px] bg-gray-100 text-gray-500 font-bold px-2 py-0.5 rounded-full">{{ b.gender }}</span>
              <span class="text-[10px] bg-indigo-50 text-indigo-700 font-bold px-2 py-0.5 rounded-sm">{{ b.code }}</span>
              <span class="text-[10px] font-bold px-2 py-0.5 rounded-sm" :class="b.paymentMethod === 'Online' ? 'bg-purple-50 text-purple-700' : 'bg-amber-50 text-amber-700'">
                Thanh toán: {{ b.paymentMethod }}
              </span>
            </div>
            
            <p class="text-[11px] text-gray-600">SĐT: <strong>{{ b.phone }}</strong> — Khoa: <strong>{{ b.department }}</strong></p>
            <p class="text-[11px] text-gray-600">Bác sĩ: <strong>{{ b.doctor }}</strong> — Hẹn lúc: {{ b.timeSlot }}</p>
            
            <div class="flex items-center gap-3 text-[11px] mt-1 flex-wrap">
              <span class="font-bold flex items-center gap-1" :class="b.paymentStatus === 'Đã thanh toán' ? 'text-emerald-600' : 'text-rose-600'">
                <i class="bi" :class="b.paymentStatus === 'Đã thanh toán' ? 'bi-check-circle-fill' : 'bi-exclamation-circle-fill'"></i>
                {{ b.paymentStatus }}
              </span>
              <span class="text-gray-300">|</span>
              <span class="font-bold text-indigo-700 bg-indigo-50 px-2 py-0.5 rounded-sm">
                <i class="bi bi-door-open-fill mr-1"></i>{{ b.room }}
              </span>
              <span v-if="b.stt > 0" class="font-black text-rose-600 bg-rose-50 px-2 py-0.5 rounded-sm">
                STT: {{ b.stt }}
              </span>
              <span v-if="b.status === 'Làn 1' || b.status === 'Làn 2'" class="font-black text-blue-700 bg-blue-50 px-2 py-0.5 rounded-sm">
                Status: {{ b.status }}
              </span>
            </div>
          </div>

          <!-- ACTIONS ACCORDING TO USER FLOW -->
          <div class="flex items-center gap-2 flex-wrap">
            <!-- 1. BN Đã thanh toán -> In phiếu số đã cấp từ trước -->
            <button 
              v-if="b.paymentStatus === 'Đã thanh toán' && b.stt > 0"
              @click="openPrintTicket(b.id)"
              class="py-2 px-3 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-xs font-bold rounded-xl transition-all flex items-center gap-1.5 border border-indigo-200"
            >
              <i class="bi bi-printer-fill text-sm"></i> In phiếu số
            </button>

            <!-- BN đặt lịch tương lai -> Không cho check-in vào phòng hôm nay -->
            <span 
              v-if="b.isFuture"
              class="py-2 px-3 bg-amber-50 border border-amber-200 text-amber-800 text-xs font-bold rounded-xl flex items-center gap-1.5 shadow-xs"
              title="Chỉ tiếp nhận và cấp STT vào phòng khi đến ngày khám"
            >
              <i class="bi bi-calendar-check text-amber-600"></i> Lịch ngày {{ formatDate(b.date) }}
            </span>

            <!-- 2. BN đã thanh toán chưa xếp hàng -> Nút Xác nhận & Chuyển hàng đợi -->
            <button 
              v-else-if="b.paymentStatus === 'Đã thanh toán' && b.status !== 'Làn 1' && b.status !== 'Làn 2' && b.status !== 'Đang khám' && b.status !== 'Đã khám'"
              @click="checkInPatient(b.id)"
              class="py-2 px-3 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-md transition-all flex items-center gap-1.5"
            >
              <i class="bi bi-check2-square text-sm"></i> Xác nhận & Chuyển hàng đợi
            </button>

            <!-- BN đã ở trong hàng đợi -> Hiển thị nhãn Đã vào hàng đợi -->
            <span 
              v-else-if="b.status === 'Làn 1' || b.status === 'Làn 2' || b.status === 'Đang khám'"
              class="py-2 px-3 bg-emerald-50 border border-emerald-200 text-emerald-700 text-xs font-bold rounded-xl flex items-center gap-1.5 shadow-xs"
            >
              <i class="bi bi-check-circle-fill text-sm text-emerald-600"></i> Đã vào hàng đợi
            </span>

            <!-- 3. BN chưa thanh toán tại quầy -> Bắt thanh toán mới cấp số và cấp phòng -->
            <button 
              v-else-if="b.paymentStatus === 'Chưa thanh toán'"
              @click="collectPaymentAtCounter(b.id)"
              class="py-2 px-4 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-xl shadow-md transition-all flex items-center gap-1.5 hover:scale-105 active:scale-95"
            >
              <i class="bi bi-wallet2 text-sm"></i> Thu phí & Cấp số
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- WALK-IN REGISTRATION FORM -->
    <div class="bg-white rounded-3xl border border-gray-200 shadow-xs overflow-hidden flex flex-col">
      <div class="p-5 border-b border-gray-100 bg-gray-50/50">
        <h3 class="text-base font-black text-gray-800 flex items-center"><i class="bi bi-person-plus-fill mr-2 text-emerald-600"></i>Đăng ký khám tại quầy</h3>
        <p class="text-xs text-gray-400 mt-0.5">Thu phí trực tiếp và cấp số + phòng khám cho bệnh nhân đăng ký tại chỗ.</p>
      </div>

      <div class="p-5 space-y-3 flex-1">
        <div>
          <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Họ và tên (*)</label>
          <input 
            v-model="walkInForm.fullName" 
            type="text" 
            placeholder="Nhập họ và tên..." 
            class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white transition-all"
          />
        </div>

        <div class="grid grid-cols-2 gap-2.5">
          <div>
            <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Giới tính</label>
            <select 
              v-model="walkInForm.gender" 
              class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white"
            >
              <option>Nam</option>
              <option>Nữ</option>
            </select>
          </div>
          <div>
            <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Số điện thoại (*)</label>
            <input 
              v-model="walkInForm.phone" 
              type="text" 
              placeholder="Nhập số điện thoại" 
              class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white transition-all"
            />
          </div>
        </div>

        <div>
          <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Địa chỉ</label>
          <input 
            v-model="walkInForm.address" 
            type="text" 
            placeholder="Nhập địa chỉ..." 
            class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white transition-all"
          />
        </div>

        <div class="grid grid-cols-2 gap-2.5">
          <div>
            <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Chuyên khoa khám (*)</label>
            <select 
              v-model="walkInForm.department" 
              class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white"
            >
              <option v-for="d in departmentList" :key="d.id" :value="d.tenKhoa">{{ d.tenKhoa }}</option>
            </select>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Chọn bác sĩ</label>
            <select 
              v-model="walkInForm.doctor" 
              class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-bold focus:outline-hidden focus:border-indigo-600 focus:bg-white"
            >
              <option v-for="doc in walkInDoctors" :key="doc.id || 'any'" :value="doc.hoTen">{{ doc.hoTen }}</option>
            </select>
          </div>
        </div>

        <div>
          <label class="block text-[11px] font-bold text-gray-700 uppercase mb-1">Triệu chứng lâm sàng</label>
          <textarea 
            v-model="walkInForm.symptoms" 
            rows="2" 
            placeholder="Mô tả triệu chứng..." 
            class="w-full px-3 py-1.5 bg-gray-50 border border-gray-200 rounded-xl text-xs font-semibold focus:outline-hidden focus:border-indigo-600 focus:bg-white transition-all"
          ></textarea>
        </div>
      </div>

      <div class="p-5 bg-gray-50/50 border-t border-gray-100">
        <button 
          @click="registerWalkInAtCounter" 
          class="w-full py-3 bg-emerald-600 hover:bg-emerald-700 active:scale-95 text-white font-black text-xs rounded-xl shadow-md transition-all flex items-center justify-center gap-2"
        >
          <i class="bi bi-wallet2 text-base"></i>
          Đăng ký & Cấp số khám tại chỗ
        </button>
      </div>
    </div>

    <!-- PRINT TICKET MODAL -->
    <div v-if="showPrintModal" class="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-3xl max-w-sm w-full p-6 space-y-4 shadow-2xl">
        <div class="text-center border-b border-dashed border-gray-200 pb-4 space-y-1">
          <h2 class="text-lg font-black text-gray-800">BỆNH VIỆN ĐA KHOA</h2>
          <p class="text-xs text-gray-500 font-bold">PHIẾU KHÁM BỆNH & SỐ THỨ TỰ</p>
        </div>

        <div v-if="printData" class="space-y-3 text-xs">
          <div class="text-center py-2 bg-indigo-50 rounded-2xl border border-indigo-100">
            <span class="text-[10px] text-indigo-500 font-bold block uppercase">Số thứ tự khám</span>
            <h1 class="text-4xl font-black text-indigo-700">{{ printData.soThuTu }}</h1>
            <span class="text-xs font-bold text-indigo-800 mt-1 block">🚪 {{ printData.phongKham }}</span>
          </div>

          <div class="space-y-1.5 text-gray-600 font-semibold border-b border-dashed border-gray-200 pb-3">
            <div class="flex justify-between"><span>Họ và tên:</span><strong class="text-gray-800">{{ printData.hoTenBenhNhan }}</strong></div>
            <div class="flex justify-between"><span>Mã phiếu:</span><strong class="text-gray-800">{{ printData.maPhieu }}</strong></div>
            <div class="flex justify-between"><span>Bác sĩ khám:</span><strong class="text-gray-800">{{ printData.tenBacSi }}</strong></div>
            <div class="flex justify-between"><span>Chuyên khoa:</span><strong class="text-gray-800">{{ printData.tenKhoa }}</strong></div>
            <div class="flex justify-between"><span>Ngày khám:</span><strong class="text-gray-800">{{ printData.ngayHen }}</strong></div>
          </div>
        </div>

        <div class="flex items-center gap-2 pt-2">
          <button @click="printTicketContent" class="flex-1 py-2.5 bg-indigo-600 text-white font-bold text-xs rounded-xl shadow-md flex items-center justify-center gap-1">
            <i class="bi bi-printer"></i> In phiếu
          </button>
          <button @click="showPrintModal = false" class="py-2.5 px-4 bg-gray-100 text-gray-600 font-bold text-xs rounded-xl">
            Đóng
          </button>
        </div>
      </div>
    </div>

  </div>
</template>
