<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from '../../services/api'

// Thông tin liên hệ từ database
const diaChi = ref('')
const soDienThoai = ref('')
const contactEmail = ref('')
const gioLamViec = ref('')
const linkBanDo = ref('')

const embedMapSrc = computed(() => {
  if (linkBanDo.value) {
    const text = String(linkBanDo.value).trim()
    const iframeMatch = text.match(/<iframe[^>]*\ssrc=["']([^"']+)["'][^>]*>/i)
    const mapUrl = iframeMatch?.[1] || text
    if (/^https:\/\//i.test(mapUrl) && (mapUrl.includes('google.com/maps/embed') || mapUrl.includes('output=embed'))) {
      return mapUrl
    }
  }

  // Fallback: Embed Google Maps trực tiếp bằng địa chỉ bệnh viện
  const query = diaChi.value || '20, đường Tân Chánh Hiệp 35, Trung Mỹ Tây, Hồ Chí Minh'
  return `https://maps.google.com/maps?q=${encodeURIComponent(query)}&t=&z=15&ie=UTF8&iwloc=&output=embed`
})

const form = ref({
  fullName: '',
  phone: '',
  email: '',
  title: '',
  message: ''
})

const isSubmitted = ref(false)

// Notification State (Floating Toast)
const alertState = ref({
  show: false,
  type: 'error',
  message: ''
})

let alertTimer = null
function showAlert(message, type = 'error') {
  alertState.value = { show: true, type, message }
  if (alertTimer) clearTimeout(alertTimer)
  alertTimer = setTimeout(() => {
    hideAlert()
  }, 4000)
}

function hideAlert() {
  alertState.value.show = false
}

async function loadThongTinLienHe() {
  try {
    const response = await axios.get('/thong-tin-lien-he')
    if (response.data) {
      if (response.data.diaChi) diaChi.value = response.data.diaChi
      if (response.data.soDienThoai) soDienThoai.value = response.data.soDienThoai
      if (response.data.email) contactEmail.value = response.data.email
      if (response.data.gioLamViec) gioLamViec.value = response.data.gioLamViec
      if (response.data.linkBanDo) linkBanDo.value = response.data.linkBanDo
    }
  } catch (error) {
    console.error('Lỗi tải thông tin liên hệ:', error)
  }
}

async function submitContact() {
  hideAlert()
  if (!form.value.fullName || !form.value.phone || !form.value.message) {
    showAlert('Vui lòng nhập các thông tin bắt buộc (*)!', 'error')
    return
  }
  
  try {
    await axios.post('/lien-he', {
      hoTen: form.value.fullName,
      email: form.value.email || null,
      soDienThoai: form.value.phone,
      chuDe: form.value.title || 'Không có chủ đề',
      noiDung: form.value.message
    })
    
    isSubmitted.value = true
    showAlert('Gửi lời nhắn thành công! Đội ngũ tư vấn sẽ liên hệ lại với bạn sớm nhất qua Số điện thoại.', 'success')
    form.value = {
      fullName: '',
      phone: '',
      email: '',
      title: '',
      message: ''
    }
  } catch (err) {
    showAlert(err.response?.data?.message || 'Có lỗi xảy ra khi gửi liên hệ, vui lòng thử lại!', 'error')
  }
}

onMounted(() => {
  loadThongTinLienHe()
})
</script>

<template>
  <div class="bg-gray-50 min-h-[calc(100vh-140px)] pb-16">
    
    <!-- FLOATING TOAST NOTIFICATION OVERLAY (TOP RIGHT) -->
    <div 
      v-if="alertState.show" 
      class="fixed top-6 right-6 z-50 max-w-md w-auto px-5 py-3.5 rounded-2xl border shadow-2xl flex items-center justify-between gap-3 text-sm font-bold bg-white/95 backdrop-blur-md animate-fade-in transition-all duration-300"
      :class="[
        alertState.type === 'error' ? 'border-red-200 text-red-900 shadow-red-500/10' :
        alertState.type === 'success' ? 'border-emerald-200 text-emerald-900 shadow-emerald-500/10' :
        alertState.type === 'warning' ? 'border-amber-200 text-amber-900 shadow-amber-500/10' :
        'border-blue-200 text-blue-900 shadow-blue-500/10'
      ]"
    >
      <div class="flex items-center gap-3">
        <div 
          class="w-8 h-8 rounded-xl flex items-center justify-center text-base flex-shrink-0"
          :class="[
            alertState.type === 'error' ? 'bg-red-100 text-red-600' :
            alertState.type === 'success' ? 'bg-emerald-100 text-emerald-600' :
            alertState.type === 'warning' ? 'bg-amber-100 text-amber-600' :
            'bg-blue-100 text-blue-600'
          ]"
        >
          <i 
            class="bi" 
            :class="[
              alertState.type === 'error' ? 'bi-x-circle-fill' :
              alertState.type === 'success' ? 'bi-check-circle-fill' :
              alertState.type === 'warning' ? 'bi-exclamation-triangle-fill' :
              'bi-info-circle-fill'
            ]"
          ></i>
        </div>
        <p class="text-xs md:text-sm font-bold leading-tight">{{ alertState.message }}</p>
      </div>
      <button type="button" @click="hideAlert" class="text-slate-400 hover:text-slate-600 p-1 flex-shrink-0 ml-2">
        <i class="bi bi-x-lg text-xs"></i>
      </button>
    </div>
    <!-- ==================== BANNER ==================== -->
    <div class="bg-gradient-to-r from-primary-700 via-primary-600 to-primary-800 text-white py-8 sm:py-12 md:py-16">
      <div class="max-w-7xl mx-auto px-4 text-center">
        <h1 class="text-2xl sm:text-3xl md:text-4xl lg:text-5xl font-bold mb-3 sm:mb-4 leading-tight">Liên Hệ & Góp Ý</h1>
        <p class="text-sm sm:text-base md:text-lg text-blue-100 max-w-2xl mx-auto leading-relaxed">
          Đội ngũ chăm sóc khách hàng của bệnh viện luôn sẵn sàng lắng nghe và giải đáp mọi thắc mắc của quý bệnh nhân.
        </p>
      </div>
    </div>

    <div class="max-w-7xl mx-auto px-3 sm:px-4 mt-6 sm:mt-10">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 sm:gap-8 items-start">
        
        <!-- ==================== CONTACT INFO ==================== -->
        <div class="space-y-4 sm:space-y-6 animate-slide-in-left">
          <div class="bg-white p-4 sm:p-6 md:p-8 rounded-2xl sm:rounded-3xl border border-gray-100 shadow-sm space-y-4 sm:space-y-6">
            <h2 class="text-xl sm:text-2xl md:text-3xl font-bold text-gray-800 border-b border-gray-100 pb-3">Thông Tin Liên Hệ</h2>
            
            <!-- Address -->
            <div v-if="diaChi" class="flex gap-3 sm:gap-4 items-start">
              <div class="w-10 h-10 sm:w-12 sm:h-12 rounded-xl bg-primary-100 text-primary-700 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-geo-alt text-xl sm:text-2xl"></i>
              </div>
              <div class="min-w-0 flex-1">
                <h3 class="text-sm sm:text-base md:text-lg font-bold text-gray-800">Địa chỉ bệnh viện:</h3>
                <p class="text-xs sm:text-sm md:text-base text-gray-600 mt-0.5 sm:mt-1 leading-relaxed">{{ diaChi }}</p>
              </div>
            </div>

            <!-- Hotline -->
            <div v-if="soDienThoai" class="flex gap-3 sm:gap-4 items-start">
              <div class="w-10 h-10 sm:w-12 sm:h-12 rounded-xl bg-red-100 text-red-700 flex items-center justify-center flex-shrink-0 animate-pulse">
                <i class="bi bi-telephone-fill text-xl sm:text-2xl"></i>
              </div>
              <div class="min-w-0 flex-1">
                <h3 class="text-sm sm:text-base md:text-lg font-bold text-gray-800">Hotline:</h3>
                <a :href="`tel:${soDienThoai.replace(/\s+/g, '')}`" class="text-xl sm:text-2xl md:text-3xl font-extrabold text-red-600 hover:underline inline-block mt-0.5 sm:mt-1 break-words">
                  {{ soDienThoai }}
                </a>
              </div>
            </div>

            <!-- Email -->
            <div v-if="contactEmail" class="flex gap-3 sm:gap-4 items-start">
              <div class="w-10 h-10 sm:w-12 sm:h-12 rounded-xl bg-emerald-100 text-emerald-700 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-envelope text-xl sm:text-2xl"></i>
              </div>
              <div class="min-w-0 flex-1">
                <h3 class="text-sm sm:text-base md:text-lg font-bold text-gray-800">Hòm thư điện tử:</h3>
                <a :href="`mailto:${contactEmail}`" class="text-sm sm:text-base md:text-lg text-primary-700 font-semibold hover:underline inline-block mt-0.5 sm:mt-1 break-all">
                  {{ contactEmail }}
                </a>
              </div>
            </div>

            <!-- Hours -->
            <div v-if="gioLamViec" class="flex gap-3 sm:gap-4 items-start">
              <div class="w-10 h-10 sm:w-12 sm:h-12 rounded-xl bg-amber-100 text-amber-700 flex items-center justify-center flex-shrink-0">
                <i class="bi bi-clock text-xl sm:text-2xl"></i>
              </div>
              <div class="min-w-0 flex-1">
                <h3 class="text-sm sm:text-base md:text-lg font-bold text-gray-800">Thời gian làm việc:</h3>
                <p class="text-xs sm:text-sm md:text-base text-gray-600 mt-0.5 sm:mt-1">{{ gioLamViec }}</p>
              </div>
            </div>
          </div>

          <!-- Map: Hiển thị trực tiếp Google Map iframe tương tác -->
          <div class="bg-white p-2.5 sm:p-4 rounded-2xl sm:rounded-3xl border border-gray-100 shadow-sm overflow-hidden h-[260px] sm:h-[340px] relative">
            <iframe
              :src="embedMapSrc"
              class="w-full h-full rounded-xl sm:rounded-2xl border-0"
              loading="lazy"
              referrerpolicy="no-referrer-when-downgrade"
              allowfullscreen
              title="Bản đồ vị trí bệnh viện"
            ></iframe>
          </div>
        </div>

        <!-- ==================== CONTACT FORM ==================== -->
        <div class="bg-white p-4 sm:p-6 md:p-8 rounded-2xl sm:rounded-3xl border border-gray-100 shadow-sm animate-fade-in">
          <h2 class="text-xl sm:text-2xl md:text-3xl font-bold text-gray-800 border-b border-gray-100 pb-3 mb-4 sm:mb-6">Gửi Lời Nhắn Hỗ Trợ</h2>
          
          <form @submit.prevent="submitContact" class="space-y-4 sm:space-y-5">
            <div>
              <label for="contact-name" class="block text-sm sm:text-base md:text-lg font-semibold text-gray-700 mb-1.5 sm:mb-2">
                Họ và tên của bạn <span class="text-red-500">*</span>
              </label>
              <input
                id="contact-name"
                v-model="form.fullName"
                type="text"
                required
                placeholder="Nhập đầy đủ họ và tên bạn..."
                class="w-full px-4 sm:px-5 py-2.5 sm:py-3.5 text-sm sm:text-base md:text-lg rounded-xl sm:rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 sm:gap-4">
              <div>
                <label for="contact-phone" class="block text-sm sm:text-base md:text-lg font-semibold text-gray-700 mb-1.5 sm:mb-2">
                  Số điện thoại <span class="text-red-500">*</span>
                </label>
                <input
                  id="contact-phone"
                  v-model="form.phone"
                  type="tel"
                  required
                  placeholder="Nhập số điện thoại liên hệ"
                  class="w-full px-4 sm:px-5 py-2.5 sm:py-3.5 text-sm sm:text-base md:text-lg rounded-xl sm:rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                />
              </div>

              <div>
                <label for="contact-email" class="block text-sm sm:text-base md:text-lg font-semibold text-gray-700 mb-1.5 sm:mb-2">
                  Địa chỉ Email (Nếu có)
                </label>
                <input
                  id="contact-email"
                  v-model="form.email"
                  type="email"
                  placeholder="VD: email@gmail.com"
                  class="w-full px-4 sm:px-5 py-2.5 sm:py-3.5 text-sm sm:text-base md:text-lg rounded-xl sm:rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
                />
              </div>
            </div>

            <div>
              <label for="contact-title" class="block text-sm sm:text-base md:text-lg font-semibold text-gray-700 mb-1.5 sm:mb-2">
                Chủ đề cần hỏi (Ví dụ: Đặt lịch, BHYT...)
              </label>
              <input
                id="contact-title"
                v-model="form.title"
                type="text"
                placeholder="Nhập chủ đề bạn quan tâm"
                class="w-full px-4 sm:px-5 py-2.5 sm:py-3.5 text-sm sm:text-base md:text-lg rounded-xl sm:rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 bg-gray-50/50"
              />
            </div>

            <div>
              <label for="contact-msg" class="block text-sm sm:text-base md:text-lg font-semibold text-gray-700 mb-1.5 sm:mb-2">
                Nội dung câu hỏi hoặc lời nhắn góp ý <span class="text-red-500">*</span>
              </label>
              <textarea
                id="contact-msg"
                v-model="form.message"
                rows="4"
                required
                placeholder="Nhập chi tiết câu hỏi hoặc thắc mắc của bạn cần giải đáp..."
                class="w-full px-4 sm:px-5 py-2.5 sm:py-3.5 text-sm sm:text-base md:text-lg rounded-xl sm:rounded-2xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-primary-300 focus:border-primary-600 transition-all placeholder:text-gray-400 resize-none bg-gray-50/50"
              ></textarea>
            </div>

            <button
              type="submit"
              class="w-full btn-primary !py-3 sm:!py-4 !text-base sm:!text-lg !rounded-xl sm:!rounded-2xl shadow-lg mt-2"
            >
              <i class="bi bi-send-fill mr-1.5"></i> Gửi Tin Nhắn Cho Chúng Tôi
            </button>
            
            <p class="text-center text-xs text-gray-400"><i class="bi bi-shield-check"></i> Thông tin của bạn được bảo mật và phản hồi trong 24 giờ làm việc.</p>
          </form>
        </div>

      </div>
    </div>
  </div>
</template>
