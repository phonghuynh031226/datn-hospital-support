<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'

const props = defineProps({
  bookings: {
    type: Array,
    required: true
  },
  lastCalledLane: {
    type: String,
    required: true
  }
})

const emit = defineEmits(['update-bookings', 'update-last-called-lane', 'reload-bookings'])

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
  }, 4000)
}

/* ========== ROOM LIST & SELECTION ========== */

// Dynamic list of unique rooms from bookings
const roomList = computed(() => {
  const roomsSet = new Set()
  props.bookings.forEach(b => {
    if (b.room && b.room.trim() !== '' && b.room !== 'Chưa phân phòng') {
      roomsSet.add(b.room.trim())
    }
  })
  return Array.from(roomsSet).sort()
})

// Mặc định chọn phòng đầu tiên có bệnh nhân trong danh sách
const selectedRoom = ref('')

onMounted(() => {
  if (roomList.value.length > 0) {
    selectedRoom.value = roomList.value[0]
  }
})

// Room summary mapping
const roomSummaryMap = computed(() => {
  const map = {}
  roomList.value.forEach(room => {
    const list = props.bookings.filter(b => b.room === room)
    const activePatient = list.find(b => b.status === 'Đang khám' || b.status === 'Đang đọc KQ')
    const doctorName = list.find(b => b.doctor && b.doctor !== 'Bác sĩ bất kỳ')?.doctor || 'Đang phân công'
    map[room] = {
      doctor: doctorName,
      inRoom: activePatient,
      lane1Count: list.filter(b => b.status === 'Làn 1').length,
      lane2Count: list.filter(b => b.status === 'Làn 2').length,
      waitingCount: list.filter(b => b.status === 'Chờ khám').length,
      atLabCount: list.filter(b => b.status === 'Đi xét nghiệm').length,
      totalCount: list.filter(b => b.status !== 'Đã hủy').length
    }
  })
  return map
})

// Filter bookings by selected room
const filteredBookings = computed(() => {
  if (!selectedRoom.value || selectedRoom.value === 'Tất cả') {
    return props.bookings
  }
  return props.bookings.filter(b => b.room === selectedRoom.value)
})

/* ========== COMPUTED QUEUES FOR SELECTED ROOM ========== */
const patientInRoom = computed(() => filteredBookings.value.find(b => b.status === 'Đang khám' || b.status === 'Đang đọc KQ'))
const lane1Queue = computed(() => filteredBookings.value.filter(b => b.status === 'Làn 1').sort((a, b) => a.stt - b.stt))
const lane2Queue = computed(() => filteredBookings.value.filter(b => b.status === 'Làn 2').sort((a, b) => a.stt - b.stt))
const waitingPatients = computed(() => filteredBookings.value.filter(b => b.status === 'Chờ khám').sort((a, b) => a.stt - b.stt))
const atLabPatients = computed(() => filteredBookings.value.filter(b => b.status === 'Đi xét nghiệm'))
const donePatients = computed(() => filteredBookings.value.filter(b => b.status === 'Đã khám'))

const stats = computed(() => ({
  total: filteredBookings.value.filter(b => b.status !== 'Đã hủy').length,
  lane1: lane1Queue.value.length,
  lane2: lane2Queue.value.length,
  inRoom: patientInRoom.value ? 1 : 0,
  done: donePatients.value.length,
  waiting: waitingPatients.value.length,
  atLab: atLabPatients.value.length
}))

/* ========== ACTIONS ========== */
function getLaneLabel(lane) {
  return lane === 'lane1' ? 'Làn 1 (Khám mới)' : 'Làn 2 (Có kết quả)'
}

function callNextPatient() {
  if (selectedRoom.value === 'Tất cả') {
    showToast('Vui lòng chọn 1 phòng khám cụ thể để gọi bệnh nhân vào phòng!', 'error')
    return
  }
  if (patientInRoom.value) {
    showToast(`⚠️ Bệnh nhân ${patientInRoom.value.fullName} vẫn đang trong ${patientInRoom.value.room}! Chờ bác sĩ hoàn thành.`, 'error')
    return
  }
  const l1 = lane1Queue.value
  const l2 = lane2Queue.value
  if (l1.length === 0 && l2.length === 0) {
    showToast(`Không còn bệnh nhân nào trong hàng đợi 2 làn của ${selectedRoom.value}!`, 'error')
    return
  }

  let target = null
  if (props.lastCalledLane === 'lane1') {
    target = l2.length > 0 ? l2[0] : l1[0]
  } else {
    target = l1.length > 0 ? l1[0] : l2[0]
  }

  const isLane2 = target.status === 'Làn 2'
  const nextLane = isLane2 ? 'lane2' : 'lane1'

  axios.put(`https://datn-hospital-support-production.up.railway.app/api/dieu-duong/chuyen-lan-kham/${target.id}?trangThai=DANG_KHAM`)
    .then(() => {
      emit('update-last-called-lane', nextLane)
      emit('reload-bookings')
      const laneLabel = isLane2 ? 'Làn 2 — Đọc kết quả' : 'Làn 1 — Khám mới'
      showToast(`🔔 Mời bệnh nhân ${target.fullName} (STT: ${target.stt}) vào ${target.room}!\n[${laneLabel}]`, 'success')
    })
    .catch(err => {
      console.error(err)
      showToast('Lỗi hệ thống khi gọi bệnh nhân!', 'error')
    })
}

function callSpecificPatient(id) {
  const targetBooking = props.bookings.find(b => b.id === id)
  if (targetBooking) {
    const currentInRoom = props.bookings.find(b => b.room === targetBooking.room && (b.status === 'Đang khám' || b.status === 'Đang đọc KQ'))
    if (currentInRoom) {
      showToast(`⚠️ Bệnh nhân ${currentInRoom.fullName} vẫn đang trong ${currentInRoom.room}! Chờ bác sĩ hoàn thành.`, 'error')
      return
    }

    const isLane2 = targetBooking.status === 'Làn 2'
    const nextLane = isLane2 ? 'lane2' : 'lane1'

    axios.put(`https://datn-hospital-support-production.up.railway.app/api/dieu-duong/chuyen-lan-kham/${id}?trangThai=DANG_KHAM`)
      .then(() => {
        emit('update-last-called-lane', nextLane)
        emit('reload-bookings')
        const laneLabel = isLane2 ? 'Làn 2 — Đọc kết quả' : 'Làn 1 — Khám mới'
        showToast(`🔔 Mời bệnh nhân ${targetBooking.fullName} (STT: ${targetBooking.stt}) vào ${targetBooking.room}!\n[${laneLabel}]`, 'success')
      })
      .catch(err => {
        console.error(err)
        showToast('Lỗi hệ thống khi gọi bệnh nhân!', 'error')
      })
  }
}

function classifyToLane1(id) {
  axios.put(`https://datn-hospital-support-production.up.railway.app/api/dieu-duong/chuyen-lan-kham/${id}?lanKham=KHAM_MOI&trangThai=CHO_GOI`)
    .then(() => {
      showToast('✅ Đã chuyển BN vào Làn 1 (Khám mới).', 'success')
      emit('reload-bookings')
    })
    .catch(err => {
      console.error(err)
      showToast('Lỗi khi phân làn khám!', 'error')
    })
}

function classifyToLane2(id) {
  axios.put(`https://datn-hospital-support-production.up.railway.app/api/dieu-duong/chuyen-lan-kham/${id}?lanKham=LAN_2&trangThai=CHO_GOI`)
    .then(() => {
      showToast('✅ Đã chuyển BN vào Làn 2 (Có kết quả).', 'success')
      emit('reload-bookings')
    })
    .catch(err => {
      console.error(err)
      showToast('Lỗi khi phân làn khám!', 'error')
    })
}

function confirmLabResults(id) {
  axios.put(`https://datn-hospital-support-production.up.railway.app/api/dieu-duong/chuyen-lan-kham/${id}?lanKham=LAN_2&trangThai=CHO_GOI`)
    .then(() => {
      showToast('Kết quả xét nghiệm đã sẵn sàng! Đã chuyển sang Làn 2.', 'success')
      emit('reload-bookings')
    })
    .catch(err => {
      console.error(err)
      showToast('Lỗi khi chuyển làn khám sau xét nghiệm!', 'error')
    })
}

</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)] relative">

    <!-- FLOATING TOAST NOTIFICATION -->
    <transition name="fade">
      <div 
        v-if="toast.show" 
        class="fixed top-6 right-6 z-50 max-w-md bg-white border shadow-2xl rounded-2xl p-4 flex items-start gap-3 border-l-4 animate-bounce-short"
        :class="toast.type === 'error' ? 'border-rose-200 border-l-rose-500' : 'border-emerald-200 border-l-emerald-500'"
      >
        <div 
          class="w-9 h-9 rounded-xl flex items-center justify-center font-bold text-lg flex-shrink-0"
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

    <!-- 1. ROOM FILTER TABS BAR -->
    <div class="bg-white rounded-3xl border border-gray-200 p-5 shadow-sm space-y-4">
      <div class="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-gray-100 pb-3">
        <div>
          <h3 class="text-base font-black text-gray-800 flex items-center">
            <i class="bi bi-door-open-fill text-indigo-600 mr-2"></i>Hàng đợi & Gọi khám theo từng phòng
          </h3>
          <p class="text-xs text-gray-400 mt-0.5">Chọn phòng khám bên dưới để xem 2 làn khám riêng biệt và thực hiện gọi bệnh nhân vào đúng phòng đó.</p>
        </div>
        <div class="flex items-center gap-2">
          <span class="text-xs font-bold text-gray-500">Phòng đang xem:</span>
          <span class="text-xs font-black text-indigo-700 bg-indigo-50 border border-indigo-200 px-3 py-1 rounded-xl">
            {{ selectedRoom }}
          </span>
        </div>
      </div>

      <!-- ROOM TABS -->
      <div class="flex items-center gap-2 overflow-x-auto pb-1 scrollbar-thin">
        <button
          v-for="room in roomList"
          :key="room"
          @click="selectedRoom = room"
          class="px-4 py-2.5 rounded-2xl text-xs font-bold transition-all flex items-center gap-2 flex-shrink-0 border"
          :class="selectedRoom === room 
            ? 'bg-indigo-700 text-white border-indigo-700 shadow-md scale-105' 
            : 'bg-white text-gray-700 border-gray-200 hover:bg-gray-50 hover:border-indigo-300'"
        >
          <i class="bi bi-door-closed-fill" :class="selectedRoom === room ? 'text-white' : 'text-indigo-600'"></i>
          <span>{{ room }}</span>
          <span 
            class="text-[10px] font-black px-2 py-0.5 rounded-full"
            :class="selectedRoom === room 
              ? 'bg-white/20 text-white' 
              : 'bg-indigo-50 text-indigo-700'"
          >
            L1: {{ roomSummaryMap[room]?.lane1Count || 0 }} | L2: {{ roomSummaryMap[room]?.lane2Count || 0 }}
          </span>
        </button>

        <button
          @click="selectedRoom = 'Tất cả'"
          class="px-4 py-2.5 rounded-2xl text-xs font-bold transition-all flex items-center gap-2 flex-shrink-0 border"
          :class="selectedRoom === 'Tất cả' 
            ? 'bg-indigo-700 text-white border-indigo-700 shadow-md' 
            : 'bg-gray-100 text-gray-600 hover:bg-gray-200 border-gray-200'"
        >
          <i class="bi bi-grid-fill"></i>
          Tổng quan tất cả các phòng
        </button>
      </div>
    </div>

    <!-- 2. OVERVIEW MODE: SHOW ALL ROOM CARDS WHEN 'Tất cả' IS SELECTED -->
    <div v-if="selectedRoom === 'Tất cả'" class="space-y-4">
      <div class="p-4 bg-amber-50 border border-amber-200 rounded-2xl text-amber-800 text-xs font-semibold flex items-center gap-2">
        <i class="bi bi-info-circle-fill text-amber-600 text-base"></i>
        <span>Bạn đang ở chế độ xem tổng quan. <strong>Hãy chọn 1 phòng khám cụ thể</strong> để xem danh sách 2 làn khám và thực hiện gọi bệnh nhân vào phòng!</span>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div 
          v-for="room in roomList" 
          :key="room"
          @click="selectedRoom = room"
          class="bg-white rounded-3xl border border-gray-200 p-5 shadow-sm hover:shadow-md hover:border-indigo-400 transition-all cursor-pointer space-y-3 group"
        >
          <div class="flex items-center justify-between border-b border-gray-100 pb-2">
            <div class="flex items-center gap-2">
              <span class="w-9 h-9 rounded-xl bg-indigo-50 text-indigo-700 flex items-center justify-center font-bold text-base group-hover:bg-indigo-600 group-hover:text-white transition-all">
                <i class="bi bi-hospital"></i>
              </span>
              <div>
                <h4 class="text-sm font-black text-gray-800 group-hover:text-indigo-600 transition-all">{{ room }}</h4>
                <p class="text-[11px] text-gray-500">BS: <strong>{{ roomSummaryMap[room]?.doctor }}</strong></p>
              </div>
            </div>
            <span class="text-xs font-black px-2.5 py-1 bg-indigo-50 text-indigo-700 rounded-xl">
              {{ roomSummaryMap[room]?.totalCount || 0 }} BN
            </span>
          </div>

          <!-- CURRENT IN ROOM STATUS -->
          <div class="text-xs p-2.5 rounded-xl border" :class="roomSummaryMap[room]?.inRoom ? 'bg-purple-50 border-purple-200 text-purple-800' : 'bg-gray-50 border-gray-100 text-gray-400'">
            <span class="font-bold block text-[10px] uppercase text-gray-400 mb-0.5">Đang khám trong phòng:</span>
            <div v-if="roomSummaryMap[room]?.inRoom" class="font-bold flex items-center justify-between">
              <span>🩺 {{ roomSummaryMap[room].inRoom.fullName }} (STT: {{ roomSummaryMap[room].inRoom.stt }})</span>
              <span class="text-[10px] bg-purple-200 text-purple-800 px-1.5 py-0.5 rounded font-bold">Đang khám</span>
            </div>
            <div v-else class="italic">Phòng trống — Sẵn sàng</div>
          </div>

          <!-- LANES COUNT -->
          <div class="grid grid-cols-2 gap-2 text-center text-xs">
            <div class="bg-blue-50/70 border border-blue-100 p-2.5 rounded-xl">
              <span class="text-[10px] text-blue-500 font-bold block">Làn 1 (Khám mới)</span>
              <span class="text-xl font-black text-blue-700">{{ roomSummaryMap[room]?.lane1Count || 0 }} BN</span>
            </div>
            <div class="bg-emerald-50/70 border border-emerald-100 p-2.5 rounded-xl">
              <span class="text-[10px] text-emerald-500 font-bold block">Làn 2 (Có KQ)</span>
              <span class="text-xl font-black text-emerald-700">{{ roomSummaryMap[room]?.lane2Count || 0 }} BN</span>
            </div>
          </div>

          <button class="w-full py-2 bg-indigo-50 hover:bg-indigo-600 text-indigo-700 hover:text-white font-bold text-xs rounded-xl transition-all flex items-center justify-center gap-1.5">
            <i class="bi bi-box-arrow-in-right"></i> Chọn {{ room }} để gọi khám
          </button>
        </div>
      </div>
    </div>

    <!-- 3. SPECIFIC ROOM QUEUE DETAILS (ONLY SHOWN WHEN A SPECIFIC ROOM IS SELECTED) -->
    <template v-else>
      <!-- TWO LANES SIDE BY SIDE FOR SELECTED ROOM -->

      <!-- TWO LANES SIDE BY SIDE FOR SELECTED ROOM -->
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <!-- LANE 1: KHÁM MỚI -->
        <div class="bg-white rounded-3xl border-2 border-blue-200 shadow-sm overflow-hidden">
          <div class="bg-blue-50 px-6 py-4 border-b border-blue-100 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <span class="w-8 h-8 rounded-xl bg-blue-600 text-white flex items-center justify-center font-black text-sm">1</span>
              <div>
                <h3 class="text-base font-black text-blue-800">Làn 1 — Khám Mới ({{ selectedRoom }})</h3>
                <p class="text-[10px] text-blue-500 font-semibold">Bệnh nhân chưa có kết quả, cần khám lâm sàng đầy đủ</p>
              </div>
            </div>
            <span class="text-2xl font-black text-blue-700">{{ lane1Queue.length }}</span>
          </div>
          <div class="p-4 space-y-3 max-h-80 overflow-y-auto">
            <div v-for="(p, i) in lane1Queue" :key="p.id" class="p-4 bg-white rounded-2xl border border-blue-100 flex items-center justify-between gap-3 hover:border-blue-300 hover:shadow-sm transition-all">
              <div class="flex items-center gap-3">
                <span class="w-10 h-10 rounded-xl bg-blue-50 text-blue-700 flex items-center justify-center font-black text-lg flex-shrink-0">{{ p.stt }}</span>
                <div>
                  <h4 class="text-sm font-bold text-gray-800">{{ p.fullName }}</h4>
                  <p class="text-[11px] text-gray-500">{{ p.department }} • Phòng: <strong>{{ p.room }}</strong></p>
                  <p class="text-[10px] text-gray-400 italic mt-0.5 line-clamp-1">"{{ p.symptoms }}"</p>
                </div>
              </div>
              <button v-if="i === 0" @click="callSpecificPatient(p.id)" class="py-1.5 px-3 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold rounded-lg shadow-sm transition-all flex items-center gap-1.5 flex-shrink-0 hover:scale-105 active:scale-95">
                <i class="bi bi-megaphone-fill"></i> Gọi khám
              </button>
              <span v-else class="text-xs bg-blue-50 text-blue-600 font-semibold px-2.5 py-1 rounded-lg flex-shrink-0">Chờ gọi</span>
            </div>
            <div v-if="lane1Queue.length === 0" class="text-center py-8 text-gray-300 text-sm">
              <i class="bi bi-inbox text-3xl block mb-2"></i>
              Không có bệnh nhân khám mới trong {{ selectedRoom }}
            </div>
          </div>
        </div>

        <!-- LANE 2: CÓ KẾT QUẢ -->
        <div class="bg-white rounded-3xl border-2 border-emerald-200 shadow-sm overflow-hidden">
          <div class="bg-emerald-50 px-6 py-4 border-b border-emerald-100 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <span class="w-8 h-8 rounded-xl bg-emerald-600 text-white flex items-center justify-center font-black text-sm">2</span>
              <div>
                <h3 class="text-base font-black text-emerald-800">Làn 2 — Có Kết Quả ({{ selectedRoom }})</h3>
                <p class="text-[10px] text-emerald-500 font-semibold">Quay lại từ phòng XN, chỉ cần BS đọc KQ + kê đơn (nhanh)</p>
              </div>
            </div>
            <span class="text-2xl font-black text-emerald-700">{{ lane2Queue.length }}</span>
          </div>
          <div class="p-4 space-y-3 max-h-80 overflow-y-auto">
            <div v-for="(p, i) in lane2Queue" :key="p.id" class="p-4 bg-white rounded-2xl border border-emerald-100 flex items-center justify-between gap-3 hover:border-emerald-300 hover:shadow-sm transition-all">
              <div class="flex items-center gap-3">
                <span class="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center font-black text-lg flex-shrink-0">{{ p.stt }}</span>
                <div>
                  <h4 class="text-sm font-bold text-gray-800">{{ p.fullName }}</h4>
                  <p class="text-[11px] text-gray-500">{{ p.department }} • Phòng: <strong>{{ p.room }}</strong></p>
                  <p class="text-[10px] text-emerald-600 font-semibold mt-0.5"><i class="bi bi-file-earmark-medical mr-1"></i>Đã có kết quả XN</p>
                </div>
              </div>
              <button v-if="i === 0" @click="callSpecificPatient(p.id)" class="py-1.5 px-3 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-lg shadow-sm transition-all flex items-center gap-1.5 flex-shrink-0 hover:scale-105 active:scale-95">
                <i class="bi bi-megaphone-fill"></i> Gọi đọc KQ
              </button>
              <span v-else class="text-xs bg-emerald-50 text-emerald-600 font-semibold px-2.5 py-1 rounded-lg flex-shrink-0">Ưu tiên</span>
            </div>
            <div v-if="lane2Queue.length === 0" class="text-center py-8 text-gray-300 text-sm">
              <i class="bi bi-inbox text-3xl block mb-2"></i>
              Chưa có BN quay lại từ phòng XN trong {{ selectedRoom }}
            </div>
          </div>
        </div>
      </div>

      <!-- AT LAB SECTION FOR SELECTED ROOM -->
      <div class="bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden">
        <div class="bg-gray-50 px-6 py-3.5 border-b border-gray-100 flex items-center justify-between">
          <h3 class="text-sm font-bold text-gray-700">
            <i class="bi bi-droplet-half text-purple-500 mr-1.5"></i>Bệnh nhân đang đi xét nghiệm ({{ selectedRoom }})
          </h3>
          <span class="text-sm font-black text-purple-600 bg-purple-50 px-3 py-0.5 rounded-full border border-purple-100">{{ atLabPatients.length }}</span>
        </div>
        <div class="p-4 space-y-2 max-h-72 overflow-y-auto">
          <div v-for="p in atLabPatients" :key="p.id" class="p-3.5 bg-purple-50/30 rounded-2xl border border-purple-100 flex items-center justify-between gap-3">
            <div>
              <h4 class="text-xs font-bold text-gray-800">{{ p.fullName }} <span class="text-gray-400 font-normal">— STT {{ p.stt }}</span></h4>
              <p class="text-[10px] text-gray-400">{{ p.department }} • Phòng: <strong>{{ p.room }}</strong></p>
            </div>
            <button @click="confirmLabResults(p.id)" class="py-1.5 px-3 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-xl transition-all flex-shrink-0 flex items-center gap-1 shadow-sm">
              <i class="bi bi-check-circle-fill"></i> Có KQ → Làn 2 (Đọc KQ)
            </button>
          </div>
          <div v-if="atLabPatients.length === 0" class="text-center py-6 text-gray-300 text-xs">
            <i class="bi bi-inbox text-2xl block mb-1"></i>
            Không có bệnh nhân đang xét nghiệm thuộc {{ selectedRoom }}
          </div>
        </div>
      </div>
    </template>

  </div>
</template>
