<script setup>
import { ref, computed, watch } from 'vue'

const props = defineProps({
  prescriptions: {
    type: Array,
    required: true
  },
  stock: {
    type: Array,
    required: true
  },
  currentUser: {
    type: Object,
    required: true
  },
  alternativeSuggestions: {
    type: Object,
    required: true
  },
  summaryStats: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['update-prescriptions', 'update-stock', 'update-stats', 'update-calling-patient'])

/* ========== STATE ========== */
const activePrescription = ref(null)
const currentDispenseStep = ref('detail') // 'detail', 'verify', 'payment', 'complete'
const verifiedMedicines = ref([])

const searchPrescriptionQuery = ref('')
const selectedDateFilter = ref('')

const showReplaceModal = ref(false)
const replaceTargetMed = ref(null)
const selectedReplaceWith = ref('')
const replaceQty = ref(1)
const replaceNote = ref('')

const showAddExtraForm = ref(false)
const selectedExtraMed = ref('')
const extraQty = ref(1)

const paymentMethod = ref('cash')
const cashAmountGiven = ref(0)
const onlinePaymentStatus = ref('waiting')

const showReceiptModal = ref(false)
const showPocketLabelsModal = ref(false)
const receiptPrescription = ref(null)

/* ========== COMPUTEDS ========== */
const filteredPrescriptions = computed(() => {
  let list = props.prescriptions

  if (searchPrescriptionQuery.value.trim() !== '') {
    const q = searchPrescriptionQuery.value.toLowerCase()
    list = list.filter(p => 
      p.code.toLowerCase().includes(q) || 
      p.patientName.toLowerCase().includes(q) || 
      p.doctor.toLowerCase().includes(q)
    )
  }

  if (selectedDateFilter.value) {
    list = list.filter(p => p.date === selectedDateFilter.value)
  }

  return list
})

const availableExtraMedicines = computed(() => {
  return props.stock.filter(s => s.qty > 0)
})

const availableAlternatives = computed(() => {
  if (!replaceTargetMed.value) return []
  const original = replaceTargetMed.value.name
  const suggestedNames = props.alternativeSuggestions[original] || []
  return props.stock.filter(s => s.qty > 0 && s.name !== original)
})

const activePrescriptionCosts = computed(() => {
  if (!activePrescription.value) return { base: 0, extra: 0, total: 0 }
  
  let baseSum = 0
  activePrescription.value.medicines.forEach(m => {
    const price = getStockPrice(m.name)
    baseSum += m.qty * price * 0.20 // 20% co-pay
  })
  
  let extraSum = 0
  if (activePrescription.value.extraMedicines) {
    activePrescription.value.extraMedicines.forEach(em => {
      extraSum += em.qty * em.price
    })
  }
  
  return {
    base: Math.round(baseSum),
    extra: Math.round(extraSum),
    total: Math.round(baseSum + extraSum)
  }
})

const changeAmountDue = computed(() => {
  return cashAmountGiven.value - activePrescriptionCosts.value.total
})

/* ========== METHODS ========== */
function getStockPrice(medName) {
  const item = props.stock.find(s => s.name.toLowerCase() === medName.toLowerCase())
  return item ? item.price : 5000
}

function selectPrescription(p) {
  activePrescription.value = p
  currentDispenseStep.value = 'detail'
  showAddExtraForm.value = false
  selectedExtraMed.value = ''
  extraQty.value = 1
}

function startDispenseFlow() {
  if (!activePrescription.value) return
  verifiedMedicines.value = activePrescription.value.medicines.map(m => ({
    ...m,
    verifiedQty: m.qty
  }))
  currentDispenseStep.value = 'verify'
}

function getStockItem(medName) {
  return props.stock.find(s => s.name.toLowerCase() === medName.toLowerCase())
}

function checkStockSufficiency(medName, neededQty) {
  const item = getStockItem(medName)
  if (!item) return { ok: false, available: 0, text: 'Hết hàng (Không có trong kho)' }
  if (item.qty >= neededQty) {
    return { ok: true, available: item.qty, text: `Đủ hàng (Tồn: ${item.qty} ${item.unit})` }
  } else {
    return { ok: false, available: item.qty, text: `Thiếu hàng (Chỉ còn: ${item.qty} ${item.unit})` }
  }
}

function addExtraMedicine() {
  if (!selectedExtraMed.value || extraQty.value <= 0) return
  
  const targetStock = props.stock.find(s => s.name === selectedExtraMed.value)
  if (!targetStock) return

  if (targetStock.qty < extraQty.value) {
    alert(`Không đủ tồn kho! Kho chỉ còn ${targetStock.qty} ${targetStock.unit}.`)
    return
  }

  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      const extraMedicines = p.extraMedicines ? [...p.extraMedicines] : []
      const existingExtraIdx = extraMedicines.findIndex(em => em.name === selectedExtraMed.value)
      
      if (existingExtraIdx !== -1) {
        const totalExtraQty = extraMedicines[existingExtraIdx].qty + extraQty.value
        if (targetStock.qty < totalExtraQty) {
          alert(`Tổng số lượng mua thêm (${totalExtraQty}) vượt quá lượng tồn kho (${targetStock.qty}).`)
          return p
        }
        extraMedicines[existingExtraIdx].qty = totalExtraQty
      } else {
        extraMedicines.push({
          name: targetStock.name,
          qty: extraQty.value,
          unit: targetStock.unit,
          price: targetStock.price,
          use: 'Dùng theo nhu cầu bệnh nhân'
        })
      }
      const updatedP = { ...p, extraMedicines }
      activePrescription.value = updatedP
      return updatedP
    }
    return p
  })

  emit('update-prescriptions', list)
  selectedExtraMed.value = ''
  extraQty.value = 1
  showAddExtraForm.value = false
  alert('Đã thêm thuốc mua kèm thành công!')
}

function removeExtraMedicine(index) {
  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      const extraMedicines = p.extraMedicines ? [...p.extraMedicines] : []
      extraMedicines.splice(index, 1)
      const updatedP = { ...p, extraMedicines }
      activePrescription.value = updatedP
      return updatedP
    }
    return p
  })
  emit('update-prescriptions', list)
}

function openReplaceModal(med) {
  replaceTargetMed.value = med
  replaceQty.value = med.qty
  replaceNote.value = `Hết tồn kho ${med.name} tại quầy dược sĩ. Đề xuất đổi thuốc.`
  
  const suggestions = props.alternativeSuggestions[med.name] || []
  const availableSuggest = props.stock.find(s => suggestions.includes(s.name) && s.qty >= med.qty)
  selectedReplaceWith.value = availableSuggest ? availableSuggest.name : ''
  
  showReplaceModal.value = true
}

function submitReplacementRequest() {
  if (!selectedReplaceWith.value) {
    alert('Vui lòng chọn thuốc thay thế tương đương!')
    return
  }

  const request = {
    id: Date.now(),
    originalMed: replaceTargetMed.value.name,
    replacementMed: selectedReplaceWith.value,
    qty: replaceQty.value,
    note: replaceNote.value,
    status: 'Chờ duyệt'
  }

  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      const replacementRequests = p.replacementRequests ? [...p.replacementRequests] : []
      replacementRequests.push(request)
      const updatedP = { ...p, replacementRequests }
      activePrescription.value = updatedP
      return updatedP
    }
    return p
  })

  emit('update-prescriptions', list)
  showReplaceModal.value = false
  alert('Đã gửi yêu cầu đổi thuốc lên Bác sĩ kê đơn! Vui lòng chờ phản hồi.')
}

function simulateDoctorApproval(reqId) {
  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      const replacementRequests = p.replacementRequests ? [...p.replacementRequests] : []
      const reqIdx = replacementRequests.findIndex(r => r.id === reqId)
      if (reqIdx === -1) return p

      const req = { ...replacementRequests[reqIdx], status: 'Đã duyệt' }
      replacementRequests[reqIdx] = req

      const medicines = [...p.medicines]
      const medIdx = medicines.findIndex(m => m.name === req.originalMed)
      if (medIdx !== -1) {
        const replaceStock = props.stock.find(s => s.name === req.replacementMed)
        medicines[medIdx] = {
          name: req.replacementMed,
          qty: req.qty,
          unit: replaceStock ? replaceStock.unit : 'Viên',
          use: `[ĐỔI THEO BÁC SĨ] ` + medicines[medIdx].use
        }
      }

      if (currentDispenseStep.value === 'verify') {
        const verIdx = verifiedMedicines.value.findIndex(m => m.name === req.originalMed)
        if (verIdx !== -1) {
          const replaceStock = props.stock.find(s => s.name === req.replacementMed)
          verifiedMedicines.value[verIdx] = {
            name: req.replacementMed,
            qty: req.qty,
            verifiedQty: req.qty,
            unit: replaceStock ? replaceStock.unit : 'Viên',
            use: `[ĐỔI THEO BÁC SĨ] ` + verifiedMedicines.value[verIdx].use
          }
        }
      }

      const updatedP = { ...p, medicines, replacementRequests }
      activePrescription.value = updatedP
      return updatedP
    }
    return p
  })

  emit('update-prescriptions', list)
  alert('📢 MÔ PHỎNG BÁC SĨ: Bác sĩ kê đơn đã PHÊ DUYỆT yêu cầu đổi thuốc thành công!')
}

function proceedToPaymentStep() {
  for (let m of verifiedMedicines.value) {
    if (m.verifiedQty <= 0) {
      alert(`Số lượng thực tế lấy của thuốc ${m.name} phải lớn hơn 0!`)
      return
    }
    const check = checkStockSufficiency(m.name, m.verifiedQty)
    if (!check.ok) {
      alert(`Không thể tiếp tục! Thuốc ${m.name} đang thiếu hàng tồn kho. Vui lòng chọn tác vụ Đổi thuốc thay thế.`);
      return
    }
  }

  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      const medicines = verifiedMedicines.value.map(m => ({
        name: m.name,
        qty: m.verifiedQty,
        unit: m.unit,
        use: m.use
      }))
      const updatedP = { ...p, medicines }
      activePrescription.value = updatedP
      return updatedP
    }
    return p
  })

  emit('update-prescriptions', list)
  cashAmountGiven.value = activePrescriptionCosts.value.total
  onlinePaymentStatus.value = 'waiting'
  currentDispenseStep.value = 'payment'
}

function triggerOnlinePaymentScan() {
  onlinePaymentStatus.value = 'processing'
  setTimeout(() => {
    onlinePaymentStatus.value = 'success'
    alert('💳 CỔNG THANH TOÁN: Giao dịch quét mã QR trực tuyến THÀNH CÔNG!')
  }, 2200)
}

function confirmDispenseAndCheckout() {
  if (paymentMethod.value === 'online' && onlinePaymentStatus.value !== 'success') {
    alert('Vui lòng đợi quét mã QR và xác nhận thanh toán trực tuyến thành công!')
    return
  }

  if (paymentMethod.value === 'cash' && changeAmountDue.value < 0) {
    alert('Số tiền khách đưa không đủ để thanh toán đơn thuốc này!')
    return
  }

  const list = props.prescriptions.map(p => {
    if (p.id === activePrescription.value.id) {
      deductStock(p.medicines, true)
      if (p.extraMedicines) {
        deductStock(p.extraMedicines, false)
      }
      return { ...p, status: 'Đã nhận thuốc' }
    }
    return p
  })

  emit('update-prescriptions', list)

  const finalP = list.find(p => p.id === activePrescription.value.id)
  receiptPrescription.value = finalP
  activePrescription.value = finalP
  
  emit('update-calling-patient', null)
  currentDispenseStep.value = 'complete'
}

function deductStock(medicines, isHeld = false) {
  let updatedStock = [...props.stock]
  medicines.forEach(med => {
    const targetIdx = updatedStock.findIndex(s => s.name.toLowerCase() === med.name.toLowerCase())
    if (targetIdx !== -1) {
      updatedStock[targetIdx].qty = Math.max(0, updatedStock[targetIdx].qty - med.qty)
      if (isHeld) {
        updatedStock[targetIdx].heldQty = Math.max(0, (updatedStock[targetIdx].heldQty || 0) - med.qty)
      }
    }
  })
  emit('update-stock', updatedStock)
}

function requestPrescriptionEdit(reason) {
  if (!activePrescription.value) return
  const p = activePrescription.value
  
  // 1. Release held stock quantities
  const stockData = localStorage.getItem('warehouseStock')
  if (stockData) {
    let warehouseStock = JSON.parse(stockData)
    p.medicines.forEach(med => {
      const stockItem = warehouseStock.find(s => s.name.toLowerCase() === med.name.toLowerCase())
      if (stockItem) {
        stockItem.heldQty = Math.max(0, (stockItem.heldQty || 0) - med.qty)
      }
    })
    emit('update-stock', warehouseStock)
  }

  // 2. Set patient booking status to 'Yêu cầu sửa đơn'
  const bookingsData = localStorage.getItem('patientBookings')
  if (bookingsData) {
    let bookingsList = JSON.parse(bookingsData)
    const bIdx = bookingsList.findIndex(b => b.prescriptionCode === p.code || b.fullName === p.patientName)
    if (bIdx !== -1) {
      bookingsList[bIdx].status = 'Yêu cầu sửa đơn'
      bookingsList[bIdx].needEditReason = reason || 'Thiếu thuốc thực tế tại quầy'
      localStorage.setItem('patientBookings', JSON.stringify(bookingsList))
    }
  }

  // 3. Set prescription status to 'Yêu cầu sửa đơn'
  const list = props.prescriptions.map(pr => {
    if (pr.code === p.code) {
      return {
        ...pr,
        status: 'Yêu cầu sửa đơn',
        needEditReason: reason || 'Thiếu thuốc thực tế tại quầy'
      }
    }
    return pr
  })

  emit('update-prescriptions', list)
  alert(`📢 Đã gửi yêu cầu sửa đơn thuốc cho Bác sĩ!\nLý do: ${reason}\nHàng giữ tạm thời đã được giải phóng.`)
  resetDispenseFlow()
}

function resetDispenseFlow() {
  activePrescription.value = null
  currentDispenseStep.value = 'detail'
  verifiedMedicines.value = []
  showAddExtraForm.value = false
  selectedExtraMed.value = ''
  extraQty.value = 1
  paymentMethod.value = 'cash'
  cashAmountGiven.value = 0
  onlinePaymentStatus.value = 'waiting'
}

function callPatientName() {
  if (!activePrescription.value) return
  const p = activePrescription.value
  
  const callingPatient = {
    code: p.code,
    name: p.patientName,
    counter: 2
  }
  emit('update-calling-patient', callingPatient)

  // Web Speech Synthesis API
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel()
    const phrase = `Mời bệnh nhân ${p.patientName}, mã đơn thuốc ${p.code.split('-').join(' ')}, vui lòng đến quầy số 2 để nhận thuốc.`
    const utterance = new SpeechSynthesisUtterance(phrase)
    utterance.lang = 'vi-VN'
    utterance.rate = 0.9
    window.speechSynthesis.speak(utterance)
  }

  // Update status to 'Đang soạn thuốc'
  const list = props.prescriptions.map(pr => {
    if (pr.id === p.id && pr.status === 'Chờ gọi tên') {
      const updated = { ...pr, status: 'Đang soạn thuốc' }
      activePrescription.value = updated
      return updated
    }
    return pr
  })
  emit('update-prescriptions', list)
  alert(`📢 Đã phát loa gọi tên bệnh nhân: ${p.patientName} (#${p.code}) đến quầy số 2!`)
}
</script>

<template>
  <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch flex-1 overflow-hidden min-h-[calc(100vh-112px)] p-6 md:p-8 bg-gray-50">
    
    <!-- LEFT SIDEBAR: PRESCRIPTIONS LIST -->
    <div class="lg:col-span-4 bg-white rounded-3xl border border-blue-100 shadow-sm flex flex-col overflow-hidden max-h-[80vh] lg:max-h-none">
      
      <!-- List search and header -->
      <div class="p-5 border-b border-blue-50 bg-blue-50/20 space-y-4">
        <div class="flex justify-between items-center">
          <h3 class="text-xs font-black text-slate-800 uppercase tracking-wider flex items-center gap-1.5">
            <i class="bi bi-receipt text-blue-600"></i>
            Danh sách đơn thuốc nhận
          </h3>
          <span class="bg-blue-100 text-blue-800 text-[10px] font-bold px-2 py-0.5 rounded-full font-mono">
            {{ filteredPrescriptions.length }} đơn
          </span>
        </div>
        <div class="space-y-2 text-xs">
          <div class="relative">
            <input 
              v-model="searchPrescriptionQuery" 
              type="text" 
              placeholder="Tìm mã đơn, tên bệnh nhân..." 
              class="w-full pl-9 pr-3 py-2.5 rounded-xl border border-blue-100 bg-white text-slate-750 focus:outline-none focus:ring-2 focus:ring-blue-200"
            />
            <i class="bi bi-search absolute left-3 top-1/2 -translate-y-1/2 text-slate-400"></i>
          </div>
          <div class="flex gap-2">
            <input 
              v-model="selectedDateFilter" 
              type="text" 
              placeholder="Lọc theo ngày (vi-VN)..." 
              class="w-full px-3 py-2 rounded-xl border border-blue-100 bg-white text-slate-750 focus:outline-none"
            />
          </div>
        </div>
      </div>

      <!-- Prescriptions timeline / scroll list -->
      <div class="flex-1 overflow-y-auto divide-y divide-blue-50/50">
        <div 
          v-for="p in filteredPrescriptions" 
          :key="p.id" 
          @click="selectPrescription(p)"
          class="p-4.5 cursor-pointer hover:bg-blue-50/15 transition-all text-xs space-y-2 border-l-4"
          :class="[
            activePrescription?.id === p.id ? 'bg-blue-50/40 border-blue-600' : 'border-transparent',
            p.status === 'Đã nhận thuốc' ? 'opacity-65' : ''
          ]"
        >
          <div class="flex justify-between items-center">
            <span class="font-mono font-bold text-blue-650">{{ p.code }}</span>
            <span class="text-[9px] font-bold px-2 py-0.5 rounded-full"
                  :class="[
                    p.status === 'Đã nhận thuốc' ? 'bg-emerald-100 text-emerald-800' : 
                    p.status === 'Yêu cầu sửa đơn' ? 'bg-rose-100 text-rose-800' :
                    'bg-blue-50 text-blue-700'
                  ]">
              {{ p.status }}
            </span>
          </div>
          <div class="flex justify-between font-bold text-slate-805">
            <span>{{ p.patientName }}</span>
            <span class="text-slate-400 font-normal">{{ p.patientAge }}t • {{ p.patientGender }}</span>
          </div>
          <div class="flex justify-between text-[10px] text-slate-500 font-medium">
            <span>BS: {{ p.doctor }}</span>
            <span class="font-mono text-slate-400">{{ p.date }}</span>
          </div>
        </div>

        <div v-if="filteredPrescriptions.length === 0" class="text-center py-16 text-slate-450">
          <i class="bi bi-inbox text-3xl block mb-2 text-slate-300"></i>
          Không tìm thấy đơn thuốc nào
        </div>
      </div>
    </div>

    <!-- RIGHT DISPENSING ACTIONS AREA -->
    <div class="lg:col-span-8 bg-white rounded-3xl border border-blue-100 shadow-sm flex flex-col overflow-hidden max-h-[85vh] lg:max-h-none">
      <div v-if="activePrescription" class="flex-1 flex flex-col overflow-hidden p-6 md:p-8">
        
        <!-- Top breadcrumbs steps indicator -->
        <div class="border-b border-blue-50 pb-5 mb-5 flex justify-between items-center flex-shrink-0">
          <div class="flex items-center gap-2 md:gap-5 text-slate-500 font-bold text-[10px] md:text-xs">
            <span :class="currentDispenseStep === 'detail' ? 'text-blue-600 font-black scale-105' : ''">
              1. Chi tiết đơn kê
            </span>
            <i class="bi bi-chevron-right text-[10px] text-slate-350"></i>
            <span :class="currentDispenseStep === 'verify' ? 'text-blue-600 font-black scale-105' : ''">
              2. Soạn & Thay thuốc
            </span>
            <i class="bi bi-chevron-right text-[10px] text-slate-350"></i>
            <span :class="currentDispenseStep === 'payment' ? 'text-blue-600 font-black scale-105' : ''">
              3. Thu phí quầy
            </span>
            <i class="bi bi-chevron-right text-[10px] text-slate-350"></i>
            <span :class="currentDispenseStep === 'complete' ? 'text-emerald-600 font-black scale-105' : ''">
              4. In nhãn & hóa đơn
            </span>
          </div>
          <button 
            @click="resetDispenseFlow" 
            class="text-xs font-bold text-slate-500 hover:text-slate-700 px-3 py-1 bg-slate-100 rounded-lg"
          >
            Đóng
          </button>
        </div>

        <!-- ==================== DISPENSING STEP: 1. DETAILS ==================== -->
        <div v-if="currentDispenseStep === 'detail'" class="space-y-6 flex-1 flex flex-col justify-between overflow-y-auto pr-1">
          <div class="space-y-6">
            <div class="flex flex-col sm:flex-row justify-between items-start sm:items-center border-b border-blue-50 pb-3 gap-2">
              <div>
                <h3 class="text-base font-extrabold text-slate-800 flex items-center gap-2">
                  Đơn thuốc: <span class="font-mono text-blue-600 font-black text-lg">{{ activePrescription.code }}</span>
                </h3>
                <p class="text-xs text-slate-500 mt-0.5">
                  Bệnh nhân: <strong class="text-slate-800">{{ activePrescription.patientName }}</strong> ({{ activePrescription.patientAge }} tuổi) | Bác sĩ: <span class="italic text-slate-700 font-semibold">{{ activePrescription.doctor }}</span>
                </p>
              </div>
              <span class="text-[10px] font-bold px-3 py-1 rounded-full uppercase bg-amber-100 text-amber-800 border border-amber-200">
                {{ activePrescription.status }}
              </span>
            </div>

            <div class="bg-blue-50/60 p-3.5 rounded-2xl border border-blue-100/50 text-xs">
              <span class="text-[9px] text-blue-600/85 font-bold uppercase block tracking-wider mb-0.5">Chẩn đoán từ bác sĩ:</span>
              <p class="font-semibold text-slate-800 italic">"{{ activePrescription.diagnose }}"</p>
            </div>

            <div class="space-y-3">
              <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Danh mục thuốc BHYT chỉ định:</h4>
              <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
                <table class="w-full text-left text-xs border-collapse">
                  <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-655">
                    <tr>
                      <th class="py-2.5 px-4">Tên thuốc</th>
                      <th class="py-2.5 px-4 text-center">Số lượng kê đơn</th>
                      <th class="py-2.5 px-4">Đơn vị</th>
                      <th class="py-2.5 px-4">Hướng dẫn sử dụng chi tiết</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                    <tr v-for="m in activePrescription.medicines" :key="m.name">
                      <td class="py-3 px-4 font-bold text-slate-800">{{ m.name }}</td>
                      <td class="py-3 px-4 text-center font-mono font-bold text-blue-600">{{ m.qty }}</td>
                      <td class="py-3 px-4 text-slate-550">{{ m.unit }}</td>
                      <td class="py-3 px-4 text-slate-500 font-medium italic">{{ m.use }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div class="border-t border-blue-50 pt-5 flex justify-end gap-3 flex-shrink-0">
            <button 
              @click="callPatientName"
              class="py-3 px-5 bg-blue-50 hover:bg-blue-100 text-blue-750 font-bold rounded-2xl text-xs transition-all border border-blue-200 shadow-sm flex items-center gap-2"
            >
              <i class="bi bi-megaphone"></i> Gọi tên bệnh nhân nhận thuốc
            </button>
            <button 
              v-if="activePrescription.status !== 'Đã nhận thuốc'"
              @click="startDispenseFlow"
              class="py-3 px-6 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md transition-all flex items-center gap-2"
            >
              <i class="bi bi-play-fill text-sm"></i> Bắt đầu soạn & lấy thuốc
            </button>
            <button 
              v-else
              @click="receiptPrescription = activePrescription; showReceiptModal = true"
              class="py-3 px-5 bg-slate-100 hover:bg-slate-200 border border-slate-250 text-slate-700 font-bold rounded-2xl text-xs transition-all flex items-center gap-2"
            >
              <i class="bi bi-printer"></i> In hóa đơn biên lai
            </button>
          </div>
        </div>

        <!-- ==================== DISPENSING STEP: 2. VERIFY QUANTITIES & REPLACE ==================== -->
        <div v-else-if="currentDispenseStep === 'verify'" class="space-y-6 flex-1 flex flex-col justify-between overflow-y-auto pr-1">
          <div class="space-y-6">
            <div class="flex justify-between items-center border-b border-blue-50 pb-2">
              <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 2: Soạn thuốc & Nhập số lượng thực tế cấp phát:</h4>
              <span class="text-[10px] text-slate-450 font-medium">* Bác có thể sửa số lượng nếu cấp lẻ hoặc hết thuốc</span>
            </div>

            <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
              <table class="w-full text-left text-xs border-collapse">
                <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-655">
                  <tr>
                    <th class="py-2.5 px-4">Tên thuốc chỉ định</th>
                    <th class="py-2.5 px-3 text-center">Đơn kê</th>
                    <th class="py-2.5 px-3 text-center">Thực cấp</th>
                    <th class="py-2.5 px-4">Tồn kho quầy</th>
                    <th class="py-2.5 px-4 text-center">Tác vụ</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                  <tr v-for="m in verifiedMedicines" :key="m.name">
                    <td class="py-3 px-4">
                      <p class="font-bold text-slate-800">{{ m.name }}</p>
                      <p class="text-[10px] text-slate-500 mt-0.5 leading-normal font-mono italic">{{ m.use }}</p>
                    </td>
                    <td class="py-3 px-3 text-center font-mono font-semibold text-slate-600">
                      {{ m.qty }} <span class="text-[10px] text-slate-440 font-normal">{{ m.unit }}</span>
                    </td>
                    <td class="py-3 px-3 text-center">
                      <div class="flex items-center justify-center gap-1">
                        <input 
                          type="number" 
                          min="0" 
                          v-model.number="m.verifiedQty"
                          class="w-16 bg-blue-50/50 border border-blue-100 rounded-lg p-1.5 text-center text-blue-750 font-bold text-xs font-mono focus:outline-none focus:border-blue-400"
                        />
                        <span class="text-[10px] text-slate-500">{{ m.unit }}</span>
                      </div>
                    </td>
                    <td class="py-3 px-4">
                      <div class="flex items-center gap-2">
                        <span class="inline-block w-2 h-2 rounded-full" 
                              :class="checkStockSufficiency(m.name, m.verifiedQty).ok ? 'bg-emerald-500' : 'bg-rose-500'">
                        </span>
                        <span class="font-bold text-[11px]" 
                              :class="checkStockSufficiency(m.name, m.verifiedQty).ok ? 'text-emerald-600' : 'text-rose-600'">
                          {{ checkStockSufficiency(m.name, m.verifiedQty).text }}
                        </span>
                      </div>
                    </td>
                    <td class="py-3 px-4 text-center">
                      <button 
                        v-if="!checkStockSufficiency(m.name, m.verifiedQty).ok"
                        @click="openReplaceModal(m)"
                        class="py-1 px-2.5 bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600 font-bold rounded-lg text-[10px] transition-all"
                      >
                        Đổi thuốc thay thế
                      </button>
                      <span v-else class="text-[10px] text-emerald-600 font-bold">✓ Đủ thuốc</span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <!-- Replacement status -->
            <div v-if="activePrescription.replacementRequests && activePrescription.replacementRequests.length > 0" class="space-y-2">
              <h5 class="text-xs font-bold text-amber-600 flex items-center gap-1.5">
                <i class="bi bi-clock-history"></i> Trạng thái đổi thuốc với bác sĩ kê đơn:
              </h5>
              <div class="space-y-2">
                <div 
                  v-for="req in activePrescription.replacementRequests" 
                  :key="req.id"
                  class="bg-amber-50/50 border border-amber-100 p-3 rounded-2xl text-xs flex flex-col sm:flex-row justify-between items-start sm:items-center gap-3"
                >
                  <div>
                    <div class="flex items-center gap-2 mb-1">
                      <span class="font-bold text-slate-800">Đổi: {{ req.originalMed }}</span>
                      <span class="text-slate-400 text-[10px]">⟶</span>
                      <span class="font-bold text-blue-600">{{ req.replacementMed }} (SL: {{ req.qty }})</span>
                    </div>
                    <p class="text-[10px] text-slate-500">Lý do: <span class="italic">"{{ req.note }}"</span></p>
                  </div>
                  <div class="flex items-center gap-2">
                    <span class="text-[10px] font-bold px-2 py-0.5 rounded animate-all"
                          :class="req.status === 'Đã duyệt' ? 'bg-emerald-100 text-emerald-800 border border-emerald-200' : 'bg-amber-100 text-amber-800 border border-amber-200'">
                      {{ req.status }}
                    </span>
                    <button 
                      v-if="req.status === 'Chờ duyệt'"
                      @click="simulateDoctorApproval(req.id)"
                      class="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-lg text-[10px] shadow transition-colors flex items-center gap-1"
                    >
                      ⚡ Bác sĩ duyệt
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <!-- Extra medicines -->
            <div class="space-y-3 pt-2">
              <div class="flex justify-between items-center border-t border-blue-50 pt-4">
                <h4 class="text-xs font-bold text-emerald-600 uppercase tracking-wider flex items-center gap-1.5">
                  <i class="bi bi-cart-plus-fill"></i> Bệnh nhân có yêu cầu mua thêm thuốc ngoài đơn:
                </h4>
                <button 
                  @click="showAddExtraForm = !showAddExtraForm"
                  class="py-1 px-3 border border-emerald-250 hover:border-emerald-500 bg-emerald-50 text-emerald-600 font-bold rounded-xl text-[10px] transition-colors"
                >
                  {{ showAddExtraForm ? 'Hủy bỏ' : '+ Thêm thuốc mua kèm' }}
                </button>
              </div>

              <!-- Add extra form -->
              <div v-if="showAddExtraForm" class="bg-emerald-50/30 border border-emerald-100 p-4 rounded-2xl space-y-3.5 animate-all text-xs">
                <div class="grid grid-cols-1 md:grid-cols-12 gap-3.5 items-end">
                  <div class="md:col-span-6">
                    <label for="extra-med-select-comp" class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Chọn dược phẩm từ kho</label>
                    <select id="extra-med-select-comp" v-model="selectedExtraMed" class="w-full bg-white border border-blue-100 rounded-xl p-2.5 text-slate-750">
                      <option value="" disabled>-- Chọn thuốc còn hàng --</option>
                      <option v-for="item in availableExtraMedicines" :key="item.name" :value="item.name">
                        {{ item.name }} (Còn: {{ item.qty }} {{ item.unit }} - {{ item.price.toLocaleString('vi-VN') }}đ)
                      </option>
                    </select>
                  </div>
                  <div class="md:col-span-3">
                    <label for="extra-qty-comp" class="block text-[10px] text-slate-500 font-bold uppercase mb-1 text-center">Số lượng mua</label>
                    <input id="extra-qty-comp" type="number" min="1" v-model="extraQty" class="w-full bg-white border border-blue-100 rounded-xl p-2 text-center text-slate-750" />
                  </div>
                  <div class="md:col-span-3">
                    <button 
                      @click="addExtraMedicine"
                      type="button" 
                      class="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl shadow transition-colors"
                    >
                      Thêm thuốc
                    </button>
                  </div>
                </div>
              </div>

              <!-- Extra table -->
              <div v-if="activePrescription.extraMedicines && activePrescription.extraMedicines.length > 0" class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
                <table class="w-full text-left text-xs border-collapse">
                  <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-655">
                    <tr>
                      <th class="py-2.5 px-4">Tên thuốc mua kèm thêm</th>
                      <th class="py-2.5 px-3 text-center">Số lượng</th>
                      <th class="py-2.5 px-4 text-right">Đơn giá</th>
                      <th class="py-2.5 px-4 text-right">Thành tiền</th>
                      <th class="py-2.5 px-4 text-center">Xóa</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-blue-50 text-slate-600 bg-white">
                    <tr v-for="(em, idx) in activePrescription.extraMedicines" :key="em.name">
                      <td class="py-3 px-4 font-bold text-slate-800">{{ em.name }}</td>
                      <td class="py-3 px-3 text-center font-mono font-bold text-emerald-600">
                        {{ em.qty }} <span class="text-[10px] text-slate-500 font-normal">{{ em.unit }}</span>
                      </td>
                      <td class="py-3 px-4 text-right font-mono font-medium">{{ em.price.toLocaleString('vi-VN') }}đ</td>
                      <td class="py-3 px-4 text-right font-mono font-bold text-emerald-600">{{ (em.qty * em.price).toLocaleString('vi-VN') }}đ</td>
                      <td class="py-3 px-4 text-center">
                        <button @click="removeExtraMedicine(idx)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors">
                          <i class="bi bi-trash"></i>
                        </button>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div class="border-t border-blue-50 pt-5 flex justify-between items-center flex-shrink-0">
            <div class="flex gap-2">
              <button 
                @click="currentDispenseStep = 'detail'"
                class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs"
              >
                Quay lại
              </button>
              <button 
                @click="() => {
                  const reason = prompt('Nhập lý do thiếu thuốc / yêu cầu sửa đơn:', 'Thiếu thuốc Panadol Extra 500mg thực tế tại quầy');
                  if (reason) requestPrescriptionEdit(reason);
                }"
                class="py-2.5 px-5 bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600 font-bold rounded-xl text-xs flex items-center gap-1.5"
              >
                <i class="bi bi-exclamation-triangle-fill text-rose-600"></i> Báo thiếu thuốc & Yêu cầu đổi đơn
              </button>
            </div>
            <button 
              @click="proceedToPaymentStep"
              class="py-3 px-6 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-2xl text-xs shadow-md transition-all flex items-center gap-1.5"
            >
              Xác nhận & Chuyển sang thanh toán <i class="bi bi-arrow-right-short text-base"></i>
            </button>
          </div>
        </div>

        <!-- ==================== DISPENSING STEP: 3. PAYMENT CHECKOUT ==================== -->
        <div v-else-if="currentDispenseStep === 'payment'" class="space-y-6 flex-1 flex flex-col justify-between overflow-y-auto pr-1">
          <div class="space-y-6">
            <div class="flex justify-between items-center border-b border-blue-50 pb-2">
              <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 3: Thực hiện thu phí & thanh toán quầy thuốc</h4>
              <span class="text-[10px] text-slate-450 font-medium">BHYT đã khấu trừ 80% giá trị toa gốc</span>
            </div>

            <!-- Cost summary card -->
            <div class="bg-blue-50/50 border border-blue-100 rounded-3xl p-5 grid grid-cols-1 md:grid-cols-3 gap-4.5 text-xs text-slate-700">
              <div class="space-y-1">
                <span class="text-[9px] text-slate-505 uppercase block font-bold tracking-wider">Tiền toa gốc (Co-pay 20%):</span>
                <p class="font-mono text-sm font-bold text-slate-800">{{ activePrescriptionCosts.base.toLocaleString('vi-VN') }}đ</p>
              </div>
              <div class="space-y-1">
                <span class="text-[9px] text-slate-505 uppercase block font-bold tracking-wider">Tiền mua kèm ngoài toa:</span>
                <p class="font-mono text-sm font-bold text-emerald-600">+{{ activePrescriptionCosts.extra.toLocaleString('vi-VN') }}đ</p>
              </div>
              <div class="space-y-1 bg-white p-2.5 rounded-xl border border-blue-100">
                <span class="text-[9px] text-blue-600 uppercase block font-black tracking-wider">TỔNG TIỀN PHẢI THU:</span>
                <p class="font-mono text-base font-black text-blue-600">{{ activePrescriptionCosts.total.toLocaleString('vi-VN') }}đ</p>
              </div>
            </div>

            <!-- Select payment method -->
            <div class="space-y-3">
              <span class="block text-xs font-bold text-slate-800 uppercase tracking-wider">Phương thức thanh toán:</span>
              <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <!-- Cash Option -->
                <label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
                       :class="paymentMethod === 'cash' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-sm font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
                  <div class="flex items-center justify-between">
                    <span class="flex items-center gap-2 text-xs">
                      <input type="radio" value="cash" v-model="paymentMethod" class="text-blue-600" />
                      💵 Tiền mặt tại quầy
                    </span>
                    <span class="text-[10px] text-slate-450 font-normal">Thu ngân trực tiếp</span>
                  </div>
                  <div v-if="paymentMethod === 'cash'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in">
                    <div>
                      <label for="cashAmountGivenInput" class="block text-[9px] text-slate-500 uppercase font-bold mb-1">Số tiền mặt khách đưa:</label>
                      <input 
                        id="cashAmountGivenInput"
                        type="number" 
                        v-model.number="cashAmountGiven" 
                        class="w-full bg-white border border-blue-200 rounded-lg p-2 font-mono font-bold text-blue-750 focus:outline-none"
                      />
                    </div>
                    <div class="flex justify-between items-center text-xs pt-1">
                      <span class="font-semibold text-slate-600">Tiền thừa trả lại:</span>
                      <span class="font-mono font-black text-xs" :class="changeAmountDue >= 0 ? 'text-teal-650' : 'text-rose-600'">
                        {{ changeAmountDue >= 0 ? changeAmountDue.toLocaleString('vi-VN') + 'đ' : 'Không đủ (Thiếu ' + Math.abs(changeAmountDue).toLocaleString('vi-VN') + 'đ)' }}
                      </span>
                    </div>
                  </div>
                </label>

                <!-- Online/QR Code Option -->
                <label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
                       :class="paymentMethod === 'online' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-sm font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
                  <div class="flex items-center justify-between">
                    <span class="flex items-center gap-2 text-xs">
                      <input type="radio" value="online" v-model="paymentMethod" class="text-blue-600" />
                      📱 Thanh toán Online quét mã QR
                    </span>
                    <span class="text-[10px] text-slate-450 font-normal">Chuyển khoản / Ví MoMo</span>
                  </div>
                  
                  <div v-if="paymentMethod === 'online'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in flex flex-col items-center">
                    <span class="text-[10px] text-slate-505 font-bold block mb-1">Hệ thống VietQR Bệnh viện</span>
                    
                    <div class="border border-blue-100 bg-white p-3 rounded-xl flex flex-col items-center gap-2.5 shadow-sm w-44">
                      <div class="relative w-28 h-28 bg-slate-100 border border-slate-200 rounded flex items-center justify-center overflow-hidden">
                        <img src="https://i.ibb.co/tPpV2c2Y/qr-mock.png" alt="Mock QR Code" class="w-full h-full object-contain" />
                        
                        <div v-if="onlinePaymentStatus === 'processing'" class="absolute inset-0 bg-white/80 flex flex-col items-center justify-center gap-1.5">
                          <span class="w-6 h-6 border-2 border-blue-600 border-t-transparent rounded-full animate-spin"></span>
                          <span class="text-[8px] text-blue-600 font-black animate-pulse">Checking...</span>
                        </div>
                        <div v-else-if="onlinePaymentStatus === 'success'" class="absolute inset-0 bg-emerald-500/90 text-white flex flex-col items-center justify-center font-bold">
                          <i class="bi bi-check-circle-fill text-2xl animate-bounce"></i>
                          <span class="text-[9px] uppercase tracking-wider font-black mt-1">Paid!</span>
                        </div>
                      </div>
                      
                      <div class="text-[10px] text-center font-medium font-mono">
                        <span v-if="onlinePaymentStatus === 'waiting'" class="text-amber-600 animate-pulse">⏳ Chờ quét mã...</span>
                        <span v-else-if="onlinePaymentStatus === 'processing'" class="text-blue-600 font-bold">🔍 Đang kiểm tra...</span>
                        <span v-else class="text-emerald-600 font-black">✓ Thành công!</span>
                      </div>
                    </div>

                    <button 
                      v-if="onlinePaymentStatus !== 'success'"
                      type="button"
                      @click="triggerOnlinePaymentScan"
                      class="mt-2 py-1.5 px-4 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-lg text-[9px] shadow-sm flex items-center gap-1"
                    >
                      ⚡ Mô phỏng quét mã QR
                    </button>
                  </div>
                </label>
              </div>
            </div>
          </div>

          <div class="border-t border-blue-50 pt-5 flex justify-between items-center flex-shrink-0">
            <button 
              @click="currentDispenseStep = 'verify'"
              class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs"
            >
              Quay lại bước 2
            </button>
            <button 
              @click="confirmDispenseAndCheckout"
              class="py-3 px-6 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-2xl text-xs shadow-md flex items-center gap-2"
            >
              <i class="bi bi-check-circle-fill"></i> Xác nhận thanh toán & Bàn giao
            </button>
          </div>
        </div>

        <!-- ==================== DISPENSING STEP: 4. Dispense Complete & Printing ==================== -->
        <div v-else-if="currentDispenseStep === 'complete'" class="space-y-6 flex-1 flex flex-col justify-between overflow-y-auto pr-1">
          <div class="flex-1 flex flex-col items-center justify-center text-center space-y-6 py-8">
            <div class="w-20 h-20 rounded-full bg-emerald-50 border-2 border-emerald-100 flex items-center justify-center shadow-lg shadow-emerald-500/10">
              <span class="text-4xl animate-bounce">🎉</span>
            </div>
            <div class="space-y-1.5 max-w-sm">
              <h3 class="text-lg font-black text-emerald-650">Cấp phát & Thu phí thành công!</h3>
              <p class="text-xs text-slate-505 leading-normal">
                Đơn thuốc <strong class="text-slate-800">{{ receiptPrescription?.code }}</strong> đã chuyển sang trạng thái <strong>Đã nhận thuốc</strong>. Số lượng tồn kho tương ứng đã được khấu trừ trong hệ thống.
              </p>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 w-full max-w-md pt-2">
              <button 
                @click="showPocketLabelsModal = true"
                class="p-4 bg-blue-550/5 hover:bg-blue-50 border border-blue-200 rounded-2xl flex flex-col items-center justify-center text-center space-y-2 group transition-all"
              >
                <span class="text-2xl group-hover:scale-110 transition-transform">🏷️</span>
                <span class="font-bold text-xs text-blue-700 block">In nhãn dán bao bì thuốc</span>
                <span class="text-[9px] text-slate-450 font-normal leading-normal">In nhãn liều dùng cụ thể dán lên túi đựng thuốc</span>
              </button>

              <button 
                @click="showReceiptModal = true"
                class="p-4 bg-teal-500/5 hover:bg-teal-50/50 border border-teal-200 rounded-2xl flex flex-col items-center justify-center text-center space-y-2 group transition-all"
              >
                <span class="text-2xl group-hover:scale-110 transition-transform">🧾</span>
                <span class="font-bold text-xs text-teal-700 block">In hóa đơn thanh toán</span>
                <span class="text-[9px] text-slate-455 font-normal leading-normal">Hóa đơn giá trị thuốc, tiền BHYT & tiền bán thêm</span>
              </button>
            </div>
          </div>

          <div class="border-t border-blue-50 pt-5 flex justify-end flex-shrink-0">
            <button 
              @click="resetDispenseFlow"
              class="py-3 px-8 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md transition-colors"
            >
              Hoàn tất & Về danh sách quầy
            </button>
          </div>
        </div>

      </div>

      <!-- Empty workspace message -->
      <div v-else class="flex-1 flex flex-col items-center justify-center text-center text-slate-400 p-12">
        <span class="text-5xl mb-4 filter drop-shadow-[0_0_15px_rgba(59,130,246,0.1)] animate-pulse">💊</span>
        <h3 class="text-base font-bold text-slate-705">Chưa chọn đơn thuốc cần phát</h3>
        <p class="text-xs mt-1.5 max-w-xs text-slate-405 leading-normal">
          Vui lòng chọn một đơn thuốc cần phát ở danh sách bên trái để bắt đầu quy trình kiểm tra số lượng, thanh toán quầy và in hóa đơn thuốc.
        </p>
      </div>
    </div>

    <!-- ==================== DIALOG MODAL 1: DRUG REPLACEMENT REQUEST ==================== -->
    <div v-if="showReplaceModal" class="fixed inset-0 bg-black/65 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in text-xs">
      <div class="bg-white border border-blue-100 rounded-3xl shadow-2xl max-w-md w-full p-6 md:p-8 animate-fade-in-up space-y-6 text-slate-800">
        <div class="text-center">
          <h3 class="text-lg font-black text-slate-800 flex items-center justify-center gap-2">
            <span class="text-xl">⚠️</span> Yêu Cầu Thay Thế Thuốc
          </h3>
          <p class="text-slate-550 mt-1">Đề xuất thuốc thay thế tương đương do hết hàng tồn kho tại quầy.</p>
        </div>

        <div class="bg-rose-50/60 p-4 border border-rose-100 rounded-2xl space-y-1.5">
          <span class="text-[9px] text-rose-500 font-bold block uppercase tracking-wider">Mặt hàng đang thiếu trong toa:</span>
          <p class="font-bold text-slate-800" v-if="replaceTargetMed">
            {{ replaceTargetMed.name }} (Lượng cần phát: {{ replaceTargetMed.qty }} {{ replaceTargetMed.unit }})
          </p>
        </div>

        <form @submit.prevent="submitReplacementRequest" class="space-y-4">
          <div>
            <label for="replace-select-comp" class="block text-[10px] text-slate-500 font-bold uppercase mb-1.5">Chọn thuốc thay thế trong kho</label>
            <select id="replace-select-comp" v-model="selectedReplaceWith" required class="w-full bg-white border border-blue-100 rounded-xl p-2.5 text-slate-800">
              <option value="" disabled>-- Chọn biệt dược thay thế còn hàng --</option>
              <option v-for="item in availableAlternatives" :key="item.name" :value="item.name">
                {{ item.name }} (Còn: {{ item.qty }} {{ item.unit }} - {{ item.price.toLocaleString('vi-VN') }}đ)
              </option>
            </select>
          </div>

          <div>
            <label for="replace-qty-comp" class="block text-[10px] text-slate-550 font-bold uppercase mb-1.5">Số lượng thay đổi tương đương</label>
            <input id="replace-qty-comp" type="number" min="1" v-model="replaceQty" required class="w-full bg-white border border-blue-100 rounded-xl p-2 text-slate-750 font-bold font-mono" />
          </div>

          <div>
            <label for="replace-note-comp" class="block text-[10px] text-slate-555 font-bold uppercase mb-1.5">Ghi chú gửi bác sĩ</label>
            <textarea id="replace-note-comp" v-model="replaceNote" rows="2" class="w-full bg-white border border-blue-100 rounded-xl p-2.5 text-slate-700 focus:outline-none focus:border-blue-500" placeholder="Lý do đổi..."></textarea>
          </div>

          <div class="flex gap-3.5 pt-3">
            <button type="button" @click="showReplaceModal = false" class="flex-1 py-3 border border-slate-200 rounded-xl font-bold text-slate-500 hover:bg-slate-50">
              Hủy
            </button>
            <button type="submit" class="flex-1 py-3 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-xl shadow-lg">
              Gửi yêu cầu đổi thuốc
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ==================== DIALOG MODAL 2: RECEIPT PRINT PREVIEW ==================== -->
    <div v-if="showReceiptModal && receiptPrescription" class="fixed inset-0 bg-black/70 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in text-xs">
      <div class="bg-white text-slate-900 rounded-3xl shadow-2xl max-w-lg w-full p-6 md:p-8 animate-fade-in-up space-y-6 flex flex-col justify-between max-h-[90vh]">
        
        <div class="overflow-y-auto pr-1 space-y-6 flex-1">
          <div class="text-center space-y-1.5 border-b border-slate-200 pb-4">
            <h4 class="text-xs font-black tracking-widest text-slate-400 uppercase">NHÀ THUỐC BỆNH VIỆN METRO HOSPITAL</h4>
            <h2 class="text-lg font-black text-slate-900 uppercase">HÓA ĐƠN THANH TOÁN THUỐC</h2>
            <p class="text-[10px] text-slate-500">Mã đơn: <strong class="font-mono text-slate-800 text-xs">{{ receiptPrescription.code }}</strong> | Ngày cấp: {{ receiptPrescription.date }}</p>
          </div>

          <div class="space-y-1.5 text-slate-700">
            <p>Bệnh nhân: <strong class="text-slate-900">{{ receiptPrescription.patientName }}</strong> ({{ receiptPrescription.patientAge }} tuổi - {{ receiptPrescription.patientGender }})</p>
            <p>Bác sĩ chỉ định kê toa: <span>{{ receiptPrescription.doctor }}</span></p>
            <p>Dược sĩ cấp phát: <span>{{ currentUser.fullName }}</span></p>
            <p>Hình thức thanh toán: <strong class="text-blue-700 uppercase">{{ paymentMethod === 'cash' ? 'Tiền mặt tại quầy' : 'Quét mã QR Online' }}</strong></p>
          </div>

          <div class="space-y-4">
            <div class="space-y-1.5">
              <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block">1. Danh mục thuốc theo đơn (Khách tự chi trả 20% co-pay BHYT):</span>
              <table class="w-full text-left text-xs border-collapse">
                <thead>
                  <tr class="border-b border-slate-200 text-slate-500 font-bold">
                    <th class="py-2">Tên thuốc</th>
                    <th class="py-2 text-center">SL</th>
                    <th class="py-2 text-right">Giá gốc</th>
                    <th class="py-2 text-right">Người bệnh trả (20%)</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100 text-slate-700">
                  <tr v-for="m in receiptPrescription.medicines" :key="m.name">
                    <td class="py-2 font-bold">{{ m.name }}</td>
                    <td class="py-2 text-center font-mono font-bold">{{ m.qty }}</td>
                    <td class="py-2 text-right font-mono">{{ getStockPrice(m.name).toLocaleString('vi-VN') }}đ</td>
                    <td class="py-2 text-right font-mono font-bold">{{ Math.round(m.qty * getStockPrice(m.name) * 0.20).toLocaleString('vi-VN') }}đ</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div class="space-y-1.5" v-if="receiptPrescription.extraMedicines && receiptPrescription.extraMedicines.length > 0">
              <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block">2. Danh mục thuốc mua thêm tự chi trả:</span>
              <table class="w-full text-left text-xs border-collapse">
                <thead>
                  <tr class="border-b border-slate-200 text-slate-500 font-bold">
                    <th class="py-2">Tên thuốc mua kèm</th>
                    <th class="py-2 text-center">SL</th>
                    <th class="py-2 text-right">Đơn giá</th>
                    <th class="py-2 text-right">Thành tiền</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100 text-slate-700">
                  <tr v-for="em in receiptPrescription.extraMedicines" :key="em.name">
                    <td class="py-2 font-bold">{{ em.name }}</td>
                    <td class="py-2 text-center font-mono font-bold">{{ em.qty }}</td>
                    <td class="py-2 text-right font-mono">{{ em.price.toLocaleString('vi-VN') }}đ</td>
                    <td class="py-2 text-right font-mono font-bold">{{ (em.qty * em.price).toLocaleString('vi-VN') }}đ</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="border-t border-slate-200 pt-4 space-y-1.5 text-right">
            <p class="text-[11px] text-slate-650">Tiền toa gốc co-pay: <strong class="text-slate-800">{{ activePrescriptionCosts.base.toLocaleString('vi-VN') }}đ</strong></p>
            <p class="text-[11px] text-slate-650" v-if="activePrescriptionCosts.extra > 0">Tiền mua kèm ngoài toa: <strong class="text-slate-800">{{ activePrescriptionCosts.extra.toLocaleString('vi-VN') }}đ</strong></p>
            <h3 class="text-sm font-black text-slate-900 uppercase">TỔNG TIỀN ĐÃ THU: {{ activePrescriptionCosts.total.toLocaleString('vi-VN') }} VNĐ</h3>
            <p class="text-[10px] text-slate-500 italic" v-if="paymentMethod === 'cash'">Khách đưa: {{ cashAmountGiven.toLocaleString('vi-VN') }}đ | Tiền thừa thối lại: {{ changeAmountDue.toLocaleString('vi-VN') }}đ</p>
          </div>

          <div class="grid grid-cols-2 text-center pt-6 text-[10px] text-slate-500">
            <div>
              <p class="font-bold">Người nhận thuốc</p>
              <p class="text-[9px] mt-0.5">(Ký và ghi rõ họ tên)</p>
              <div class="h-12"></div>
              <p class="text-slate-750 font-bold">{{ receiptPrescription.patientName }}</p>
            </div>
            <div>
              <p class="font-bold">Dược sĩ bàn giao</p>
              <p class="text-[9px] mt-0.5">(Ký và ghi rõ họ tên)</p>
              <div class="h-12 text-blue-600 flex items-center justify-center italic font-bold">
                {{ currentUser.fullName.split(' ').pop() }}
              </div>
              <p class="text-slate-750 font-bold">{{ currentUser.fullName }}</p>
            </div>
          </div>
        </div>

        <div class="border-t border-slate-200 pt-4 flex gap-3.5 flex-shrink-0">
          <button 
            type="button" 
            @click="showReceiptModal = false" 
            class="flex-1 py-3 border border-slate-200 rounded-xl font-bold text-slate-600 hover:bg-slate-50"
          >
            Đóng cửa sổ
          </button>
          <button 
            type="button" 
            @click="window.print()" 
            class="flex-1 py-3 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-xl shadow-lg transition-colors flex items-center justify-center gap-1.5"
          >
            <i class="bi bi-printer-fill"></i> In hóa đơn
          </button>
        </div>

      </div>
    </div>

    <!-- ==================== DIALOG MODAL 3: MEDICINE POCKET LABELS PRINT ==================== -->
    <div v-if="showPocketLabelsModal && receiptPrescription" class="fixed inset-0 bg-black/70 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in text-xs">
      <div class="bg-white text-slate-900 rounded-3xl shadow-2xl max-w-lg w-full p-6 md:p-8 animate-fade-in-up space-y-6 flex flex-col justify-between max-h-[90vh]">
        
        <div class="overflow-y-auto pr-1 space-y-6 flex-1">
          <div class="text-center space-y-1 border-b border-slate-200 pb-3">
            <h2 class="text-sm font-black text-slate-800 uppercase">NHÃN DÁN HƯỚNG DẪN DÙNG THUỐC</h2>
            <p class="text-[10px] text-slate-500">In dán lên từng bao bì/túi đựng thuốc cho người bệnh</p>
          </div>

          <div class="space-y-4">
            <div 
              v-for="m in receiptPrescription.medicines" 
              :key="m.name"
              class="border-2 border-dashed border-slate-300 p-4 rounded-xl space-y-2 relative bg-slate-50/50"
            >
              <div class="flex justify-between items-center border-b border-slate-200 pb-1">
                <span class="text-[9px] font-black text-blue-700">METRO HOSPITAL PHARMACY</span>
                <span class="text-[8px] font-mono text-slate-500">{{ receiptPrescription.code }}</span>
              </div>
              <div class="text-xs text-slate-800 space-y-1">
                <p>Bệnh nhân: <strong class="text-slate-900">{{ receiptPrescription.patientName }}</strong></p>
                <p>Tên thuốc: <strong class="text-blue-700 text-sm block mt-0.5">{{ m.name }}</strong></p>
                <p>Số lượng cấp: <strong class="font-mono text-slate-900">{{ m.qty }} {{ m.unit }}</strong></p>
                <div class="bg-white p-2 border border-slate-200 rounded-lg text-xs mt-1.5 font-semibold text-slate-905">
                  Cách dùng: {{ m.use }}
                </div>
              </div>
            </div>

            <div 
              v-for="em in receiptPrescription.extraMedicines" 
              :key="em.name"
              class="border-2 border-dashed border-emerald-300 p-4 rounded-xl space-y-2 relative bg-emerald-50/15"
            >
              <div class="flex justify-between items-center border-b border-slate-200 pb-1">
                <span class="text-[9px] font-black text-emerald-700">METRO HOSPITAL PHARMACY (MUA THÊM)</span>
                <span class="text-[8px] font-mono text-slate-500">{{ receiptPrescription.code }}</span>
              </div>
              <div class="text-xs text-slate-800 space-y-1">
                <p>Bệnh nhân: <strong class="text-slate-900">{{ receiptPrescription.patientName }}</strong></p>
                <p>Tên thuốc: <strong class="text-emerald-700 text-sm block mt-0.5">{{ em.name }}</strong></p>
                <p>Số lượng cấp: <strong class="font-mono text-slate-900">{{ em.qty }} {{ em.unit }}</strong></p>
                <div class="bg-white p-2 border border-slate-200 rounded-lg text-xs mt-1.5 font-semibold text-slate-905">
                  Cách dùng: {{ em.use }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="border-t border-slate-200 pt-4 flex gap-3.5 flex-shrink-0">
          <button 
            type="button" 
            @click="showPocketLabelsModal = false" 
            class="flex-1 py-3 border border-slate-200 rounded-xl font-bold text-slate-655 hover:bg-slate-50"
          >
            Đóng cửa sổ
          </button>
          <button 
            type="button" 
            @click="window.print()" 
            class="flex-1 py-3 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-xl shadow-lg transition-colors flex items-center justify-center gap-1.5"
          >
            <i class="bi bi-printer-fill"></i> In nhãn dán
          </button>
        </div>

      </div>
    </div>

  </div>
</template>
