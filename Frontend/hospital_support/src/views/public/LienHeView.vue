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

  if (!diaChi.value) return ''
  const query = diaChi.value
  return `https://maps.google.com/maps?q=${encodeURIComponent(query)}&t=&z=15&ie=UTF8&iwloc=&output=embed`
})

const form = ref({
  fullName: '',
  phone: '',
  email: '',
  title: '',
  message: ''
})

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
  <div class="min-h-[calc(100vh-140px)] bg-slate-50 pb-12 sm:pb-16">
    <div class="mx-auto max-w-7xl px-4 pt-6 sm:px-6 sm:pt-8 lg:px-8">
      <h1 class="mb-5 text-2xl font-bold tracking-tight text-slate-800 sm:mb-6">Liên hệ & góp ý</h1>
      <section aria-label="Thông tin liên hệ" class="mb-6 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4 lg:gap-4">
        <div class="contact-card">
          <span class="contact-icon"><i class="bi bi-telephone" aria-hidden="true"></i></span>
          <div class="min-w-0"><h2 class="contact-label">Điện thoại</h2>
            <a v-if="soDienThoai" :href="`tel:${soDienThoai.replace(/\s+/g, '')}`" class="mt-1 block break-words text-lg font-bold text-primary-700 hover:underline">{{ soDienThoai }}</a>
            <p v-else class="contact-value text-slate-400">Chưa cập nhật</p>
          </div>
        </div>
        <div class="contact-card">
          <span class="contact-icon"><i class="bi bi-envelope" aria-hidden="true"></i></span>
          <div class="min-w-0"><h2 class="contact-label">Email</h2>
            <a v-if="contactEmail" :href="`mailto:${contactEmail}`" class="contact-value block break-all text-primary-700 hover:underline">{{ contactEmail }}</a>
            <p v-else class="contact-value text-slate-400">Chưa cập nhật</p>
          </div>
        </div>
        <div class="contact-card">
          <span class="contact-icon"><i class="bi bi-geo-alt" aria-hidden="true"></i></span>
          <div class="min-w-0"><h2 class="contact-label">Địa chỉ</h2><p class="contact-value">{{ diaChi || 'Chưa cập nhật' }}</p></div>
        </div>
        <div class="contact-card">
          <span class="contact-icon"><i class="bi bi-clock" aria-hidden="true"></i></span>
          <div class="min-w-0"><h2 class="contact-label">Giờ làm việc</h2><p class="contact-value whitespace-pre-line">{{ gioLamViec || 'Chưa cập nhật' }}</p></div>
        </div>
      </section>

      <div class="grid grid-cols-1 items-stretch gap-6 lg:grid-cols-2">
        <section class="flex min-w-0 flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white">
          <div class="border-b border-slate-100 px-5 py-5 sm:px-6">
            <h2 class="text-xl font-bold text-slate-800">Vị trí bệnh viện</h2>
            <p class="mt-1 text-sm leading-6 text-slate-500">Tìm đường đến bệnh viện trên bản đồ.</p>
          </div>
          <div class="relative min-h-72 flex-1 bg-slate-100 sm:min-h-80">
            <iframe v-if="embedMapSrc" :src="embedMapSrc" class="absolute inset-0 h-full w-full border-0" loading="lazy" referrerpolicy="no-referrer-when-downgrade" allowfullscreen title="Bản đồ vị trí bệnh viện"></iframe>
            <div v-else class="absolute inset-0 flex flex-col items-center justify-center gap-3 p-6 text-center text-slate-500">
              <i class="bi bi-map text-4xl text-slate-300" aria-hidden="true"></i>
              <p class="text-sm">Bản đồ đang được cập nhật.</p>
            </div>
          </div>
          <div v-if="diaChi" class="flex items-start gap-2 border-t border-slate-100 px-5 py-4 text-sm leading-6 text-slate-600 sm:px-6">
            <i class="bi bi-geo-alt text-primary-600" aria-hidden="true"></i><p>{{ diaChi }}</p>
          </div>
        </section>

        <section class="min-w-0 rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 lg:p-7">
          <h2 class="text-xl font-bold text-slate-800">Gửi lời nhắn</h2>
          <p class="mt-1 text-sm leading-6 text-slate-500">Điền thông tin bên dưới để chúng tôi liên hệ lại với bạn.</p>

          <div v-if="alertState.show" role="status" aria-live="polite" class="mt-4 flex items-start justify-between gap-3 rounded-xl border p-3 text-sm leading-5" :class="alertState.type === 'success' ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-red-200 bg-red-50 text-red-800'">
            <p>{{ alertState.message }}</p>
            <button type="button" @click="hideAlert" class="shrink-0 p-1" aria-label="Đóng thông báo"><i class="bi bi-x-lg" aria-hidden="true"></i></button>
          </div>

          <form @submit.prevent="submitContact" class="mt-5 space-y-4">
            <div>
              <label for="contact-name" class="field-label">Họ và tên <span class="text-red-500">*</span></label>
              <input id="contact-name" v-model="form.fullName" type="text" autocomplete="name" required placeholder="Nhập họ và tên" class="contact-field" />
            </div>
            <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label for="contact-phone" class="field-label">Số điện thoại <span class="text-red-500">*</span></label>
                <input id="contact-phone" v-model="form.phone" type="tel" autocomplete="tel" required placeholder="Nhập số điện thoại" class="contact-field" />
              </div>
              <div>
                <label for="contact-email" class="field-label">Email <span class="font-normal text-slate-400">(không bắt buộc)</span></label>
                <input id="contact-email" v-model="form.email" type="email" autocomplete="email" placeholder="email@example.com" class="contact-field" />
              </div>
            </div>
            <div>
              <label for="contact-title" class="field-label">Chủ đề</label>
              <input id="contact-title" v-model="form.title" type="text" placeholder="Ví dụ: Đặt lịch khám, bảo hiểm y tế…" class="contact-field" />
            </div>
            <div>
              <label for="contact-msg" class="field-label">Lời nhắn <span class="text-red-500">*</span></label>
              <textarea id="contact-msg" v-model="form.message" rows="4" required placeholder="Bạn cần bệnh viện hỗ trợ điều gì?" class="contact-field resize-y"></textarea>
            </div>
            <div class="flex flex-col gap-3 border-t border-slate-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
              <p class="text-xs leading-5 text-slate-500"><span class="text-red-500">*</span> Thông tin bắt buộc</p>
              <button type="submit" class="inline-flex items-center justify-center gap-2 rounded-xl bg-primary-700 px-6 py-3 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-primary-800 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-700">
                Gửi lời nhắn <i class="bi bi-send" aria-hidden="true"></i>
              </button>
            </div>
          </form>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.contact-card { display: flex; align-items: flex-start; gap: 12px; padding: 20px; border: 1px solid #e2e8f0; border-radius: 16px; background: white; }
.contact-icon { display: flex; align-items: center; justify-content: center; flex-shrink: 0; width: 36px; height: 36px; border-radius: 10px; background: #ebf5ff; color: #1976d2; font-size: 18px; }
.contact-label { font-size: 12px; line-height: 18px; font-weight: 600; color: #64748b; }
.contact-value { margin-top: 4px; font-size: 14px; line-height: 22px; overflow-wrap: anywhere; }
.field-label { display: block; margin-bottom: 6px; font-size: 14px; line-height: 20px; font-weight: 600; color: #334155; }
.contact-field { display: block; width: 100%; min-width: 0; border: 1px solid #e2e8f0; border-radius: 10px; padding: 11px 14px; background: #f8fafc; color: #1e293b; font: inherit; font-size: 14px; line-height: 22px; transition: border-color .15s, box-shadow .15s, background-color .15s; }
.contact-field::placeholder { color: #94a3b8; }
.contact-field:focus { outline: 2px solid transparent; outline-offset: 2px; border-color: #1e88e5; background: white; box-shadow: 0 0 0 3px #ebf5ff; }
</style>
