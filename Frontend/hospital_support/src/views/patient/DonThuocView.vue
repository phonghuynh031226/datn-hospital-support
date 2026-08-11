<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'

const prescriptions = ref([])
const activePrescription = ref(null)
const isLoggedIn = ref(false)
const currentUser = ref(null)
const searchQuery = ref('')
const selectedTab = ref('ALL') // 'ALL', 'DA_NHAN', 'CHO_NHAN'

onMounted(async () => {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    isLoggedIn.value = true
    await loadPrescriptions()
  }
})

async function loadPrescriptions() {
  try {
    const res = await axios.get(`https://datn-hospital-support-production.up.railway.app/api/don-thuoc/patient/${currentUser.value.id}`)
    prescriptions.value = res.data.map(dt => ({
      id: dt.id,
      code: 'DT-' + String(dt.id).padStart(4, '0'),
      rawCode: 'DT-' + dt.id,
      date: dt.ngayTao ? new Date(dt.ngayTao).toLocaleDateString('vi-VN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '',
      doctor: dt.bacSiName || 'Bác sĩ chuyên khoa',
      patientName: dt.benhNhanName || currentUser.value.hoTen || 'Bệnh nhân',
      diagnose: 'Chi tiết xem trong hồ sơ lịch sử khám bệnh',
      status: dt.trangThai === 'DA_PHAT_THUOC' ? 'Đã nhận thuốc' : 'Chờ nhận thuốc',
      statusCode: dt.trangThai,
      totalPrice: dt.tongTien || 0,
      medicines: (dt.details || []).map(m => ({
        id: m.id,
        name: m.tenThuoc,
        qty: m.soLuongThucPhat || m.soLuong || 1,
        unit: m.donViTinh || 'Viên',
        unitPrice: m.donGia || 0,
        use: m.huongDanSuDung || 'Uống theo chỉ dẫn của bác sĩ điều trị'
      }))
    }))
    if (prescriptions.value.length > 0) {
      activePrescription.value = prescriptions.value[0]
    }
  } catch (err) {
    console.error('Không tải được đơn thuốc', err)
  }
}

const filteredPrescriptions = computed(() => {
  return prescriptions.value.filter(p => {
    const matchesSearch = p.code.toLowerCase().includes(searchQuery.value.toLowerCase()) ||
                          p.doctor.toLowerCase().includes(searchQuery.value.toLowerCase()) ||
                          p.medicines.some(m => m.name.toLowerCase().includes(searchQuery.value.toLowerCase()))
    
    if (selectedTab.value === 'DA_NHAN') return matchesSearch && p.statusCode === 'DA_PHAT_THUOC'
    if (selectedTab.value === 'CHO_NHAN') return matchesSearch && p.statusCode !== 'DA_PHAT_THUOC'
    return matchesSearch
  })
})

const stats = computed(() => {
  const total = prescriptions.value.length
  const delivered = prescriptions.value.filter(p => p.statusCode === 'DA_PHAT_THUOC').length
  const pending = total - delivered
  return { total, delivered, pending }
})

function selectPrescription(p) {
  activePrescription.value = p
}

function downloadPrescriptionPdf(p) {
  if (!p) return
  window.open(`https://datn-hospital-support-production.up.railway.app/api/don-thuoc/${p.id}/pdf`, '_blank')
}

function formatCurrency(amount) {
  if (!amount) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}
</script>

<template>
  <div class="bg-slate-50/70 min-h-[calc(100vh-140px)] pb-16">
    <!-- ==================== BANNER HEADER ==================== -->
    <div class="relative bg-gradient-to-r from-primary-900 via-primary-800 to-primary-700 text-white py-12 md:py-14 overflow-hidden shadow-md">
      <!-- Background Decorative Circles -->
      <div class="absolute -right-10 -bottom-10 w-72 h-72 bg-white/5 rounded-full blur-2xl pointer-events-none"></div>
      <div class="absolute right-1/3 -top-12 w-96 h-96 bg-primary-400/10 rounded-full blur-3xl pointer-events-none"></div>

      <div class="max-w-7xl mx-auto px-4 sm:px-6 relative z-10">
        <div class="flex flex-col md:flex-row md:items-center md:justify-between gap-6">
          <div>
            <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 text-primary-100 text-xs font-semibold backdrop-blur-md mb-3 border border-white/15">
              <i class="bi bi-journal-medical text-primary-300"></i>
              Sổ Y Bạ Điện Tử
            </div>
            <h1 class="text-3xl md:text-4xl font-extrabold tracking-tight text-white mb-2">
              Danh Sách Đơn Thuốc
            </h1>
            <p class="text-base md:text-lg text-primary-100/90 max-w-2xl leading-relaxed">
              Quản lý và tra cứu chi tiết thông tin đơn thuốc kê bởi bác sĩ, thời gian uống thuốc và trạng thái nhận tại nhà thuốc.
            </p>
          </div>

          <!-- Counter Quick Cards -->
          <div class="flex items-center gap-3 self-start md:self-auto">
            <div class="bg-white/10 backdrop-blur-md border border-white/15 px-4 py-3 rounded-2xl text-center min-w-[90px]">
              <span class="block text-2xl font-extrabold text-white leading-none">{{ stats.total }}</span>
              <span class="text-[11px] text-primary-200 font-medium uppercase tracking-wider mt-1 block">Tổng đơn</span>
            </div>
            <div class="bg-emerald-500/20 backdrop-blur-md border border-emerald-300/30 px-4 py-3 rounded-2xl text-center min-w-[90px]">
              <span class="block text-2xl font-extrabold text-emerald-300 leading-none">{{ stats.delivered }}</span>
              <span class="text-[11px] text-emerald-200 font-medium uppercase tracking-wider mt-1 block">Đã nhận</span>
            </div>
            <div class="bg-amber-500/20 backdrop-blur-md border border-amber-300/30 px-4 py-3 rounded-2xl text-center min-w-[90px]">
              <span class="block text-2xl font-extrabold text-amber-300 leading-none">{{ stats.pending }}</span>
              <span class="text-[11px] text-amber-200 font-medium uppercase tracking-wider mt-1 block">Chờ nhận</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- MAIN CONTAINER -->
    <div class="max-w-7xl mx-auto px-4 sm:px-6 mt-8">
      
      <!-- Not Logged In Alert -->
      <div v-if="!isLoggedIn" class="bg-white rounded-3xl p-8 text-center shadow-sm border border-gray-100 max-w-lg mx-auto my-12">
        <div class="w-16 h-16 bg-amber-50 text-amber-600 rounded-2xl flex items-center justify-center text-3xl mx-auto mb-4">
          <i class="bi bi-shield-lock"></i>
        </div>
        <h3 class="text-xl font-bold text-gray-800 mb-2">Vui lòng đăng nhập</h3>
        <p class="text-gray-500 text-sm mb-6">Bạn cần đăng nhập tài khoản bệnh nhân để xem danh sách đơn thuốc cá nhân.</p>
        <RouterLink to="/login" class="px-6 py-3 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl text-sm transition-all shadow-md inline-flex items-center gap-2">
          <i class="bi bi-box-arrow-in-right"></i> Đăng nhập ngay
        </RouterLink>
      </div>

      <div v-else class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        
        <!-- LEFT COLUMN: PRESCRIPTIONS LIST -->
        <div class="lg:col-span-5 space-y-4">
          <div class="bg-white p-5 rounded-3xl border border-slate-200/80 shadow-sm space-y-4">
            
            <!-- List Header & Filters -->
            <div class="flex items-center justify-between border-b border-slate-100 pb-3">
              <h2 class="text-lg font-bold text-slate-800 flex items-center gap-2">
                <div class="w-8 h-8 rounded-lg bg-primary-50 text-primary-700 flex items-center justify-center text-base">
                  <i class="bi bi-receipt-cutoff"></i>
                </div>
                Đơn thuốc của bạn
              </h2>
              <span class="text-xs font-semibold px-2.5 py-1 bg-slate-100 text-slate-600 rounded-full">
                {{ filteredPrescriptions.length }} đơn
              </span>
            </div>

            <!-- Search box -->
            <div class="relative">
              <i class="bi bi-search absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400 text-sm"></i>
              <input
                v-model="searchQuery"
                type="text"
                placeholder="Tìm mã đơn, bác sĩ, tên thuốc..."
                class="w-full pl-9 pr-4 py-2.5 text-xs md:text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all placeholder:text-slate-400"
              />
            </div>

            <!-- Filter Tabs -->
            <div class="flex gap-1.5 p-1 bg-slate-100/80 rounded-xl text-xs font-semibold text-slate-600">
              <button 
                @click="selectedTab = 'ALL'"
                class="flex-1 py-1.5 rounded-lg transition-all"
                :class="selectedTab === 'ALL' ? 'bg-white text-primary-700 shadow-xs' : 'hover:text-slate-900'"
              >
                Tất cả
              </button>
              <button 
                @click="selectedTab = 'CHO_NHAN'"
                class="flex-1 py-1.5 rounded-lg transition-all"
                :class="selectedTab === 'CHO_NHAN' ? 'bg-white text-amber-700 shadow-xs' : 'hover:text-slate-900'"
              >
                Chờ nhận
              </button>
              <button 
                @click="selectedTab = 'DA_NHAN'"
                class="flex-1 py-1.5 rounded-lg transition-all"
                :class="selectedTab === 'DA_NHAN' ? 'bg-white text-emerald-700 shadow-xs' : 'hover:text-slate-900'"
              >
                Đã nhận
              </button>
            </div>

            <!-- Cards List -->
            <div class="space-y-3 max-h-[560px] overflow-y-auto pr-1 custom-scrollbar">
              
              <!-- Empty Filter State -->
              <div v-if="filteredPrescriptions.length === 0" class="py-12 text-center text-slate-400">
                <i class="bi bi-inbox text-4xl block mb-2 opacity-50"></i>
                <p class="text-sm font-medium text-slate-600">Không tìm thấy đơn thuốc phù hợp</p>
                <p class="text-xs text-slate-400 mt-1">Thử thay đổi từ khóa hoặc bộ lọc của bạn</p>
              </div>

              <!-- Prescription Card Item -->
              <div 
                v-for="p in filteredPrescriptions" 
                :key="p.id"
                @click="selectPrescription(p)"
                class="p-4 rounded-2xl border transition-all duration-200 cursor-pointer relative group overflow-hidden"
                :class="activePrescription?.id === p.id 
                  ? 'bg-primary-50/40 border-primary-500/80 shadow-md ring-1 ring-primary-500/20 border-l-4 border-l-primary-600' 
                  : 'border-slate-200/80 bg-white hover:border-slate-300 hover:shadow-sm'"
              >
                <!-- Top Row: Code & Status Badge -->
                <div class="flex justify-between items-center mb-2">
                  <div class="flex items-center gap-2">
                    <span class="font-bold text-sm text-slate-900 font-mono tracking-tight">{{ p.code }}</span>
                    <span v-if="p.totalPrice > 0" class="text-[11px] font-semibold text-primary-700 bg-primary-50 px-2 py-0.5 rounded-md">
                      {{ formatCurrency(p.totalPrice) }}
                    </span>
                  </div>

                  <span 
                    class="text-[11px] px-2.5 py-0.5 rounded-full font-bold inline-flex items-center gap-1"
                    :class="p.statusCode === 'DA_PHAT_THUOC' 
                      ? 'bg-emerald-100/80 text-emerald-800 border border-emerald-200' 
                      : 'bg-amber-100/80 text-amber-800 border border-amber-200'"
                  >
                    <span class="w-1.5 h-1.5 rounded-full" :class="p.statusCode === 'DA_PHAT_THUOC' ? 'bg-emerald-500' : 'bg-amber-500 animate-ping'"></span>
                    {{ p.status }}
                  </span>
                </div>

                <!-- Doctor & Date -->
                <div class="text-xs text-slate-500 space-y-1 mb-2">
                  <div class="flex items-center gap-1.5 text-slate-700 font-medium">
                    <i class="bi bi-person-badge text-primary-600"></i>
                    <span>BS. {{ p.doctor }}</span>
                  </div>
                  <div class="flex items-center gap-1.5 text-slate-400">
                    <i class="bi bi-calendar3"></i>
                    <span>{{ p.date }}</span>
                  </div>
                </div>

                <!-- Footer preview -->
                <div class="pt-2 border-t border-slate-100 flex items-center justify-between text-xs text-slate-400">
                  <span class="truncate max-w-[200px]">
                    <i class="bi bi-capsule mr-1 text-slate-400"></i>{{ p.medicines.length }} loại thuốc
                  </span>
                  <span class="text-primary-600 font-semibold group-hover:translate-x-0.5 transition-transform inline-flex items-center gap-0.5">
                    Chi tiết <i class="bi bi-chevron-right text-[10px]"></i>
                  </span>
                </div>
              </div>

            </div>

          </div>
        </div>

        <!-- RIGHT COLUMN: PRESCRIPTION DETAIL PANEL -->
        <div class="lg:col-span-7">
          <div class="bg-white p-6 md:p-8 rounded-3xl border border-slate-200/80 shadow-sm min-h-[540px] flex flex-col justify-between">
            
            <div v-if="activePrescription" class="space-y-6">
              
              <!-- DETAIL HEADER -->
              <div class="flex flex-col sm:flex-row justify-between items-start sm:items-center pb-5 border-b border-slate-100 gap-4">
                <div>
                  <div class="flex items-center gap-3 mb-1">
                    <h3 class="text-2xl font-black text-slate-900 font-mono tracking-tight">
                      {{ activePrescription.code }}
                    </h3>
                    <span 
                      class="text-xs px-3 py-1 rounded-full font-bold border inline-flex items-center gap-1.5 shadow-2xs"
                      :class="activePrescription.statusCode === 'DA_PHAT_THUOC' 
                        ? 'bg-emerald-500 text-white border-emerald-600' 
                        : 'bg-amber-500 text-white border-amber-600'"
                    >
                      <i class="bi" :class="activePrescription.statusCode === 'DA_PHAT_THUOC' ? 'bi-check-circle-fill' : 'bi-clock-history'"></i>
                      {{ activePrescription.status }}
                    </span>
                  </div>
                  <p class="text-xs md:text-sm text-slate-500 flex items-center gap-2">
                    <span><i class="bi bi-calendar-event text-primary-600 mr-1"></i>{{ activePrescription.date }}</span>
                    <span class="text-slate-300">•</span>
                    <span><i class="bi bi-person-fill text-primary-600 mr-1"></i>BS: {{ activePrescription.doctor }}</span>
                  </p>
                </div>
                
                <!-- PDF Download Button -->
                <button 
                  @click="downloadPrescriptionPdf(activePrescription)"
                  class="px-4 py-2.5 bg-primary-700 hover:bg-primary-800 active:bg-primary-900 text-white rounded-xl text-xs md:text-sm font-bold shadow-md hover:shadow-lg transition-all duration-200 flex items-center gap-2 flex-shrink-0"
                >
                  <i class="bi bi-file-earmark-pdf-fill text-base"></i> Tải Đơn Thuốc (PDF)
                </button>
              </div>

              <!-- DIAGNOSE CARD -->
              <div class="bg-gradient-to-r from-blue-50/80 via-primary-50/40 to-slate-50 p-4 md:p-5 rounded-2xl border border-blue-100/80 flex items-start gap-4">
                <div class="w-10 h-10 rounded-xl bg-blue-600 text-white flex items-center justify-center text-xl flex-shrink-0 shadow-sm">
                  <i class="bi bi-heart-pulse-fill"></i>
                </div>
                <div>
                  <h4 class="text-xs text-blue-900 font-bold uppercase tracking-wider mb-0.5">Chẩn đoán từ bác sĩ</h4>
                  <p class="text-slate-800 font-semibold text-base leading-snug">{{ activePrescription.diagnose }}</p>
                </div>
              </div>

              <!-- MEDICINES TABLE -->
              <div>
                <div class="flex items-center justify-between mb-3">
                  <h4 class="text-base font-bold text-slate-800 flex items-center gap-2">
                    <i class="bi bi-capsule text-primary-600 text-lg"></i>
                    Danh mục thuốc kê đơn
                  </h4>
                  <span class="text-xs text-slate-400 font-medium">
                    Tổng: <strong class="text-slate-700 font-bold">{{ activePrescription.medicines.length }}</strong> loại
                  </span>
                </div>
                
                <div class="border border-slate-200/80 rounded-2xl overflow-hidden shadow-2xs">
                  <div class="overflow-x-auto">
                    <table class="w-full text-left border-collapse min-w-[500px]">
                      <thead>
                        <tr class="bg-slate-50 border-b border-slate-200/80 text-xs font-bold text-slate-500 uppercase tracking-wider">
                          <th class="py-3 px-4 w-12 text-center">STT</th>
                          <th class="py-3 px-4">Tên thuốc</th>
                          <th class="py-3 px-4 text-center">Số lượng</th>
                          <th class="py-3 px-4">Đơn vị</th>
                          <th class="py-3 px-4">Hướng dẫn sử dụng</th>
                        </tr>
                      </thead>
                      <tbody class="divide-y divide-slate-100 text-sm text-slate-700">
                        <tr 
                          v-for="(m, idx) in activePrescription.medicines" 
                          :key="m.id || idx" 
                          class="hover:bg-slate-50/70 transition-colors"
                        >
                          <td class="py-3.5 px-4 text-center font-bold text-slate-400 text-xs">{{ idx + 1 }}</td>
                          <td class="py-3.5 px-4 font-bold text-slate-900">
                            {{ m.name }}
                          </td>
                          <td class="py-3.5 px-4 text-center">
                            <span class="inline-block px-2.5 py-1 bg-primary-50 text-primary-700 font-bold text-xs rounded-lg border border-primary-200/50">
                              {{ m.qty }}
                            </span>
                          </td>
                          <td class="py-3.5 px-4 text-xs font-medium text-slate-500">{{ m.unit }}</td>
                          <td class="py-3.5 px-4 text-xs font-medium text-slate-600 leading-relaxed">
                            <div class="flex items-start gap-1.5">
                              <i class="bi bi-info-circle text-primary-500 text-xs mt-0.5 flex-shrink-0"></i>
                              <span>{{ m.use }}</span>
                            </div>
                          </td>
                        </tr>
                      </tbody>
                    </table>
                  </div>

                  <!-- Table Summary Bar -->
                  <div v-if="activePrescription.totalPrice > 0" class="bg-slate-50/90 px-4 py-3 border-t border-slate-200/80 flex justify-between items-center text-xs font-semibold text-slate-600">
                    <span>Tổng tiền thuốc tạm tính:</span>
                    <span class="text-sm font-extrabold text-primary-700 font-mono">
                      {{ formatCurrency(activePrescription.totalPrice) }}
                    </span>
                  </div>
                </div>
              </div>

              <!-- PATIENT INSTRUCTIONS ALERT BOX -->
              <div class="bg-amber-50/80 border border-amber-200/80 p-4.5 rounded-2xl flex items-start gap-3 text-xs md:text-sm text-amber-900 shadow-2xs">
                <div class="w-8 h-8 rounded-xl bg-amber-500 text-white flex items-center justify-center text-lg flex-shrink-0 shadow-xs">
                  <i class="bi bi-lightbulb-fill"></i>
                </div>
                <div class="space-y-1">
                  <p class="font-bold text-amber-950 text-sm">Hướng dẫn nhận thuốc tại Bệnh viện:</p>
                  <ul class="list-disc list-inside text-amber-900/90 leading-relaxed space-y-0.5 text-xs md:text-sm">
                    <li>Vui lòng mang theo <strong>Mã đơn {{ activePrescription.code }}</strong> và <strong>Căn cước công dân</strong> đến Nhà thuốc Bệnh viện.</li>
                    <li>Đến trực tiếp <strong>Quầy cấp phát thuốc</strong> để đối chiếu thông tin và nhận thuốc.</li>
                    <li>Vui lòng kiểm tra tên thuốc, số lượng và hạn sử dụng trước khi rời khỏi nhà thuốc.</li>
                  </ul>
                </div>
              </div>

            </div>

            <!-- EMPTY SELECT STATE -->
            <div v-else class="flex-1 flex flex-col items-center justify-center text-center text-slate-400 p-8 my-auto">
              <div class="w-20 h-20 bg-slate-100 rounded-3xl flex items-center justify-center text-slate-300 text-4xl mb-4">
                <i class="bi bi-prescription2"></i>
              </div>
              <h3 class="text-lg font-bold text-slate-700 mb-1">Chưa chọn đơn thuốc nào</h3>
              <p class="text-xs md:text-sm text-slate-400 max-w-xs leading-relaxed">
                Vui lòng chọn một đơn thuốc từ danh sách bên trái để xem đầy đủ danh mục và hướng dẫn dùng thuốc.
              </p>
            </div>

          </div>
        </div>

      </div>
    </div>
  </div>
</template>

<style scoped>
.custom-scrollbar::-webkit-scrollbar {
  width: 5px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: #f1f5f9;
  border-radius: 8px;
}
.custom-scrollbar::-webkit-scrollbar-hover {
  background: #cbd5e1;
}
</style>
