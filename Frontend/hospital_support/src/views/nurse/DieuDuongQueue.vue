<script setup>
import { computed } from 'vue'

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

const emit = defineEmits(['update-bookings', 'update-last-called-lane'])

/* ========== COMPUTED QUEUES ========== */
const patientInRoom = computed(() => props.bookings.find(b => b.status === 'Đang khám' || b.status === 'Đang đọc KQ'))
const lane1Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 1').sort((a, b) => a.stt - b.stt))
const lane2Queue = computed(() => props.bookings.filter(b => b.status === 'Làn 2').sort((a, b) => a.stt - b.stt))
const waitingPatients = computed(() => props.bookings.filter(b => b.status === 'Chờ khám').sort((a, b) => a.stt - b.stt))
const atLabPatients = computed(() => props.bookings.filter(b => b.status === 'Đi xét nghiệm'))
const donePatients = computed(() => props.bookings.filter(b => b.status === 'Đã khám'))

const stats = computed(() => ({
  total: props.bookings.filter(b => b.status !== 'Đã hủy').length,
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
  if (patientInRoom.value) {
    alert(`⚠️ Bệnh nhân ${patientInRoom.value.fullName} vẫn đang trong phòng bác sĩ! Chờ bác sĩ hoàn thành.`)
    return
  }
  const l1 = lane1Queue.value
  const l2 = lane2Queue.value
  if (l1.length === 0 && l2.length === 0) {
    alert('Không còn bệnh nhân nào trong hàng đợi 2 làn!')
    return
  }

  let target = null
  if (props.lastCalledLane === 'lane1') {
    target = l2.length > 0 ? l2[0] : l1[0]
  } else {
    target = l1.length > 0 ? l1[0] : l2[0]
  }

  const list = [...props.bookings]
  const idx = list.findIndex(b => b.id === target.id)
  if (idx !== -1) {
    const isLane2 = target.status === 'Làn 2'
    list[idx].status = isLane2 ? 'Đang đọc KQ' : 'Đang khám'
    const nextLane = isLane2 ? 'lane2' : 'lane1'
    emit('update-last-called-lane', nextLane)
    emit('update-bookings', list)
    const laneLabel = isLane2 ? 'Làn 2 — Đọc kết quả' : 'Làn 1 — Khám mới'
    alert(`🔔 Mời bệnh nhân ${target.fullName} (STT: ${target.stt}) vào phòng bác sĩ!\n[${laneLabel}]`)
  }
}

function callSpecificPatient(id) {
  if (patientInRoom.value) {
    alert(`⚠️ Bệnh nhân ${patientInRoom.value.fullName} vẫn đang trong phòng bác sĩ! Chờ bác sĩ hoàn thành.`)
    return
  }
  const list = [...props.bookings]
  const idx = list.findIndex(b => b.id === id)
  if (idx !== -1) {
    const p = list[idx]
    const isLane2 = p.status === 'Làn 2'
    list[idx].status = isLane2 ? 'Đang đọc KQ' : 'Đang khám'
    const nextLane = isLane2 ? 'lane2' : 'lane1'
    emit('update-last-called-lane', nextLane)
    emit('update-bookings', list)
    const laneLabel = isLane2 ? 'Làn 2 — Đọc kết quả' : 'Làn 1 — Khám mới'
    alert(`🔔 Mời bệnh nhân ${p.fullName} (STT: ${p.stt}) vào phòng bác sĩ!\n[${laneLabel}]`)
  }
}

function classifyToLane1(id) {
  const list = props.bookings.map(b => {
    if (b.id === id) return { ...b, status: 'Làn 1' }
    return b
  })
  emit('update-bookings', list)
}

function classifyToLane2(id) {
  const list = props.bookings.map(b => {
    if (b.id === id) {
      alert(`✅ Đã chuyển BN ${b.fullName} vào Làn 2 (Có kết quả).`)
      return { ...b, status: 'Làn 2' }
    }
    return b
  })
  emit('update-bookings', list)
}

function confirmLabResults(id) {
  const list = props.bookings.map(b => {
    if (b.id === id) {
      alert(`Kết quả xét nghiệm của ${b.fullName} đã sẵn sàng! Đã chuyển sang Làn 2.`)
      return {
        ...b,
        status: 'Làn 2',
        testResults: generateMockResults(b.testOrdered || ['bloodTest'])
      }
    }
    return b
  })
  emit('update-bookings', list)
}

function generateMockResults(tests) {
  const results = {}
  if (tests.includes('bloodTest')) results.bloodTest = 'Hồng cầu: 4.5 T/l (BT). Bạch cầu: 7.2 G/l (BT). Glucose: 5.6 mmol/l (BT). Creatinin: 88 µmol/l (BT).'
  if (tests.includes('xray')) results.xray = 'X-Quang tim phổi thẳng: Không tổn thương nhu mô phổi. Bóng tim không to. Vòm hoành đều.'
  if (tests.includes('ultrasound')) results.ultrasound = 'Siêu âm ổ bụng: Gan, mật, tụy, lách bình thường. Dạ dày tăng co bóp nhẹ. Không dịch ổ bụng.'
  if (tests.includes('ctscan')) results.ctscan = 'CT-Scanner sọ não: Không ổ xuất huyết hay u não. Hệ thống não thất bình thường.'
  return results
}
</script>

<template>
  <div class="space-y-6 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <!-- STATS -->
    <div class="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-4">
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Tổng lượt khám</span><h4 class="text-2xl font-black text-gray-800 mt-0.5">{{ stats.total }}</h4></div>
        <span class="text-2xl bg-gray-150 p-2.5 rounded-xl">📋</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Chờ phân loại</span><h4 class="text-2xl font-black text-amber-600 mt-0.5">{{ stats.waiting }}</h4></div>
        <span class="text-2xl bg-amber-50 p-2.5 rounded-xl">⏳</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Làn 1 (Khám mới)</span><h4 class="text-2xl font-black text-blue-700 mt-0.5">{{ stats.lane1 }}</h4></div>
        <span class="text-2xl bg-blue-50 p-2.5 rounded-xl">🆕</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Làn 2 (Đọc KQ)</span><h4 class="text-2xl font-black text-emerald-600 mt-0.5">{{ stats.lane2 }}</h4></div>
        <span class="text-2xl bg-emerald-50 p-2.5 rounded-xl">🔄</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Đang đi XN</span><h4 class="text-2xl font-black text-purple-600 mt-0.5">{{ stats.atLab }}</h4></div>
        <span class="text-2xl bg-purple-50 p-2.5 rounded-xl">🔬</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Đang khám</span><h4 class="text-2xl font-black text-purple-700 mt-0.5">{{ stats.inRoom }}</h4></div>
        <span class="text-2xl bg-purple-50 p-2.5 rounded-xl">🩺</span>
      </div>
      <div class="bg-white p-4 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
        <div><span class="text-[10px] text-gray-400 font-bold uppercase">Hoàn thành</span><h4 class="text-2xl font-black text-gray-600 mt-0.5">{{ stats.done }}</h4></div>
        <span class="text-2xl bg-gray-100 p-2.5 rounded-xl">✅</span>
      </div>
    </div>

    <!-- CURRENT PATIENT IN ROOM -->
    <div class="bg-gradient-to-r from-purple-600 to-indigo-700 rounded-3xl p-6 text-white shadow-lg">
      <div class="flex items-center justify-between">
        <div>
          <span class="text-xs font-bold uppercase opacity-80 tracking-wider">🩺 Đang trong phòng Bác sĩ</span>
          <div v-if="patientInRoom" class="mt-2">
            <h3 class="text-2xl font-black">{{ patientInRoom.fullName }} <span class="text-base font-medium opacity-80">(STT: {{ patientInRoom.stt }})</span></h3>
            <p class="text-sm opacity-90 mt-1">
              <span class="bg-white/20 px-2 py-0.5 rounded-full text-xs font-bold mr-2">{{ patientInRoom.status === 'Đang đọc KQ' ? '🔄 Đọc kết quả XN' : '🆕 Khám lần đầu' }}</span>
              {{ patientInRoom.department }} — {{ patientInRoom.doctor }}
            </p>
            <p class="text-xs opacity-70 mt-1 italic">"{{ patientInRoom.symptoms }}"</p>
          </div>
          <div class="mt-2" v-else>
            <h3 class="text-xl font-bold opacity-60">Phòng bác sĩ đang trống — Sẵn sàng gọi bệnh nhân</h3>
          </div>
        </div>
        <button
          @click="callNextPatient"
          :disabled="!!patientInRoom"
          class="flex-shrink-0 py-4 px-6 rounded-2xl font-black text-sm transition-all flex items-center gap-2"
          :class="patientInRoom
            ? 'bg-white/10 text-white/40 cursor-not-allowed'
            : 'bg-white text-purple-700 hover:bg-purple-50 shadow-lg hover:scale-105 active:scale-95'"
        >
          <i class="bi bi-megaphone-fill text-lg"></i>
          GỌI BỆNH NHÂN TIẾP
          <span v-if="!patientInRoom" class="text-[10px] bg-purple-100 text-purple-700 px-2 py-0.5 rounded-full ml-1">
            → {{ getLaneLabel(lastCalledLane === 'lane1' ? 'lane2' : 'lane1') }}
          </span>
        </button>
      </div>
    </div>

    <!-- TWO LANES -->
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <!-- LANE 1: KHÁM MỚI -->
      <div class="bg-white rounded-3xl border-2 border-blue-200 shadow-sm overflow-hidden">
        <div class="bg-blue-50 px-6 py-4 border-b border-blue-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <span class="w-8 h-8 rounded-xl bg-blue-600 text-white flex items-center justify-center font-black text-sm">1</span>
            <div>
              <h3 class="text-base font-black text-blue-800">Làn 1 — Khám Mới</h3>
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
                <p class="text-[11px] text-gray-500">{{ p.department }} • Phòng: {{ p.room }}</p>
                <p class="text-[10px] text-gray-400 italic mt-0.5 line-clamp-1">"{{ p.symptoms }}"</p>
              </div>
            </div>
            <button v-if="i === 0" @click="callSpecificPatient(p.id)" class="py-1.5 px-3 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold rounded-lg shadow-sm transition-all flex items-center gap-1.5 flex-shrink-0 hover:scale-105 active:scale-95">
              <i class="bi bi-megaphone-fill"></i> Gọi khám
            </button>
            <span v-else class="text-xs bg-blue-50 text-blue-655 font-semibold px-2.5 py-1 rounded-lg flex-shrink-0">Chờ gọi</span>
          </div>
          <div v-if="lane1Queue.length === 0" class="text-center py-8 text-gray-300 text-sm">
            <i class="bi bi-inbox text-3xl block mb-2"></i>
            Không có bệnh nhân khám mới
          </div>
        </div>
      </div>

      <!-- LANE 2: CÓ KẾT QUẢ -->
      <div class="bg-white rounded-3xl border-2 border-emerald-200 shadow-sm overflow-hidden">
        <div class="bg-emerald-50 px-6 py-4 border-b border-emerald-100 flex items-center justify-between">
          <div class="flex items-center gap-2">
            <span class="w-8 h-8 rounded-xl bg-emerald-600 text-white flex items-center justify-center font-black text-sm">2</span>
            <div>
              <h3 class="text-base font-black text-emerald-800">Làn 2 — Có Kết Quả</h3>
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
                <p class="text-[11px] text-gray-500">{{ p.department }} • Phòng: {{ p.room }}</p>
                <p class="text-[10px] text-emerald-650 font-semibold mt-0.5"><i class="bi bi-file-earmark-medical mr-1"></i>Đã có kết quả XN</p>
              </div>
            </div>
            <button v-if="i === 0" @click="callSpecificPatient(p.id)" class="py-1.5 px-3 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-lg shadow-sm transition-all flex items-center gap-1.5 flex-shrink-0 hover:scale-105 active:scale-95">
              <i class="bi bi-megaphone-fill"></i> Gọi đọc KQ
            </button>
            <span v-else class="text-xs bg-emerald-50 text-emerald-655 font-semibold px-2.5 py-1 rounded-lg flex-shrink-0">Ưu tiên</span>
          </div>
          <div v-if="lane2Queue.length === 0" class="text-center py-8 text-gray-300 text-sm">
            <i class="bi bi-inbox text-3xl block mb-2"></i>
            Chưa có BN quay lại từ phòng XN
          </div>
        </div>
      </div>
    </div>

    <!-- WAITING + AT LAB SECTIONS -->
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <!-- WAITING FOR CLASSIFICATION -->
      <div class="bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden">
        <div class="bg-gray-50 px-6 py-3 border-b border-gray-100 flex items-center justify-between">
          <h3 class="text-sm font-bold text-gray-700"><i class="bi bi-hourglass-split text-amber-500 mr-1.5"></i>Chờ phân loại (từ quầy tiếp đón)</h3>
          <span class="text-sm font-black text-amber-600">{{ waitingPatients.length }}</span>
        </div>
        <div class="p-4 space-y-2">
          <div v-for="p in waitingPatients" :key="p.id" class="p-3 bg-amber-50/50 rounded-xl border border-amber-100 flex items-center justify-between gap-3">
            <div>
              <h4 class="text-xs font-bold text-gray-800">{{ p.fullName }} <span class="text-gray-400 font-normal">— STT {{ p.stt }}</span></h4>
              <p class="text-[10px] text-gray-400">{{ p.department }} • Phòng: {{ p.room }}</p>
              <p class="text-[10px] text-gray-400 italic mt-0.5 line-clamp-1">"{{ p.symptoms }}"</p>
            </div>
            <div class="flex items-center gap-1.5 flex-shrink-0">
              <button @click="classifyToLane1(p.id)" class="py-1.5 px-2.5 bg-blue-600 hover:bg-blue-700 text-white text-[10px] font-bold rounded-lg transition-all flex items-center gap-1">
                Vào Làn 1
              </button>
              <button @click="classifyToLane2(p.id)" class="py-1.5 px-2.5 bg-emerald-600 hover:bg-emerald-700 text-white text-[10px] font-bold rounded-lg transition-all flex items-center gap-1">
                Vào Làn 2
              </button>
            </div>
          </div>
          <div v-if="waitingPatients.length === 0" class="text-center py-4 text-gray-300 text-xs">Tất cả BN đã được phân loại</div>
        </div>
      </div>

      <!-- AT LAB -->
      <div class="bg-white rounded-3xl border border-gray-200 shadow-sm overflow-hidden">
        <div class="bg-gray-50 px-6 py-3 border-b border-gray-100 flex items-center justify-between">
          <h3 class="text-sm font-bold text-gray-700"><i class="bi bi-droplet-half text-purple-500 mr-1.5"></i>Đang đi xét nghiệm</h3>
          <span class="text-sm font-black text-purple-600">{{ atLabPatients.length }}</span>
        </div>
        <div class="p-4 space-y-2">
          <div v-for="p in atLabPatients" :key="p.id" class="p-3 bg-purple-50/30 rounded-xl border border-purple-100 flex items-center justify-between gap-3">
            <div>
              <h4 class="text-xs font-bold text-gray-800">{{ p.fullName }} <span class="text-gray-400 font-normal">— STT {{ p.stt }}</span></h4>
              <p class="text-[10px] text-gray-400">{{ p.department }} • Đang chờ kết quả...</p>
            </div>
            <button @click="confirmLabResults(p.id)" class="py-1.5 px-3 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-lg transition-all flex-shrink-0 flex items-center gap-1">
              <i class="bi bi-check-circle"></i> Có KQ → Làn 2
            </button>
          </div>
          <div v-if="atLabPatients.length === 0" class="text-center py-4 text-gray-300 text-xs">Không có bệnh nhân đang xét nghiệm</div>
        </div>
      </div>
    </div>
  </div>
</template>
