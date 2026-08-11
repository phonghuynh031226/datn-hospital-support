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

