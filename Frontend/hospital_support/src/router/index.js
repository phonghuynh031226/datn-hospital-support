import { createRouter, createWebHistory } from 'vue-router'

/* ====== Public Views ====== */
import HomeView from '../views/public/TrangChuView.vue'



const routes = [
  /* ---------- Public ---------- */
  {
    path: '/',
    name: 'home',
    component: HomeView,
  },
  {
    path: '/gioi-thieu',
    name: 'about',
    component: () => import('../views/public/GioiThieuView.vue'),
  },
  {
    path: '/tin-tuc',
    name: 'news',
    component: () => import('../views/public/DanhSachTinTucView.vue'),
  },
  {
    path: '/tin-tuc/:id',
    name: 'news-detail',
    component: () => import('../views/public/ChiTietTinTucView.vue'),
  },
  {
    path: '/lien-he',
    name: 'contact',
    component: () => import('../views/public/LienHeView.vue'),
  },
  {
    path: '/huong-dan',
    name: 'guide',
    component: () => import('../views/public/HuongDanView.vue'),
  },
  {
    path: '/bac-si',
    name: 'doctors',
    redirect: () => ({ path: '/gioi-thieu', query: { tab: 'doctors' } }),
  },

  /* ---------- Auth ---------- */
  {
    path: '/dang-nhap',
    name: 'login',
    component: () => import('../views/auth/DangNhapView.vue'),
  },
  {
    path: '/dang-ky',
    name: 'register',
    component: () => import('../views/auth/DangKyView.vue'),
  },
  {
    path: '/quen-mat-khau',
    name: 'forgot-password',
    component: () => import('../views/auth/QuenMatKhauView.vue'),
  },
  {
    path: '/dat-lai-mat-khau',
    name: 'reset-password',
    component: () => import('../views/auth/DatLaiMatKhauView.vue'),
  },

  /* ---------- Patient ---------- */
  {
    path: '/dat-lich',
    name: 'booking',
    component: () => import('../views/patient/DatLichView.vue'),
  },
  {
    path: '/ho-so',
    name: 'patient-profile',
    component: () => import('../views/patient/HoSoBenhNhanView.vue'),
  },
  {
    path: '/lich-su-kham',
    name: 'medical-history',
    redirect: () => ({ path: '/ho-so', query: { tab: 'history' } }),
  },
  {
    path: '/don-thuoc',
    name: 'prescriptions',
    redirect: () => ({ path: '/ho-so', query: { tab: 'history' } }),
  },
  {
    path: '/so-do',
    name: 'hospital-map',
    component: () => import('../views/patient/BanDoView.vue'),
  },
  {
    path: '/payment/result',
    name: 'payment-result',
    component: () => import('../views/patient/PaymentResultView.vue'),
  },

  /* ---------- Nurse ---------- */
  {
    path: '/dieu-duong',
    name: 'nurse-dashboard',
    component: () => import('../views/nurse/DieuDuongDashboard.vue'),
    redirect: '/dieu-duong/tiep-don',
    children: [
      { path: 'tiep-don', name: 'nurse-checkin', component: () => import('../views/nurse/DieuDuongCheckin.vue') },
      { path: 'hang-doi', name: 'nurse-queue', component: () => import('../views/nurse/DieuDuongQueue.vue') },
      { path: 'ho-so', name: 'nurse-profile', component: () => import('../views/nurse/DieuDuongProfile.vue') },
    ],
  },

  /* ---------- Doctor ---------- */
  {
    path: '/bac-si-dashboard',
    name: 'doctor-dashboard',
    component: () => import('../views/doctor/BacSiDashboard.vue'),
  },
  {
    path: '/ho-so-nhan-vien',
    name: 'staff-profile',
    component: () => import('../views/doctor/HoSoNhanVienView.vue'),
  },

  /* ---------- Pharmacist ---------- */
  {
    path: '/duoc-si',
    name: 'pharmacist-dashboard',
    component: () => import('../views/pharmacist/DuocSiDashboard.vue'),
  },
  {
    path: '/duoc-si/vnpay-callback',
    name: 'DuocSiVNPayCallback',
    component: () => import('../views/pharmacist/DuocSiDashboard.vue')
  },

  /* ---------- Warehouse ---------- */
  {
    path: '/kho-thuoc',
    name: 'warehouse-dashboard',
    component: () => import('../views/warehouse/KhoThuocDashboard.vue'),
  },



  /* ---------- Director ---------- */
  {
    path: '/giam-doc',
    name: 'director-dashboard',
    component: () => import('../views/director/GiamDocDashboard.vue'),
  },
]



const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0, behavior: 'smooth' }
  },
})


router.beforeEach((to, from) => {

  const userJson = localStorage.getItem('currentUser')
  let currentUser = null

  try {
    currentUser = userJson ? JSON.parse(userJson) : null
  } catch (error) {
    console.error('Dữ liệu đăng nhập không hợp lệ:', error)
    localStorage.removeItem('currentUser')
  }

  const userRole = currentUser ? currentUser.role : null

  // 1. Danh sách đường dẫn cho từng vai trò
  const patientPaths = ['/dat-lich', '/ho-so', '/lich-su-kham', '/don-thuoc', '/so-do', '/payment/result']
  const isNursePath = to.path === '/dieu-duong' || to.path.startsWith('/dieu-duong/')
  const doctorPaths = ['/bac-si-dashboard', '/ho-so-nhan-vien']
  const pharmacistPaths = ['/duoc-si', '/duoc-si/vnpay-callback']

  const warehousePaths = ['/kho-thuoc']
  const directorPaths = ['/giam-doc']
  const authPaths = ['/dang-nhap', '/dang-ky', '/quen-mat-khau', '/dat-lai-mat-khau']

  // Nếu người dùng đã đăng nhập mà cố truy cập các trang đăng nhập/đăng ký/quên mật khẩu
  if (currentUser && authPaths.includes(to.path)) {
    if (userRole === 'patient') return '/dat-lich'
    if (userRole === 'nurse') return '/dieu-duong/tiep-don'
    if (userRole === 'doctor') return '/bac-si-dashboard'
    if (userRole === 'pharmacist') return '/duoc-si'
    if (userRole === 'warehouse') return '/kho-thuoc'
    if (userRole === 'director') return '/giam-doc'
  }

  // Kiểm tra quyền hạn truy cập của người dùng
  if (patientPaths.includes(to.path)) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'patient') return '/'
  }

  if (isNursePath) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'nurse') return '/'
  }

  if (doctorPaths.includes(to.path)) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'doctor') return '/'
  }

  if (pharmacistPaths.includes(to.path)) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'pharmacist') return '/'
  }

  if (warehousePaths.includes(to.path)) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'warehouse') return '/'
  }

  if (directorPaths.includes(to.path)) {
    if (!currentUser) return '/dang-nhap'
    if (userRole !== 'director') return '/'
  }

  return true
})

export default router
