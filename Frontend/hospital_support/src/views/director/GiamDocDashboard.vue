<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'

const route = useRoute()
const router = useRouter()

// Import child components
import GiamDocAnalytics from './GiamDocAnalytics.vue'
import GiamDocStaff from './GiamDocStaff.vue'
import GiamDocClinics from './GiamDocClinics.vue'
import GiamDocAccounts from './GiamDocAccounts.vue'
import GiamDocNews from './GiamDocNews.vue'
import GiamDocConfig from './GiamDocConfig.vue'
import GiamDocDoctorBio from './GiamDocDoctorBio.vue'

const API_GIAM_DOC = 'http://localhost:8080/api/v1/giam-doc'
const API_TIN_TUC = `${API_GIAM_DOC}/tin-tuc`
const API_NHAN_VIEN = 'http://localhost:8080/api/bac-si/giam-doc/nhan-vien'
const activeMenu = ref('analytics') // analytics, staff, clinics, accounts, settings, news, doctor-bio
const staff = ref([])
const clinics = ref([])
const accounts = ref([])
const newsList = ref([])

<<<<<<< HEAD
const showAddStaffModal = ref(false)
const showAddClinicModal = ref(false)
const showAddNewsModal = ref(false)
const showScheduleModal = ref(false)
const showEditBioModal = ref(false)
const editingStaffId = ref(null)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

let toastTimer = null

function showToast(message, type = 'success') {
  toast.value = {
    show: true,
    message,
    type
  }

  if (toastTimer) {
    clearTimeout(toastTimer)
  }

  toastTimer = setTimeout(() => {
    toast.value.show = false
  }, 3000)
}


// Bio Edit Form
const selectedDoctorForBio = ref(null)
const bioForm = ref({
  id: null,
  name: '',
  bio: ''
})

// Schedule Assignment Form
const selectedStaffMember = ref(null)
const scheduleForm = ref({
  days: [],
  shift: 'Ca sáng (08:00 - 12:00)',
  room: 'Phòng 101 (Tim mạch)'
})

// News Form
const isEditingNews = ref(false)
const newsForm = ref({
  id: null,
  title: '',
  summary: '',
  content: '',
  category: 'Sự kiện',
  image: '',
  author: 'Phòng Ban Giám Đốc',
  date: ''
})

// Period filter tabs for reports
const activePeriod = ref('month') // week, month, quarter, year
const analyticsData = {
  week: {
    revenue: 32400000,
    patients: 310,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 78, rate: 82, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 105, rate: 88, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 45, rate: 60, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 38, rate: 70, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 44, rate: 75, color: 'bg-purple-600' }
    ]
  },
  month: {
    revenue: 154200000,
    patients: 1420,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 350, rate: 85, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 480, rate: 92, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 210, rate: 65, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 180, rate: 78, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 200, rate: 80, color: 'bg-purple-600' }
    ]
  },
  quarter: {
    revenue: 462600000,
    patients: 4260,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 1050, rate: 87, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 1440, rate: 93, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 630, rate: 68, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 540, rate: 79, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 600, rate: 82, color: 'bg-purple-600' }
    ]
  },
  year: {
    revenue: 1895000000,
    patients: 16800,
    efficiency: [
      { name: 'Khoa Tim mạch', patients: 4200, rate: 89, color: 'bg-indigo-600' },
      { name: 'Khoa Nội tổng quát', patients: 5600, rate: 94, color: 'bg-emerald-600' },
      { name: 'Khoa Ngoại khoa', patients: 2500, rate: 72, color: 'bg-amber-600' },
      { name: 'Khoa Sản phụ khoa', patients: 2100, rate: 81, color: 'bg-rose-600' },
      { name: 'Khoa Mắt', patients: 2400, rate: 84, color: 'bg-purple-600' }
    ]
  }
}

const currentRevenue = computed(() => analyticsData[activePeriod.value].revenue)
const currentPatients = computed(() => analyticsData[activePeriod.value].patients)
const currentEfficiency = computed(() => analyticsData[activePeriod.value].efficiency)

// System settings mock data
const systemConfig = ref({
  id: null,
tenBenhVien: '',
duongDanLogo: '',
duongDanBanner: '',
mauChuDao: '#2563EB',
ngayCapNhat: null,

  banner1: 'https://images.unsplash.com/photo-1519494026892-80bbd2d6fd0d?auto=format&fit=crop&w=1200&q=80',
  banner2: 'https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?auto=format&fit=crop&w=1200&q=80',
  banner3: 'https://images.unsplash.com/photo-1584515979956-d9f6e5d09982?auto=format&fit=crop&w=1200&q=80',
  introText: `<h2 style="text-align: center; color: #1e3a8a;"><strong>HỆ THỐNG Y TẾ BỆNH VIỆN ĐA KHOA QUỐC TẾ</strong></h2>` +
    `<p style="text-align: center; font-style: italic; color: #4b5563;">Hệ thống y tế hiện đại, uy tín hàng đầu — Nơi sức khỏe của bạn là ưu tiên số một</p>` +
    `<hr />` +
    `<p>Bệnh viện Đa khoa Quốc tế tự hào là một trong những cơ sở y tế hàng đầu Việt Nam cung cấp dịch vụ khám chữa bệnh chất lượng cao theo tiêu chuẩn quốc tế. Với triết lý <strong>"Tận tâm vì sức khỏe người bệnh"</strong>, chúng tôi không ngừng cải tiến quy trình, đầu tư trang thiết bị công nghệ hiện đại và quy tụ đội ngũ chuyên gia, y bác sĩ đầu ngành nhằm đem lại trải nghiệm y tế hoàn hảo nhất.</p>` +
    `<p style="text-align: center;">` +
    `  <img src="https://images.unsplash.com/photo-1519494026892-80bbd2d6fd0d?auto=format&amp;fit=crop&amp;w=800&amp;q=80" alt="Bệnh viện đa khoa quốc tế" style="border-radius: 8px; max-width: 100%; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />` +
    `</p>` +
    `<h3 style="color: #0f766e;"><strong><u>Tầm Nhìn &amp; Sứ Mệnh Phát Triển</u></strong></h3>` +
    `<p>Chúng tôi hướng tới mục tiêu trở thành một tổ chức y tế chuẩn quốc tế hàng đầu, nơi người bệnh gửi trọn niềm tin bằng dịch vụ chuyên nghiệp và chi phí hợp lý nhất. Sứ mệnh của chúng tôi là mang lại giải pháp chăm sóc sức khỏe toàn diện, an toàn và hiệu quả cao.</p>` +
    `<h3 style="color: #0f766e;"><strong><u>Những Lý Do Lựa Chọn Dịch Vụ Của Chúng Tôi</u></strong></h3>` +
    `<ul>` +
    `  <li><strong>Đội ngũ chuyên gia hàng đầu:</strong> Các Giáo sư, Tiến sĩ, Bác sĩ chuyên khoa giàu kinh nghiệm, tận tụy phục vụ người bệnh.</li>` +
    `  <li><strong>Trang thiết bị tiên tiến nhất:</strong> Hệ thống máy chụp MRI, CT Scanner 128 dãy, hệ thống nội soi thế hệ mới giúp phát hiện sớm mọi dấu hiệu bất thường.</li>` +
    `  <li><strong>Không gian khám chữa bệnh cao cấp:</strong> Môi trường bệnh viện xanh, sạch, an toàn, thiết kế theo mô hình khách sạn bệnh viện tiện nghi.</li>` +
    `  <li><strong>Dịch vụ hỗ trợ người bệnh 24/7:</strong> Hỗ trợ tận tâm từ lúc đón tiếp, khám bệnh cho đến khi xuất viện và chăm sóc tại nhà.</li>` +
    `</ul>` +
    `<hr />` +
    `<h3 style="color: #0f766e;"><strong><u>Thông Tin Liên Hệ &amp; Địa Chỉ Bản Đồ</u></strong></h3>` +
    `<p>Quý khách hàng có nhu cầu tư vấn hoặc đặt lịch khám vui lòng liên hệ với chúng tôi qua các kênh thông tin chính thức dưới đây:</p>` +
    `<ul>` +
    `  <li><strong>Địa chỉ chính thức:</strong> <a href="https://maps.google.com/?q=Bệnh+viện+Đa+khoa+Quốc+tế" target="_blank" rel="noopener noreferrer"><u>Bản đồ hướng dẫn đường đi đến Bệnh viện</u></a></li>` +
    `  <li><strong>Hotline Đặt lịch:</strong> <a href="tel:19001234" style="color: #2563eb; font-weight: bold;"><u>1900 1234</u></a> (Hỗ trợ 24/7)</li>` +
    `  <li><strong>Email phản hồi &amp; Hỗ trợ:</strong> <a href="mailto:contact@hospital.com" style="color: #2563eb; font-weight: bold;"><u>contact@hospital.com</u></a></li>` +
    `</ul>`,
  contactPhone: '1900 1234',
  contactEmail: 'contact@hospital.com',
  notifyEmail: true,
  notifySMS: false,
  whyChooseUsTitle: 'Vì Sao Chọn Bệnh Viện Đa Khoa?',
  whyChooseUsSubtitle: 'Chúng tôi cam kết mang đến dịch vụ y tế chất lượng cao nhất, vì sức khỏe của bạn và gia đình',
  reasons: [
    {
      icon: 'bi-people-fill',
      title: 'Đội Ngũ Chuyên Gia',
      desc: 'Hơn 50 bác sĩ đầu ngành, giàu kinh nghiệm, được đào tạo tại các trường y khoa hàng đầu trong và ngoài nước.',
      color: 'from-blue-500 to-blue-700'
    },
    {
      icon: 'bi-gpu-card',
      title: 'Thiết Bị Hiện Đại',
      desc: 'Hệ thống trang thiết bị y tế tiên tiến, nhập khẩu từ Đức, Nhật Bản, đảm bảo chẩn đoán chính xác nhất.',
      color: 'from-emerald-500 to-emerald-700'
    },
    {
      icon: 'bi-cash-coin',
      title: 'Chi Phí Hợp Lý',
      desc: 'Cam kết chi phí minh bạch, hợp lý. Hỗ trợ bảo hiểm y tế và các chương trình ưu đãi cho bệnh nhân.',
      color: 'from-amber-500 to-amber-700'
    },
    {
      icon: 'bi-heart-pulse-fill',
      title: 'Phục Vụ Tận Tâm',
      desc: 'Dịch vụ chăm sóc chu đáo, tận tâm từ khâu tiếp đón đến điều trị. Luôn lấy bệnh nhân làm trung tâm.',
      color: 'from-rose-500 to-rose-700'
    }
  ]
=======
// System settings configuration
const systemConfig = ref({
  tenBenhVien: '',
  duongDanLogo: '',
  banner1: '',
  banner2: '',
  banner3: ''
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
})

const doctorsList = computed(() => {
  return staff.value.filter(s => s.role === 'Bác sĩ chuyên khoa')
})

// Sync tab query param with activeMenu
watch(activeMenu, (newTab) => {
  router.replace({ query: { ...route.query, tab: newTab } }).catch(() => {})
})

onMounted(() => {
  if (route.query.tab) {
    activeMenu.value = route.query.tab
  }
  loadStaff()
  loadClinics()
  loadAccounts()
  loadNews()
  loadSystemConfig()
})

async function loadStaff() {
  try {
    const res = await fetch(API_NHAN_VIEN)

    if (!res.ok) {
      throw new Error('Không tải được danh sách nhân viên')
    }

    const data = await res.json()

    staff.value = data.map(item => ({
      id: item.id,
      maTaiKhoan: item.maTaiKhoan,
      name: item.hoTen,
      role: item.vaiTro === 'BAC_SI'
        ? 'Bác sĩ chuyên khoa'
        : item.vaiTro === 'DIEU_DUONG'
          ? 'Điều dưỡng hành chính'
          : item.vaiTro === 'DUOC_SI'
            ? 'Dược sĩ cấp phát'
            : item.vaiTro === 'THU_KHO'
              ? 'Thủ kho dược phẩm'
              : item.vaiTro,
      specialty: 'Chưa phân khoa',
      phone: item.soDienThoai || '',
      email: item.email || '',
      gender: item.gioiTinh || '',
      address: item.diaChi || '',
      ngaySinh: item.ngaySinh || '',
      ngayLam: item.ngayLam || '',
      schedule: 'Chưa phân công lịch',
      room: 'Chưa phân phòng',
      status: item.trangThai === 1 ? 'Đang trực' : 'Ngoại tuyến',
      bio: ''
    }))
  } catch (error) {
    console.error(error)
    showToast('Không thể tải danh sách nhân viên từ backend!', 'error')
  }
}

function loadClinics() {
  const mockClinics = [
    { name: 'Tim mạch', price: 150000, headDoctor: 'PGS.TS Nguyễn Văn An' },
    { name: 'Sản phụ khoa', price: 180000, headDoctor: 'TS.BS Trần Thị Mai' },
    { name: 'Ngoại khoa', price: 200000, headDoctor: 'GS.TS Lê Hoàng Minh' },
    { name: 'Nhi khoa', price: 120000, headDoctor: 'ThS.BS Phạm Thùy Linh' },
    { name: 'Mắt', price: 100000, headDoctor: 'TS.BS Lê Thị Lan' }
  ]
  const data = localStorage.getItem('hospitalClinics')
  if (data) {
    clinics.value = JSON.parse(data)
  } else {
    clinics.value = mockClinics
    localStorage.setItem('hospitalClinics', JSON.stringify(mockClinics))
  }
}

function loadAccounts() {
  const mockAccounts = [
    { id: 1, username: 'patient', role: 'Bệnh nhân', name: 'Nguyễn Văn A', status: 'Hoạt động' },
    { id: 2, username: 'nurse', role: 'Điều dưỡng', name: 'Nguyễn Thị Mai', status: 'Hoạt động' },
    { id: 3, username: 'doctor', role: 'Bác sĩ', name: 'Nguyễn Văn An', status: 'Hoạt động' },
    { id: 4, username: 'pharmacist', role: 'Dược sĩ', name: 'Trần Thanh Thủy', status: 'Hoạt động' },
    { id: 5, username: 'warehouse', role: 'Thủ kho', name: 'Phạm Minh Tuấn', status: 'Hoạt động' }
  ]
  const data = localStorage.getItem('hospitalAccounts')
  if (data) {
    accounts.value = JSON.parse(data)
  } else {
    accounts.value = mockAccounts
    localStorage.setItem('hospitalAccounts', JSON.stringify(mockAccounts))
  }
}

async function loadNews() {
  try {
<<<<<<< HEAD
    const res = await fetch(API_TIN_TUC)

    if (!res.ok) {
        throw new Error("Không tải được danh sách tin tức")
    }

    const data = await res.json()

    newsList.value = data.map(item => ({
      id: item.id,
      title: item.tieuDe,
      summary: item.tomTat,
      content: item.noiDung,
      image: item.hinhAnh,
      author: item.tacGia,
      category: item.danhMuc,
      pinned: item.daGhim,
      date: item.ngayTao
        ? new Date(item.ngayTao).toLocaleDateString("vi-VN")
        : ""
    }))

  } catch (error) {
    console.error(error)
    showToast("Không thể tải danh sách tin tức!", "error")
=======
    const res = await axios.get('http://localhost:8080/api/tin-tuc?size=1000')
    const list = (res.data && res.data.content) || []
    newsList.value = list.map(item => ({
      id: item.id,
      title: item.tieuDe,
      content: item.noiDung || '',
      category: item.danhMuc ? item.danhMuc.tenDanhMuc : 'Tin tức',
      image: item.anhDaiDien || '',
      ghim: item.ghim || false,
      date: item.ngayTao ? new Date(item.ngayTao).toLocaleDateString('vi-VN') : '',
      author: 'Ban Giám Đốc'
    }))
  } catch (err) {
    console.error('Lỗi khi tải danh sách tin tức từ API:', err)
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
  }
}

async function loadSystemConfig() {
<<<<<<< HEAD
      try {
    const res = await fetch(`${API_GIAM_DOC}/cai-dat`, {
      method: 'GET'
    })

    if (!res.ok) {
      const errorText = await res.text()
      throw new Error(`Không thể tải cài đặt hệ thống. Status ${res.status}: ${errorText}`)
    }

    const data = await res.json()

    systemConfig.value.id = data.id
    systemConfig.value.tenBenhVien = data.tenBenhVien || ''
    systemConfig.value.duongDanLogo = data.duongDanLogo || ''
    systemConfig.value.duongDanBanner = data.duongDanBanner || ''
    systemConfig.value.mauChuDao = data.mauChuDao || '#2563EB'
    systemConfig.value.ngayCapNhat = data.ngayCapNhat || null

    if (data.duongDanBanner) {
      systemConfig.value.banner1 = data.duongDanBanner
      systemConfig.value.banner2 = data.duongDanBanner
      systemConfig.value.banner3 = data.duongDanBanner
    }
  } catch (error) {
    console.error('Lỗi loadSystemConfig:', error)
    showToast('Không thể tải cài đặt hệ thống từ backend!', 'error')
=======
  let apiData = null
  try {
    const response = await axios.get('http://localhost:8080/api/cai-dat')
    apiData = response.data
  } catch (err) {
    console.warn('Không thể tải cấu hình từ API, sử dụng dữ liệu mặc định.', err)
  }

  const data = localStorage.getItem('hospitalConfig')
  let parsed = {}
  if (data) {
    try {
      parsed = JSON.parse(data)
    } catch (e) {
      console.error('Lỗi đọc cấu hình localstorage:', e)
    }
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
  }

  const finalConfig = {
    ...systemConfig.value,
    ...parsed
  }

  if (apiData) {
    if (apiData.tenBenhVien) finalConfig.tenBenhVien = apiData.tenBenhVien
    if (apiData.duongDanLogo) finalConfig.duongDanLogo = apiData.duongDanLogo
    if (apiData.banner1) finalConfig.banner1 = apiData.banner1
    if (apiData.banner2) finalConfig.banner2 = apiData.banner2
    if (apiData.banner3) finalConfig.banner3 = apiData.banner3
  }

  systemConfig.value = finalConfig
  localStorage.setItem('hospitalConfig', JSON.stringify(finalConfig))
}

<<<<<<< HEAD
function toggleAccountStatus(id) {
  const list = [...accounts.value]
  const idx = list.findIndex(acc => acc.id === id)
  if (idx !== -1) {
    list[idx].status = list[idx].status === 'Hoạt động' ? 'Bị Khóa' : 'Hoạt động'
    accounts.value = list
    localStorage.setItem('hospitalAccounts', JSON.stringify(list))
    showToast(`Đã cập nhật trạng thái tài khoản: ${list[idx].username} thành [${list[idx].status}]`, 'success')
  }
}

async function addStaff() {
  const f = staffForm.value

  if (!f.name || !f.phone) {
    showToast('Vui lòng nhập đầy đủ thông tin nhân sự!', 'error')
    return
  }

  const payload = {
    hoTen: f.name,
    gioiTinh: 'Nam',
    diaChi: '',
    ngaySinh: null,
    ngayLam: new Date().toISOString().slice(0, 10),
    soDienThoai: f.phone,
    email: '',
    matKhau: '123456',
    vaiTro: f.role === 'doctor'
      ? 'BAC_SI'
      : f.role === 'nurse'
        ? 'DIEU_DUONG'
        : 'DUOC_SI',
    trangThai: 1
  }

  try {
    const res = await fetch(API_NHAN_VIEN, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(payload)
    })

    if (!res.ok) {
      throw new Error(await res.text())
    }

    await loadStaff()

    staffForm.value = {
      name: '',
      role: 'doctor',
      specialty: 'Tim mạch',
      phone: '',
      schedule: 'Thứ 2 - Thứ 6 Ca sáng (08:00 - 12:00)',
      bio: ''
    }

    showAddStaffModal.value = false
    showToast('Đã bổ sung nhân sự mới thành công!', 'success')
  } catch (error) {
    console.error(error)
    showToast('Không thể thêm nhân viên!', 'error')
  }
}

function editStaff(item) {
  editingStaffId.value = item.id

  staffForm.value = {
    name: item.name,
    role:
      item.role === 'Bác sĩ chuyên khoa'
        ? 'doctor'
        : item.role === 'Điều dưỡng hành chính'
          ? 'nurse'
          : 'pharmacist',
    specialty: item.specialty,
    phone: item.phone,
    schedule: item.schedule,
    bio: item.bio || ''
  }

  showAddStaffModal.value = true
}

async function removeStaff(id) {
  if (!confirm('Xóa nhân sự này khỏi hệ thống?')) {
    return
  }

  try {
    const res = await fetch(`${API_NHAN_VIEN}/${id}`, {
      method: 'DELETE'
    })

    if (!res.ok) {
      throw new Error(await res.text())
    }

    await loadStaff()
    showToast('Đã xóa nhân viên thành công!', 'success')
  } catch (error) {
    console.error(error)
    showToast('Không thể xóa nhân viên!', 'error')
  }
}

// Open Work Schedule Assignment Modal
function openScheduleModal(member) {
  selectedStaffMember.value = member
  scheduleForm.value.days = []
  scheduleForm.value.room = member.room || 'Phòng 101 (Tim mạch)'
  
  const daysOfWeek = ['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ Nhật']
  daysOfWeek.forEach(d => {
    if (member.schedule.includes(d)) {
      scheduleForm.value.days.push(d)
    }
  })
  
  if (member.schedule.includes('chiều') || member.schedule.includes('Chiêu')) {
    scheduleForm.value.shift = 'Ca chiều (13:00 - 17:00)'
  } else if (member.schedule.includes('tối') || member.schedule.includes('Tối')) {
    scheduleForm.value.shift = 'Ca tối (17:00 - 21:00)'
  } else {
    scheduleForm.value.shift = 'Ca sáng (08:00 - 12:00)'
  }
  
  showScheduleModal.value = true
}

function saveSchedule() {
  if (scheduleForm.value.days.length === 0) {
    showToast('Vui lòng chọn ít nhất một ngày làm việc!', 'error')
    return
  }
  
  const list = [...staff.value]
  const idx = list.findIndex(s => s.id === selectedStaffMember.value.id)
  if (idx !== -1) {
    const daysStr = scheduleForm.value.days.join(', ')
    const shiftStr = scheduleForm.value.shift
    list[idx].schedule = `${daysStr} ${shiftStr}`
    list[idx].room = scheduleForm.value.room
    staff.value = list
    localStorage.setItem('hospitalStaff', JSON.stringify(list))
    showToast(`Đã phân công lịch trực cho ${selectedStaffMember.value.name}: ${list[idx].schedule} tại ${list[idx].room}`, 'success')
  }
  
  showScheduleModal.value = false
  selectedStaffMember.value = null
}

function addClinic() {
  const f = clinicForm.value
  if (!f.name || !f.price) {
    showToast('Vui lòng nhập đầy đủ thông tin!', 'error')
    return
  }
  clinics.value.push({
    name: f.name,
    price: Number(f.price),
    headDoctor: f.headDoctor
  })
  localStorage.setItem('hospitalClinics', JSON.stringify(clinics.value))
  
  clinicForm.value = { name: '', price: 150000, headDoctor: 'PGS.TS Nguyễn Văn An' }
  showAddClinicModal.value = false
  showToast('Đã mở thêm khoa khám bệnh thành công!', 'success')
}

function removeClinic(name) {
  if (confirm('Đóng khoa chuyên môn này?')) {
    clinics.value = clinics.value.filter(c => c.name !== name)
    localStorage.setItem('hospitalClinics', JSON.stringify(clinics.value))
  }
}

function handleBannerFile(event, key) {
  const file = event.target.files[0]

  if (file) {
    const reader = new FileReader()

    reader.onload = (e) => {
      systemConfig.value[key] = e.target.result

      if (key === 'banner1' || key === 'banner2' || key === 'banner3') {
        systemConfig.value.duongDanBanner = e.target.result
      }

      if (key === 'duongDanLogo') {
        systemConfig.value.duongDanLogo = e.target.result
      }
    }

    reader.readAsDataURL(file)
  }
}

async function saveSystemConfig() {
  try {
    const mauChuDaoHopLe =
      systemConfig.value.mauChuDao && systemConfig.value.mauChuDao.startsWith('#')
        ? systemConfig.value.mauChuDao
        : '#2563EB'

    const logoHopLe =
      systemConfig.value.duongDanLogo && systemConfig.value.duongDanLogo.startsWith('http')
        ? systemConfig.value.duongDanLogo
        : ''

    const bannerHopLe =
      systemConfig.value.duongDanBanner && systemConfig.value.duongDanBanner.startsWith('http')
        ? systemConfig.value.duongDanBanner
        : ''

    const payload = {
      tenBenhVien: systemConfig.value.tenBenhVien || 'Bệnh Viện Đa Khoa',
      duongDanLogo: logoHopLe,
      duongDanBanner: bannerHopLe,
      mauChuDao: mauChuDaoHopLe
    }

    console.log('Payload gửi lên BE:', payload)

    const res = await fetch(`${API_GIAM_DOC}/cai-dat`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(payload)
    })

    const text = await res.text()
    console.log('BE trả về:', text)

    if (!res.ok) {
      throw new Error(text)
    }

    const data = JSON.parse(text)

    systemConfig.value.id = data.id
    systemConfig.value.tenBenhVien = data.tenBenhVien || ''
    systemConfig.value.duongDanLogo = data.duongDanLogo || ''
    systemConfig.value.duongDanBanner = data.duongDanBanner || ''
    systemConfig.value.mauChuDao = data.mauChuDao || '#2563EB'
    systemConfig.value.ngayCapNhat = data.ngayCapNhat || null

    showToast('Đã lưu cấu hình hệ thống thành công!', 'success')
  } catch (error) {
    console.error('Lỗi saveSystemConfig:', error)
    showToast('Không thể lưu cấu hình hệ thống!', 'error')
  }
}

async function saveNews() {
  try {
    const payload = {
      tieuDe: newsForm.value.title,
      tomTat: newsForm.value.summary,
      noiDung: newsForm.value.content,
      hinhAnh: newsForm.value.image,
      tacGia: newsForm.value.author,
      danhMuc: newsForm.value.category
    }

    let res

    if (isEditingNews.value) {
      res = await fetch(`${API_TIN_TUC}/${newsForm.value.id}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      })
    } else {
      res = await fetch(API_TIN_TUC, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      })
    }

    if (!res.ok) {
      throw new Error(await res.text())
    }

    await loadNews()

    showAddNewsModal.value = false

    showToast(
      isEditingNews.value
        ? 'Cập nhật bài viết thành công!'
        : 'Thêm bài viết thành công!',
      'success'
    )

  } catch (err) {
    console.error(err)
    showToast('Không thể lưu bài viết!', 'error')
  }
}

function openEditNewsModal(item) {
  isEditingNews.value = true

  newsForm.value = {
    id: item.id,
    title: item.title,
    summary: item.summary,
    content: item.content,
    category: item.category,
    image: item.image,
    author: item.author,
    date: item.date
  }

  showAddNewsModal.value = true
}

function openAddNewsModal() {
  isEditingNews.value = false

  newsForm.value = {
    id: null,
    title: '',
    summary: '',
    content: '',
    category: 'Sự kiện',
    image: '',
    author: 'Phòng Ban Giám Đốc',
    date: ''
  }

  showAddNewsModal.value = true
}

async function togglePinNews(id) {
  try {
    const res = await fetch(`${API_TIN_TUC}/${id}/ghim`, {
      method: 'PUT'
    })

    if (!res.ok) {
      const text = await res.text()
      throw new Error(text)
    }

    await loadNews()
    showToast('Đã cập nhật trạng thái ghim bài viết!', 'success')
  } catch (error) {
    console.error(error)
    showToast('Không thể ghim/bỏ ghim bài viết! Tối đa chỉ được ghim 5 bài.', 'error')
  }
}

async function deleteNews(id) {
  if (!confirm('Bác có chắc chắn muốn xóa bài viết tin tức này không?')) {
    return
  }

  try {
    const res = await fetch(`${API_TIN_TUC}/${id}`, {
      method: 'DELETE'
    })

    if (!res.ok) {
      const text = await res.text()
      throw new Error(text)
    }

    await loadNews()
    showToast('Đã xóa bài viết thành công.', 'success')
  } catch (error) {
    console.error(error)
    showToast('Không thể xóa bài viết!', 'error')
  }
}

function openEditBioModal(doctor) {
  selectedDoctorForBio.value = doctor
  bioForm.value = {
    id: doctor.id,
    name: doctor.name,
    bio: doctor.bio || ''
  }
  showEditBioModal.value = true
}

function saveDoctorBio() {
  const idx = staff.value.findIndex(s => s.id === bioForm.value.id)
=======
function updateStaff(newStaff) {
  staff.value = newStaff
  localStorage.setItem('hospitalStaff', JSON.stringify(newStaff))
}

function updateClinics(newClinics) {
  clinics.value = newClinics
  localStorage.setItem('hospitalClinics', JSON.stringify(newClinics))
}

function updateAccounts(newAccounts) {
  accounts.value = newAccounts
  localStorage.setItem('hospitalAccounts', JSON.stringify(newAccounts))
}



async function saveSystemConfig(newConfig) {
  try {
    await axios.put('http://localhost:8080/api/cai-dat', {
      tenBenhVien: newConfig.tenBenhVien,
      duongDanLogo: newConfig.duongDanLogo,
      banner1: newConfig.banner1,
      banner2: newConfig.banner2,
      banner3: newConfig.banner3
    })
  } catch (err) {
    console.error('Lỗi khi lưu cấu hình lên server:', err)
    alert('Lỗi khi lưu cấu hình lên server! Vui lòng thử lại.')
    return
  }
  systemConfig.value = newConfig
  localStorage.setItem('hospitalConfig', JSON.stringify(newConfig))
  alert('Đã lưu cấu hình hệ thống bệnh viện thành công!')
}

function updateBio(bioUpdate) {
  const idx = staff.value.findIndex(s => s.id === bioUpdate.id)
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
  if (idx !== -1) {
    staff.value[idx].bio = bioUpdate.bio
    localStorage.setItem('hospitalStaff', JSON.stringify(staff.value))
<<<<<<< HEAD
    showToast(`Đã cập nhật tiểu sử cho bác sĩ ${bioForm.value.name}!`, 'success')
=======
    alert(`Đã cập nhật tiểu sử cho bác sĩ ${bioUpdate.name}!`)
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
  }
}
</script>

<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <div
      v-if="toast.show"
      class="fixed top-5 right-5 z-[9999] flex items-center gap-3 px-5 py-4 rounded-2xl shadow-2xl text-white font-semibold transition-all duration-300"
      :class="toast.type === 'success' ? 'bg-emerald-600' : 'bg-red-600'"
    >
      <span class="text-xl">{{ toast.type === 'success' ? '✅' : '⚠️' }}</span>
      <span>{{ toast.message }}</span>
    </div>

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
            <h4 class="text-sm font-bold text-gray-800">Ban Điều Hành</h4>
            <span class="text-xs text-purple-650 font-semibold">Giám đốc Lê Hoàng Minh</span>
          </div>
        </div>

        <!-- Menu links -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'analytics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'analytics' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-pie-chart text-lg"></i>
            Báo cáo thống kê
          </button>
          
          <button 
            @click="activeMenu = 'staff'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'staff' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-people-fill text-lg"></i>
            Quản lý nhân viên
          </button>

          <button 
            @click="activeMenu = 'clinics'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'clinics' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-hospital text-lg"></i>
            Quản lý chuyên khoa
          </button>

          <button 
            @click="activeMenu = 'accounts'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'accounts' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-shield-lock text-lg"></i>
            Danh sách tài khoản
          </button>

          <button 
            @click="activeMenu = 'news'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'news' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-newspaper text-lg"></i>
            Quản lý tin tức
          </button>

          <button 
            @click="activeMenu = 'settings'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'settings' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-gear text-lg"></i>
            Cấu hình hệ thống
          </button>

          <button 
            @click="activeMenu = 'doctor-bio'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'doctor-bio' ? 'bg-purple-50 text-purple-800 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-journal-text text-lg"></i>
            Quản lý bio bác sĩ
          </button>
        </nav>
      </div>

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Hospital Admin Panel v2.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 p-6 md:p-8 overflow-y-auto">
<<<<<<< HEAD
      
      <!-- ==================== MENU 1: ANALYTICS & CHARTS ==================== -->
      <div v-if="activeMenu === 'analytics'" class="space-y-8 animate-fade-in">
        <div class="flex flex-col md:flex-row md:items-end md:justify-between gap-4">
          <div>
            <h2 class="text-2xl font-black text-gray-800">Tổng quan báo cáo & Doanh thu</h2>
            <p class="text-sm text-gray-400">Xem trực quan biểu đồ doanh số đóng viện phí, lưu lượng bệnh nhân và hiệu suất buồng bệnh.</p>
          </div>
          <!-- Period Filter Tabs -->
          <div class="flex gap-1 bg-gray-100 p-1 rounded-2xl">
            <button @click="activePeriod = 'week'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'week' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Tuần này</button>
            <button @click="activePeriod = 'month'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'month' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Tháng này</button>
            <button @click="activePeriod = 'quarter'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'quarter' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Quý này</button>
            <button @click="activePeriod = 'year'" class="px-4 py-2 rounded-xl text-xs font-bold transition-all" :class="activePeriod === 'year' ? 'bg-purple-700 text-white shadow-sm' : 'text-gray-500 hover:text-gray-800'">Năm nay</button>
          </div>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
          <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <span class="text-xs text-gray-400 font-bold uppercase">Tổng Doanh Thu Viện Phí</span>
              <h4 class="text-3xl font-black text-purple-700 mt-1">{{ currentRevenue.toLocaleString('vi-VN') }}đ</h4>
              <span class="text-xs text-emerald-600 font-semibold mt-1 block"><i class="bi bi-graph-up mr-1"></i> Tăng 12% so với kỳ trước</span>
            </div>
            <span class="text-3xl bg-purple-50 p-3 rounded-2xl">💰</span>
          </div>

          <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <span class="text-xs text-gray-400 font-bold uppercase">Lưu Lượng Bệnh Nhân</span>
              <h4 class="text-3xl font-black text-gray-800 mt-1">{{ currentPatients }} lượt</h4>
              <span class="text-xs text-emerald-600 font-semibold mt-1 block"><i class="bi bi-people-fill mr-1"></i> Số lượt khám kỳ hiện tại</span>
            </div>
            <span class="text-3xl bg-emerald-50 p-3 rounded-2xl">🤒</span>
          </div>

          <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <span class="text-xs text-gray-400 font-bold uppercase">Tổng Số Nhân Sự</span>
              <h4 class="text-3xl font-black text-purple-700 mt-1">{{ staff.length }} nhân sự</h4>
              <span class="text-xs text-purple-650 font-semibold mt-1 block"><i class="bi bi-shield-check mr-1"></i> Hoạt động trực xoay ca</span>
            </div>
            <span class="text-3xl bg-purple-50 p-3 rounded-2xl">🧑‍⚕️</span>
          </div>
        </div>

        <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm">
          <h3 class="text-lg font-bold text-gray-850 mb-6 flex items-center gap-2">
            <i class="bi bi-activity text-purple-700"></i>
            Tỷ Lệ Đăng Ký Khám & Công Suất Hoạt Động Các Khoa
          </h3>

          <div class="space-y-5">
            <div v-for="item in currentEfficiency" :key="item.name" class="space-y-1">
              <div class="flex justify-between text-sm">
                <span class="font-bold text-gray-750">{{ item.name }}</span>
                <span class="text-gray-400 font-semibold">{{ item.patients }} ca (Hiệu suất: {{ item.rate }}%)</span>
              </div>
              <div class="w-full bg-gray-100 h-3 rounded-full overflow-hidden">
                <div :class="[item.color, 'h-full rounded-full transition-all duration-1000']" :style="{ width: `${item.rate}%` }"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ==================== MENU 2: STAFF & WORK SCHEDULE ==================== -->
      <div v-else-if="activeMenu === 'staff'" class="space-y-6 animate-fade-in">
        <div class="flex justify-between items-center">
          <div>
            <h2 class="text-2xl font-black text-gray-800">Quản lý nhân viên & Lịch làm việc</h2>
            <p class="text-sm text-gray-400">Danh sách nhân sự y khoa toàn viện kèm lịch trực chi tiết.</p>
          </div>
          <button 
            @click="showAddStaffModal = true"
            class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1"
          >
            <i class="bi bi-person-plus-fill"></i> Thêm nhân viên
          </button>
        </div>

        <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-sm">
              <thead>
                <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
                  <th class="py-3.5 px-6">Họ và tên</th>
                  <th class="py-3.5 px-6">Vai trò</th>
                  <th class="py-3.5 px-6">Khoa phụ trách</th>
                  <th class="py-3.5 px-6">Phòng làm việc</th>
                  <th class="py-3.5 px-6">Lịch làm việc trực</th>
                  <th class="py-3.5 px-6">Số điện thoại</th>
                  <th class="py-3.5 px-6 text-center">Trạng thái trực</th>
                  <th class="py-3.5 px-6 text-center">Hành động</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 text-gray-700">
                <tr v-for="s in staff" :key="s.id" class="hover:bg-gray-50/20">
                  <td class="py-4 px-6 font-bold text-gray-850">{{ s.name }}</td>
                  <td class="py-4 px-6 text-gray-600 font-medium">{{ s.role }}</td>
                  <td class="py-4 px-6 text-purple-700 font-semibold">{{ s.specialty }}</td>
                  <td class="py-4 px-6 text-indigo-600 font-semibold text-xs">{{ s.room || '—' }}</td>
                  <td class="py-4 px-6 text-gray-550 font-medium">{{ s.schedule }}</td>
                  <td class="py-4 px-6 font-mono text-xs">{{ s.phone }}</td>
                  <td class="py-4 px-6 text-center">
                    <span class="text-[10px] font-bold px-2 py-0.5 rounded-full"
                          :class="s.status === 'Đang trực' ? 'bg-emerald-100 text-emerald-800' : 'bg-gray-100 text-gray-500'">
                      {{ s.status }}
                    </span>
                  </td>
                  <td class="py-4 px-6 text-center">
                    <button
                      @click="editStaff(s)"
                      class="text-amber-600 hover:bg-amber-50 p-1.5 rounded-lg mr-1.5 transition-colors"
                      title="Sửa nhân viên"
                    >
                      <i class="bi bi-pencil-square"></i>
                    </button>
                    
                    <button @click="openScheduleModal(s)" class="text-indigo-600 hover:bg-indigo-50 p-1.5 rounded-lg mr-1.5 transition-colors" title="Phân công lịch làm việc">
                      <i class="bi bi-calendar-event"></i>
                    </button>
                    <button @click="removeStaff(s.id)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors" title="Xóa nhân sự">
                      <i class="bi bi-trash"></i>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- ==================== MENU 3: CLINICS AND PRICING ==================== -->
      <div v-else-if="activeMenu === 'clinics'" class="space-y-6 animate-fade-in">
        <div class="flex justify-between items-center">
          <div>
            <h2 class="text-2xl font-black text-gray-800">Quản lý chuyên khoa & Giá khám</h2>
            <p class="text-sm text-gray-400">Danh sách chuyên khoa lâm sàng, trưởng khoa và định giá khám chữa bệnh.</p>
          </div>
          <button 
            @click="showAddClinicModal = true"
            class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1"
          >
            <i class="bi bi-plus-circle"></i> Mở thêm chuyên khoa
          </button>
        </div>

        <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-sm">
              <thead>
                <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
                  <th class="py-3.5 px-6">Tên chuyên khoa</th>
                  <th class="py-3.5 px-6">Bác sĩ Trưởng khoa phụ trách</th>
                  <th class="py-3.5 px-6 text-right">Giá khám dịch vụ</th>
                  <th class="py-3.5 px-6 text-center">Xóa bỏ</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 text-gray-700">
                <tr v-for="c in clinics" :key="c.name" class="hover:bg-gray-50/20">
                  <td class="py-4 px-6 font-bold text-gray-850">Khoa {{ c.name }}</td>
                  <td class="py-4 px-6 text-gray-600 font-medium">{{ c.headDoctor }}</td>
                  <td class="py-4 px-6 text-right font-bold text-purple-700">{{ c.price.toLocaleString('vi-VN') }}đ</td>
                  <td class="py-4 px-6 text-center">
                    <button @click="removeClinic(c.name)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors">
                      <i class="bi bi-trash"></i>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- ==================== MENU 4: ACCOUNT MANAGEMENT ==================== -->
      <div v-else-if="activeMenu === 'accounts'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-2xl font-black text-gray-800">Quản lý bảo mật tài khoản</h2>
          <p class="text-sm text-gray-400">Khóa hoặc kích hoạt lại tài khoản bệnh nhân và các vai trò nhân viên y tế để bảo mật thông tin.</p>
        </div>

        <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-sm">
              <thead>
                <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
                  <th class="py-3.5 px-6">Tên đăng nhập</th>
                  <th class="py-3.5 px-6">Vai trò người dùng</th>
                  <th class="py-3.5 px-6">Tên hiển thị</th>
                  <th class="py-3.5 px-6 text-center">Trạng thái bảo mật</th>
                  <th class="py-3.5 px-6 text-center">Hành động khóa</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 text-gray-700">
                <tr v-for="acc in accounts" :key="acc.id" class="hover:bg-gray-50/20">
                  <td class="py-4 px-6 font-mono font-bold text-gray-800">{{ acc.username }}</td>
                  <td class="py-4 px-6 text-gray-500 font-medium">{{ acc.role }}</td>
                  <td class="py-4 px-6 font-semibold text-gray-750">{{ acc.name }}</td>
                  <td class="py-4 px-6 text-center">
                    <span class="text-xs font-bold px-2.5 py-1 rounded-full"
                          :class="acc.status === 'Hoạt động' ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'">
                      {{ acc.status }}
                    </span>
                  </td>
                  <td class="py-4 px-6 text-center">
                    <button 
                      @click="toggleAccountStatus(acc.id)"
                      class="px-3 py-1.5 rounded-lg text-xs font-bold border transition-colors"
                      :class="acc.status === 'Hoạt động' 
                        ? 'border-red-200 text-red-600 hover:bg-red-50' 
                        : 'border-emerald-200 text-emerald-600 hover:bg-emerald-50'"
                    >
                      <i :class="acc.status === 'Hoạt động' ? 'bi bi-lock-fill' : 'bi bi-unlock-fill'"></i>
                      {{ acc.status === 'Hoạt động' ? 'Khóa TK' : 'Mở Khóa' }}
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- ==================== MENU 5: SYSTEM CONFIG ==================== -->
      <div v-else-if="activeMenu === 'settings'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-2xl font-black text-gray-800">Cài đặt hệ thống cổng bệnh viện</h2>
          <p class="text-sm text-gray-400">Chỉnh sửa tin tức, banner, thông tin giới thiệu, liên hệ và cấu hình gửi thông báo SMS/Email.</p>
        </div>

        <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-6">
          <form @submit.prevent="saveSystemConfig" class="space-y-5 text-sm">
            
            <h3 class="text-base font-bold text-purple-800 border-b pb-2">🖼️ Cấu hình slide banner trang chủ (Gắn link ảnh hoặc upload file)</h3>
            
            <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
              <div class="space-y-2">
                <label for="banner1-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 1 (Đường dẫn hoặc tải lên)</label>
                <input id="banner1-in" type="text" v-model="systemConfig.banner1" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 animate-all text-xs" placeholder="Nhập liên kết ảnh..." />
                <input type="file" @change="handleBannerFile($event, 'banner1')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
                <div v-if="systemConfig.banner1" class="mt-2 h-20 w-full overflow-hidden border rounded-lg bg-gray-50">
                  <img :src="systemConfig.banner1" class="w-full h-full object-cover" />
                </div>
              </div>
              <div class="space-y-2">
                <label for="banner2-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 2 (Đường dẫn hoặc tải lên)</label>
                <input id="banner2-in" type="text" v-model="systemConfig.banner2" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 animate-all text-xs" placeholder="Nhập liên kết ảnh..." />
                <input type="file" @change="handleBannerFile($event, 'banner2')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
                <div v-if="systemConfig.banner2" class="mt-2 h-20 w-full overflow-hidden border rounded-lg bg-gray-50">
                  <img :src="systemConfig.banner2" class="w-full h-full object-cover" />
                </div>
              </div>
              <div class="space-y-2">
                <label for="banner3-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Banner 3 (Đường dẫn hoặc tải lên)</label>
                <input id="banner3-in" type="text" v-model="systemConfig.banner3" class="w-full px-3 py-2 rounded-xl border border-gray-250 mb-1 animate-all text-xs" placeholder="Nhập liên kết ảnh..." />
                <input type="file" @change="handleBannerFile($event, 'banner3')" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
                <div v-if="systemConfig.banner3" class="mt-2 h-20 w-full overflow-hidden border rounded-lg bg-gray-50">
                  <img :src="systemConfig.banner3" class="w-full h-full object-cover" />
                </div>
              </div>
            </div>

            <div>
              <label class="block text-xs text-gray-450 font-bold uppercase mb-2">Bài viết giới thiệu bệnh viện (Biên tập bằng Rich Text Editor)</label>
              <TrinhSoanThao v-model="systemConfig.introText" />
            </div>

            <h3 class="text-base font-bold text-purple-800 border-b pb-2 pt-4">⭐ Cấu hình phần "Vì sao chọn chúng tôi" (Trang chủ)</h3>
            
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="whyChooseUsTitle" class="block text-xs text-gray-450 font-bold uppercase mb-1">Tiêu đề chính</label>
                <input id="whyChooseUsTitle" type="text" v-model="systemConfig.whyChooseUsTitle" class="w-full px-3 py-2 rounded-xl border border-gray-250 text-sm" placeholder="Vì Sao Chọn Bệnh Viện Đa Khoa?" />
              </div>
              <div>
                <label for="whyChooseUsSubtitle" class="block text-xs text-gray-450 font-bold uppercase mb-1">Tiêu đề phụ / Mô tả ngắn</label>
                <input id="whyChooseUsSubtitle" type="text" v-model="systemConfig.whyChooseUsSubtitle" class="w-full px-3 py-2 rounded-xl border border-gray-250 text-sm" placeholder="Chúng tôi cam kết mang đến dịch vụ y tế chất lượng cao nhất..." />
              </div>
            </div>

            <!-- List of 4 reasons -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6 pt-2">
              <div v-for="(reason, index) in systemConfig.reasons" :key="index" class="p-5 border border-purple-100 rounded-2xl bg-purple-50/10 space-y-3">
                <div class="flex justify-between items-center border-b border-purple-50 pb-2">
                  <span class="font-bold text-purple-800 text-xs uppercase">Lý do thứ {{ index + 1 }}</span>
                  <div class="flex items-center gap-1.5">
                    <span class="text-xs text-gray-500 font-semibold">Xem trước màu:</span>
                    <div class="w-5 h-5 rounded bg-gradient-to-br" :class="reason.color"></div>
                  </div>
                </div>

                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label :for="'reason-title-' + index" class="block text-xs text-gray-500 font-semibold mb-1">Tiêu đề lý do</label>
                    <input :id="'reason-title-' + index" type="text" v-model="reason.title" class="w-full px-3 py-1.5 rounded-lg border border-gray-200 text-xs" />
                  </div>
                  <div>
                    <label :for="'reason-color-' + index" class="block text-xs text-gray-500 font-semibold mb-1">Màu sắc hiển thị</label>
                    <select :id="'reason-color-' + index" v-model="reason.color" class="w-full px-3 py-1.5 rounded-lg border border-gray-200 text-xs">
                      <option value="from-blue-500 to-blue-700">Xanh dương (Blue)</option>
                      <option value="from-emerald-500 to-emerald-700">Lục (Emerald)</option>
                      <option value="from-amber-500 to-amber-700">Vàng (Amber)</option>
                      <option value="from-rose-500 to-rose-700">Đỏ (Rose)</option>
                      <option value="from-purple-500 to-purple-700">Tím (Purple)</option>
                      <option value="from-teal-500 to-teal-700">Xanh mòng két (Teal)</option>
                    </select>
                  </div>
                </div>

                <div class="grid grid-cols-12 gap-3">
                  <div class="col-span-4">
                    <label :for="'reason-icon-' + index" class="block text-xs text-gray-500 font-semibold mb-1">Icon đại diện</label>
                    <select :id="'reason-icon-' + index" v-model="reason.icon" class="w-full px-2 py-1.5 rounded-lg border border-gray-200 text-xs">
                      <option value="bi-people-fill">Đội ngũ (People)</option>
                      <option value="bi-gpu-card">Thiết bị (GPU/Card)</option>
                      <option value="bi-cash-coin">Chi phí (Cash)</option>
                      <option value="bi-heart-pulse-fill">Tận tâm (Heart Pulse)</option>
                      <option value="bi-star-fill">Chất lượng (Star)</option>
                      <option value="bi-award-fill">Giải thưởng (Award)</option>
                      <option value="bi-shield-fill-check">An toàn (Shield Check)</option>
                      <option value="bi-clock-fill">Nhanh chóng (Clock)</option>
                    </select>
                  </div>
                  <div class="col-span-8">
                    <label :for="'reason-desc-' + index" class="block text-xs text-gray-500 font-semibold mb-1">Mô tả lý do</label>
                    <textarea :id="'reason-desc-' + index" v-model="reason.desc" rows="2" class="w-full px-3 py-1.5 rounded-lg border border-gray-200 text-xs resize-none"></textarea>
                  </div>
                </div>
              </div>
            </div>

            <h3 class="text-base font-bold text-purple-800 border-b pb-2 pt-4">📞 Thông tin liên hệ bệnh viện</h3>
            
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label for="phone-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Số hotline trực ban</label>
                <input id="phone-in" type="text" v-model="systemConfig.contactPhone" class="w-full px-3 py-2 rounded-xl border border-gray-250" />
              </div>
              <div>
                <label for="email-in" class="block text-xs text-gray-450 font-bold uppercase mb-1">Email liên hệ hành chính</label>
                <input id="email-in" type="email" v-model="systemConfig.contactEmail" class="w-full px-3 py-2 rounded-xl border border-gray-250" />
              </div>
            </div>

            <h3 class="text-base font-bold text-purple-800 border-b pb-2 pt-4">🔔 Cấu hình gửi thông báo tự động cho bệnh nhân</h3>
            
            <div class="flex flex-col sm:flex-row gap-6">
              <label class="flex items-center gap-2 font-semibold text-gray-650 cursor-pointer">
                <input type="checkbox" v-model="systemConfig.notifyEmail" class="rounded text-purple-600 focus:ring-purple-500" />
                Gửi email tự động khi đặt lịch thành công
              </label>
              <label class="flex items-center gap-2 font-semibold text-gray-650 cursor-pointer">
                <input type="checkbox" v-model="systemConfig.notifySMS" class="rounded text-purple-600 focus:ring-purple-500" />
                Gửi SMS mã khám khi số thứ tự đến lượt
              </label>
            </div>

            <div class="pt-4 flex justify-end">
              <button type="submit" class="py-3 px-6 bg-purple-700 hover:bg-purple-850 text-white font-bold rounded-2xl text-base shadow">
                Lưu cấu hình hệ thống
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- ==================== MENU 6: NEWS MANAGEMENT ==================== -->
      <div v-else-if="activeMenu === 'news'" class="space-y-6 animate-fade-in">
        <div class="flex justify-between items-center">
          <div>
            <h2 class="text-2xl font-black text-gray-800">Quản lý tin tức & Hoạt động</h2>
            <p class="text-sm text-gray-400">Danh sách các bài viết truyền thông công khai trên trang chủ bệnh viện.</p>
          </div>
          <button 
            @click="openAddNewsModal"
            class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1"
          >
            <i class="bi bi-plus-circle-fill"></i> Viết bài mới
          </button>
        </div>

        <!-- News articles table -->
        <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-sm">
              <thead>
                <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
                  <th class="py-3.5 px-6">Ảnh bài viết</th>
                  <th class="py-3.5 px-6">Tiêu đề tin tức</th>
                  <th class="py-3.5 px-6">Chuyên mục</th>
                  <th class="py-3.5 px-6">Ngày đăng</th>
                  <th class="py-3.5 px-6">Tác giả</th>
                  <th class="py-3.5 px-6 text-center">Hành động</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 text-gray-700">
                <tr v-for="item in newsList" :key="item.id" class="hover:bg-gray-50/20">
                  <td class="py-4 px-6">
                    <div class="w-16 h-12 rounded-lg overflow-hidden border bg-gray-50">
                      <img :src="item.image" class="w-full h-full object-cover" />
                    </div>
                  </td>
                  <td class="py-4 px-6 font-bold text-gray-800 max-w-xs truncate">{{ item.title }}</td>
                  <td class="py-4 px-6 text-purple-700 font-semibold">{{ item.category }}</td>
                  <td class="py-4 px-6 font-mono text-xs">{{ item.date }}</td>
                  <td class="py-4 px-6 text-gray-550 font-semibold">{{ item.author }}</td>
                  <td class="py-4 px-6 text-center">
                    <button
                      @click="togglePinNews(item.id)"
                      class="text-amber-500 hover:bg-amber-50 p-1.5 rounded-lg mr-1.5 transition-colors"
                      :title="item.pinned ? 'Bỏ ghim bài viết' : 'Ghim bài viết'"
                    >
                      <i :class="item.pinned ? 'bi bi-pin-angle-fill' : 'bi bi-pin-angle'"></i>
                    </button>

                    <button @click="openEditNewsModal(item)" class="text-indigo-600 hover:bg-indigo-50 p-1.5 rounded-lg mr-1.5 transition-colors" title="Sửa bài viết">
                      <i class="bi bi-pencil-fill"></i>
                    </button>

                    <button @click="deleteNews(item.id)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors" title="Xóa bài viết">
                      <i class="bi bi-trash"></i>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- ==================== MENU 7: DOCTOR BIO MANAGEMENT ==================== -->
      <div v-else-if="activeMenu === 'doctor-bio'" class="space-y-6 animate-fade-in">
        <div>
          <h2 class="text-2xl font-black text-gray-800">Quản lý tiểu sử (Bio) Bác sĩ</h2>
          <p class="text-sm text-gray-400">Xem và cập nhật thông tin giới thiệu, học hàm học vị, kinh nghiệm của đội ngũ bác sĩ chuyên khoa.</p>
        </div>

        <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-sm">
              <thead>
                <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
                  <th class="py-3.5 px-6">Họ và tên</th>
                  <th class="py-3.5 px-6">Chuyên khoa</th>
                  <th class="py-3.5 px-6">Tiểu sử / Bio bác sĩ</th>
                  <th class="py-3.5 px-6 text-center">Hành động</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 text-gray-700">
                <tr v-for="doc in doctorsList" :key="doc.id" class="hover:bg-gray-50/20">
                  <td class="py-4 px-6 font-bold text-gray-850">{{ doc.name }}</td>
                  <td class="py-4 px-6 text-purple-750 font-semibold">{{ doc.specialty }}</td>
                  <td class="py-4 px-6 text-gray-600 max-w-lg">
                    <p class="line-clamp-3 text-xs leading-relaxed">{{ doc.bio || 'Chưa cập nhật tiểu sử.' }}</p>
                  </td>
                  <td class="py-4 px-6 text-center">
                    <button 
                      @click="openEditBioModal(doc)" 
                      class="px-3 py-1.5 bg-purple-50 text-purple-750 font-bold rounded-xl text-xs hover:bg-purple-100 transition-colors flex items-center gap-1 mx-auto"
                    >
                      <i class="bi bi-pencil-square"></i> Cập nhật Bio
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

=======
      <GiamDocAnalytics 
        v-if="activeMenu === 'analytics'" 
        :staff="staff" 
      />
      <GiamDocStaff 
        v-else-if="activeMenu === 'staff'" 
        :staff="staff" 
        @update-staff="updateStaff" 
      />
      <GiamDocClinics 
        v-else-if="activeMenu === 'clinics'" 
        :clinics="clinics" 
        @update-clinics="updateClinics" 
      />
      <GiamDocAccounts 
        v-else-if="activeMenu === 'accounts'" 
        :accounts="accounts" 
        @update-accounts="updateAccounts" 
      />
      <GiamDocNews 
        v-else-if="activeMenu === 'news'" 
        :newsList="newsList" 
        @refresh-news="loadNews" 
      />
      <GiamDocConfig 
        v-else-if="activeMenu === 'settings'" 
        :systemConfig="systemConfig" 
        @save-config="saveSystemConfig" 
      />
      <GiamDocDoctorBio 
        v-else-if="activeMenu === 'doctor-bio'" 
        :doctorsList="doctorsList" 
        @update-bio="updateBio" 
      />
>>>>>>> 9a62bb79f2401043081396e8afd15c180c105201
    </main>
  </div>
</template>