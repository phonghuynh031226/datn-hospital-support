<script setup>
//import { ref, computed, onMounted, watch,  } from 'vue';
//import { ref, nextTick } from 'vue';
import axios from 'axios'
import { ref, computed, onMounted, watch, nextTick } from 'vue';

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

const showVietQRModal = ref(false)
const counterNumber = ref(1)
const isEditingProfile = ref(false)
const editForm = ref({
  fullName: '',
  phone: '',
  email: '',
  specialty: '',
  department: ''
})
const receiptPrescription = ref(null)

const showReceiptModal = ref(false)
const showPocketLabelsModal = ref(false)


const stock = ref([])

const currentCallingPatient = ref(null)
const queueList = ref([])

const currentUser = ref({
  fullName: 'Hồ Anh Quân',
  gender: 'Nam',
  phone: '0908887777',
  email: 'duocsi@gmail.com',
  role: 'dược sĩ',
  staffId: 'NV-DS-041',
  specialty: 'Dược sĩ Đại học - Chuyên khoa Dược lâm sàng',
  department: 'Khoa Dược - Quầy cấp phát số 2',
  joinDate: '12/04/2021',
  avatar: 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&q=80&w=200'
})

/// hàm thêm hóa đơn
//const showReceiptModal = ref(false);
//const receiptPrescription = ref(null);

const vnpayConfig = ref({
  returnUrl: 'http://localhost:5173/pharmacist/dispense/callback',
})


//VNpay 


// Hàm kiểm tra và xử lý kết quả trả về từ VNPay (gắn ở trang callback hoặc onMounted)
const handleVNPayCallback = async () => {
  const urlParams = new URLSearchParams(window.location.search)
  const vnp_ResponseCode = urlParams.get('vnp_ResponseCode')
  const orderId = urlParams.get('vnp_TxnRef') // Hoặc lấy mã đơn hàng bạn truyền qua vnp_TxnRef
  
  if (vnp_ResponseCode) {
    if (vnp_ResponseCode === '00') {
      // Giao dịch thành công -> Gọi API cập nhật trạng thái đơn thuốc thành ĐÃ THANH TOÁN / ĐÃ PHÁT THUỐC
      try {
        // Tùy theo API backend của bạn, ví dụ gọi xác nhận thanh toán/phát thuốc:
        await apiClient.post(`/don-thuoc/${orderId}/xac-nhan`, {
          paymentMethod: 'vnpay'
        })
        currentDispenseStep.value = 'complete'
        alert('Thanh toán VNPay thành công!')
      } catch (error) {
        console.error("Lỗi cập nhật trạng thái đơn sau khi thanh toán:", error)
      }
    } else {
      alert('Thanh toán VNPay không thành công. Mã lỗi: ' + vnp_ResponseCode)
      currentDispenseStep.value = 'payment'
    }
  }
}

const summaryStats = ref({
  totalDispensed: 0,
  pendingDispense: 0,
  todayRevenue: 0,
  replacedRequests: 0,
  alertStockCount: 0
})

const alternativeSuggestions = {
  'Panadol Extra 500mg': ['Pharmaton Essential', 'Amoxicillin 500mg'],
  'Nexium mups 20mg': ['Phosphalugel (Thuốc chữ P)'],
  'Concor 2.5mg (Bisoprolol fumarate)': ['Pharmaton Essential'],
  'Amoxicillin 500mg': ['Nexium mups 20mg'],
  'Phosphalugel (Thuốc chữ P)': ['Nexium mups 20mg']
}

const weeklySchedule = ref([
  { day: 'Thứ Hai', date: 'Hôm nay', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Đang hoạt động' },
  { day: 'Thứ Ba', date: 'Ngày mai', shift: 'Ca Chiều', time: '13:00 - 17:00', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Sắp diễn ra' },
  { day: 'Thứ Tư', date: 'Kia', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Kho trung tâm', role: 'Kiểm kê và nhập hàng', status: 'Sắp diễn ra' },
  { day: 'Thứ Năm', date: 'Tuần này', shift: 'Nghỉ', time: '-', location: '-', role: '-', status: 'Nghỉ trực' },
  { day: 'Thứ Sáu', date: 'Tuần này', shift: 'Ca Tối', time: '17:00 - 21:00', location: 'Quầy tự nguyện số 4', role: 'Bán thuốc kê đơn dịch vụ', status: 'Sắp diễn ra' },
  { day: 'Thứ Bảy', date: 'Tuần này', shift: 'Ca Sáng', time: '07:30 - 11:30', location: 'Quầy cấp phát số 2', role: 'Phát thuốc Bảo hiểm y tế', status: 'Sắp diễn ra' },
  { day: 'Chủ Nhật', date: 'Tuần này', shift: 'Nghỉ', time: '-', location: '-', role: '-', status: 'Nghỉ trực' }
])

// ============ MAPPING TRẠNG THÁI: DB (enum) <-> UI (tiếng Việt) ============
// Backend lưu enum, UI hiển thị/so sánh tiếng Việt -> map 2 chiều ở đây
const STATUS_DB_TO_UI = {
  'CHO_PHAT_THUOC': 'Chờ gọi tên',
  'DANG_SOAN_THUOC': 'Đang soạn thuốc',
  'DA_PHAT_THUOC': 'Đã nhận thuốc',
  'YEU_CAU_SUA_DON': 'Yêu cầu sửa đơn'
}
const STATUS_UI_TO_DB = Object.fromEntries(
  Object.entries(STATUS_DB_TO_UI).map(([db, ui]) => [ui, db])
)

// hóa đơn
// const printInvoice = () => {
//   window.print();
// };

///VNpay nè
// const confirmPaymentAndComplete = async () => {
//   if (paymentMethod.value === 'online') {
//     try {
//       const payload = {
//         prescriptionId: activePrescription.value.id,
//         amount: activePrescriptionCosts.value.total, // sửa lại đúng biến tính tiền của bạn
//         orderDescription: `Thanh toan don thuoc ${activePrescription.value.code}`
//       };
      
//       const response = await axios.post('/api/payment/create-url', payload);
//       if (response.data && response.data.payUrl) {
//         window.location.href = response.data.payUrl;
//       } else {
//         alert('Không thể tạo liên kết thanh toán. Vui lòng thử lại.');
//       }
//     } catch (error) {
//       console.error('Payment error:', error);
//       alert('Đã xảy ra lỗi kết nối đến cổng thanh toán.');
//     }
//   } else {
//     // Luồng thanh toán tiền mặt
//     if (changeAmountDue.value < 0) {
//       alert('Số tiền khách đưa chưa đủ.');
//       return;
//     }
//     currentDispenseStep.value = 'complete';
//   }
// };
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
    currentDispenseStep.value = 'complete';
  }
};




const printInvoice = () => {
  const printContent = document.getElementById('printable-receipt');
  if (!printContent) {
    alert("Không tìm thấy nội dung hóa đơn để in!");
    return;
  }
  
  // Mở một cửa sổ ẩn để in, giúp không bị vướng giao diện website chính
  const winPrint = window.open('', '', 'width=900,height=650');
  winPrint.document.write(`
    <html>
      <head>
        <title>Hóa đơn biên lai</title>
        <style>
          body { font-family: Arial, sans-serif; padding: 20px; color: #333; }
          table { width: 100%; border-collapse: collapse; margin-top: 15px; }
          th, td { border: 1px solid #ccc; padding: 8px 12px; text-align: left; font-size: 13px; }
          th { background-color: #f8fafc; }
          h2 { text-align: center; color: #1e3a8a; margin-bottom: 20px; }
          .flex, button { display: none !important; } /* Ẩn nút Đóng và In trên bản giấy */
        </style>
      </head>
      <body>
        ${printContent.innerHTML}
      </body>
    </html>
  `);
  
  winPrint.document.close();
  winPrint.focus();
  
  // Đợi load xong thì gọi lệnh in và tự đóng cửa sổ tạm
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

onMounted(() => {
  loadUser()
  loadStock()
  loadPrescriptions()
  syncQueueList()
})

function loadUser() {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    const data = JSON.parse(userJson)
    currentUser.value = {
      ...currentUser.value,
      ...data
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
    const response = await apiClient.get('/don-thuoc/pending');


    console.log("Response:", response);
    console.log("Response Data:", response.data);
    console.log("Type:", typeof response.data);
    console.log("Is Array:", Array.isArray(response.data));

    let data = response.data;

    // Nếu Backend trả về String thì thử parse
    if (typeof data === "string") {
      try {
        data = JSON.parse(data);
      } catch (e) {
        console.error("Không thể parse JSON:", e);
        console.error("Chuỗi nhận được:", data);
        prescriptions.value = [];
        return;
      }
    }

    if (!Array.isArray(data)) {
      console.error("API không trả về mảng:", data);
      prescriptions.value = [];
      return;
    }

    prescriptions.value = data.map(item => ({
      id: item.id,
      code: `DT-${item.id}`,

      // Nếu có ngày tạo thì mới format
      date: item.ngayTao
        ? new Date(item.ngayTao).toLocaleDateString("vi-VN")
        : "",

      doctor: item.nhanVien?.hoTen || "Chưa rõ",

      diagnose: item.benhAn?.chanDoan || "Chưa có chẩn đoán",

      status: mapStatusToUi(item.trangThai),

      patientName: item.benhNhan?.hoTen || "Ẩn danh",

      patientAge: item.benhNhan?.ngaySinh
        ? new Date().getFullYear() -
          new Date(item.benhNhan.ngaySinh).getFullYear()
        : 0,

      medicines: item.ctDonThuocList || [],

      extraMedicines: []
    }));

    console.log("Đã tải", prescriptions.value.length, "đơn thuốc");

    calculateStats();

  } catch (error) {
    console.error("Lỗi khi gọi API /pending:", error);

    if (error.response) {
      console.error("Status:", error.response.status);
      console.error("Data:", error.response.data);
    }

    prescriptions.value = [];
  }
}

function calculateStats() {
  const list = prescriptions.value
  summaryStats.value.totalDispensed = list.filter(p => p.status === 'Đã nhận thuốc').length
  summaryStats.value.pendingDispense = list.filter(p => p.status === 'Chờ gọi tên' || p.status === 'Chờ lấy thuốc' || p.status === 'Đang soạn thuốc').length
  summaryStats.value.alertStockCount = stock.value.filter(item => item.qty <= item.minStock).length

  let revenue = 0
  let replacementCount = 0
  list.forEach(p => {
    if (p.status === 'Đã nhận thuốc') {
      if (p.extraMedicines) {
        p.extraMedicines.forEach(em => {
          revenue += em.qty * em.price
        })
      }
    }
    if (p.replacementRequests) {
      replacementCount += p.replacementRequests.length
    }
  })
  summaryStats.value.todayRevenue = revenue
  summaryStats.value.replacedRequests = replacementCount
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

  if (selectedDateFilter.value) {
    list = list.filter(p => p.date === selectedDateFilter.value)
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

  if (!activePrescription.value.replacementRequests) {
    activePrescription.value.replacementRequests = []
  }

  activePrescription.value.replacementRequests.push(request)
  calculateStats()

  showReplaceModal.value = false
  alert('Đã gửi yêu cầu đổi thuốc lên Bác sĩ kê đơn! Vui lòng chờ phản hồi.')
}

function simulateDoctorApproval(reqId) {
  const reqIdx = activePrescription.value.replacementRequests.findIndex(r => r.id === reqId)
  if (reqIdx === -1) return

  const req = activePrescription.value.replacementRequests[reqIdx]
  req.status = 'Đã duyệt'

  const medIdx = activePrescription.value.medicines.findIndex(m => (m.medicine?.tenThuoc || m.name) === req.originalMed)
  if (medIdx !== -1) {
    const replaceStock = stock.value.find(s => s.name === req.replacementMed)
    activePrescription.value.medicines[medIdx] = {
      ...activePrescription.value.medicines[medIdx],
      medicine: { tenThuoc: req.replacementMed, donViTinh: replaceStock ? replaceStock.unit : 'Viên' },
      soLuong: req.qty,
      huongDanSuDung: `[ĐỔI THEO BÁC SĨ] ` + (activePrescription.value.medicines[medIdx].huongDanSuDung || '')
    }
  }

  if (currentDispenseStep.value === 'verify') {
    const verIdx = verifiedMedicines.value.findIndex(m => m.name === req.originalMed)
    if (verIdx !== -1) {
      const replaceStock = stock.value.find(s => s.name === req.replacementMed)
      verifiedMedicines.value[verIdx] = {
        name: req.replacementMed,
        qty: req.qty,
        verifiedQty: req.qty,
        unit: replaceStock ? replaceStock.unit : 'Viên',
        use: `[ĐỔI THEO BÁC SĨ] ` + verifiedMedicines.value[verIdx].use
      }
    }
  }

  calculateStats()
  alert('📢 MÔ PHỎNG BÁC SĨ: Bác sĩ kê đơn đã PHÊ DUYỆT yêu cầu đổi thuốc thành công!')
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
      lichHenId: activePrescription.value?.id, // Hoặc mã đơn thuốc tương ứng
      amount: activePrescriptionCosts.value.total, // Tổng tiền cần thanh toán
      orderInfo: `Thanh toan don thuoc #${activePrescription.value?.code || activePrescription.value?.id}`
    };

    // Gọi API tạo URL thanh toán VNPay
    const response = await apiClient.post('/api/vnpay/create-payment', payload);
    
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
      stt: 100 + idx
    }))
}

function callPatientName() {
  if (!activePrescription.value) return

  const p = activePrescription.value
  currentCallingPatient.value = {
    code: p.code,
    name: p.patientName,
    counter: counterNumber.value
  }

  if (p.status === 'Chờ gọi tên') {
    p.status = 'Đang soạn thuốc'
    syncQueueList()
  }

  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel()
    const speechText = `Xin mời bệnh nhân ${p.patientName}, sở hữu mã số đơn thuốc ${p.code.replace('DT-', 'Đê Tê ')}, đến quầy số ${counterNumber.value} để nhận thuốc.`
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

function handleRequestEdit() {
  const reason = prompt('Nhập lý do thiếu thuốc / yêu cầu sửa đơn:', 'Thiếu thuốc thực tế tại quầy')
  if (reason) requestPrescriptionEdit(reason)
}

function openReplaceModal(medicine) {
  replaceTargetMed.value = medicine
  selectedReplaceWith.value=''
  replaceQty.value = medicine.verifiedQty || 1
  replaceNote.value=''
  showReplaceModal.value = true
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
    specialty: currentUser.value.specialty,
    department: currentUser.value.department
  }
  isEditingProfile.value = true
}

function saveProfile() {
  currentUser.value = {
    ...currentUser.value,
    fullName: editForm.value.fullName,
    phone: editForm.value.phone,
    email: editForm.value.email,
    specialty: editForm.value.specialty,
    department: editForm.value.department
  }
  localStorage.setItem('currentUser', JSON.stringify(currentUser.value))
  isEditingProfile.value = false
  alert('Thông tin cá nhân đã được cập nhật thành công!')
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
  const payload = {
    lichHenId: Number(activePrescription.value.id), // Đảm bảo ép kiểu số nguyên
    amount: Number(totalAmount.value),             // Đảm bảo ép kiểu số
    orderInfo: `Thanh toan don thuoc ${activePrescription.value.code || ''}`,
    bankCode: "",
    language: "vn"
  };

  console.log("Payload gửi lên VNPay:", payload); // Mở F12 xem dòng này log ra gì

  try {
    const response = await axios.post('http://localhost:8080/api/vnpay/create-payment', payload);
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


</script>




<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <img 
            src="https://i.ibb.co/4gXZ9qs4/z7939748517288-6fea6e7a88629fd0c0ef6ce9326fd25f.png" 
            alt="Logo" 
            class="w-10 h-10 object-contain rounded-lg bg-gray-50 p-0.5 shadow-sm"
          />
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
            :class="activeMenu === 'prescriptions' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-receipt-cutoff text-lg"></i>
            Xử lý đơn thuốc
          </button>
          
          <button 
            @click="activeMenu = 'queue'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'queue' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-megaphone text-lg"></i>
            Màn hình gọi tên
          </button>

          <button 
            @click="activeMenu = 'schedule'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'schedule' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar3 text-lg"></i>
            Lịch trực tuần này
          </button>

          <button 
            @click="activeMenu = 'reports'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'reports' ? 'bg-blue-50 text-blue-850 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-graph-up-arrow text-lg"></i>
            Báo cáo hiệu suất
          </button>

          <button 
            @click="activeMenu = 'profile'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'profile' ? 'bg-blue-50 text-blue-855 shadow-sm' : 'text-gray-500 hover:text-blue-855 hover:bg-gray-50'"
          >
            <i class="bi bi-person-badge text-lg"></i>
            Thông tin cá nhân
          </button>
        </nav>
      </div>

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Pharmacist Portal v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 p-4 md:p-8 overflow-y-auto bg-blue-50/40">
      <!-- Counters/Widgets top bar -->
      <div v-if="activeMenu !== 'queue'" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-8 animate-fade-in">
        <div class="bg-white p-4.5 rounded-2xl border border-blue-100 shadow-sm flex items-center justify-between">
          <div>
            <span class="text-[10px] text-slate-400 font-bold uppercase tracking-wider">Đơn Chờ Phát</span>
            <h4 class="text-xl font-black text-amber-600 mt-1">{{ summaryStats.pendingDispense }} toa</h4>
          </div>
          <span class="text-2xl bg-amber-50 p-2.5 rounded-xl border border-amber-100 text-amber-600">📥</span>
        </div>
        <div class="bg-white p-4.5 rounded-2xl border border-blue-100 shadow-sm flex items-center justify-between">
          <div>
            <span class="text-[10px] text-slate-400 font-bold uppercase tracking-wider">Đã Cấp Hôm Nay</span>
            <h4 class="text-xl font-black text-blue-600 mt-1">{{ summaryStats.totalDispensed }} toa</h4>
          </div>
          <span class="text-2xl bg-blue-50 p-2.5 rounded-xl border border-blue-100 text-blue-600">📤</span>
        </div>
        <div class="bg-white p-4.5 rounded-2xl border border-blue-100 shadow-sm flex items-center justify-between">
          <div>
            <span class="text-[10px] text-slate-400 font-bold uppercase tracking-wider">Bán Thuốc Mua Kèm</span>
            <h4 class="text-xl font-black text-emerald-600 mt-1">{{ summaryStats.todayRevenue.toLocaleString('vi-VN') }}đ</h4>
          </div>
          <span class="text-2xl bg-emerald-50 p-2.5 rounded-xl border border-emerald-100 text-emerald-650">💰</span>
        </div>
        <div class="bg-white p-4.5 rounded-2xl border border-blue-100 shadow-sm flex items-center justify-between"
             :class="summaryStats.alertStockCount > 0 ? 'border-rose-250 bg-rose-50/30' : ''">
          <div>
            <span class="text-[10px] text-slate-400 font-bold uppercase tracking-wider">Cảnh báo tồn quầy</span>
            <h4 class="text-xl font-black mt-1" :class="summaryStats.alertStockCount > 0 ? 'text-rose-600 font-black' : 'text-slate-650'">
              {{ summaryStats.alertStockCount }} loại thuốc
            </h4>
          </div>
          <span class="text-2xl p-2.5 rounded-xl border"
                :class="summaryStats.alertStockCount > 0 ? 'bg-rose-50 border-rose-105 text-rose-550' : 'bg-slate-50 border-slate-200 text-slate-500'">
            ⚠️
          </span>
        </div>
      </div>

      <!-- ==================== TAB 1: PRESCRIPTIONS & WORKSPACE ==================== -->
      <div v-if="activeMenu === 'prescriptions'" class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start animate-fade-in">
        
        <!-- Prescriptions list sidebar (Left Col) -->
        <div class="lg:col-span-4 bg-white p-4 rounded-3xl border border-blue-100 shadow-sm space-y-4">
          <div class="flex justify-between items-center border-b border-blue-50 pb-2">
            <h2 class="text-sm font-bold text-slate-800">Đơn Thuốc Bác Sĩ Gửi Về</h2>
            <span class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded font-mono">Hôm nay</span>
          </div>

          <!-- Search controls -->
          <div class="space-y-2">
            <div class="relative">
              <input 
                v-model="searchPrescriptionQuery"
                type="text" 
                placeholder="Tìm mã đơn, tên bệnh nhân..." 
                class="w-full text-xs bg-slate-55 border border-blue-100/80 rounded-xl px-9 py-2 text-slate-800 focus:outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500/30 placeholder:text-slate-450"
              />
              <i class="bi bi-search absolute left-3 top-2.5 text-slate-400 text-xs"></i>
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
                ? 'bg-blue-50/80 border-blue-400/60 shadow-sm' 
                : 'border-slate-100 bg-slate-50/50 hover:bg-white hover:border-blue-200 hover:shadow-sm'"
            >
              <div class="flex justify-between items-center mb-1.5">
                <span class="font-bold text-xs font-mono text-blue-600 group-hover:text-blue-700">{{ p.code }}</span>
                <span class="text-[9px] font-extrabold px-2 py-0.5 rounded uppercase tracking-wider"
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
        <div class="lg:col-span-8 bg-white p-6 rounded-3xl border border-blue-100 shadow-sm min-h-[500px] flex flex-col justify-between">
          <div v-if="activePrescription && activePrescription.id" class="space-y-6 flex-1 flex flex-col justify-between animate-fade-in">
            
            <!-- STEP-BY-STEP PROGRESS BAR -->
            <div class="flex items-center justify-between border-b border-blue-50 pb-4">
              <div class="flex items-center gap-3">
                <span class="font-bold text-xs text-blue-800">Quy trình cấp phát:</span>
                <div class="flex items-center gap-2">
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'detail' ? 'bg-blue-600 text-white shadow-sm' : 'bg-blue-50 text-blue-700'">
                    1. Chi tiết đơn
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'verify' ? 'bg-blue-600 text-white shadow-sm' : 'bg-blue-50 text-blue-700'">
                    2. Soạn & Nhập số lượng
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'payment' ? 'bg-blue-600 text-white shadow-sm' : 'bg-blue-50 text-blue-700'">
                    3. Thanh toán
                  </span>
                  <span class="text-slate-400 text-[10px]">/</span>
                  <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                        :class="currentDispenseStep === 'complete' ? 'bg-blue-600 text-white shadow-sm' : 'bg-blue-50 text-blue-700'">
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

                <!-- Prescription Medicines summary -->
                <div class="space-y-3">
                  <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Danh mục thuốc BHYT chỉ định:</h4>
                  <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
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
              <div class="border-t border-blue-50 pt-5 flex justify-end gap-3">
                <button 
                  @click="callPatientName"
                  class="py-3 px-5 bg-blue-50 hover:bg-blue-100 text-blue-750 font-bold rounded-2xl text-xs transition-all border border-blue-200 shadow-sm flex items-center gap-2"
                >
                  <i class="bi bi-megaphone"></i> Gọi tên bệnh nhân nhận thuốc
                </button>

                <button 
                  v-if="activePrescription.status !== 'Đã nhận thuốc'"
                  @click="startDispenseFlow"
                  :disabled="activePrescription.status === 'Đã nhận thuốc'"
                  class="py-3 px-6 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md transition-all flex items-center gap-2"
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
                  <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 2: Soạn thuốc & Nhập số lượng thực tế cấp phát:</h4>
                  <span class="text-[10px] text-slate-450 font-medium">* Bác có thể sửa số lượng nếu cấp lẻ hoặc hết thuốc</span>
                </div>

                <!-- Medicines verification table -->
                <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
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

                <!-- Active drug replacement requests -->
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
                        <span class="text-[10px] font-bold px-2 py-0.5 rounded"
                              :class="req.status === 'Đã duyệt' ? 'bg-emerald-100 text-emerald-800 border border-emerald-200' : 'bg-amber-100 text-amber-800 border border-amber-200'">
                          {{ req.status }}
                        </span>
                        <button 
                          v-if="req.status === 'Chờ duyệt'"
                          @click="simulateDoctorApproval(req.id)"
                          class="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-lg text-[10px] shadow transition-colors flex items-center gap-1"
                        >
                          ⚡ Mô phỏng Bác sĩ duyệt
                        </button>
                      </div>
                    </div>
                  </div>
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
                          class="w-full py-2.5 text-white font-bold rounded-xl shadow transition-colors"
                        >
                          Thêm vào danh sách
                        </button>
                      </div>
                    </div>
                  </div> 

                  <!-- Extra Medicines Table -->
                  <div v-if="activePrescription.extraMedicines && activePrescription.extraMedicines.length > 0" class="border border-blue-100 rounded-2xl overflow-hidden shadow-sm">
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
                <div class="flex gap-3">
                  <button 
                    @click="currentDispenseStep = 'detail'"
                    class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs transition-all duration-200"
                  >
                    Quay lại bước 1
                  </button>

                  <button 
                    @click="handleRequestEdit"
                    class="py-2.5 px-5 bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-600 font-bold rounded-xl text-xs flex items-center gap-1.5 transition-all duration-200"
                  >
                    <i class="bi bi-exclamation-triangle-fill text-rose-600"></i> Báo thiếu thuốc & Yêu cầu đổi đơn
                  </button>
                </div>

                <button 
                  @click="proceedToPaymentStep"
                  class="py-3 px-6 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-2xl text-xs shadow-md shadow-blue-200 flex items-center gap-1.5 transition-all duration-200"
                >
                  Xác nhận & Chuyển sang thanh toán 
                  <i class="bi bi-arrow-right-short text-base"></i>
                </button>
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
                <div class="bg-blue-50/50 border border-blue-100 rounded-3xl p-5 grid grid-cols-1 md:grid-cols-3 gap-4.5 text-xs text-slate-700">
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
                          <label class="block text-[9px] text-slate-500 uppercase font-bold mb-1">Số tiền mặt khách đưa:</label>
                          <input 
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
                        <span class="text-[10px] text-slate-500 font-bold block mb-1">Hệ thống VietQR Bệnh viện</span>
                        
                        <div class="border border-blue-100 bg-white p-3 rounded-xl flex flex-col items-center gap-2.5 shadow-sm w-44">
                          <div class="relative w-48 h-48 bg-slate-100 border border-slate-200 rounded flex items-center justify-center overflow-hidden">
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
                          class="mt-2 py-1.5 px-4 bg-blue-600 hover:bg-blue-755 text-white font-bold rounded-lg text-[9px] shadow-sm flex items-center gap-1"
                        >
                          ⚡ Mô phỏng quét mã & thanh toán
                        </button>
                      </div>

                    </label> -->



                    <!-- 1. Phương thức: Tiền mặt tại quầy -->
<label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
       :class="paymentMethod === 'cash' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-sm font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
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
        class="w-full bg-white border border-blue-200 rounded-lg p-2 font-mono font-bold text-blue-700 focus:outline-none focus:ring-1 focus:ring-blue-500"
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
  :class="paymentMethod === 'vnpay' ? 'bg-blue-50/80 border-blue-500 shadow-sm text-blue-800' : 'border-blue-100 hover:bg-slate-50 text-slate-600'"
>
  <input type="radio" value="vnpay" v-model="paymentMethod" class="sr-only" />
  <span class="text-xl">🌐</span>
  <span class="text-xs font-bold">VNPay QR / Cổng thanh toán</span>
</label>

<!-- Khu vực hiển thị nút hành động thanh toán tương ứng -->
<div v-if="paymentMethod === 'vnpay'" class="bg-blue-50/50 border border-blue-100 p-4 rounded-2xl flex flex-col gap-3 animate-fade-in">
  <div class="flex items-center gap-3">
    <div class="w-12 h-12 bg-blue-600 text-white rounded-xl flex items-center justify-center font-bold text-lg shadow-sm">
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
                    <span class="text-[9px] text-slate-450 font-normal leading-normal">Hóa đơn giá trị thuốc, tiền BHYT & tiền bán thêm</span>
                  </button>
                </div> 
              </div>

              <div class="border-t border-blue-50 pt-5 flex justify-end">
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
        <div class="flex justify-between items-center">
          <div>
            <h2 class="text-xl font-extrabold text-slate-800">Màn Hình Thứ Tự Nhận Thuốc Ngoại Trú</h2>
            <p class="text-xs text-slate-500">Màn hình giám sát và hiển thị tiến trình gọi tên phát thuốc tự động tại Nhà thuốc.</p>
          </div>
          <div class="flex items-center gap-3 bg-white p-2 border border-blue-100 rounded-2xl text-xs shadow-sm">
            <label for="counter-no-q" class="text-slate-500 font-bold">Số quầy trực:</label>
            <input id="counter-no-q" type="number" min="1" max="10" v-model.number="counterNumber" class="w-12 text-center bg-blue-50 border border-blue-100 rounded-xl text-blue-600 font-bold p-1" />
          </div>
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
                
                <div v-if="currentCallingPatient" class="bg-blue-50/60 border border-blue-200 rounded-3xl p-6 md:p-8 text-center space-y-4 shadow-sm">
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
                      <span class="text-[10px] text-slate-500 uppercase block font-bold">Vị Trí Nhận</span>
                      <span class="text-lg font-black text-amber-600 uppercase">Quầy số {{ currentCallingPatient.counter }}</span>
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

          <div class="lg:col-span-4 bg-white p-5 rounded-3xl border border-blue-100 shadow-sm space-y-4">
            <h3 class="text-xs font-bold text-slate-800 flex items-center justify-between border-b border-blue-50 pb-2">
              <span>Hàng đợi tiếp nhận lấy thuốc</span>
              <span class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded font-mono">{{ queueList.length }} ca</span>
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
                    <span class="text-[8px] font-bold px-1.5 py-0.5 rounded"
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

      <!-- ==================== TAB 3: WORK SHIFT SCHEDULE ==================== -->
      <div v-else-if="activeMenu === 'schedule'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-xl font-extrabold text-slate-800">Lịch Trực Tuần Dược Sĩ</h2>
          <p class="text-xs text-slate-500">Xem và theo dõi lịch trực quầy cấp phát thuốc cùng quầy thuốc tự nguyện.</p>
        </div>

        <div class="bg-white rounded-3xl border border-blue-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-blue-50 border-b border-blue-100 text-slate-600 font-bold uppercase tracking-wider">
                  <th class="py-4 px-6">Ngày trực</th>
                  <th class="py-4 px-4">Ca trực</th>
                  <th class="py-4 px-4">Khung giờ</th>
                  <th class="py-4 px-6">Quầy / Địa điểm</th>
                  <th class="py-4 px-6">Nghiệp vụ chi tiết</th>
                  <th class="py-4 px-6 text-center">Trạng thái</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                <tr 
                  v-for="s in weeklySchedule" 
                  :key="s.day"
                  class="hover:bg-slate-55 transition-colors"
                  :class="s.status === 'Đang hoạt động' ? 'bg-blue-50/40' : ''"
                >
                  <td class="py-4.5 px-6">
                    <span class="font-bold text-slate-800 text-xs block">{{ s.day }}</span>
                    <span class="text-[10px] text-slate-450 block font-medium mt-0.5">{{ s.date }}</span>
                  </td>
                  <td class="py-4.5 px-4 font-bold" :class="s.shift === 'Nghỉ' ? 'text-slate-400' : 'text-slate-800'">{{ s.shift }}</td>
                  <td class="py-4.5 px-4 font-mono font-semibold text-slate-600">{{ s.time }}</td>
                  <td class="py-4.5 px-6 font-semibold text-slate-800">
                    <span v-if="s.location !== '-'">📍 {{ s.location }}</span>
                    <span v-else class="text-slate-400">-</span>
                  </td>
                  <td class="py-4.5 px-6 text-slate-600 font-medium">
                    {{ s.role }}
                  </td>
                  <td class="py-4.5 px-6 text-center">
                    <span class="text-[10px] font-bold px-2.5 py-1 rounded-full border uppercase"
                          :class="s.status === 'Đang hoạt động' 
                            ? 'bg-blue-100 text-blue-800 border-blue-200' 
                            : s.status === 'Sắp diễn ra'
                              ? 'bg-blue-50 text-blue-600 border-blue-105'
                              : 'bg-gray-100 text-gray-500 border-gray-250'">
                      {{ s.status }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- ==================== TAB 4: EMPLOYEE CARD & PROFILE ==================== -->
      <div v-else-if="activeMenu === 'profile'" class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start animate-fade-in">
        
        <div class="lg:col-span-5 flex flex-col items-center">
          <div class="w-full max-w-[320px] bg-gradient-to-br from-blue-500 via-sky-600 to-blue-700 border border-blue-400 rounded-3xl p-6 shadow-2xl relative overflow-hidden flex flex-col justify-between items-center text-center space-y-6 aspect-[2/3] group transition-all duration-350 hover:shadow-blue-500/15 text-white">
            <div class="absolute top-8 left-6 w-10 h-8 rounded bg-gradient-to-br from-amber-300 to-amber-600 border border-amber-400 flex flex-col justify-between p-1 opacity-90">
              <div class="flex justify-between"><span class="w-2 h-0.5 bg-slate-900/20"></span><span class="w-2 h-0.5 bg-slate-900/20"></span></div>
              <div class="w-full h-px bg-slate-900/20"></div>
              <div class="flex justify-between"><span class="w-2 h-0.5 bg-slate-900/20"></span><span class="w-2 h-0.5 bg-slate-900/20"></span></div>
            </div>

            <div class="w-full flex justify-end">
              <div>
                <h5 class="text-[9px] font-black text-blue-100 tracking-widest text-right">METRO HOSPITAL</h5>
                <span class="text-[8px] text-blue-200/90 block font-bold text-right uppercase mt-0.5">Thẻ nhân viên nội bộ</span>
              </div>
            </div>

            <div class="relative">
              <div class="w-28 h-28 rounded-full border-2 border-white/40 overflow-hidden shadow-lg p-1 bg-white">
                <img :src="currentUser.avatar" alt="Avatar" class="w-full h-full object-cover rounded-full" />
              </div>
              <span class="absolute bottom-1 right-2 w-4 h-4 bg-emerald-500 border-2 border-blue-600 rounded-full shadow" title="Đang trực tuyến"></span>
            </div>

            <div class="space-y-1">
              <h3 class="text-lg font-black tracking-wide text-white">{{ currentUser.fullName }}</h3>
              <p class="text-[10px] text-blue-100 font-bold uppercase tracking-wider">{{ currentUser.specialty }}</p>
              <p class="text-[9px] text-blue-200/80 font-mono">{{ currentUser.department }}</p>
            </div>

            <div class="w-full space-y-1.5 flex flex-col items-center">
              <div class="w-full h-8 bg-white rounded-lg flex items-center justify-around px-4 overflow-hidden shadow-inner">
                <div class="w-0.5 h-6 bg-slate-900"></div>
                <div class="w-1 h-6 bg-slate-900"></div>
                <div class="w-px h-6 bg-slate-900"></div>
                <div class="w-1.5 h-6 bg-slate-900"></div>
                <div class="w-0.5 h-6 bg-slate-900"></div>
                <div class="w-px h-6 bg-slate-900"></div>
                <div class="w-2 h-6 bg-slate-900"></div>
                <div class="w-px h-6 bg-slate-900"></div>
                <div class="w-0.5 h-6 bg-slate-900"></div>
                <div class="w-1 h-6 bg-slate-900"></div>
                <div class="w-1.5 h-6 bg-slate-900"></div>
                <div class="w-px h-6 bg-slate-900"></div>
                <div class="w-0.5 h-6 bg-slate-900"></div>
              </div>
              <span class="font-mono text-[9px] text-blue-100/90 tracking-widest uppercase font-bold">{{ currentUser.staffId }}</span>
            </div>

            <div class="w-full border-t border-white/20 pt-3 flex justify-between items-center text-[9px] text-blue-100/80">
              <span>Ngày cấp: {{ currentUser.joinDate }}</span>
              <span class="text-emerald-350 font-bold flex items-center gap-1">
                <span class="w-1.5 h-1.5 bg-emerald-450 rounded-full animate-ping"></span> RFID ACTIVE
              </span>
            </div>
          </div>
          <p class="text-[10px] text-slate-550 text-center mt-3 max-w-[280px]">
            * Thẻ nhân viên được tích hợp chip cảm ứng RFID dùng để mở khóa kho và đăng nhập thiết bị chuyên dụng tại quầy thuốc.
          </p>
        </div>

        <div class="lg:col-span-7 bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-6">
          <div class="flex justify-between items-center border-b border-blue-50 pb-3">
            <h3 class="text-base font-bold text-slate-800">Thông Tin Hồ Sơ Cá Nhân</h3>
            <button 
              @click="isEditingProfile ? saveProfile() : startEditProfile()"
              class="py-1.5 px-4 font-bold rounded-xl text-xs transition-colors flex items-center gap-1.5 bg-blue-50 text-blue-600 border border-blue-200 hover:bg-blue-100"
            >
              <i :class="isEditingProfile ? 'bi bi-check-lg' : 'bi bi-pencil-square'"></i>
              {{ isEditingProfile ? 'Lưu cập nhật' : 'Chỉnh sửa hồ sơ' }}
            </button>
          </div>

          <div v-if="isEditingProfile" class="space-y-4 text-xs">
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Họ và tên nhân viên</label>
                <input type="text" v-model="editForm.fullName" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850" />
              </div>
              <div> 
                <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Số điện thoại</label>
                <input type="tel" v-model="editForm.phone" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850" />
              </div>
            </div>
            <div>
              <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Địa chỉ Email</label>
              <input type="email" v-model="editForm.email" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850" />
            </div>
            <div>
              <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Chức danh / Học hàm học vị</label>
              <input type="text" v-model="editForm.specialty" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850" />
            </div>
            <div>
              <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Bộ phận / Nơi công tác</label>
              <input type="text" v-model="editForm.department" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850" />
            </div>
            <div class="flex justify-end gap-2 pt-2">
              <button type="button" @click="isEditingProfile = false" class="py-2 px-4 border border-slate-200 hover:bg-slate-50 rounded-xl text-slate-500 font-bold text-xs">
                Hủy bỏ
              </button>
            </div>
          </div>

          <div v-else class="space-y-4 text-xs">
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4.5">
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Mã nhân viên:</span>
                <span class="font-mono text-sm font-bold text-slate-800">{{ currentUser.staffId }}</span>
              </div>
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Họ & Tên:</span>
                <span class="text-sm font-bold text-slate-850">{{ currentUser.fullName }}</span>
              </div>
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Số điện thoại di động:</span>
                <span class="font-mono text-sm font-bold text-slate-800">{{ currentUser.phone }}</span>
              </div>
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Địa chỉ hòm thư điện tử:</span>
                <span class="text-sm font-bold text-slate-850">{{ currentUser.email }}</span>
              </div>
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Bằng cấp & Chức danh:</span>
                <span class="text-sm font-bold text-slate-850">{{ currentUser.specialty }}</span>
              </div>
              <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
                <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Vị trí đảm nhận:</span>
                <span class="text-sm font-bold text-slate-850">{{ currentUser.department }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ==================== TAB 5: REPORTS & CHARTS ==================== -->
      <div v-else-if="activeMenu === 'reports'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-xl font-extrabold text-slate-800">Báo Cáo Hiệu Suất Quầy Dược</h2>
          <p class="text-xs text-slate-550">Báo cáo số lượng thuốc phân phối, doanh thu ngoài dịch vụ kê đơn và yêu cầu đổi thuốc.</p>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-4">
            <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Ước tính giá trị thuốc bàn giao</h3>
            <div class="space-y-3.5 pt-2 text-xs text-slate-700">
              <div class="flex justify-between border-b border-blue-50 pb-2.5">
                <span>Số toa thuốc đã cấp hoàn thành:</span>
                <span class="font-bold text-slate-900 font-mono">{{ summaryStats.totalDispensed }} đơn</span>
              </div>
              <div class="flex justify-between border-b border-blue-50 pb-2.5">
                <span>Số yêu cầu đổi thuốc được duyệt:</span>
                <span class="font-bold text-slate-900 font-mono">{{ summaryStats.replacedRequests }} yêu cầu</span>
              </div>
              <div class="flex justify-between border-b border-blue-50 pb-2.5">
                <span>Doanh thu ngoài từ bán kèm thuốc:</span>
                <span class="font-bold text-emerald-600 font-mono">{{ summaryStats.todayRevenue.toLocaleString('vi-VN') }}đ</span>
              </div>


         <div class="flex justify-between items-center pt-2">
  <span class="font-bold text-blue-700 uppercase tracking-wider text-xs">Tổng giá trị đơn thuốc hiện tại:</span>
  <span class="font-black text-base text-blue-600 font-mono">
    {{ activePrescriptionCosts.total.toLocaleString('vi-VN') }}đ
  </span>
</div>


            </div>
          </div>

          <div class="bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-4">
            <h3 class="text-sm font-bold text-slate-800 border-b border-blue-50 pb-2">Top 4 thuốc cấp phát chạy nhất ngày</h3>
            
            <div class="space-y-4.5 pt-2 text-xs">
              <div class="space-y-1.5">
                <div class="flex justify-between font-medium">
                  <span class="text-slate-750">Panadol Extra 500mg</span>
                  <span class="text-blue-600 font-bold font-mono">68 đơn vị (72%)</span>
                </div>
                <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
                  <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 72%"></div>
                </div>
              </div>

              <div class="space-y-1.5">
                <div class="flex justify-between font-medium">
                  <span class="text-slate-755">Concor 2.5mg (Bisoprolol fumarate)</span>
                  <span class="text-blue-600 font-bold font-mono">42 đơn vị (45%)</span>
                </div>
                <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
                  <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 45%"></div>
                </div>
              </div>

              <div class="space-y-1.5">
                <div class="flex justify-between font-medium">
                  <span class="text-slate-755">Nexium mups 20mg</span>
                  <span class="text-blue-600 font-bold font-mono">31 đơn vị (33%)</span>
                </div>
                <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
                  <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 33%"></div>
                </div>
              </div>

              <div class="space-y-1.5">
                <div class="flex justify-between font-medium">
                  <span class="text-slate-755">Phosphalugel (Thuốc chữ P)</span>
                  <span class="text-blue-600 font-bold font-mono">20 đơn vị (21%)</span>
                </div>
                <div class="w-full h-3 bg-blue-50 border border-blue-100/50 rounded-full overflow-hidden">
                  <div class="h-full bg-gradient-to-r from-blue-600 to-blue-400 rounded-full transition-all duration-500" style="width: 21%"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

    </main>

  </div>



<!-- Modal In Hóa Đơn đã khớp với dữ liệu thực tế -->
<div v-if="showReceiptModal" class="fixed inset-0 bg-black/60 flex items-center justify-center z-[100]">
  <div id="printable-receipt" class="bg-white p-6 rounded-2xl w-[500px] shadow-2xl">
    <h2 class="text-xl font-bold mb-4 text-center text-slate-800">HÓA ĐƠN BIÊN LAI</h2>
    
    <table class="w-full text-left border-collapse mb-6">
      <tbody>
        <tr class="border-b">
          <td class="py-2 font-semibold text-slate-600">Mã Đơn thuốc</td>
          <td class="py-2 text-slate-900">{{ receiptPrescription?.code }}</td>
        </tr>
        <tr class="border-b">
          <td class="py-2 font-semibold text-slate-600">Tên Bệnh nhân</td>
          <td class="py-2 text-slate-900">{{ receiptPrescription?.patientName }}</td>
        </tr>
        <tr class="border-b">
          <td class="py-2 font-semibold text-slate-600">Chuẩn đoán bác sĩ</td>
          <td class="py-2 text-slate-900">{{ receiptPrescription?.diagnose }}</td>
        </tr>
        <tr class="border-b">
          <td colspan="2" class="py-2 font-semibold text-slate-600">Loại thuốc:</td>
        </tr>
        <tr class="bg-slate-50">
          <th class="py-2 px-2 border">Thuốc</th>
          <th class="py-2 px-2 border">Số lượng</th>
        </tr>


        <!-- Vòng lặp lấy từ danh sách 'medicines' -->
        <!-- Vòng lặp lấy từ danh sách 'medicines' -->
        <tr v-for="(item, index) in receiptPrescription?.medicines" :key="index" class="border-b">
          <!-- Sửa 'item.medicine?.name' thành 'item.medicine?.tenThuoc' hoặc 'item.medicine?.name' -->
          <!-- Kiểm tra trong console xem tên thuộc tính hiển thị tên thuốc là gì (ví dụ: name, tenThuoc, hay ten) -->
          <td class="py-2 px-2 border">
            {{ item.medicine?.name || item.medicine?.tenThuoc || 'Chưa có tên' }}
          </td>
          <td class="py-2 px-2 border text-center">{{ item.soLuong }}</td>
        </tr>


        <tr class="border-t-2 border-slate-300">
          <td class="py-2 font-bold text-slate-800">Tổng tiền</td>
          <td class="py-2 font-bold text-red-600">
            {{ activePrescriptionCosts.total.toLocaleString('vi-VN') }}đ
          </td>
        </tr>
        <tr>
          <td class="py-2 font-semibold text-slate-600">Ngày</td>
          <td class="py-2 text-slate-900">{{ receiptPrescription?.date }}</td>
        </tr>
      </tbody>
    </table>


    <!-- Thêm class="no-print" vào đây -->
<div class="flex justify-end gap-3 no-print">
  <button 
    @click="showReceiptModal = false" 
    class="px-5 py-2 bg-slate-200 rounded-lg hover:bg-slate-300 text-sm transition-colors"
  >
    Đóng
  </button>

<!-- <button 
  @click="printReceipt" 
  class="px-5 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 text-sm flex items-center gap-2 transition-colors"
>
  <i class="bi bi-printer"></i> In hóa đơn
</button> -->


<button 
  @click="printInvoice" 
  class="px-5 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 text-sm flex items-center gap-2 transition-colors"
>
  <i class="bi bi-printer"></i> In hóa đơn
</button>

</div>
  </div>
</div>



</template>