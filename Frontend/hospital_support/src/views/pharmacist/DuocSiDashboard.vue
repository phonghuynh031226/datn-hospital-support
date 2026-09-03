<script setup>

import { notify as alert, promptDialog as prompt } from '../../services/notification'
import axios from '../../services/api'
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue';
import wsService from '../../services/websocket'

import DuocSiQueue from './DuocSiQueue.vue'
import DuocSiSchedule from './DuocSiSchedule.vue'
import DuocSiProfile from './DuocSiProfile.vue'
import DuocSiReports from './DuocSiReports.vue'
import apiClient from '../../services/api';


const activeMenu = ref('prescriptions')
const prescriptions = ref([])

const activePrescription = ref({
  medicines: [],
  extraMedicines: []
})

const currentDispenseStep = ref('detail') // 'detail', 'verify', 'payment', 'complete'
const verifiedMedicines = ref([])

const searchPrescriptionQuery = ref('')
const selectedTimeRange = ref('all') // 'all', 'today', 'week', 'month', 'custom'
const customFilterDate = ref('')

const showAddExtraForm = ref(false)
const selectedExtraMed = ref('')
const extraQty = ref(1)

const paymentMethod = ref('cash')
const cashAmountGiven = ref(0)
const onlinePaymentStatus = ref('waiting')

const showVietQRModal = ref(false)
const isEditingProfile = ref(false)
const editForm = ref({
  fullName: '',
  phone: '',
  email: ''
})

const receiptPrescription = ref(null)

const showReceiptModal = ref(false)
const showPocketLabelsModal = ref(false)


const stock = ref([])

const currentCallingPatient = ref(null)
const queueList = ref([])

const currentUser = ref({
  fullName: '',
  phone: '',
  email: '',
  avatar: '',
  gender: '',
  ngaySinh: '',
  address: '',
  staffId: '',
  joinDate: ''
})

const pharmacistAvatarUrl = computed(() => {
  const path = currentUser.value?.avatar
  if (!path) return null
  if (path.startsWith('http') || path.startsWith('data:')) return path
  return `${path}`
})


// Hàm kiểm tra và xử lý kết quả trả về từ VNPay
const handleVNPayCallback = async () => {
  const urlParams = new URLSearchParams(window.location.search)
  const vnp_ResponseCode = urlParams.get('vnp_ResponseCode')
  const pCode = urlParams.get('prescriptionCode') || urlParams.get('code')
  
  if (vnp_ResponseCode) {
    if (vnp_ResponseCode === '00') {
      const donThuocId = pCode ? pCode.replace('DT-', '').trim() : null
      if (donThuocId) {
        try {
          await apiClient.post(`/don-thuoc/${donThuocId}/xac-nhan`, {
            paymentMethod: 'VNPAY',
            maGiaoDich: urlParams.get('vnp_TxnRef') || urlParams.get('vnp_TransactionNo') || '',
            extraMedicines: []
          })
        } catch (err) {
          console.error("Lỗi xác nhận phát thuốc qua VNPay:", err)
        }
      }
      alert('Thanh toán đơn thuốc qua VNPay thành công!')
      await loadStock()
      await loadPrescriptions()
      if (pCode && prescriptions.value && prescriptions.value.length > 0) {
        const found = prescriptions.value.find(p => p.code === pCode || String(p.id) === String(donThuocId))
        if (found) {
          activePrescription.value = found
          receiptPrescription.value = JSON.parse(JSON.stringify(found))
          currentDispenseStep.value = 'complete'
        }
      }
    } else {
      alert('Thanh toán VNPay không thành công hoặc đã bị hủy. Mã lỗi: ' + vnp_ResponseCode)
      currentDispenseStep.value = 'payment'
    }
    window.history.replaceState({}, document.title, window.location.pathname)
  }
}

const summaryStats = ref({
  totalDispensed: 0,
  pendingDispense: 0,
  todayRevenue: 0,
  replacedRequests: 0,
  alertStockCount: 0,
  totalDispensedValue: 0,
  topMedicines: []
})

// ============ MAPPING TRẠNG THÁI: DB (enum) <-> UI (tiếng Việt) ============
// Backend lưu enum, UI hiển thị/so sánh tiếng Việt -> map 2 chiều ở đây
const STATUS_DB_TO_UI = {
  'CHO_PHAT_THUOC': 'Chờ gọi tên',
  'DANG_CHUAN_BI': 'Đang soạn thuốc',
  'DA_PHAT_THUOC': 'Đã nhận thuốc',
  'YEU_CAU_SUA_DON': 'Yêu cầu sửa đơn'
}
const STATUS_UI_TO_DB = Object.fromEntries(
  Object.entries(STATUS_DB_TO_UI).map(([db, ui]) => [ui, db])
)

const confirmPaymentAndComplete = async () => {
  // Kiểm tra nếu chọn thanh toán trực tuyến hoặc VNPay
  if (paymentMethod.value === 'online' || paymentMethod.value === 'vnpay') {
    await handleVNPayPayment();
  } else {
    // Luồng thanh toán tiền mặt
    if (changeAmountDue.value < 0) {
      alert('Số tiền khách đưa chưa đủ.');
      return;
    }
    if (!activePrescription.value) return;
    try {
      await apiClient.post(`/don-thuoc/${activePrescription.value.id}/xac-nhan`, {
        paymentMethod: 'TIEN_MAT',
        extraMedicines: (activePrescription.value.extraMedicines || []).map(m => ({
          name: m.name,
          qty: m.qty
        }))
      });
      alert('Cấp phát thuốc & thu tiền thành công!');
      receiptPrescription.value = JSON.parse(JSON.stringify(activePrescription.value));
      currentDispenseStep.value = 'complete';
      await loadStock();
      await loadPrescriptions();
      const found = prescriptions.value.find(p => p.id === activePrescription.value.id);
      if (found) activePrescription.value = found;
    } catch (err) {
      console.error('Lỗi khi xác nhận phát thuốc:', err);
      alert('Lỗi xác nhận phát thuốc: ' + (err.response?.data || err.message));
    }
  }
};




const printPocketLabels = () => {
  if (!receiptPrescription.value || !receiptPrescription.value.medicines) {
    alert("Không tìm thấy thông tin đơn thuốc để in nhãn!");
    return;
  }
  
  const winPrint = window.open('', '', 'width=800,height=600');
  let labelsHtml = '';
  
  receiptPrescription.value.medicines.forEach(item => {
    const medName = item.medicine?.tenThuoc || item.medicine?.name || 'Chưa rõ';
    const qty = item.soLuong || 0;
    const unit = item.medicine?.donViTinh || 'Viên';
    const usage = item.huongDanSuDung || '';
    
    labelsHtml += `
      <div class="label-box">
        <div class="hospital-name">BỆNH VIỆN ĐA KHOA CHUYÊN TUYÊN QUANG</div>
        <div class="patient-name">BN: <strong>${receiptPrescription.value.patientName}</strong> (${receiptPrescription.value.patientAge || '?'}t)</div>
        <div class="med-title">${medName}</div>
        <div class="med-qty">Số lượng: <strong>${qty} ${unit}</strong></div>
        <div class="med-usage"><em>HDSD: ${usage}</em></div>
        <div class="date-time">Ngày in: ${new Date().toLocaleDateString('vi-VN')}</div>
      </div>
    `;
  });

  winPrint.document.write(`
    <html>
      <head>
        <title>In nhãn dán bao bì thuốc</title>
        <style>
          body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; margin: 0; padding: 10px; display: flex; flex-wrap: wrap; gap: 15px; justify-content: flex-start; }
          .label-box {
            width: 300px;
            height: 180px;
            border: 2px dashed #000;
            border-radius: 10px;
            padding: 12px;
            box-sizing: border-box;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            page-break-inside: avoid;
            background-color: #fff;
          }
          .hospital-name { text-align: center; font-weight: bold; font-size: 13px; border-bottom: 1px solid #000; padding-bottom: 5px; margin-bottom: 5px; text-transform: uppercase; }
          .patient-name { font-size: 14px; margin-bottom: 4px; }
          .med-title { font-size: 16px; font-weight: 900; text-transform: uppercase; color: #000; margin-bottom: 4px; }
          .med-qty { font-size: 14px; margin-bottom: 4px; }
          .med-usage { font-size: 12px; font-style: italic; line-height: 1.3; flex-grow: 1; }
          .date-time { font-size: 10px; text-align: right; margin-top: auto; padding-top: 5px; border-top: 1px dashed #ccc; }
          @media print {
            @page { margin: 10mm; }
            body { padding: 0; }
          }
        </style>
      </head>
      <body>
        ${labelsHtml}
      </body>
    </html>
  `);
  
  winPrint.document.close();
  winPrint.focus();
  setTimeout(() => {
    winPrint.print();
    winPrint.close();
  }, 250);
};

function getMedicineUnitPrice(m) {
  const nameToMatch = m.medicine?.tenThuoc || m.medicine?.name || m.name
  if (!nameToMatch) return m.donGia || m.price || 0
  const stockItem = stock.value.find(s => s.name?.toLowerCase() === nameToMatch.toLowerCase())
  return stockItem ? stockItem.price : (m.donGia || m.price || 0)
}

function calculateReceiptTotal() {
  if (!receiptPrescription.value) return 0
  let total = 0
  if (receiptPrescription.value.medicines) {
    receiptPrescription.value.medicines.forEach(m => {
      total += (m.soLuong || m.qty || 1) * getMedicineUnitPrice(m)
    })
  }
  if (receiptPrescription.value.extraMedicines) {
    receiptPrescription.value.extraMedicines.forEach(em => {
      total += (em.qty || 0) * (em.price || 0)
    })
  }
  return total || activePrescriptionCosts.value?.total || 0
}

const printInvoice = () => {
  const printContent = document.getElementById('printable-receipt');
  if (!printContent) {
    alert("Không tìm thấy nội dung đơn thuốc để in!");
    return;
  }
  
  const winPrint = window.open('', '', 'width=950,height=750');
  winPrint.document.write(`
    <!DOCTYPE html>
    <html>
      <head>
        <meta charset="utf-8" />
        <title>Đơn Thuốc - Bệnh Viện Đa Khoa FPOLY</title>
        <style>
          @page { size: A4; margin: 15mm; }
          body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; padding: 20px; color: #000; background: #fff; line-height: 1.5; }
          table { width: 100%; border-collapse: collapse; margin-top: 12px; margin-bottom: 12px; }
          th, td { border: 1px solid #000; padding: 6px 8px; text-align: left; font-size: 13px; }
          th { background-color: #f3f4f6; }
          .no-print, button { display: none !important; }
        </style>
      </head>
      <body>
        ${printContent.innerHTML}
      </body>
    </html>
  `);
  
  winPrint.document.close();
  winPrint.focus();
  
  setTimeout(() => {
    winPrint.print();
    winPrint.close();
  }, 400);
};









function mapStatusToUi(dbStatus) {
  return STATUS_DB_TO_UI[dbStatus] || dbStatus
}
function mapStatusToDb(uiStatus) {
  return STATUS_UI_TO_DB[uiStatus] || uiStatus
}

onMounted(async () => {
  loadUser()
  await loadStock()
  await loadPrescriptions()
  syncQueueList()
  await handleVNPayCallback()
})

async function loadUser() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const data = JSON.parse(userJson)
    try {
      const res = await apiClient.get(`/bac-si/profile/${data.id}`)
      const d = res.data
      currentUser.value = {
        ...currentUser.value,
        ...data,
        fullName: d.hoTen || data.fullName || data.name || '',
        phone: d.soDienThoai || data.phone || '',
        email: d.email || data.email || '',
        avatar: d.anhNhanVien || '',
        gender: d.gioiTinh === 'Nu' ? 'Nữ' : (d.gioiTinh === 'Nam' ? 'Nam' : (d.gioiTinh || 'Chưa cập nhật')),
        ngaySinh: d.ngaySinh || '',
        address: d.diaChi || 'Chưa cập nhật',
        staffId: d.id ? String(d.id) : '',
        joinDate: d.ngayLam ? new Date(d.ngayLam).toLocaleDateString('vi-VN') : 'Chưa cập nhật'
      }
      
      // Đồng bộ thông tin ngược lại localStorage để HeaderNhanVien và Sidebar hiển thị đúng
      data.name = currentUser.value.fullName
      data.avatar = currentUser.value.avatar
      localStorage.setItem('currentUser', JSON.stringify(data))
    } catch (err) {
      console.error('Lỗi tải thông tin dược sĩ:', err)
    }
  }
}


async function loadStock() {
  try {
    const response = await apiClient.get('/kho-duoc/ton-kho');
    stock.value = response.data.map(item => ({
      name: item.tenThuoc,
      qty: item.soLuongKhaDung,
      unit: item.donViTinh,
      price: item.donGia,
      minStock: item.soLuongToiThieu
    }));
  } catch (error) {
    console.error("Lỗi:", error);
  }
}

async function loadPrescriptions() {
  try {
    if (stock.value.length === 0) {
      await loadStock();
    }

    const response = await apiClient.get('/don-thuoc/pending');

    let data = response.data;

    if (typeof data === "string") {
      try {
        data = JSON.parse(data);
      } catch (e) {
        console.error("Không thể parse JSON:", e);
        prescriptions.value = [];
        return;
      }
    }

    if (!Array.isArray(data)) {
      console.error("API không trả về mảng:", data);
      prescriptions.value = [];
      return;
    }

    const mapped = data.map(item => ({
      id: item.id,
      code: `DT-${item.id}`,
      date: item.ngayTao
        ? new Date(item.ngayTao).toLocaleDateString("vi-VN")
        : "",
      rawDate: item.ngayTao ? new Date(item.ngayTao) : null,
      doctor: item.bacSi?.hoTen || item.benhAn?.bacSi?.hoTen || item.nhanVien?.hoTen || "Chưa rõ",
      diagnose: item.benhAn?.chanDoan || "Chưa có chẩn đoán",
      status: mapStatusToUi(item.trangThai),
      stt: item.soThuTu || item.benhAn?.lichHen?.soThuTu || item.id,
      patientName: item.benhNhan?.hoTen || item.benhNhan?.ten || item.benhAn?.benhNhan?.hoTen || "Ẩn danh",
      patientAge: (item.benhNhan?.ngaySinh || item.benhAn?.benhNhan?.ngaySinh)
        ? new Date().getFullYear() -
          new Date(item.benhNhan?.ngaySinh || item.benhAn?.benhNhan?.ngaySinh).getFullYear()
        : (item.benhNhan?.tuoi || 0),
      medicines: item.ctDonThuocList || [],
      extraMedicines: []
    }));

    // Tải chi tiết các loại thuốc cho từng đơn để tính toán chính xác Báo Cáo Hiệu Suất
    await Promise.all(mapped.map(async (p) => {
      try {
        const detailRes = await apiClient.get(`/don-thuoc/${p.id}/chi-tiet`);
        if (detailRes.data && Array.isArray(detailRes.data)) {
          p.medicines = detailRes.data.filter(item => item.loai !== 'MUA_THEM');
          p.extraMedicines = detailRes.data.filter(item => item.loai === 'MUA_THEM').map(item => ({
            name: item.medicine?.tenThuoc || item.medicine?.name || item.name,
            qty: item.soLuong,
            price: item.medicine?.donGia || item.medicine?.gia || 0,
            unit: item.medicine?.donViTinh || 'Hộp',
            huongDanSuDung: item.huongDanSuDung
          }));
        }
      } catch (e) {
        console.warn(`Không thể tải chi tiết đơn thuốc DT-${p.id}:`, e);
      }
    }));

    prescriptions.value = mapped;
    calculateStats();

  } catch (error) {
    console.error("Lỗi khi gọi API /pending:", error);
    prescriptions.value = [];
  }
}

function calculateStats() {
  const list = prescriptions.value
  const completedList = list.filter(p => p.status === 'Đã nhận thuốc')

  summaryStats.value.totalDispensed = completedList.length
  summaryStats.value.pendingDispense = list.filter(p => p.status === 'Chờ gọi tên' || p.status === 'Chờ lấy thuốc' || p.status === 'Đang soạn thuốc').length
  summaryStats.value.alertStockCount = stock.value.filter(item => item.qty <= (item.minStock || 10)).length

  let extraRevenue = 0
  let totalPrescriptionValue = 0
  let replacementCount = 0
  const medCounts = {}

  completedList.forEach(p => {
    // Tiền thuốc gốc trong đơn đã phát hoàn thành
    if (p.medicines && Array.isArray(p.medicines)) {
      p.medicines.forEach(m => {
        const nameToMatch = m.medicine?.tenThuoc || m.name || ''
        const stockItem = stock.value.find(s => s.name?.toLowerCase() === nameToMatch.toLowerCase())
        const price = stockItem ? stockItem.price : (m.donGia || m.price || 0)
        const qty = m.soLuong || m.qty || 0
        totalPrescriptionValue += qty * price

        if (nameToMatch) {
          medCounts[nameToMatch] = (medCounts[nameToMatch] || 0) + qty
        }
      })
    }

    // Tiền thuốc mua thêm ngoài đơn đã phát hoàn thành
    if (p.extraMedicines && Array.isArray(p.extraMedicines)) {
      p.extraMedicines.forEach(em => {
        const price = em.price || 0
        const qty = em.qty || 0
        extraRevenue += qty * price
        totalPrescriptionValue += qty * price

        const nameToMatch = em.name || ''
        if (nameToMatch) {
          medCounts[nameToMatch] = (medCounts[nameToMatch] || 0) + qty
        }
      })
    }
  })

  summaryStats.value.todayRevenue = extraRevenue
  summaryStats.value.totalDispensedValue = totalPrescriptionValue

  const sortedMeds = Object.entries(medCounts)
    .map(([name, qty]) => ({ name, qty }))
    .sort((a, b) => b.qty - a.qty)
    .slice(0, 4)

  const maxQty = sortedMeds.length > 0 ? Math.max(...sortedMeds.map(m => m.qty)) : 1
  summaryStats.value.topMedicines = sortedMeds.map(m => ({
    name: m.name,
    qty: m.qty,
    percent: Math.round((m.qty / maxQty) * 100)
  }))
}


async function selectPrescription(p) {
  activePrescription.value = p;
  try {
    const response = await apiClient.get(`/don-thuoc/${p.id}/chi-tiet`);
    const allItems = response.data; 
    
    // Tách dữ liệu tại đây
    activePrescription.value.medicines = allItems.filter(item => item.loai !== 'MUA_THEM');
    activePrescription.value.extraMedicines = allItems.filter(item => item.loai === 'MUA_THEM').map(item => ({
        name: item.medicine.tenThuoc,
        qty: item.soLuong,
        price: item.medicine.donGia // Đảm bảo lấy giá từ DB
    }));
  } catch (err) {
    console.error("Lỗi:", err);
  }
}
// async function selectPrescription(p) {
//   activePrescription.value = p
//   console.log("Sau khi gán P:", activePrescription.value);
//   currentDispenseStep.value = 'detail'
//   showAddExtraForm.value = false

//   try {
//     const response = await apiClient.get(`/don-thuoc/${p.id}/chi-tiet`);
//     // response.data là List<CTDonThuoc>, mỗi phần tử có field "medicine" (không phải "thuoc")
//     activePrescription.value.medicines = response.data;
//   } catch (err) {
//     console.error("Lỗi khi tải chi tiết thuốc:", err);
//     alert("Không thể tải chi tiết đơn thuốc này!");
//   }
// }



async function startDispenseFlow() {
  if (!activePrescription.value) return;

  try {
    activePrescription.value.status = 'Đang soạn thuốc';

    // ĐÃ SỬA: m.thuoc -> m.medicine (đúng tên field trong entity CTDonThuoc)
    verifiedMedicines.value = activePrescription.value.medicines.map(m => ({
      name: m.medicine?.tenThuoc || 'Thuốc không xác định',
      use: m.huongDanSuDung || '',
      qty: m.soLuong || 0,
      unit: m.medicine?.donViTinh || '',
      verifiedQty: m.soLuong || 0
    }));

    currentDispenseStep.value = 'verify';

    // Gọi API cập nhật trạng thái "Đang soạn thuốc" ngay khi bắt đầu soạn
    await apiClient.put(`/don-thuoc/${activePrescription.value.id}/trang-thai`, {
      trangThai: mapStatusToDb('Đang soạn thuốc')
    });

    console.log("Đã chuyển thành công sang Bước 2");
  } catch (error) {
    console.error("Lỗi khi chuyển trang:", error);
  }
}

function getStockItem(medName) {
  return stock.value.find(s => s.name.toLowerCase() === medName.toLowerCase())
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

const availableAlternatives = computed(() => {
  if (!replaceTargetMed.value) return []
  const original = replaceTargetMed.value.name
  return stock.value.filter(s => s.qty > 0 && s.name !== original)
})

function isSameDay(d1, d2) {
  return d1.getFullYear() === d2.getFullYear() &&
         d1.getMonth() === d2.getMonth() &&
         d1.getDate() === d2.getDate()
}

function isToday(d) {
  const now = new Date()
  return isSameDay(d, now)
}

function isThisWeek(d) {
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const dayOfWeek = today.getDay()
  const monday = new Date(today)
  monday.setDate(today.getDate() - (dayOfWeek === 0 ? 6 : dayOfWeek - 1))
  
  const sunday = new Date(monday)
  sunday.setDate(monday.getDate() + 6)
  
  const target = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  return target >= monday && target <= sunday
}

function isThisMonth(d) {
  const now = new Date()
  return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()
}

function isSameAsSelectedCustomDate(d, customStr) {
  if (!customStr) return true
  const parts = customStr.split('-')
  if (parts.length !== 3) return false
  const year = parseInt(parts[0], 10)
  const month = parseInt(parts[1], 10) - 1
  const day = parseInt(parts[2], 10)
  return d.getFullYear() === year && d.getMonth() === month && d.getDate() === day
}

function setTimeFilter(range) {
  selectedTimeRange.value = range
  if (range !== 'custom') {
    customFilterDate.value = ''
  }
}

function onCustomDateChange() {
  if (customFilterDate.value) {
    selectedTimeRange.value = 'custom'
  } else {
    selectedTimeRange.value = 'all'
  }
}

const filteredPrescriptions = computed(() => {
  let list = prescriptions.value

  if (searchPrescriptionQuery.value.trim() !== '') {
    const q = searchPrescriptionQuery.value.toLowerCase()
    list = list.filter(p =>
      p.code.toLowerCase().includes(q) ||
      p.patientName.toLowerCase().includes(q) ||
      p.doctor.toLowerCase().includes(q)
    )
  }

  // Lọc theo khoảng thời gian
  if (selectedTimeRange.value === 'today') {
    list = list.filter(p => p.rawDate && isToday(p.rawDate))
  } else if (selectedTimeRange.value === 'week') {
    list = list.filter(p => p.rawDate && isThisWeek(p.rawDate))
  } else if (selectedTimeRange.value === 'month') {
    list = list.filter(p => p.rawDate && isThisMonth(p.rawDate))
  } else if (selectedTimeRange.value === 'custom' && customFilterDate.value) {
    list = list.filter(p => p.rawDate && isSameAsSelectedCustomDate(p.rawDate, customFilterDate.value))
  }

  return list
})

const availableExtraMedicines = computed(() => {
  return stock.value.filter(s => s.qty > 0)
})


function addExtraMedicine(medicine) {

  console.log("ĐÃ VÀO addExtraMedicine", medicine);

const stockItem = stock.value.find(s => s.name.toLowerCase() === medicine.name.toLowerCase())
  const price = stockItem ? stockItem.price : 0

  // 2. Ép Vue nhận diện thay đổi bằng cách tạo mảng mới (Immutability)
  // Thay vì dùng push(), ta gán lại bằng spread operator [...]
  const newItem = {
    name: medicine.name,
    qty: medicine.selectedQty,
    price: price
  };

  // Cập nhật lại mảng bằng cách gán lại, giúp Vue trigger re-render giao diện
  activePrescription.value.extraMedicines = [...activePrescription.value.extraMedicines, newItem];
  
  console.log("Mảng mua thêm sau khi add:", activePrescription.value.extraMedicines);


}

  // Tìm thuốc trong kho để lấy giá chính xác
  // const stockItem = stock.value.find(s => s.name.toLowerCase() === medicine.name.toLowerCase());
  // const currentPrice = stockItem ? stockItem.price : 0;

  // const newItem = {
  //   name: medicine.name,
  //   qty: medicine.selectedQty || 1,
  //   price: currentPrice // Đảm bảo gán giá vào đây
  // };

  // // Nếu extraMedicines chưa được khởi tạo, hãy khởi tạo nó
  // if (!activePrescription.value.extraMedicines) {
  //   activePrescription.value.extraMedicines = [];
  // }

  // activePrescription.value.extraMedicines = [...activePrescription.value.extraMedicines, newItem];
  // console.log("Mảng mua thêm sau khi add:", activePrescription.value.extraMedicines);



// function addExtraMedicine(medicine) {
//   const stockItem = stock.value.find(s => s.name.toLowerCase() === medicine.name.toLowerCase())
//   const price = stockItem ? stockItem.price : 0

//   const newItem = {
//     name: medicine.name,
//     qty: medicine.selectedQty,
//     price: price
//   };

//   activePrescription.value.extraMedicines = [...activePrescription.value.extraMedicines, newItem];

//   console.log("Mảng mua thêm sau khi add:", activePrescription.value.extraMedicines);
  
// }



function removeExtraMedicine(index) {
  activePrescription.value.extraMedicines.splice(index, 1)
}

function updatePrescriptions(newPres) {
  prescriptions.value = newPres
  calculateStats()
  syncQueueList()
}

function updateStock(newStock) {
  stock.value = newStock
  calculateStats()
}

function updateCallingPatient(patient) {
  currentCallingPatient.value = patient
}

function handleSaveProfile(updatedProfile) {
  currentUser.value = updatedProfile
  localStorage.setItem('currentUser', JSON.stringify(updatedProfile))
  alert('✅ Đã lưu thông tin cá nhân thành công!')
}

function proceedToPaymentStep() {
  console.log("--- Bắt đầu quy trình kiểm tra ---");

  if (!verifiedMedicines.value || verifiedMedicines.value.length === 0) {
    console.warn("Danh sách thuốc trống!");
    alert("Không có thuốc nào để xác nhận!");
    return;
  }

  for (let i = 0; i < verifiedMedicines.value.length; i++) {
    let m = verifiedMedicines.value[i];

    console.log(`Đang kiểm tra [${i}]: ${m.name}, SL: ${m.verifiedQty}`);

    if (!m.verifiedQty || m.verifiedQty <= 0) {
      alert(`Số lượng thực tế của thuốc ${m.name} phải lớn hơn 0!`);
      return;
    }

    const check = checkStockSufficiency(m.name, m.verifiedQty);

    if (!check || !check.ok) {
      console.error(`Lỗi tại thuốc ${m.name}:`, check);
      alert(`Thuốc ${m.name} không đủ tồn kho hoặc dữ liệu sai. (Chi tiết: ${check?.text || 'Lỗi không xác định'})`);
      return;
    }
  }

  try {
    activePrescription.value.medicines = verifiedMedicines.value.map(m => ({
      medicine: { tenThuoc: m.name, donViTinh: m.unit },
      soLuong: m.verifiedQty,
      huongDanSuDung: m.use
    }));

    console.log("Đang gán giá trị payment...");
    currentDispenseStep.value = 'payment';

    console.log("Chuyển trang hoàn tất!");
  } catch (err) {
    console.error("Lỗi nghiêm trọng khi cập nhật dữ liệu:", err);
    alert("Có lỗi xảy ra khi lưu đơn thuốc!");
  }
}

function triggerOnlinePaymentScan() {
  onlinePaymentStatus.value = 'processing'
  setTimeout(() => {
    onlinePaymentStatus.value = 'success'
    alert('💳 CỔNG THANH TOÁN: Giao dịch quét mã QR trực tuyến THÀNH CÔNG!')
  }, 2200)
}

// ============ ĐÃ SỬA: gửi kèm extraMedicines lên Backend để trừ kho + lưu vào CTDonThuoc ============
// async function confirmDispenseAndCheckout() {
//   try {
//     const extraMedicinesPayload = (activePrescription.value.extraMedicines || []).map(em => ({
//       name: em.name,
//       qty: em.qty
//     }))

//     await apiClient.post(`/don-thuoc/${activePrescription.value.id}/xac-nhan`, {
//       paymentMethod: paymentMethod.value,
//       extraMedicines: extraMedicinesPayload
//     });

//     alert('Đã cập nhật trạng thái đơn thuốc và trừ tồn kho thành công!');

//     receiptPrescription.value = activePrescription.value

//     await loadPrescriptions();
//     await loadStock(); // đồng bộ lại tồn kho sau khi Backend đã trừ
//     currentDispenseStep.value = 'complete';
//   } catch (error) {
//     //alert("Có lỗi xảy ra: " + (error.response?.data || "Không thể thực hiện phát thuốc"));
//     console.error("Chi tiết lỗi phát thuốc:", error);
    
//     let errorMsg = "Không thể thực hiện phát thuốc";
//     if (error.response?.data) {
//       if (typeof error.response.data === 'string') {
//         errorMsg = error.response.data;
//       } else if (error.response.data.message) {
//         errorMsg = error.response.data.message;
//       } else {
//         errorMsg = JSON.stringify(error.response.data);
//       }
//     }
    
//     alert("Có lỗi xảy ra: " + errorMsg);
//   }
// }

async function confirmDispenseAndCheckout() {
  try {
    // Đảm bảo chỉ gửi danh sách thuốc mua thêm hợp lệ và đúng định dạng
    const extraMedicinesPayload = (activePrescription.value.extraMedicines || []).map(em => ({
      name: em.name,
      qty: em.qty,
      price: em.price // Gửi kèm theo giá để backend dễ xử lý hóa đơn
    }))

    const payload = {
      paymentMethod: paymentMethod.value,
      extraMedicines: extraMedicinesPayload,
      totalAmount: activePrescriptionCosts.value.total // Gửi kèm tổng tiền nếu cần thiết
    };

    console.log("Payload gửi lên backend:", payload);

    await apiClient.post(`/don-thuoc/${activePrescription.value.id}/xac-nhan`, payload);

    alert('Đã cập nhật trạng thái đơn thuốc và trừ tồn kho thành công!');

    receiptPrescription.value = activePrescription.value;

    await loadPrescriptions();
    await loadStock(); 
    currentDispenseStep.value = 'complete';
  } catch (error) {
    console.error("Chi tiết lỗi phát thuốc:", error);
    
    let errorMsg = "Không thể thực hiện phát thuốc";
    if (error.response?.data) {
      if (typeof error.response.data === 'string') {
        errorMsg = error.response.data;
      } else if (error.response.data.message) {
        errorMsg = error.response.data.message;
      }
    }
    
    alert("Có lỗi xảy ra: " + errorMsg);
  }
}



//đoạn này
// Ví dụ hàm xử lý khi bấm nút Xác nhận thanh toán
// Hàm xử lý thanh toán MoMo
// async function handlePayment() {
//   if (paymentMethod.value === 'momo') {
//     try {
//       const payload = {
//         lichHenId: activePrescription.value?.id, // Lấy ID của đơn thuốc hiện tại
//         amount: activePrescriptionCosts.value.total, // Lấy tổng tiền đã tính toán tự động
//         orderInfo: `Thanh toan don thuoc #${activePrescription.value?.code || activePrescription.value?.id}`
//       };

//       // Sử dụng apiClient (có cấu hình sẵn baseURL) thay vì axios thuần
//       const response = await apiClient.post('/momo/create-payment', payload);
      
//       // Kiểm tra nếu có trả về link payUrl thì chuyển hướng người dùng sang MoMo
//       if (response.data && response.data.payUrl) {
//         window.location.href = response.data.payUrl;
//       } else {
//         alert('Không lấy được đường dẫn thanh toán MoMo!');
//       }
//     } catch (error) {
//       console.error('Lỗi khi tạo thanh toán MoMo:', error);
//       alert('Có lỗi xảy ra khi kết nối cổng thanh toán MoMo.');
//     }
//   } else {
//     // Xử lý thanh toán tiền mặt (hoặc các hình thức khác)
//     console.log('Thanh toán bằng tiền mặt');
//   }
// }
  
//thanh toán VNpay
async function handleVNPayPayment() {
  try {
    // Chuẩn bị payload khớp với VNPayRequest ở backend của bạn
    const payload = {
      lichHenId: Number(activePrescription.value?.id), // Hoặc mã đơn thuốc tương ứng
      amount: Number(activePrescriptionCosts.value.total), // Tổng tiền cần thanh toán
      orderInfo: `Thanh toan don thuoc #${activePrescription.value?.code || activePrescription.value?.id}`,
      bankCode: "",
      language: "vn",
      returnUrl: `${window.location.origin}/duoc-si?prescriptionCode=${encodeURIComponent(activePrescription.value?.code || '')}`
    };

    // Gọi API tạo URL thanh toán VNPay
    const response = await apiClient.post('/vnpay/create-payment', payload);
    
    // Backend trả về VNPayResponse chứa payUrl
    if (response.data && response.data.payUrl) {
      // Chuyển hướng người dùng sang trang thanh toán VNPay
      window.location.href = response.data.payUrl;
    } else {
      alert('Không lấy được đường dẫn thanh toán VNPay!');
    }
  } catch (error) {
    console.error('Lỗi khi tạo thanh toán VNPay:', error);
    alert('Có lỗi xảy ra khi kết nối cổng thanh toán VNPay.');
  }
}




function requestPrescriptionEdit(reason) {
  if (!activePrescription.value) return

  const p = activePrescription.value

  // Gọi API cập nhật trạng thái "Yêu cầu sửa đơn" trên Backend
  apiClient.put(`/don-thuoc/${p.id}/trang-thai`, {
    trangThai: mapStatusToDb('Yêu cầu sửa đơn')
  }).catch(err => console.error("Lỗi cập nhật trạng thái yêu cầu sửa đơn:", err))

  const list = [...prescriptions.value]
  const idx = list.findIndex(pr => pr.code === p.code)
  if (idx !== -1) {
    list[idx].status = 'Yêu cầu sửa đơn'
    list[idx].needEditReason = reason || 'Thiếu thuốc thực tế tại quầy'
    prescriptions.value = list
  }

  alert(`📢 Đã gửi yêu cầu sửa đơn thuốc cho Bác sĩ!\nLý do: ${reason}\nHàng giữ tạm thời đã được giải phóng.`)
  resetDispenseFlow()
}

function syncQueueList() {
  queueList.value = prescriptions.value
    .filter(p => p.status === 'Chờ gọi tên' || p.status === 'Đang soạn thuốc')
    .map((p, idx) => ({
      code: p.code,
      name: p.patientName,
      status: p.status,
      stt: p.stt || p.id || (idx + 1)
    }))
}

function callPatientName() {
  if (!activePrescription.value) return

  const p = activePrescription.value
  currentCallingPatient.value = {
    code: p.code,
    name: p.patientName,
    location: 'Nhà thuốc bệnh viện'
  }

  if (p.status === 'Chờ gọi tên') {
    p.status = 'Đang soạn thuốc'
    syncQueueList()
  }

  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel()
    const speechText = `Xin mời bệnh nhân ${p.patientName}, sở hữu mã số đơn thuốc ${p.code.replace('DT-', 'Đê Tê ')}, đến Nhà thuốc bệnh viện để nhận thuốc.`
    const utterance = new SpeechSynthesisUtterance(speechText)
    utterance.lang = 'vi-VN'
    utterance.rate = 0.85
    utterance.volume = 1.0

    const voices = window.speechSynthesis.getVoices()
    const viVoice = voices.find(v => v.lang === 'vi-VN' || v.name.toLowerCase().includes('vietnamese') || v.name.toLowerCase().includes('an'))
    if (viVoice) {
      utterance.voice = viVoice
    }
    window.speechSynthesis.speak(utterance)
  }
}

function resetDispenseFlow() {
  activePrescription.value = null
  currentDispenseStep.value = 'detail'
}

function startEditProfile() {
  editForm.value = {
    fullName: currentUser.value.fullName,
    phone: currentUser.value.phone,
    email: currentUser.value.email,
    gender: currentUser.value.gender,
    ngaySinh: currentUser.value.ngaySinh,
    address: currentUser.value.address
  }
  isEditingProfile.value = true
}

async function saveProfile() {
  const userJson = localStorage.getItem('currentUser')
  if (!userJson) return
  const u = JSON.parse(userJson)
  try {
    const payload = {
      fullName: editForm.value.fullName,
      phone: editForm.value.phone,
      email: editForm.value.email,
      address: editForm.value.address || 'Chưa cập nhật',
      gender: editForm.value.gender === 'Nữ' ? 'Nu' : (editForm.value.gender === 'Nam' ? 'Nam' : 'Khac'),
      ngaySinh: editForm.value.ngaySinh || null
    }
    await apiClient.put(`/auth/update-profile/${u.id}`, payload)
    currentUser.value = {
      ...currentUser.value,
      fullName: editForm.value.fullName,
      phone: editForm.value.phone,
      email: editForm.value.email,
      gender: editForm.value.gender,
      ngaySinh: editForm.value.ngaySinh,
      address: editForm.value.address
    }
    
    // Đồng bộ ngược lại localStorage
    const data = JSON.parse(localStorage.getItem('currentUser') || '{}')
    data.name = currentUser.value.fullName
    data.avatar = currentUser.value.avatar
    localStorage.setItem('currentUser', JSON.stringify(data))
    
    isEditingProfile.value = false
    alert('Thông tin cá nhân đã được cập nhật thành công lên hệ thống!')
  } catch (err) {
    console.error('Lỗi khi cập nhật hồ sơ dược sĩ:', err)
    alert('Không thể lưu thông tin cá nhân lên hệ thống!')
  }
}
///thanh toán 
const activePrescriptionCosts = computed(() => {
  if (!activePrescription.value) return { base: 0, extra: 0, total: 0 }
  
  // Tính tiền thuốc trong đơn
  let baseCost = 0
  activePrescription.value.medicines.forEach(m => {
    const nameToMatch = m.medicine?.tenThuoc || m.name
    const stockItem = stock.value.find(s => s.name.toLowerCase() === nameToMatch.toLowerCase())
    const price = stockItem ? stockItem.price : 0
    baseCost += (m.soLuong || m.qty || 0) * price
  })

   console.log("extraMedicines:", activePrescription.value.extraMedicines)


  // Tính tiền mua thêm
  let extraCost = 0
  if (activePrescription.value.extraMedicines && activePrescription.value.extraMedicines.length > 0) {
    activePrescription.value.extraMedicines.forEach(em => {
      // Dùng || 0 để tránh lỗi NaN nếu price bị undefined
      const price = em.price || 0;
      const qty = em.qty || 0;
      extraCost += qty * price;
    })
  }

  return {
    base: baseCost,
    extra: extraCost,
    total: baseCost + extraCost
  }
})


///in hóa đơn
const openReceipt = (p) => {
  if (!p) {
    console.error("Lỗi: Không tìm thấy dữ liệu đơn thuốc để in!");
    return;
  }


  console.log("Dữ liệu đơn thuốc thực tế:", JSON.parse(JSON.stringify(p)));
  
  receiptPrescription.value = p;
  showReceiptModal.value = true;
  
  nextTick(() => {
    console.log("Đã sẵn sàng in hóa đơn cho mã:", p.code);
  });
};

// const openReceipt = (prescription) => {
//   if (!prescription) return;
//   receiptPrescription.value = { ...prescription }; 
//   showReceiptModal.value = true; 
// };




// const activePrescriptionCosts = computed(() => {
//  // console.log("Dữ liệu đơn hiện tại:", activePrescription.value);
//   if (!activePrescription.value) return { base: 0, extra: 0, total: 0 }
// //theo đơn đang đúng
//   let baseCost = 0
//   activePrescription.value.medicines.forEach(m => {
//     // ĐÃ SỬA: m.thuoc -> m.medicine (đúng tên field entity CTDonThuoc)
//     const nameToMatch = m.medicine?.tenThuoc || m.name
//     const stockItem = stock.value.find(s => s.name === nameToMatch)
//     const price = stockItem ? stockItem.price : 0
//     baseCost += (m.soLuong || m.qty || 0) * price
//   })


// // mua thêm
//   let extraCost = 0
//   console.log("Dữ liệu mua thêm:", activePrescription.value.extraMedicines);
//   if (activePrescription.value.extraMedicines) {
//     activePrescription.value.extraMedicines.forEach(em => {
//       extraCost += em.qty * em.price
//     })
//   }



//   return {
//     base: baseCost,
//     extra: extraCost,
//     total: baseCost + extraCost
//   }
// })





////
const changeAmountDue = computed(() => {
  return cashAmountGiven.value - activePrescriptionCosts.value.total
})

function getStockPrice(medName) {
  const item = stock.value.find(s => s.name.toLowerCase() === medName.toLowerCase())
  return item ? item.price : 0
}

watch(prescriptions, () => {
  syncQueueList()
}, { deep: true })

const totalAmount = computed(() => {
  return activePrescriptionCosts.value.total
})

const createVNPayPayment = async () => {
  if (!activePrescription.value) return;
  const payload = {
    lichHenId: Number(activePrescription.value.id), // Đảm bảo ép kiểu số nguyên
    amount: Number(totalAmount.value),             // Đảm bảo ép kiểu số
    orderInfo: `Thanh toan don thuoc ${activePrescription.value.code || ''}`,
    bankCode: "",
    language: "vn",
    returnUrl: `${window.location.origin}/duoc-si?prescriptionCode=${encodeURIComponent(activePrescription.value.code || '')}`
  };

  console.log("Payload gửi lên VNPay:", payload); // Mở F12 xem dòng này log ra gì

  try {
    const response = await axios.post('/vnpay/create-payment', payload);
    const paymentUrl = response.data.paymentUrl || response.data.url;
    if (paymentUrl) {
      window.location.href = paymentUrl;
    } else {
      alert('Không thể tạo liên kết thanh toán VNPay.');
    }
  } catch (error) {
    console.error('Lỗi chi tiết từ Server:', error.response?.data);
    alert('Lỗi tạo giao dịch: ' + (error.response?.data?.message || error.message));
  }
}

let wsUnsubs = []
let pollTimer = null

onMounted(async () => {
  await loadStock()
  await loadPrescriptions()
  await handleVNPayCallback()

  // Realtime WebSocket subscription
  wsUnsubs.push(wsService.subscribe('/topic/duoc-si', async () => {
    await loadStock()
    await loadPrescriptions()
  }))

  pollTimer = setInterval(async () => {
    await loadPrescriptions()
  }, 10000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
  wsUnsubs.forEach(unsub => unsub())
})

</script>




<template>
  <div class="h-full bg-gray-50 flex overflow-hidden">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 shrink-0 h-full overflow-y-auto">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="pharmacistAvatarUrl" class="w-12 h-12 rounded-full shadow-xs border border-blue-100 overflow-hidden bg-white">
            <img :src="pharmacistAvatarUrl" alt="Pharmacist Avatar" class="w-full h-full object-cover" />
          </div>
          <div>
            <h4 class="text-sm font-bold text-gray-800">Dược Sĩ Cấp Phát</h4>
            <span class="text-xs text-blue-600 font-semibold"><p>{{ currentUser.fullName }}</p></span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'prescriptions'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'prescriptions' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-receipt-cutoff text-lg"></i>
            Xử lý đơn thuốc
          </button>
          
          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'queue' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-megaphone text-lg"></i>
            Màn hình gọi tên
          </button>


          <button 
            @click="activeMenu = 'reports'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'reports' ? 'bg-blue-50 text-blue-850 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-graph-up-arrow text-lg"></i>
            Báo cáo hiệu suất
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-blue-50 text-blue-855 shadow-xs' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>


    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 h-full overflow-y-auto p-4 md:p-8 pb-24 bg-blue-50/40">
      <div v-if="activeMenu === 'prescriptions'" class="grid grid-cols-1 sm:grid-cols-3 lg:grid-cols-3 gap-5 mb-8 animate-fade-in">
        <!-- Card 1 -->
        <div class="bg-linear-to-br/srgb from-amber-50/40 to-white hover:from-amber-50 hover:to-white p-5 rounded-[24px] border border-amber-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-amber-700 font-black uppercase tracking-wider">Đơn Chờ Phát</span>
            <h4 class="text-2xl font-black text-amber-800 mt-1">{{ summaryStats.pendingDispense }} toa</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-amber-500 to-orange-500 text-white shadow-lg shadow-amber-200/50 flex items-center justify-center">
            <i class="bi bi-clock-history text-lg"></i>
          </span>
        </div>

        <!-- Card 2 -->
        <div class="bg-linear-to-br/srgb from-blue-50/40 to-white hover:from-blue-50 hover:to-white p-5 rounded-[24px] border border-blue-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-blue-700 font-black uppercase tracking-wider">Đã Cấp Hôm Nay</span>
            <h4 class="text-2xl font-black text-blue-800 mt-1">{{ summaryStats.totalDispensed }} toa</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-blue-500 to-indigo-500 text-white shadow-lg shadow-blue-200/50 flex items-center justify-center">
            <i class="bi bi-check-circle text-lg"></i>
          </span>
        </div>

        <!-- Card 3 -->
        <div class="bg-linear-to-br/srgb from-emerald-50/40 to-white hover:from-emerald-50 hover:to-white p-5 rounded-[24px] border border-emerald-100 shadow-xs transition-all duration-300 hover:-translate-y-0.5 hover:shadow-md flex items-center justify-between">
          <div>
            <span class="text-[11px] text-emerald-700 font-black uppercase tracking-wider">Bán Thuốc Mua Kèm</span>
            <h4 class="text-2xl font-black text-emerald-800 mt-1">{{ summaryStats.todayRevenue.toLocaleString('vi-VN') }}đ</h4>
          </div>
          <span class="w-12 h-12 rounded-2xl bg-linear-to-br/srgb from-emerald-500 to-teal-500 text-white shadow-lg shadow-emerald-200/50 flex items-center justify-center">
            <i class="bi bi-wallet2 text-lg"></i>
          </span>
        </div>
      </div>

      <!-- ==================== TAB 1: PRESCRIPTIONS & WORKSPACE ==================== -->
      <div v-if="activeMenu === 'prescriptions'" class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start animate-fade-in">
        
        <!-- Prescriptions list sidebar (Left Col) -->
        <div class="lg:col-span-4 bg-white p-4 rounded-3xl border border-blue-100 shadow-xs space-y-4">
          <div class="flex justify-between items-center border-b border-blue-50 pb-2">
            <h2 class="text-sm font-bold text-slate-800">Đơn Thuốc Bác Sĩ Gửi Về</h2>
            <span class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded-sm font-mono">
              {{ selectedTimeRange === 'all' ? 'Tất cả' :
                 selectedTimeRange === 'today' ? 'Hôm nay' :
                 selectedTimeRange === 'week' ? 'Tuần này' :
                 selectedTimeRange === 'month' ? 'Tháng này' :
                 (customFilterDate ? new Date(customFilterDate).toLocaleDateString('vi-VN') : '') }}
            </span>
          </div>

          <!-- Search & Filter controls -->
          <div class="space-y-3">
            <div class="relative">
              <input 
                v-model="searchPrescriptionQuery"
                type="text" 
                placeholder="Tìm mã đơn, tên bệnh nhân..." 
                class="w-full text-xs bg-slate-55 border border-blue-100/80 rounded-xl px-9 py-2 text-slate-800 focus:outline-hidden focus:border-blue-500 focus:ring-1 focus:ring-blue-500/30 placeholder:text-slate-450"
              />
              <i class="bi bi-search absolute left-3 top-2.5 text-slate-400 text-xs"></i>
            </div>

            <!-- Quick time filters -->
            <div class="flex flex-wrap gap-1.5">
              <button 
                @click="setTimeFilter('all')" 
                class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
                :class="selectedTimeRange === 'all' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
              >
                Tất cả
              </button>
              <button 
                @click="setTimeFilter('today')" 
                class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
                :class="selectedTimeRange === 'today' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
              >
                Hôm nay
              </button>
              <button 
                @click="setTimeFilter('week')" 
                class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
                :class="selectedTimeRange === 'week' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
              >
                Tuần
              </button>
              <button 
                @click="setTimeFilter('month')" 
                class="px-2.5 py-1 text-[10px] font-bold rounded-lg transition-all border"
                :class="selectedTimeRange === 'month' ? 'bg-blue-600 border-blue-600 text-white shadow-xs' : 'bg-slate-50 border-slate-150 text-slate-600 hover:bg-slate-100'"
              >
                Tháng
              </button>
            </div>

            <!-- Calendar date picker filter -->
            <div class="flex items-center gap-2">
              <span class="text-[10px] text-slate-400 font-bold uppercase whitespace-nowrap">Chọn ngày:</span>
              <input 
                type="date" 
                v-model="customFilterDate" 
                @change="onCustomDateChange"
                class="flex-1 text-xs bg-slate-55 border border-blue-100/80 rounded-xl px-3 py-1.5 text-slate-800 focus:outline-hidden focus:border-blue-500"
              />
            </div>
          </div>

          <!-- Prescription Item list -->
          <div class="space-y-2 max-h-[500px] overflow-y-auto pr-1">
            <div 
              v-for="p in filteredPrescriptions" 
              :key="p.id"
              @click="selectPrescription(p)"
              class="p-3.5 rounded-2xl border transition-all cursor-pointer group"
              :class="activePrescription?.id === p.id 
                ? 'bg-blue-50/80 border-blue-400/60 shadow-xs'
                : 'border-slate-100 bg-slate-50/50 hover:bg-white hover:border-blue-200 hover:shadow-xs'"
            >
              <div class="flex justify-between items-center mb-1.5">
                <span class="font-bold text-xs font-mono text-blue-600 group-hover:text-blue-700">{{ p.code }}</span>
                <span class="text-[9px] font-extrabold px-2 py-0.5 rounded-sm uppercase tracking-wider"
                      :class="p.status === 'Đã nhận thuốc' 
                        ? 'bg-emerald-100 text-emerald-800 border border-emerald-200' 
                        : p.status === 'Đang soạn thuốc'
                          ? 'bg-blue-100 text-blue-800 border border-blue-200'
                          : 'bg-amber-100 text-amber-800 border border-amber-200'">
                  {{ p.status }}
                </span>
              </div>
              <div class="flex justify-between text-[11px] text-slate-600">
                <span class="font-semibold text-slate-800">{{ p.patientName }} ({{ p.patientAge }}t)</span>
                <span class="font-mono text-[9px] text-slate-450">{{ p.date }}</span>
              </div>
              <p class="text-[10px] text-slate-500 mt-1 italic truncate">Chẩn đoán: {{ p.diagnose }}</p>
            </div>

            <div v-if="filteredPrescriptions.length === 0" class="text-center py-12 text-slate-400 text-xs">
              <span class="text-2xl block mb-2">🔍</span>
              Không tìm thấy đơn thuốc phù hợp.
            </div>
          </div>
        </div>

        <!-- Dispensing Workspace (Right Col) -->
        <div class="lg:col-span-8 bg-white p-6 rounded-3xl border border-blue-100 shadow-xs min-h-[500px] flex flex-col justify-between">
          <div v-if="activePrescription && activePrescription.id" class="space-y-6 flex-1 flex flex-col justify-between animate-fade-in">
            
            <!-- STEP-BY-STEP PROGRESS BAR -->
            <div class="flex items-center justify-between border-b border-blue-50 pb-4">
              <div class="flex items-center gap-3">
                <span class="font-bold text-xs text-blue-800">Quy trình cấp phát:</span>
                <div class="flex items-center gap-2">
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'detail' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
                    1. Chi tiết đơn
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'verify' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
                    2. Soạn & Nhập số lượng
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'payment' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
                    3. Thanh toán
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'complete' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
                    4. In nhãn & hóa đơn
                  </span>
                </div>
              </div>
              <button 
                @click="resetDispenseFlow" 
                class="text-xs font-bold text-slate-500 hover:text-slate-700 px-3 py-1 bg-slate-100 rounded-lg"
              >
                Đóng
              </button>
            </div>

            <!-- ==================== DISPENSING STEP: 1. DETAILS ==================== -->
            <div v-if="currentDispenseStep === 'detail'" class="space-y-6 flex-1 flex flex-col justify-between">
              <div class="space-y-6">
                <!-- Patient & Prescription details -->
                <div class="flex flex-col sm:flex-row justify-between items-start sm:items-center border-b border-blue-50 pb-3 gap-2">
                  <div>
                    <h3 class="text-base font-extrabold text-slate-800 flex items-center gap-2">
                      Đơn thuốc: <span class="font-mono text-blue-600 font-black text-lg">{{ activePrescription.code }}</span>
                    </h3>
                    <p class="text-xs text-slate-500 mt-0.5">
                      Bệnh nhân: <strong class="text-slate-800">{{ activePrescription.patientName }}</strong> ({{ activePrescription.patientAge }} tuổi) | Bác sĩ: <span class="italic text-slate-700 font-semibold">{{ activePrescription.doctor }}</span> | Ngày kê đơn: <span class="font-mono text-slate-700 font-semibold">{{ activePrescription.date }}</span>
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

                <!-- Prescription Medicines summary -->
                <div class="space-y-3">
                  <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Danh mục thuốc BHYT chỉ định:</h4>
                  <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
                    <table class="w-full text-left text-xs border-collapse">
                      <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
                        <tr>
                          <th class="py-2.5 px-4">Tên thuốc</th>
                          <th class="py-2.5 px-4 text-center">Số lượng kê đơn</th>
                          <th class="py-2.5 px-4">Đơn vị</th>
                          <th class="py-2.5 px-4">Hướng dẫn sử dụng chi tiết</th>
                        </tr>
                      </thead>
                      <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                        <tr 
                          v-for="item in activePrescription?.medicines" 
                          :key="item.id"
                        >
                          <td class="py-3 px-4 text-xs font-semibold">{{ item.medicine?.tenThuoc }}</td>
                          <td class="py-3 px-4 text-xs text-center font-mono font-bold text-blue-600">{{ item.soLuong }}</td>
                          <td class="py-3 px-4 text-xs">{{ item.medicine?.donViTinh }}</td>
                          <td class="py-3 px-4 text-xs italic text-slate-500">{{ item.huongDanSuDung }}</td>
                        </tr>
                        <tr v-if="!activePrescription?.medicines || activePrescription.medicines.length === 0">
                          <td colspan="4" class="py-6 text-center text-slate-400 text-xs">Đang tải danh sách thuốc...</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </div>
              </div>

              <!-- Dispensing detail bottom bar -->
              <div class="border-t border-blue-100 pt-5 mt-6 flex justify-end gap-3 shrink-0">


                <button 
                  v-if="activePrescription.status !== 'Đã nhận thuốc'"
                  @click="startDispenseFlow"
                  :disabled="activePrescription.status === 'Đã nhận thuốc'"
                  class="py-3 px-6 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-2xl text-xs shadow-md shadow-blue-200 transition-all flex items-center gap-2"
                >
                  <i class="bi bi-play-fill text-sm"></i> Bắt đầu soạn & lấy thuốc
                </button>


<!-- @ cũ nè @click="receiptPrescription = activePrescription; showReceiptModal = true" -->
                <button v-else 
                
                @click="openReceipt(activePrescription)"

                  class="py-3 px-5 bg-slate-100 hover:bg-slate-200 border border-slate-250 text-slate-700 font-bold rounded-2xl text-xs transition-all flex items-center gap-2"
                >
                  <i class="bi bi-printer"></i> In hóa đơn biên lai
                </button>



              </div>
            </div>

            <!-- ==================== DISPENSING STEP: 2. VERIFY QUANTITIES & REPLACE ==================== -->
            <div v-else-if="currentDispenseStep === 'verify'" class="space-y-6 flex-1 flex flex-col justify-between">
              <div class="space-y-6">
                <div class="flex justify-between items-center border-b border-blue-50 pb-2">
                  <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 2: Soạn thuốc & Kiểm tra tồn kho cấp phát:</h4>
                  <span class="text-[10px] text-slate-450 font-medium">* Dược sĩ phát đúng và đủ số lượng theo đơn chỉ định của Bác sĩ</span>
                </div>

                <!-- Medicines verification table -->
                <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
                  <table class="w-full text-left text-xs border-collapse">
                    <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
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
                          {{ m.qty }} <span class="text-[10px] text-slate-400 font-normal">{{ m.unit }}</span>
                        </td>
                        <td class="py-3 px-3 text-center">
                          <div class="flex items-center justify-center gap-1">
                            <span class="inline-block bg-blue-50 border border-blue-200 rounded-lg px-2.5 py-1 text-center text-blue-750 font-bold text-xs font-mono">
                              {{ m.qty }}
                            </span>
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
                          <span v-if="!checkStockSufficiency(m.name, m.verifiedQty).ok" class="text-[10px] text-rose-500 font-bold">Thiếu hàng</span>
                          <span v-else class="text-[10px] text-emerald-600 font-bold">✓ Đủ thuốc</span>
                        </td>
                      </tr>
                    </tbody>
                  </table>
                </div>

                <!-- Patient requests additional medicine (Mua thêm) -->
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

                  <!-- Add extra medicine form -->
                  <div v-if="showAddExtraForm" class="bg-emerald-50/30 border border-emerald-100 p-4 rounded-2xl space-y-3.5 animate-fade-in text-xs">
                    <div class="grid grid-cols-1 md:grid-cols-12 gap-3.5 items-end">
                      <div class="md:col-span-6">
                        <label for="extra-med-select-step" class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Chọn dược phẩm từ kho</label>
                        <select id="extra-med-select-step" v-model="selectedExtraMed" class="w-full bg-white border border-blue-100 rounded-xl p-2.5 text-slate-750">
                          <option value="" disabled>-- Chọn thuốc còn hàng --</option>
                          <option v-for="item in availableExtraMedicines" :key="item.name" :value="item.name">
                            {{ item.name }} (Còn: {{ item.qty }} {{ item.unit }} - {{ item.price.toLocaleString('vi-VN') }}đ)
                          </option>
                        </select>
                      </div>
                      <div class="md:col-span-3">
                        <label for="extra-qty-step" class="block text-[10px] text-slate-500 font-bold uppercase mb-1 text-center">Số lượng mua</label>
                        <input id="extra-qty-step" type="number" min="1" v-model.number="extraQty" class="w-full bg-white border border-blue-100 rounded-xl p-2 text-center text-slate-750" />
                      </div>
                      <div class="md:col-span-3">
                        <button 
                          @click="addExtraMedicine({ name: selectedExtraMed, selectedQty: extraQty })"
                          type="button" 
                          :disabled="!selectedExtraMed || extraQty < 1"
                          :class="(!selectedExtraMed || extraQty < 1) ? 'bg-slate-300 cursor-not-allowed' : 'bg-emerald-600 hover:bg-emerald-700'"
                          class="w-full py-2.5 text-white font-bold rounded-xl shadow-sm transition-colors"
                        >
                          Thêm vào danh sách
                        </button>
                      </div>
                    </div>
                  </div> 

                  <!-- Extra Medicines Table -->
                  <div v-if="activePrescription.extraMedicines && activePrescription.extraMedicines.length > 0" class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
                    <table class="w-full text-left text-xs border-collapse">
                      <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
                        <tr>
                          <th class="py-2.5 px-4">Tên thuốc mua kèm thêm</th>
                          <th class="py-2.5 px-3 text-center">Số lượng</th>
                          <th class="py-2.5 px-4 text-right">Đơn giá</th>
                          <th class="py-2.5 px-4 text-right">Thành tiền</th>
                          <th class="py-2.5 px-4 text-center">Xóa</th>
                        </tr>
                      </thead>
                      <tbody class="divide-y divide-blue-50 text-slate-600 bg-white">
                        <tr v-for="(em, idx) in activePrescription.extraMedicines" :key="em.name + idx">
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

              <div class="border-t border-blue-50 pt-5 flex justify-between items-center mt-auto">
                <div>
                  <button 
                    @click="currentDispenseStep = 'detail'"
                    class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs transition-all duration-200"
                  >
                    Quay lại bước 1
                  </button>
                </div>

                <div class="flex gap-3">
                  <button 
                    @click="callPatientName"
                    class="py-3 px-5 bg-blue-50 hover:bg-blue-100 text-blue-750 font-bold rounded-2xl text-xs transition-all border border-blue-200 shadow-xs flex items-center gap-2"
                  >
                    <i class="bi bi-megaphone"></i> Gọi tên bệnh nhân
                  </button>
                  <button 
                    @click="proceedToPaymentStep"
                    class="py-3 px-6 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-2xl text-xs shadow-md shadow-blue-200 flex items-center gap-1.5 transition-all duration-200"
                  >
                    Xác nhận & Chuyển sang thanh toán 
                    <i class="bi bi-arrow-right-short text-base"></i>
                  </button>
                </div>
              </div>
            </div>

            <!-- ==================== DISPENSING STEP: 3. PAYMENT CHECKOUT ==================== -->
            <div v-else-if="currentDispenseStep === 'payment'" class="space-y-6 flex-1 flex flex-col justify-between">
              <div class="space-y-6">
                <div class="flex justify-between items-center border-b border-blue-50 pb-2">
                  <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 3: Thực hiện thu phí & thanh toán quầy thuốc</h4>
                  <span class="text-[10px] text-slate-450 font-medium">BHYT</span>
                </div>



                <!-- Cost summary card -->
                <div class="bg-blue-50/50 border border-blue-100 rounded-3xl p-5 grid grid-cols-1 md:grid-cols-3 text-xs text-slate-700">
                  <div class="space-y-1">
                    <span class="text-[9px] text-slate-500 uppercase block font-bold tracking-wider">Tiền toa gốc</span>
                    <p class="font-mono text-sm font-bold text-slate-800">{{ activePrescriptionCosts.base.toLocaleString('vi-VN') }}đ</p>
                  </div>

                  <div class="space-y-1">
                    <span class="text-[9px] text-slate-500 uppercase block font-bold tracking-wider">Tiền mua kèm ngoài toa:</span>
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




                    <!-- <label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
                           :class="paymentMethod === 'cash' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-xs font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
                      <div class="flex items-center justify-between">
                        <span class="flex items-center gap-2 text-xs">
                          <input type="radio" value="cash" v-model="paymentMethod" class="text-blue-600" />
                          💵 Tiền mặt tại quầy
                        </span>
                        <span class="text-[10px] text-slate-450 font-normal">Thu ngân trực tiếp</span>
                      </div>
                      <div v-if="paymentMethod === 'cash'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in">
                        <div>
                          <label class="block text-[9px] text-slate-500 uppercase font-bold mb-1">Số tiền mặt khách đưa:</label>
                          <input 
                            type="number" 
                            v-model.number="cashAmountGiven" 
                            class="w-full bg-white border border-blue-200 rounded-lg p-2 font-mono font-bold text-blue-750 focus:outline-hidden"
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
                    
                    <label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
                           :class="paymentMethod === 'online' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-xs font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
                      <div class="flex items-center justify-between">
                        <span class="flex items-center gap-2 text-xs">
                          <input type="radio" value="online" v-model="paymentMethod" class="text-blue-600" />
                          📱 Thanh toán Online quét mã QR
                        </span>
                        <span class="text-[10px] text-slate-450 font-normal">Chuyển khoản / Ví MoMo</span>
                      </div>
                      
                      <div v-if="paymentMethod === 'online'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in flex flex-col items-center">
                        <span class="text-[10px] text-slate-500 font-bold block mb-1">Hệ thống VietQR Bệnh viện</span>
                        
                        <div class="border border-blue-100 bg-white p-3 rounded-xl flex flex-col items-center gap-2.5 shadow-xs w-44">
                          <div class="relative w-48 h-48 bg-slate-100 border border-slate-200 rounded-sm flex items-center justify-center overflow-hidden">
                            <img :src="`https://img.vietqr.io/image/VCB-1035214787-compact2.png?amount=${activePrescriptionCosts.total}&addInfo=Thanh toan don thuoc ${activePrescription?.code || ''}`" 
     alt="Mã QR thanh toán" 
     class="w-full h-full object-contain" />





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
                          class="mt-2 py-1.5 px-4 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-lg text-[9px] shadow-xs flex items-center gap-1"
                        >
                          ⚡ Mô phỏng quét mã & thanh toán
                        </button>
                      </div>

                    </label> -->



                    <!-- 1. Phương thức: Tiền mặt tại quầy -->
<label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
       :class="paymentMethod === 'cash' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-xs font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
  <div class="flex items-center justify-between">
    <span class="flex items-center gap-2 text-xs">
      <input type="radio" value="cash" v-model="paymentMethod" class="text-blue-600 focus:ring-blue-500" />
      💵 Tiền mặt tại quầy
    </span>
    <span class="text-[10px] text-slate-400 font-normal">Thu ngân trực tiếp</span>
  </div>
  
  <div v-if="paymentMethod === 'cash'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in">
    <div>
      <label class="block text-[9px] text-slate-500 uppercase font-bold mb-1">Số tiền mặt khách đưa:</label>
      <input 
        type="number" 
        v-model.number="cashAmountGiven" 
        class="w-full bg-white border border-blue-200 rounded-lg p-2 font-mono font-bold text-blue-700 focus:outline-hidden focus:ring-1 focus:ring-blue-500"
      />
    </div>
    <div class="flex justify-between items-center text-xs pt-1">
      <span class="font-semibold text-slate-600">Tiền thừa trả lại:</span>
      <span class="font-mono font-black text-xs" :class="changeAmountDue >= 0 ? 'text-emerald-600' : 'text-rose-600'">
        {{ changeAmountDue >= 0 ? changeAmountDue.toLocaleString('vi-VN') + 'đ' : 'Không đủ (Thiếu ' + Math.abs(changeAmountDue).toLocaleString('vi-VN') + 'đ)' }}
      </span>
    </div>
  </div>
</label>

<!-- 2. Phương thức: Thanh toán Online quét mã QR -->

<!-- Bổ sung vào phần chọn phương thức thanh toán để tích hợp tùy chọn VNPay -->
<label 
  class="border rounded-2xl p-4 flex flex-col items-center justify-center gap-2 cursor-pointer transition-all"
  :class="paymentMethod === 'vnpay' ? 'bg-blue-50/80 border-blue-500 shadow-xs text-blue-800' : 'border-blue-100 hover:bg-slate-50 text-slate-600'"
>
  <input type="radio" value="vnpay" v-model="paymentMethod" class="sr-only" />
  <span class="text-xl">🌐</span>
  <span class="text-xs font-bold">VNPay QR / Cổng thanh toán</span>
</label>

<!-- Khu vực hiển thị nút hành động thanh toán tương ứng -->
<div v-if="paymentMethod === 'vnpay'" class="bg-blue-50/50 border border-blue-100 p-4 rounded-2xl flex flex-col gap-3 animate-fade-in">
  <div class="flex items-center gap-3">
    <div class="w-12 h-12 bg-blue-600 text-white rounded-xl flex items-center justify-center font-bold text-lg shadow-xs">
      VN
    </div>
    <div class="space-y-0.5 text-xs">
      <p class="font-bold text-slate-800">Thanh toán trực tuyến qua cổng VNPay</p>
      <p class="text-slate-500">Hệ thống sẽ chuyển hướng sang trang thanh toán bảo mật của VNPay.</p>
    </div>
  </div>
  <button 
    @click="createVNPayPayment"
    class="w-full py-3 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-xl text-xs shadow-md shadow-blue-200 transition-all flex items-center justify-center gap-2"
  >
    <span>Tiến hành thanh toán qua VNPay</span>
    <i class="bi bi-arrow-right"></i>
  </button>
</div>


                  </div>
                </div>
              </div>

              <!-- Payment Navigation controls -->
              <div class="border-t border-blue-50 pt-5 flex justify-between items-center">


                <button 
                  @click="currentDispenseStep = 'verify'"
                  class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs"
                >
                  Quay lại bước 2 (Sửa SL)
                </button>


                <button 
                  @click="confirmDispenseAndCheckout"
                  :disabled="paymentMethod === 'online' && onlinePaymentStatus !== 'success'"
                  :class="(paymentMethod === 'online' && onlinePaymentStatus !== 'success') ? 'bg-slate-300 cursor-not-allowed' : 'bg-blue-600 hover:bg-blue-755'"
                  class="py-3 px-6 text-white font-bold rounded-2xl text-xs shadow-md flex items-center gap-2"
                >
                  <i class="bi bi-check-circle-fill"></i> Xác nhận thanh toán & Bàn giao
                </button>


              </div>


            </div>

            <!-- ==================== DISPENSING STEP: 4. Dispense Complete & Printing ==================== -->
            <div v-else-if="currentDispenseStep === 'complete'" class="space-y-6 flex-1 flex flex-col justify-between animate-fade-in">
              <div class="flex-1 flex flex-col items-center justify-center text-center space-y-6 py-8">
                <div class="w-20 h-20 rounded-full bg-emerald-50 border-2 border-emerald-100 flex items-center justify-center shadow-lg shadow-emerald-500/10">
                  <span class="text-4xl animate-bounce">🎉</span>
                </div>
                <div class="space-y-1.5 max-w-sm">
                  <h3 class="text-lg font-black text-emerald-650">Cấp phát & Thu phí thành công!</h3>
                  <p class="text-xs text-slate-500 leading-normal">
                    Đơn thuốc <strong class="text-slate-800">{{ receiptPrescription?.code }}</strong> đã chuyển sang trạng thái <strong>Đã nhận thuốc</strong>. Số lượng tồn kho tương ứng đã được khấu trừ trong hệ thống.
                  </p>
                </div>

                <div class="w-full max-w-md pt-2">
                  <button 
                    @click="showReceiptModal = true"
                    class="w-full p-4 bg-linear-to-r/srgb from-blue-50 to-indigo-50/70 hover:from-blue-100 hover:to-indigo-100 border-2 border-blue-300 hover:border-blue-500 rounded-2xl flex items-center justify-between gap-4 text-left group transition-all hover:shadow-md"
                  >
                    <div class="flex items-center gap-3.5">
                      <span class="text-3xl p-2.5 bg-white rounded-xl border border-blue-200 group-hover:scale-110 transition-transform">🖨️</span>
                      <div>
                        <span class="font-black text-sm text-blue-800 block">In Đơn Thuốc & Hóa Đơn</span>
                        <span class="text-[10px] text-slate-500 font-normal leading-normal">In phiếu đơn thuốc chuẩn y tế kèm tiền thuốc và hướng dẫn liều dùng</span>
                      </div>
                    </div>
                    <i class="bi bi-chevron-right text-blue-600 font-black text-lg"></i>
                  </button>
                </div> 
              </div>

              <div class="border-t border-blue-50 pt-5 flex justify-end">
                <button 
                  @click="resetDispenseFlow"
                  class="py-3 px-8 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md transition-colors flex items-center gap-2"
                >
                  <span>Hoàn tất & Cấp phát đơn tiếp theo</span>
                  <i class="bi bi-arrow-right"></i>
                </button>
              </div>
            </div>

          </div>

          <!-- Empty workspace message -->
          <div v-else class="flex-1 flex flex-col items-center justify-center text-center text-slate-400 p-12">
            <span class="text-5xl mb-4 filter drop-shadow-[0_0_15px_rgba(59,130,246,0.1)] animate-pulse">💊</span>
            <h3 class="text-base font-bold text-slate-700">Chưa chọn đơn thuốc cần phát</h3>
            <p class="text-xs mt-1.5 max-w-xs text-slate-400 leading-normal">
              Vui lòng chọn một đơn thuốc cần phát ở danh sách bên trái để bắt đầu quy trình kiểm tra số lượng, thanh toán quầy và in hóa đơn thuốc.
            </p>
          </div>
        </div>

      </div>

      <!-- ==================== MODAL: ĐỔI THUỐC THAY THẾ ==================== -->
      <div v-if="showReplaceModal" class="fixed inset-0 bg-black/40 z-50 flex items-center justify-center p-4" @click.self="showReplaceModal = false">
        <div class="bg-white rounded-3xl p-6 w-full max-w-md space-y-5 shadow-2xl">
          <div class="flex justify-between items-center border-b border-blue-50 pb-3">
            <h3 class="text-sm font-bold text-slate-800">Đổi thuốc thay thế</h3>
            <button @click="showReplaceModal = false" class="text-slate-400 hover:text-slate-600">
              <i class="bi bi-x-lg"></i>
            </button>
          </div>

          <div class="text-xs space-y-3">
            <div class="bg-rose-50/60 border border-rose-100 p-3 rounded-2xl">
              <span class="text-[9px] text-rose-500 font-bold uppercase block mb-0.5">Thuốc đang thiếu:</span>
              <span class="font-bold text-slate-800">{{ replaceTargetMed?.name }}</span>
            </div>

            <div>
              <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Chọn thuốc thay thế tương đương</label>
              <select v-model="selectedReplaceWith" class="w-full border border-blue-100 rounded-xl p-2.5">
                <option value="" disabled>-- Chọn thuốc trong kho --</option>
                <option v-for="alt in availableAlternatives" :key="alt.name" :value="alt.name">
                  {{ alt.name }} (Còn: {{ alt.qty }} {{ alt.unit }})
                </option>
              </select>
            </div>

            <div>
              <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Số lượng thay thế</label>
              <input type="number" min="1" v-model.number="replaceQty" class="w-full border border-blue-100 rounded-xl p-2.5" />
            </div>

            <div>
              <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Ghi chú / Lý do gửi bác sĩ</label>
              <textarea v-model="replaceNote" rows="2" class="w-full border border-blue-100 rounded-xl p-2.5"></textarea>
            </div>
          </div>

          <div class="flex justify-end gap-2 pt-2">
            <button @click="showReplaceModal = false" class="py-2 px-4 border border-slate-200 hover:bg-slate-50 rounded-xl text-slate-500 font-bold text-xs">
              Hủy
            </button>
            <button @click="submitReplacementRequest" class="py-2 px-4 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-xl text-xs">
              Gửi yêu cầu cho bác sĩ
            </button>
          </div>
        </div>
      </div>

      <!-- ==================== TAB 2: PATIENT QUEUE BOARD VIEW ==================== -->
      <div v-else-if="activeMenu === 'queue'" class="space-y-6 animate-fade-in">
        <div class="bg-white p-4 rounded-2xl border border-blue-100 shadow-2xs">
          <h2 class="text-lg font-black text-slate-800 flex items-center gap-2">
            <i class="bi bi-megaphone-fill text-blue-600"></i>
            Màn Hình Thứ Tự Nhận Thuốc Ngoại Trú
          </h2>
          <p class="text-xs text-slate-500 mt-0.5">Màn hình giám sát và hiển thị tiến trình gọi tên phát thuốc tự động tại Nhà thuốc.</p>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
          <div class="lg:col-span-8 bg-white p-6 md:p-8 rounded-3xl border border-blue-100 flex flex-col justify-between space-y-6 shadow-md relative overflow-hidden">
            <div class="absolute top-0 right-0 w-80 h-80 bg-blue-500/5 rounded-full blur-3xl -mr-20 -mt-20"></div>

            <div class="space-y-6 z-10 relative">
              <span class="text-[9px] font-black tracking-widest bg-blue-50 text-blue-600 border border-blue-100 px-3 py-1 rounded-full uppercase">
                📢 HỆ THỐNG PHÁT LOA TỰ ĐỘNG (TTS ON)
              </span>

              <div class="space-y-4">
                <h3 class="text-slate-600 text-xs font-bold uppercase tracking-wider">Số Thứ Tự Đang Được Gọi:</h3>
                
                <div v-if="currentCallingPatient" class="bg-blue-50/60 border border-blue-200 rounded-3xl p-6 md:p-8 text-center space-y-4 shadow-xs">
                  <div class="animate-bounce inline-block bg-blue-600 text-white font-black text-xs px-4 py-1.5 rounded-full shadow-lg">
                    XIN MỜI BỆNH NHÂN
                  </div>
                  <h1 class="text-3xl md:text-5xl font-black text-blue-700 font-sans tracking-wide">
                    {{ currentCallingPatient.name }}
                  </h1>
                  <div class="flex justify-center items-center gap-8 mt-2">
                    <div>
                      <span class="text-[10px] text-slate-500 uppercase block font-bold">Mã Đơn</span>
                      <span class="font-mono text-lg font-bold text-slate-800">{{ currentCallingPatient.code }}</span>
                    </div>
                    <div class="w-px h-8 bg-slate-200"></div>
                    <div>
                      <span class="text-[10px] text-slate-500 uppercase block font-bold">Địa Điểm Nhận</span>
                      <span class="text-base font-black text-blue-700 uppercase">Nhà thuốc bệnh viện</span>
                    </div>
                  </div>
                </div>

                <div v-else class="bg-slate-50 border border-blue-50 rounded-3xl p-16 text-center text-slate-450">
                  <span class="text-4xl block mb-3 opacity-60">📢</span>
                  <p class="font-bold text-slate-700">Không có bệnh nhân nào đang được phát loa gọi tên.</p>
                  <p class="text-[11px] text-slate-450 mt-1">Dược sĩ hãy nhấn "Phát loa gọi tên" trong tab Xử lý đơn thuốc để gọi bệnh nhân tiếp theo.</p>
                </div>
              </div>
            </div>

            <div class="bg-blue-50/80 border border-blue-100/50 p-4 rounded-2xl text-xs text-slate-600 flex items-center gap-2.5 z-10 relative">
              <span class="text-lg">📢</span>
              <span><strong>Mẹo nhỏ:</strong> Hệ thống tự động chuyển đổi mã đơn thuốc và gọi tên bệnh nhân bằng tiếng Việt chuẩn thông qua công nghệ Voice Synthesis trên trình duyệt.</span>
            </div>
          </div>

          <div class="lg:col-span-4 bg-white p-5 rounded-3xl border border-blue-100 shadow-xs space-y-4">
            <h3 class="text-xs font-bold text-slate-800 flex items-center justify-between border-b border-blue-50 pb-2">
              <span>Hàng đợi tiếp nhận lấy thuốc</span>
              <span class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded-sm font-mono">{{ queueList.length }} ca</span>
            </h3>

            <div class="space-y-2.5 max-h-[400px] overflow-y-auto pr-1">
              <div 
                v-for="item in queueList" 
                :key="item.code"
                class="p-3.5 bg-slate-50 border rounded-2xl flex items-center justify-between transition-all"
                :class="item.status === 'Đang soạn thuốc' ? 'border-blue-400/55 bg-blue-50/60' : 'border-slate-100'"
              >
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-mono text-xs font-bold" :class="item.status === 'Đang soạn thuốc' ? 'text-blue-600' : 'text-slate-650'">
                      {{ item.code }}
                    </span>
                    <span class="text-[8px] font-bold px-1.5 py-0.5 rounded-sm"
                          :class="item.status === 'Đang soạn thuốc' ? 'bg-blue-100 text-blue-800' : 'bg-amber-100 text-amber-800'">
                      {{ item.status === 'Đang soạn thuốc' ? 'Đang soạn' : 'Chờ gọi' }}
                    </span>
                  </div>
                  <h4 class="font-semibold text-slate-800 mt-1 text-xs">{{ item.name }}</h4>
                </div>
                <div class="text-right">
                  <span class="text-[10px] text-slate-450 block font-bold">STT nhận</span>
                  <span class="font-bold text-slate-700 font-mono text-sm">#{{ item.stt }}</span>
                </div>
              </div>

              <div v-if="queueList.length === 0" class="text-center py-16 text-slate-400 text-xs">
                Không có bệnh nhân chờ nhận thuốc.
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ==================== TAB 4: EMPLOYEE CARD & PROFILE ==================== -->
      <div v-else-if="activeMenu === 'profile'">
        <DuocSiProfile :currentUser="currentUser" />
      </div>

      <!-- ==================== TAB 5: REPORTS & CHARTS ==================== -->
      <div v-else-if="activeMenu === 'reports'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-xl font-extrabold text-slate-800">Báo Cáo Hiệu Suất Cấp Phát Thuốc</h2>
          <p class="text-xs text-slate-500">Báo cáo số lượng thuốc phân phối, doanh thu bán kèm và tiến độ cấp phát thực tế.</p>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-xs space-y-4">
            <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Ước tính giá trị thuốc bàn giao</h3>
            <div class="space-y-3.5 pt-2 text-xs text-slate-700">
              <div class="flex justify-between border-b border-blue-50 pb-2.5">
                <span>Số toa thuốc đã cấp hoàn thành:</span>
                <span class="font-bold text-slate-900 font-mono">{{ summaryStats.totalDispensed }} đơn</span>
              </div>
              <div class="flex justify-between border-b border-blue-50 pb-2.5">
                <span>Doanh thu ngoài từ bán kèm thuốc:</span>
                <span class="font-bold text-emerald-600 font-mono">{{ (summaryStats.todayRevenue || 0).toLocaleString('vi-VN') }}đ</span>
              </div>

              <div class="flex justify-between items-center pt-2">
                <span class="font-bold text-blue-700 uppercase tracking-wider text-xs">Tổng giá trị thuốc đã cấp phát:</span>
                <span class="font-black text-base text-blue-600 font-mono">
                  {{ (summaryStats.totalDispensedValue || 0).toLocaleString('vi-VN') }}đ
                </span>
              </div>
            </div>
          </div>

          <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-xs space-y-4">
            <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Top 4 thuốc cấp phát nhiều nhất ngày</h3>
            
            <div v-if="summaryStats.topMedicines && summaryStats.topMedicines.length > 0" class="space-y-4.5 pt-2 text-xs">
              <div v-for="med in summaryStats.topMedicines" :key="med.name" class="space-y-1.5">
                <div class="flex justify-between font-medium">
                  <span class="text-slate-750 font-semibold">{{ med.name }}</span>
                  <span class="text-blue-600 font-bold font-mono">{{ med.qty }} đơn vị ({{ med.percent }}%)</span>
                </div>
                <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
                  <div class="h-full bg-linear-to-r/srgb from-blue-600 to-blue-400 rounded-full transition-all duration-500" :style="{ width: med.percent + '%' }"></div>
                </div>
              </div>
            </div>

            <div v-else class="text-center py-10 text-slate-400 text-xs">
              <i class="bi bi-inbox text-3xl block mb-2 opacity-50"></i>
              Chưa có dữ liệu cấp phát thuốc hoàn thành trong ngày.
            </div>
          </div>
        </div>
      </div>

    </main>

  </div>



<!-- Modal In Đơn Thuốc chuẩn gọn theo yêu cầu -->
<div v-if="showReceiptModal" class="fixed inset-0 bg-black/60 flex items-center justify-center z-100 p-4 overflow-y-auto" @click.self="showReceiptModal = false">
  <div class="bg-white rounded-2xl w-full max-w-2xl shadow-2xl p-6 md:p-8 space-y-6 my-8">
    <div id="printable-receipt" class="space-y-4 font-sans text-black">
      <!-- Header bệnh viện -->
      <div class="flex justify-between items-start border-b border-gray-300 pb-3">
        <div class="text-xs leading-relaxed uppercase">
          <strong class="font-bold text-base block text-slate-900">BỆNH VIỆN ĐA KHOA FPOLY</strong>
        </div>
        <div class="text-right text-xs">
          <div>Mã đơn: <strong class="font-mono text-sm font-bold text-slate-900">{{ receiptPrescription?.code }}</strong></div>
          <div class="text-gray-600">Ngày: {{ receiptPrescription?.date || new Date().toLocaleDateString('vi-VN') }}</div>
        </div>
      </div>

      <!-- Tiêu đề -->
      <div class="text-center py-1">
        <h2 class="text-2xl font-black uppercase tracking-wider text-slate-900">ĐƠN THUỐC</h2>
      </div>

      <!-- Thông tin hành chính bệnh nhân -->
      <div class="text-xs space-y-1.5 leading-normal">
        <div>Họ tên người bệnh: <strong class="uppercase text-sm font-bold">{{ receiptPrescription?.patientName }}</strong></div>
        <div>Chẩn đoán: <strong class="font-bold">{{ receiptPrescription?.diagnose || 'Không có' }}</strong></div>
      </div>

      <!-- Bảng danh sách thuốc -->
      <table class="w-full text-xs border-collapse mt-2">
        <thead>
          <tr class="bg-gray-100 font-bold text-slate-900">
            <th class="border border-black p-2 text-center w-10">STT</th>
            <th class="border border-black p-2 text-left">Tên thuốc</th>
            <th class="border border-black p-2 text-center w-14">ĐV</th>
            <th class="border border-black p-2 text-center w-12">SL</th>
            <th class="border border-black p-2 text-right w-24">Đơn giá</th>
            <th class="border border-black p-2 text-right w-28">Thành tiền</th>
            <th class="border border-black p-2 text-left">Cách dùng</th>
          </tr>
        </thead>
        <tbody>
          <!-- Thuốc trong đơn -->
          <tr v-for="(item, index) in receiptPrescription?.medicines" :key="'med-' + index">
            <td class="border border-black p-2 text-center">{{ index + 1 }}</td>
            <td class="border border-black p-2 font-bold">
              {{ item.medicine?.tenThuoc || item.medicine?.name || item.name || 'Thuốc' }}
            </td>
            <td class="border border-black p-2 text-center">{{ item.medicine?.donViTinh || item.donVi || item.unit || 'Viên' }}</td>
            <td class="border border-black p-2 text-center font-bold">{{ item.soLuong || item.qty || 1 }}</td>
            <td class="border border-black p-2 text-right font-mono">
              {{ getMedicineUnitPrice(item).toLocaleString('vi-VN') }}đ
            </td>
            <td class="border border-black p-2 text-right font-bold font-mono">
              {{ ((item.soLuong || item.qty || 1) * getMedicineUnitPrice(item)).toLocaleString('vi-VN') }}đ
            </td>
            <td class="border border-black p-2 font-medium">
              {{ item.huongDanSuDung || item.cachDung || item.lieuDung || item.instruction || 'Uống theo chỉ định của bác sĩ' }}
            </td>
          </tr>

          <!-- Thuốc mua thêm ngoài đơn (nếu có) -->
          <tr v-for="(em, index) in receiptPrescription?.extraMedicines" :key="'extra-' + index">
            <td class="border border-black p-2 text-center">
              {{ (receiptPrescription?.medicines?.length || 0) + index + 1 }}
            </td>
            <td class="border border-black p-2 font-bold">
              {{ em.name }} <span class="text-[10px] font-normal italic text-gray-600">(Mua thêm)</span>
            </td>
            <td class="border border-black p-2 text-center">{{ em.unit || 'Hộp' }}</td>
            <td class="border border-black p-2 text-center font-bold">{{ em.qty }}</td>
            <td class="border border-black p-2 text-right font-mono">{{ (em.price || 0).toLocaleString('vi-VN') }}đ</td>
            <td class="border border-black p-2 text-right font-bold font-mono">
              {{ ((em.qty || 1) * (em.price || 0)).toLocaleString('vi-VN') }}đ
            </td>
            <td class="border border-black p-2">
              {{ em.huongDanSuDung || em.instruction || em.cachDung || 'Sử dụng theo nhu cầu' }}
            </td>
          </tr>
        </tbody>
        <tfoot>
          <tr class="font-bold bg-gray-50">
            <td colspan="5" class="border border-black p-2.5 text-right uppercase">Tổng tiền thanh toán:</td>
            <td colspan="2" class="border border-black p-2.5 text-left text-red-700 text-sm font-mono font-black">
              {{ calculateReceiptTotal().toLocaleString('vi-VN') }} VNĐ
            </td>
          </tr>
        </tfoot>
      </table>
    </div>

    <!-- Thanh nút hành động -->
    <div class="flex justify-end gap-3 pt-4 border-t border-gray-100 no-print">
      <button 
        @click="showReceiptModal = false" 
        class="px-5 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold rounded-xl text-xs transition-colors"
      >
        Đóng
      </button>

      <button 
        @click="printInvoice" 
        class="px-6 py-2.5 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-xl text-xs flex items-center gap-2 shadow-md transition-colors"
      >
        <i class="bi bi-printer-fill"></i> In Đơn Thuốc
      </button>
    </div>
  </div>
</div>



</template>
