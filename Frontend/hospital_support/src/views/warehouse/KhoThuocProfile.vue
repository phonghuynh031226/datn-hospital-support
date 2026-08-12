<script setup>
import { ref, computed, onMounted } from "vue"
import axios from "axios"

const currentUser = ref(null)
const backendProfile = ref(null)
const loadingProfile = ref(false)

const showChangePasswordModal = ref(false)
const isEditingProfile = ref(false)

// Password form state
const passwordForm = ref({
  oldPassword: "",
  newPassword: "",
  confirmPassword: ""
})
const loading = ref(false)

onMounted(async () => {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    console.log("Thủ kho logged in user info (localStorage):", currentUser.value)
    
    // Fetch detailed profile from backend using Account ID
    if (currentUser.value?.id) {
      await fetchDetailedProfile(currentUser.value.id)
    }
  }
})

async function fetchDetailedProfile(accountId) {
  try {
    loadingProfile.value = true
    const response = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/bac-si/profile/${accountId}`)
    backendProfile.value = response.data
    console.log("Thủ kho logged in user info (Backend):", backendProfile.value)
  } catch (error) {
    console.error("Lỗi lấy thông tin hồ sơ chi tiết từ Backend:", error)
  } finally {
    loadingProfile.value = false
  }
}

/* =========================
   Computed profile data
========================= */
const hoTen = computed({
  get: () => backendProfile.value?.hoTen || currentUser.value?.fullName || currentUser.value?.hoTen || 'Thủ kho',
  set: (val) => { if(backendProfile.value) backendProfile.value.hoTen = val }
})
const email = computed({
  get: () => backendProfile.value?.email || currentUser.value?.email || 'Chưa cập nhật',
  set: (val) => { if(backendProfile.value) backendProfile.value.email = val }
})
const soDienThoai = computed({
  get: () => backendProfile.value?.soDienThoai || currentUser.value?.phone || currentUser.value?.soDienThoai || 'Chưa cập nhật',
  set: (val) => { if(backendProfile.value) backendProfile.value.soDienThoai = val }
})
const maNhanVien = computed(() => backendProfile.value?.id || backendProfile.value?.maNhanVien || currentUser.value?.staffId || currentUser.value?.maNhanVien || 'N/A')
const gioiTinh = computed({
  get: () => {
    const gender = backendProfile.value?.gioiTinh || currentUser.value?.gender || currentUser.value?.gioiTinh || 'Chưa cập nhật'
    if (gender === 'Nu') return 'Nữ'
    if (gender === 'Nam') return 'Nam'
    return gender
  },
  set: (val) => { if(backendProfile.value) backendProfile.value.gioiTinh = val }
})
const ngaySinh = computed({
  get: () => backendProfile.value?.ngaySinh || currentUser.value?.ngaySinh || null,
  set: (val) => { if(backendProfile.value) backendProfile.value.ngaySinh = val }
})
const ngayLam = computed({
  get: () => backendProfile.value?.ngayLam || currentUser.value?.ngayLam || currentUser.value?.startDate || null,
  set: (val) => { if(backendProfile.value) backendProfile.value.ngayLam = val }
})
const diaChi = computed({
  get: () => backendProfile.value?.diaChi || currentUser.value?.address || currentUser.value?.diaChi || 'Chưa cập nhật',
  set: (val) => { if(backendProfile.value) backendProfile.value.diaChi = val }
})
const vaiTro = computed(() => {
  const role = backendProfile.value?.vaiTro || currentUser.value?.vaiTro || currentUser.value?.role || 'TH_KHO'
  const map = {
    BENH_NHAN: 'Bệnh nhân',
    DIEU_DUONG: 'Điều dưỡng',
    BAC_SI: 'Bác sĩ',
    DUOC_SI: 'Dược sĩ',
    TH_KHO: 'Thủ kho',
    THU_KHO: 'Thủ kho'
  }
  return map[role.toUpperCase()] || role
})

const avatarUrl = computed(() => {
  const path = backendProfile.value?.anhNhanVien || currentUser.value?.anhNhanVien || currentUser.value?.avatar
  if (!path) return null
  if (path.startsWith('http')) return path
  return `https://datn-hospital-support-production.up.railway.app${path}`
})

const defaultAvatar = computed(() => {
  return hoTen.value ? hoTen.value.charAt(0).toUpperCase() : 'K'
})

/* =========================
   Định dạng ngày
========================= */
function formatDate(date) {
  if (!date) return "Chưa cập nhật"
  return new Date(date).toLocaleDateString("vi-VN")
}

function formatDisplayDate(dStr) {
  if (!dStr) return 'Chưa cập nhật'
  const parts = dStr.split('T')[0].split('-')
  if (parts.length === 3) return `${parts[2]}/${parts[1]}/${parts[0]}`
  
  if (dStr.includes('/')) return dStr
  return dStr
}

/* =========================
   Đổi mật khẩu
========================= */
async function handleChangePassword() {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword || !passwordForm.value.confirmPassword) {
    alert("Vui lòng điền đầy đủ các thông tin mật khẩu!")
    return
  }

  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    alert("Mật khẩu mới và xác nhận mật khẩu mới không trùng khớp!")
    return
  }

  if (passwordForm.value.newPassword.length < 6) {
    alert("Mật khẩu mới phải có ít nhất 6 ký tự!")
    return
  }

  try {
    loading.value = true
    const userId = currentUser.value?.id
    if (!userId) {
      alert("Không tìm thấy ID người dùng đăng nhập!")
      return
    }

    const response = await axios.post(`https://datn-hospital-support-production.up.railway.app/api/auth/change-password/${userId}`, {
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })

    alert(response.data?.message || '✅ Đổi mật khẩu thành công!')
    showChangePasswordModal.value = false
    
    // Reset form
    passwordForm.value.oldPassword = ""
    passwordForm.value.newPassword = ""
    passwordForm.value.confirmPassword = ""
  } catch (error) {
    console.error("Lỗi đổi mật khẩu:", error)
    alert(error.response?.data?.message || '❌ Lỗi khi đổi mật khẩu!')
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  const accountId = currentUser.value?.id
  if (!accountId) return
  try {
    loadingProfile.value = true
    const response = await axios.put(`http://localhost:8080/api/auth/update-profile/${accountId}`, {
      fullName: hoTen.value,
      phone: soDienThoai.value,
      email: email.value === 'Chưa cập nhật' ? null : email.value,
      gender: gioiTinh.value === 'Nữ' ? 'Nu' : gioiTinh.value,
      address: diaChi.value === 'Chưa cập nhật' ? null : diaChi.value,
      ngaySinh: ngaySinh.value
    })
    backendProfile.value = { ...backendProfile.value, ...response.data }
    currentUser.value = { ...currentUser.value, ...response.data }
    localStorage.setItem('currentUser', JSON.stringify(currentUser.value))
    isEditingProfile.value = false
    alert('Đã lưu thông tin lên hệ thống')
  } catch (error) {
    console.error('Lỗi cập nhật hồ sơ:', error)
    alert(error.response?.data?.message || 'Không thể cập nhật hồ sơ')
  } finally {
    loadingProfile.value = false
  }
}
</script>

<template>
  <div class="p-6 md:p-8 space-y-6 animate-fade-in bg-gray-50 min-h-[calc(100vh-112px)]">
    <div class="flex items-end justify-between">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Thông tin cá nhân</h2>
        <p class="text-sm text-gray-400">Hồ sơ thủ kho và thông tin nghề nghiệp của bạn.</p>
      </div>
      <div class="flex gap-2">
        <button @click="showChangePasswordModal = true" class="py-2.5 px-5 bg-orange-500 hover:bg-orange-600 text-white text-sm font-bold rounded-xl shadow transition-all flex items-center gap-2">
          <i class="bi bi-key"></i> Đổi mật khẩu
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loadingProfile" class="py-12 text-center text-gray-400">
      <div class="animate-spin inline-block w-6 h-6 border-2 border-sky-700 border-t-transparent rounded-full mb-2"></div>
      <p class="text-xs">Đang tải thông tin cá nhân...</p>
    </div>

    <div v-else class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Avatar & Summary Card -->
      <div class="bg-white p-6 rounded-3xl border border-gray-100 shadow-sm text-center">
        <div v-if="avatarUrl" class="w-24 h-24 rounded-full mx-auto shadow-lg overflow-hidden border-2 border-white">
          <img :src="avatarUrl" alt="Avatar" class="w-full h-full object-cover" />
        </div>
        <div v-else class="w-24 h-24 rounded-full bg-gradient-to-br from-blue-400 to-blue-600 mx-auto flex items-center justify-center text-white text-3xl font-black shadow-lg">
          {{ defaultAvatar }}
        </div>
        <h3 class="text-lg font-black text-gray-800 mt-4">{{ hoTen }}</h3>
        <span class="text-xs bg-sky-100 text-sky-700 font-bold px-3 py-1 rounded-full">{{ vaiTro }}</span>
        <div class="mt-4 space-y-2 text-sm text-gray-500">
          <p v-if="maNhanVien"><i class="bi bi-person-vcard text-sky-400 mr-1.5"></i>{{ maNhanVien }}</p>
        </div>
      </div>

      <!-- Detail Fields -->
      <div class="lg:col-span-2 bg-white p-6 rounded-3xl border border-gray-100 shadow-sm">
        <h3 class="text-base font-bold text-gray-800 mb-5 flex items-center gap-2"><i class="bi bi-person-vcard text-sky-600"></i>Chi tiết hồ sơ</h3>
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Họ và tên</label>
            <input v-if="isEditingProfile" v-model="hoTen" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ hoTen || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Giới tính</label>
            <select v-if="isEditingProfile" v-model="gioiTinh" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none">
              <option value="Nam">Nam</option>
              <option value="Nữ">Nữ</option>
            </select>
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ gioiTinh || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày sinh</label>
            <input v-if="isEditingProfile" v-model="ngaySinh" type="date" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(ngaySinh) }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Số điện thoại</label>
            <input v-if="isEditingProfile" v-model="soDienThoai" type="tel" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ soDienThoai || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Email</label>
            <input v-if="isEditingProfile" v-model="email" type="email" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ email || 'Chưa cập nhật' }}</p>
          </div>
          <div>
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Ngày vào làm</label>
            <input v-if="isEditingProfile" v-model="ngayLam" type="date" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ formatDisplayDate(ngayLam) }}</p>
          </div>
          <div class="md:col-span-2">
            <label class="block text-xs font-bold text-gray-400 uppercase mb-1">Địa chỉ</label>
            <input v-if="isEditingProfile" v-model="diaChi" class="w-full px-4 py-2.5 rounded-xl border border-gray-200 text-sm focus:outline-none focus:ring-2 focus:ring-sky-200" />
            <p v-else class="text-sm font-semibold text-gray-800 py-2.5">{{ diaChi || 'Chưa cập nhật' }}</p>
          </div>
        </div>
        <div v-if="isEditingProfile" class="flex gap-3 mt-6 pt-4 border-t border-gray-100">
          <button @click="isEditingProfile = false" class="py-2.5 px-5 border border-gray-200 rounded-xl text-sm font-bold text-gray-600 hover:bg-gray-50">Hủy</button>
          <button @click="saveProfile" class="py-2.5 px-5 bg-sky-700 hover:bg-sky-800 text-white text-sm font-bold rounded-xl shadow">Lưu thay đổi</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Change Password Modal -->
  <div v-if="showChangePasswordModal" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm">
    <div class="bg-white rounded-3xl p-6 w-full max-w-md shadow-2xl animate-fade-in-up">
      <h3 class="text-xl font-bold text-gray-800 mb-4 flex items-center gap-2"><i class="bi bi-shield-lock text-orange-500"></i> Đổi mật khẩu</h3>
      
      <div class="space-y-4">
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu cũ</label>
          <input type="password" v-model="passwordForm.oldPassword" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập mật khẩu hiện tại" />
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Mật khẩu mới</label>
          <input type="password" v-model="passwordForm.newPassword" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập mật khẩu mới" />
        </div>
        <div>
          <label class="block text-sm font-semibold text-gray-600 mb-1">Xác nhận mật khẩu mới</label>
          <input type="password" v-model="passwordForm.confirmPassword" class="w-full px-4 py-2 border rounded-xl focus:ring-2 focus:ring-sky-200 focus:outline-none" placeholder="Nhập lại mật khẩu mới" />
        </div>
      </div>
      
      <div class="flex justify-end gap-3 mt-6">
        <button @click="showChangePasswordModal = false" :disabled="loading" class="px-5 py-2 rounded-xl border text-gray-600 hover:bg-gray-50 font-semibold">Hủy</button>
        <button @click="handleChangePassword" :disabled="loading" class="px-5 py-2 rounded-xl bg-orange-500 text-white hover:bg-orange-600 font-semibold flex items-center gap-2">
          <i v-if="loading" class="bi bi-arrow-repeat animate-spin"></i>
          Lưu mật khẩu
        </button>
      </div>
    </div>
  </div>
</template>
