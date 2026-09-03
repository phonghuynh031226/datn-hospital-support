<script setup>

import { notify as alert, confirmDialog as confirm, promptDialog as prompt } from '../../services/notification'
import {
  ref,
  watch,
  onMounted,
  nextTick
} from 'vue'
import axios from '../../services/api'

const API_UPLOAD = '/cai-dat/upload'
const API_CONTACT =
  '/thong-tin-lien-he'
const API_INTRO =
'/gioi-thieu'

const BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080'

const props = defineProps({
  systemConfig: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['save-config'])

const createDefaultConfig = () => ({
  id: 1,
  tenBenhVien: '',
  duongDanLogo: '',
  banner1: '',
  banner2: '',
  banner3: '',
  ngayCapNhat: null
})

const localConfig = ref({
  ...createDefaultConfig(),
  ...JSON.parse(JSON.stringify(props.systemConfig || {}))
})

localConfig.value.duongDanLogo = normalizeStoredImagePath(
  localConfig.value.duongDanLogo
)
localConfig.value.banner1 = normalizeStoredImagePath(
  localConfig.value.banner1
)
localConfig.value.banner2 = normalizeStoredImagePath(
  localConfig.value.banner2
)
localConfig.value.banner3 = normalizeStoredImagePath(
  localConfig.value.banner3
)

const saving = ref(false)
const savingContact = ref(false)

const contact = ref({
  id: 1,
  diaChi: '',
  soDienThoai: '',
  email: '',
  gioLamViec: '',
  linkBanDo: ''
})

const intro = ref({
  id: 1,
  tieuDe: '',
  noiDung: '',
  ngayCapNhat: null
})

const savingIntro = ref(false)
const introEditor = ref(null)
const introImageInput = ref(null)
const uploadingIntroImage = ref(false)

const uploading = ref({
  logo: false,
  banner1: false,
  banner2: false,
  banner3: false
})

watch(
  () => props.systemConfig,
  (newValue) => {
    localConfig.value = {
      ...createDefaultConfig(),
      ...JSON.parse(JSON.stringify(newValue || {}))
    }

    localConfig.value.duongDanLogo = normalizeStoredImagePath(
      localConfig.value.duongDanLogo
    )
    localConfig.value.banner1 = normalizeStoredImagePath(
      localConfig.value.banner1
    )
    localConfig.value.banner2 = normalizeStoredImagePath(
      localConfig.value.banner2
    )
    localConfig.value.banner3 = normalizeStoredImagePath(
      localConfig.value.banner3
    )
  },
  {
    deep: true,
    immediate: true
  }
)

function normalizeStoredImagePath(value) {
  if (!value || typeof value !== 'string') {
    return ''
  }

  const imageValue = value
    .trim()
    .replaceAll('\\', '/')

  if (imageValue.startsWith('/images/')) {
    return imageValue
  }

  if (imageValue.startsWith('images/')) {
    return `/${imageValue}`
  }

  if (
    imageValue.startsWith('http://') ||
    imageValue.startsWith('https://')
  ) {
    try {
      const url = new URL(imageValue)

      if (url.pathname.startsWith('/images/')) {
        return url.pathname
      }
    } catch {
      return imageValue
    }
  }

  return imageValue
}

function resolveImageUrl(value) {
  const imagePath = normalizeStoredImagePath(value)

  if (!imagePath) {
    return ''
  }

  if (imagePath.startsWith('/images/')) {
    return `${BACKEND_URL}${imagePath}`
  }

  return imagePath
}

function normalizeMapEmbed(value) {
  if (!value) {
    return ''
  }

  const text = String(value).trim()
  const iframeMatch = text.match(
    /<iframe[^>]*\ssrc=["']([^"']+)["'][^>]*>/i
  )

  const mapUrl = iframeMatch?.[1] || text

  if (!/^https:\/\//i.test(mapUrl)) {
    return ''
  }

  try {
    const url = new URL(mapUrl)
    const host = url.hostname.toLowerCase()

    if (
      host === 'www.google.com' ||
      host === 'google.com' ||
      host.endsWith('.google.com') ||
      host === 'maps.google.com'
    ) {
      return mapUrl
    }
  } catch {
    return ''
  }

  return ''
}

function validateImage(file) {
  if (!file) {
    return false
  }

  if (!file.type.startsWith('image/')) {
    alert('Vui lòng chọn đúng định dạng hình ảnh.')
    return false
  }

  const maxSize = 5 * 1024 * 1024

  if (file.size > maxSize) {
    alert('Dung lượng ảnh không được vượt quá 5MB.')
    return false
  }

  return true
}

async function uploadImage(file, type, key) {
  if (!validateImage(file)) {
    return
  }

  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', type)

  uploading.value[key] = true

  try {
    const response = await axios.post(
      API_UPLOAD,
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      }
    )

    if (!response.data?.url) {
      throw new Error('Server không trả về đường dẫn ảnh')
    }

    const imagePath = normalizeStoredImagePath(
      response.data.url
    )

    if (!imagePath.startsWith('/images/')) {
      throw new Error('Server trả về đường dẫn ảnh không hợp lệ')
    }

    if (key === 'logo') {
      localConfig.value.duongDanLogo = imagePath
    } else {
      localConfig.value[key] = imagePath
    }

    alert('Tải ảnh lên thành công.')
  } catch (error) {
    console.error('Lỗi khi tải ảnh lên server:', error)

    alert(
      error.response?.data?.error ||
        'Không thể tải ảnh lên server. Vui lòng thử lại.'
    )
  } finally {
    uploading.value[key] = false
  }
}

async function handleLogoFile(event) {
  const file = event.target.files?.[0]

  await uploadImage(file, 'logo', 'logo')

  event.target.value = ''
}

async function handleBannerFile(event, key) {
  const file = event.target.files?.[0]

  await uploadImage(file, 'banner', key)

  event.target.value = ''
}

async function deleteLogo() {
  const confirmed = await confirm(
    'Bạn có chắc chắn muốn xóa logo bệnh viện không?'
  )

  if (!confirmed) {
    return
  }

  localConfig.value.duongDanLogo = ''
}

async function deleteBanner(key, bannerName) {
  const confirmed = await confirm(
    `Bạn có chắc chắn muốn xóa ${bannerName} không?`
  )

  if (!confirmed) {
    return
  }

  localConfig.value[key] = ''
}

async function loadContact() {
  try {
    const { data } = await axios.get(API_CONTACT)

    contact.value = {
      id: data.id,
      diaChi: data.diaChi || '',
      soDienThoai: data.soDienThoai || '',
      email: data.email || '',
      gioLamViec: data.gioLamViec || '',
      linkBanDo: data.linkBanDo || ''
    }
  } catch (error) {
    console.error(
      'Không tải được thông tin liên hệ',
      error
    )
  }
}

async function loadIntroduction() {
  try {
    const { data } =
      await axios.get(API_INTRO)

    intro.value = {
      id: data.id,
      tieuDe: data.tieuDe || '',
      noiDung: data.noiDung || '',
      ngayCapNhat: data.ngayCapNhat
    }

    await nextTick()
    syncIntroEditorFromModel()

  } catch (e) {
    console.error(
      'Không tải được giới thiệu',
      e
    )
  }
}

async function saveIntroduction() {

  const introTitle = intro.value.tieuDe?.trim() || ''

  if (!introTitle) {
    alert('Chưa nhập tiêu đề.')
    return
  }

  if (!/^[\p{L}\p{N}\s.,()\-–—:]+$/u.test(introTitle)) {
    alert('Tiêu đề giới thiệu chứa ký tự không hợp lệ.')
    return
  }

  intro.value.tieuDe = introTitle

  savingIntro.value = true

  try {

    const { data } =
      await axios.put(
        API_INTRO,
        intro.value
      )

    intro.value = data

    alert(
      'Đã lưu phần giới thiệu.'
    )

  } catch (e) {

    console.error(e)

    alert(
      'Không thể lưu.'
    )

  } finally {

    savingIntro.value = false

  }

}

function syncIntroEditorFromModel() {
  if (!introEditor.value) {
    return
  }

  introEditor.value.innerHTML =
    intro.value.noiDung || ''
}

function syncIntroModelFromEditor() {
  if (!introEditor.value) {
    return
  }

  intro.value.noiDung =
    introEditor.value.innerHTML
}

function runIntroEditorCommand(
  command,
  value = null
) {
  introEditor.value?.focus()

  document.execCommand(
    command,
    false,
    value
  )

  syncIntroModelFromEditor()
}

function setIntroEditorBlock(event) {

  const tag = event.target.value

  if (!tag) {
    return
  }

  runIntroEditorCommand(
    'formatBlock',
    tag
  )

}

async function insertIntroEditorLink() {

  const url = await prompt(
    'Nhập đường dẫn liên kết:'
  )

  if (!url) {
    return
  }

  runIntroEditorCommand(
    'createLink',
    url
  )

}

function openIntroImagePicker() {

  introImageInput.value?.click()

}

async function handleIntroImageFile(
    event
) {

  const file =
      event.target.files?.[0]

  if (!file) return

  if (
      !file.type.startsWith(
          'image/'
      )
  ) {

      alert(
          'Vui lòng chọn ảnh.'
      )

      return

  }

  const formData =
      new FormData()

  formData.append(
      'file',
      file
  )

  formData.append(
      'type',
      'news'
  )

  uploadingIntroImage.value = true

  try {

      const response =
          await axios.post(
              API_UPLOAD,
              formData,
              {
                  headers: {
                      'Content-Type':
                          'multipart/form-data'
                  }
              }
          )

      const image =
          response.data.url

      introEditor.value.focus()

      document.execCommand(
          'insertHTML',
          false,
          `<p>
<img
src="${image}"
style="
max-width:100%;
height:auto;
border-radius:12px;
margin:12px auto;
display:block;
">
</p>`
      )

      syncIntroModelFromEditor()

  } catch (e) {

      console.error(e)

      alert(
          'Không upload được ảnh.'
      )

  } finally {

      uploadingIntroImage.value = false

      event.target.value = ''

  }

}

async function saveContact() {
  const address = contact.value.diaChi?.trim() || ''
  const phone = contact.value.soDienThoai
    ?.replace(/\s+/g, '') || ''
  const email = contact.value.email?.trim() || ''
  const mapEmbed = normalizeMapEmbed(
    contact.value.linkBanDo
  )

  if (!address) {
    alert('Địa chỉ không được để trống.')
    return
  }

  // Cho phép chữ, số, khoảng trắng và dấu địa chỉ thông dụng.
  // Chặn các ký tự như @ # $ % ^ & * ...
  if (!/^[\p{L}\p{N}\s,./\-]+$/u.test(address)) {
    alert('Địa chỉ bệnh viện chứa ký tự không hợp lệ.')
    return
  }

  if (!phone) {
    alert('Số điện thoại không được để trống.')
    return
  }

  if (!/^0\d{9}$/.test(phone)) {
    alert('Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng 0.')
    return
  }

  if (!email) {
    alert('Email không được để trống.')
    return
  }

  if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email)) {
    alert('Email bệnh viện không đúng định dạng.')
    return
  }

  if (contact.value.linkBanDo?.trim() && !mapEmbed) {
    alert('Iframe/đường dẫn Google Maps không hợp lệ.')
    return
  }

  savingContact.value = true

  try {
    const payload = {
      id: contact.value.id,
      diaChi: address,
      soDienThoai: phone,
      email,
      gioLamViec:
        contact.value.gioLamViec?.trim() || '',
      linkBanDo: mapEmbed
    }

    const response = await axios.put(
      API_CONTACT,
      payload
    )

    contact.value = {
      id: response.data.id,
      diaChi: response.data.diaChi || '',
      soDienThoai:
        response.data.soDienThoai || '',
      email: response.data.email || '',
      gioLamViec:
        response.data.gioLamViec || '',
      linkBanDo:
        response.data.linkBanDo || ''
    }

    alert(
      'Cập nhật thông tin liên hệ thành công.'
    )
  } catch (error) {
    console.error(
      'Lỗi cập nhật thông tin liên hệ:',
      error
    )

    alert(
      error.response?.data?.message ||
        'Không thể cập nhật thông tin liên hệ.'
    )
  } finally {
    savingContact.value = false
  }
}

function getMapUrl(value) {
  return normalizeMapEmbed(value)
}

async function submitForm() {
  const hospitalName =
    localConfig.value.tenBenhVien?.trim() || ''

  if (!hospitalName) {
    alert('Tên bệnh viện không được để trống.')
    return
  }

  // Cho phép chữ, số, khoảng trắng, dấu chấm và gạch nối.
  if (!/^[\p{L}\p{N}\s.\-–—]+$/u.test(hospitalName)) {
    alert('Tên bệnh viện chứa ký tự không hợp lệ.')
    return
  }

  saving.value = true

  try {
    const payload = {
      ...localConfig.value,
      tenBenhVien: hospitalName,

      // Dùng chuỗi rỗng để backend cập nhật và xóa đường dẫn.
      duongDanLogo: normalizeStoredImagePath(
        localConfig.value.duongDanLogo
      ),

      banner1: normalizeStoredImagePath(
        localConfig.value.banner1
      ),

      banner2: normalizeStoredImagePath(
        localConfig.value.banner2
      ),

      banner3: normalizeStoredImagePath(
        localConfig.value.banner3
      )
    }

    emit('save-config', payload)
  } finally {
    setTimeout(() => {
      saving.value = false
    }, 800)
  }
}

onMounted(() => {

    loadContact()

    loadIntroduction()

})  
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <!-- TIÊU ĐỀ -->

    <div>
      <h2 class="text-2xl font-black text-gray-800">
        Cài đặt hệ thống cổng bệnh viện
      </h2>

      <p class="text-sm text-gray-400">
        Chỉnh sửa tên bệnh viện, logo và các banner
        hiển thị trên website.
      </p>
    </div>

    <div
      class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-xs space-y-6"
    >
      <form
        @submit.prevent="submitForm"
        class="space-y-7 text-sm"
      >

        <!-- THÔNG TIN CƠ BẢN -->

        <div>
          <h3
            class="text-base font-bold text-primary-800 border-b pb-3"
          >
            <i class="bi bi-hospital mr-2"></i>
            Thông tin cơ bản bệnh viện
          </h3>

          <div
            class="grid grid-cols-1 md:grid-cols-2 gap-6 mt-5"
          >
            <div class="space-y-2">
              <label
                for="hospital-name-in"
                class="block text-xs text-gray-500 font-bold uppercase mb-1"
              >
                Tên bệnh viện
              </label>

              <input
                id="hospital-name-in"
                v-model="localConfig.tenBenhVien"
                type="text"
                maxlength="255"
                required
                placeholder="Nhập tên bệnh viện hiển thị..."
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm"
              />
            </div>

            <!-- LOGO -->

            <div class="space-y-2">
              <label
                for="logo-in"
                class="block text-xs text-gray-500 font-bold uppercase mb-1"
              >
                Logo bệnh viện
              </label>

              <input
                id="logo-in"
                v-model="localConfig.duongDanLogo"
                type="text"
                readonly
                placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 outline-hidden text-xs focus:border-primary-500 focus:ring-1 focus:ring-primary-500 transition-all bg-gray-50"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.logo"
                @change="handleLogoFile"
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-primary-50 file:text-primary-700 hover:file:bg-primary-100 cursor-pointer disabled:opacity-50"
              />

              <p
                v-if="uploading.logo"
                class="text-xs font-semibold text-primary-700"
              >
                <i
                  class="bi bi-arrow-clockwise animate-spin mr-1"
                ></i>
                Đang tải logo...
              </p>

              <div
                v-if="localConfig.duongDanLogo"
                class="mt-3 border border-gray-200 rounded-2xl bg-gray-50 p-3"
              >
                <div
                  class="h-28 overflow-hidden flex items-center justify-center"
                >
                  <img
                    :src="resolveImageUrl(localConfig.duongDanLogo)"
                    alt="Logo bệnh viện"
                    class="max-w-full max-h-full object-contain"
                  />
                </div>

                <button
                  type="button"
                  @click="deleteLogo"
                  class="w-full mt-3 py-2 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-600 font-bold text-xs transition-colors"
                >
                  <i class="bi bi-trash mr-1"></i>
                  Xóa logo
                </button>
              </div>

              <div
                v-else
                class="mt-3 h-28 border-2 border-dashed border-gray-200 rounded-2xl bg-gray-50 flex flex-col items-center justify-center text-gray-400"
              >
                <i class="bi bi-image text-2xl"></i>
                <span class="text-xs font-semibold mt-1">
                  Chưa có logo
                </span>
              </div>
            </div>
          </div>

          <!-- Lưu riêng tên bệnh viện + logo, không cần kéo xuống cuối trang -->
          <div class="mt-5 pt-5 border-t flex justify-end">
            <button
              type="button"
              @click="submitForm"
              :disabled="saving || uploading.logo"
              class="py-3 px-6 bg-primary-700 hover:bg-primary-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold rounded-2xl text-sm shadow-sm transition-all duration-200"
            >
              <i
                v-if="saving"
                class="bi bi-arrow-clockwise animate-spin mr-2"
              ></i>
              <i
                v-else
                class="bi bi-floppy-fill mr-2"
              ></i>

              {{
                saving
                  ? 'Đang lưu...'
                  : 'Lưu tên và logo bệnh viện'
              }}
            </button>
          </div>
        </div>

        <!-- THÔNG TIN LIÊN HỆ -->

        <div class="pt-2">
          <div class="border-b pb-3">
            <h3
              class="text-base font-bold text-primary-800"
            >
              <i class="bi bi-telephone-fill mr-2"></i>
              Thông tin liên hệ
            </h3>

            <p class="text-xs text-gray-400 mt-1">
              Cập nhật địa chỉ, số điện thoại, email,
              giờ làm việc và bản đồ bệnh viện.
            </p>
          </div>

          <div
            class="grid grid-cols-1 md:grid-cols-2 gap-5 mt-5"
          >
            <!-- ĐỊA CHỈ -->

            <div class="space-y-2">
              <label
                for="contact-address"
                class="block text-xs text-gray-500 font-bold uppercase"
              >
                Địa chỉ
              </label>

              <input
                id="contact-address"
                v-model="contact.diaChi"
                type="text"
                placeholder="Nhập địa chỉ bệnh viện..."
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm"
              />
            </div>

            <!-- SỐ ĐIỆN THOẠI -->

            <div class="space-y-2">
              <label
                for="contact-phone"
                class="block text-xs text-gray-500 font-bold uppercase"
              >
                Số điện thoại
              </label>

              <input
                id="contact-phone"
                v-model="contact.soDienThoai"
                type="text"
                inputmode="numeric"
                maxlength="10"
                placeholder="Nhập đúng 10 số, bắt đầu bằng 0"
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm"
              />
            </div>

            <!-- EMAIL -->

            <div class="space-y-2">
              <label
                for="contact-email"
                class="block text-xs text-gray-500 font-bold uppercase"
              >
                Email
              </label>

              <input
                id="contact-email"
                v-model="contact.email"
                type="email"
                placeholder="Nhập email liên hệ..."
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm"
              />
            </div>

            <!-- GIỜ LÀM VIỆC -->

            <div class="space-y-2">
              <label
                for="contact-working-time"
                class="block text-xs text-gray-500 font-bold uppercase"
              >
                Giờ làm việc
              </label>

              <input
                id="contact-working-time"
                v-model="contact.gioLamViec"
                type="text"
                placeholder="Ví dụ: Thứ 2 - Thứ 7, 7:00 - 17:00"
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm"
              />
            </div>
          </div>

          <!-- GOOGLE MAPS -->

          <div class="space-y-2 mt-5">
            <label
              for="contact-map"
              class="block text-xs text-gray-500 font-bold uppercase"
            >
              Google Maps
            </label>


            <p class="text-xs text-gray-400">
              Có thể dán URL Google Maps Embed hoặc toàn bộ
              mã iframe.
            </p>

            <textarea
              id="contact-map"
              v-model="contact.linkBanDo"
              rows="4"
              placeholder='Dán iframe Google Maps, ví dụ: <iframe src="https://www.google.com/maps/embed?...">...</iframe>'
              class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden transition-all text-sm font-mono"
            ></textarea>
          </div>

          <!-- XEM TRƯỚC BẢN ĐỒ -->

          <div
            v-if="getMapUrl(contact.linkBanDo)"
            class="mt-5 border border-gray-200 rounded-2xl overflow-hidden bg-gray-50"
          >
            <div
              class="px-4 py-3 border-b border-gray-200 bg-white"
            >
              <p class="text-xs font-bold text-gray-600">
                <i class="bi bi-map-fill mr-1"></i>
                Xem trước bản đồ
              </p>
            </div>

            <iframe
              :src="getMapUrl(contact.linkBanDo)"
              class="w-full h-72 border-0"
              loading="lazy"
              referrerpolicy="no-referrer-when-downgrade"
              allowfullscreen
            ></iframe>
          </div>

          <div
            v-else
            class="mt-5 h-40 border-2 border-dashed border-gray-200 rounded-2xl bg-gray-50 flex flex-col items-center justify-center text-gray-400"
          >
            <i class="bi bi-geo-alt text-3xl"></i>

            <span class="text-xs font-semibold mt-2">
              Chưa có bản đồ hợp lệ
            </span>
          </div>

          <!-- NÚT LƯU LIÊN HỆ -->

          <div class="flex justify-end mt-5">
            <button
              type="button"
              :disabled="savingContact"
              @click="saveContact"
              class="py-3 px-6 bg-primary-700 hover:bg-primary-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold rounded-2xl text-sm shadow-sm transition-all"
            >
              <i
                v-if="savingContact"
                class="bi bi-arrow-clockwise animate-spin mr-2"
              ></i>

              <i
                v-else
                class="bi bi-floppy-fill mr-2"
              ></i>

              {{
                savingContact
                  ? 'Đang lưu thông tin liên hệ...'
                  : 'Lưu thông tin liên hệ'
              }}
            </button>
          </div>
        </div>

        <!-- GIỚI THIỆU BỆNH VIỆN -->

        <div class="pt-2">
          <div class="border-b pb-3">
            <h3 class="text-base font-bold text-primary-800">
              <i class="bi bi-file-earmark-richtext mr-2"></i>
              Giới thiệu bệnh viện
            </h3>

            <p class="text-xs text-gray-400 mt-1">
              Quản lý nội dung hiển thị tại trang Giới thiệu trên website.
            </p>
          </div>

          <!-- Tiêu đề -->

          <div class="mt-5 space-y-2">
            <label
              class="block text-xs text-gray-500 font-bold uppercase"
            >
              Tiêu đề
            </label>

            <input
              v-model="intro.tieuDe"
              type="text"
              placeholder="Nhập tiêu đề..."
              class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-primary-500 focus:ring-1 focus:ring-primary-500 outline-hidden"
            />
          </div>

          <!-- Nội dung -->

          <div class="mt-5 space-y-2">

            <label
              class="block text-xs text-gray-500 font-bold uppercase"
            >
              Nội dung giới thiệu
            </label>

            <div
  class="intro-editor border border-gray-200 rounded-2xl overflow-hidden bg-white focus-within:border-primary-500 focus-within:ring-2 focus-within:ring-primary-100 transition-all"
>
  <!-- THANH CÔNG CỤ -->

  <div
    class="intro-editor-toolbar flex flex-wrap items-center gap-1.5 p-2.5 border-b border-gray-200 bg-gray-50"
  >
    <select
      class="h-9 px-3 border border-gray-200 rounded-lg bg-white text-sm font-semibold text-gray-700 focus:outline-hidden focus:border-primary-500"
      @change="setIntroEditorBlock"
    >
      <option value="p">Đoạn văn</option>
      <option value="h2">Tiêu đề lớn</option>
      <option value="h3">Tiêu đề nhỏ</option>
      <option value="blockquote">Trích dẫn</option>
    </select>

    <span class="w-px h-6 bg-gray-200 mx-1"></span>

    <button
      type="button"
      class="intro-editor-tool"
      title="In đậm"
      @click="runIntroEditorCommand('bold')"
    >
      <i class="bi bi-type-bold"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="In nghiêng"
      @click="runIntroEditorCommand('italic')"
    >
      <i class="bi bi-type-italic"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Gạch chân"
      @click="runIntroEditorCommand('underline')"
    >
      <i class="bi bi-type-underline"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Chèn liên kết"
      @click="insertIntroEditorLink"
    >
      <i class="bi bi-link-45deg"></i>
    </button>

    <span class="w-px h-6 bg-gray-200 mx-1"></span>

    <button
      type="button"
      class="intro-editor-tool"
      title="Danh sách chấm"
      @click="runIntroEditorCommand('insertUnorderedList')"
    >
      <i class="bi bi-list-ul"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Danh sách số"
      @click="runIntroEditorCommand('insertOrderedList')"
    >
      <i class="bi bi-list-ol"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Căn trái"
      @click="runIntroEditorCommand('justifyLeft')"
    >
      <i class="bi bi-text-left"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Căn giữa"
      @click="runIntroEditorCommand('justifyCenter')"
    >
      <i class="bi bi-text-center"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Căn phải"
      @click="runIntroEditorCommand('justifyRight')"
    >
      <i class="bi bi-text-right"></i>
    </button>

    <span class="w-px h-6 bg-gray-200 mx-1"></span>

    <button
      type="button"
      class="intro-editor-tool text-primary-700"
      title="Thêm ảnh vào nội dung"
      :disabled="uploadingIntroImage"
      @click="openIntroImagePicker"
    >
      <i
        :class="
          uploadingIntroImage
            ? 'bi bi-arrow-clockwise animate-spin'
            : 'bi bi-image-fill'
        "
      ></i>
    </button>

    <input
      ref="introImageInput"
      type="file"
      accept="image/*"
      class="hidden"
      @change="handleIntroImageFile"
    />

    <button
      type="button"
      class="intro-editor-tool"
      title="Hoàn tác"
      @click="runIntroEditorCommand('undo')"
    >
      <i class="bi bi-arrow-counterclockwise"></i>
    </button>

    <button
      type="button"
      class="intro-editor-tool"
      title="Làm lại"
      @click="runIntroEditorCommand('redo')"
    >
      <i class="bi bi-arrow-clockwise"></i>
    </button>
  </div>

  <!-- VÙNG SOẠN THẢO -->

  <div
    ref="introEditor"
    contenteditable="true"
    class="intro-editor-content min-h-[280px] px-5 py-4 text-sm leading-7 text-gray-700 focus:outline-hidden"
    data-placeholder="Nhập nội dung giới thiệu bệnh viện..."
    @input="syncIntroModelFromEditor"
  ></div>
</div>

          </div>

          <!-- Xem trước -->

          <div class="mt-6">

            <div
              class="flex items-center justify-between border-b pb-2"
            >

              <h4 class="font-bold text-gray-700">

                <i class="bi bi-eye-fill mr-2"></i>

                Xem trước

              </h4>

              <span
                class="text-xs text-gray-400"
              >

                HTML Preview

              </span>

            </div>

            <div
              class="mt-4 rounded-2xl border border-gray-200 bg-white p-6 min-h-[250px] overflow-auto"
              v-html="intro.noiDung"
            ></div>

          </div>

          <!-- Ngày cập nhật -->

          <div
            class="mt-4 text-xs text-gray-500"
          >

            <i class="bi bi-clock-history mr-1"></i>

            Cập nhật:

            <strong>

              {{ intro.ngayCapNhat || 'Chưa có dữ liệu' }}

            </strong>

          </div>

          <!-- Nút lưu -->

          <div class="flex justify-end mt-6">

            <button
              type="button"
              @click="saveIntroduction"
              :disabled="savingIntro"
              class="py-3 px-7 bg-primary-700 hover:bg-primary-800 disabled:opacity-50 text-white rounded-2xl font-bold transition"
            >

              <i
                v-if="savingIntro"
                class="bi bi-arrow-clockwise animate-spin mr-2"
              ></i>

              <i
                v-else
                class="bi bi-floppy-fill mr-2"
              ></i>

              {{ savingIntro
                  ? 'Đang lưu...'
                  : 'Lưu giới thiệu'
              }}

            </button>

          </div>

        </div>

        <!-- DANH SÁCH BANNER -->

        <div>
          <div class="border-b pb-3">
            <h3
              class="text-base font-bold text-primary-800"
            >
              <i class="bi bi-images mr-2"></i>
              Danh sách banner trang chủ
            </h3>

            <p class="text-xs text-gray-400 mt-1">
              Chọn ảnh từ máy; hệ thống tự lưu đường dẫn ảnh.
            </p>
          </div>

          <div
            class="grid grid-cols-1 md:grid-cols-3 gap-5 mt-5"
          >

            <!-- BANNER 1 -->

            <div
              class="border border-gray-100 rounded-2xl p-4 bg-gray-50/50"
            >
              <label
                for="banner1-in"
                class="block text-xs text-gray-500 font-bold uppercase mb-2"
              >
                Banner 1
              </label>

              <input
                id="banner1-in"
                v-model="localConfig.banner1"
                type="text"
                readonly
                placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-hidden text-xs focus:border-primary-500 focus:ring-1 focus:ring-primary-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner1"
                @change="
                  handleBannerFile($event, 'banner1')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-primary-50 file:text-primary-700 hover:file:bg-primary-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner1"
                class="text-xs font-semibold text-primary-700 mt-2"
              >
                <i
                  class="bi bi-arrow-clockwise animate-spin mr-1"
                ></i>
                Đang tải banner...
              </p>

              <div
                v-if="localConfig.banner1"
                class="mt-3"
              >
                <div
                  class="h-32 w-full overflow-hidden border border-gray-200 rounded-xl bg-white"
                >
                  <img
                    :src="resolveImageUrl(localConfig.banner1)"
                    alt="Banner 1"
                    class="w-full h-full object-cover"
                  />
                </div>

                <button
                  type="button"
                  @click="
                    deleteBanner('banner1', 'Banner 1')
                  "
                  class="w-full mt-2 py-2 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-600 font-bold text-xs"
                >
                  <i class="bi bi-trash mr-1"></i>
                  Xóa Banner 1
                </button>
              </div>

              <div
                v-else
                class="mt-3 h-32 border-2 border-dashed border-gray-200 rounded-xl flex flex-col items-center justify-center text-gray-400 bg-white"
              >
                <i class="bi bi-image text-2xl"></i>
                <span class="text-xs font-semibold mt-1">
                  Chưa có Banner 1
                </span>
              </div>
            </div>

            <!-- BANNER 2 -->

            <div
              class="border border-gray-100 rounded-2xl p-4 bg-gray-50/50"
            >
              <label
                for="banner2-in"
                class="block text-xs text-gray-500 font-bold uppercase mb-2"
              >
                Banner 2
              </label>

              <input
                id="banner2-in"
                v-model="localConfig.banner2"
                type="text"
                readonly
                placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-hidden text-xs focus:border-primary-500 focus:ring-1 focus:ring-primary-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner2"
                @change="
                  handleBannerFile($event, 'banner2')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-primary-50 file:text-primary-700 hover:file:bg-primary-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner2"
                class="text-xs font-semibold text-primary-700 mt-2"
              >
                <i
                  class="bi bi-arrow-clockwise animate-spin mr-1"
                ></i>
                Đang tải banner...
              </p>

              <div
                v-if="localConfig.banner2"
                class="mt-3"
              >
                <div
                  class="h-32 w-full overflow-hidden border border-gray-200 rounded-xl bg-white"
                >
                  <img
                    :src="resolveImageUrl(localConfig.banner2)"
                    alt="Banner 2"
                    class="w-full h-full object-cover"
                  />
                </div>

                <button
                  type="button"
                  @click="
                    deleteBanner('banner2', 'Banner 2')
                  "
                  class="w-full mt-2 py-2 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-600 font-bold text-xs"
                >
                  <i class="bi bi-trash mr-1"></i>
                  Xóa Banner 2
                </button>
              </div>

              <div
                v-else
                class="mt-3 h-32 border-2 border-dashed border-gray-200 rounded-xl flex flex-col items-center justify-center text-gray-400 bg-white"
              >
                <i class="bi bi-image text-2xl"></i>
                <span class="text-xs font-semibold mt-1">
                  Chưa có Banner 2
                </span>
              </div>
            </div>

            <!-- BANNER 3 -->

            <div
              class="border border-gray-100 rounded-2xl p-4 bg-gray-50/50"
            >
              <label
                for="banner3-in"
                class="block text-xs text-gray-500 font-bold uppercase mb-2"
              >
                Banner 3
              </label>

              <input
                id="banner3-in"
                v-model="localConfig.banner3"
                type="text"
                readonly
                placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-hidden text-xs focus:border-primary-500 focus:ring-1 focus:ring-primary-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner3"
                @change="
                  handleBannerFile($event, 'banner3')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-primary-50 file:text-primary-700 hover:file:bg-primary-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner3"
                class="text-xs font-semibold text-primary-700 mt-2"
              >
                <i
                  class="bi bi-arrow-clockwise animate-spin mr-1"
                ></i>
                Đang tải banner...
              </p>

              <div
                v-if="localConfig.banner3"
                class="mt-3"
              >
                <div
                  class="h-32 w-full overflow-hidden border border-gray-200 rounded-xl bg-white"
                >
                  <img
                    :src="resolveImageUrl(localConfig.banner3)"
                    alt="Banner 3"
                    class="w-full h-full object-cover"
                  />
                </div>

                <button
                  type="button"
                  @click="
                    deleteBanner('banner3', 'Banner 3')
                  "
                  class="w-full mt-2 py-2 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-600 font-bold text-xs"
                >
                  <i class="bi bi-trash mr-1"></i>
                  Xóa Banner 3
                </button>
              </div>

              <div
                v-else
                class="mt-3 h-32 border-2 border-dashed border-gray-200 rounded-xl flex flex-col items-center justify-center text-gray-400 bg-white"
              >
                <i class="bi bi-image text-2xl"></i>
                <span class="text-xs font-semibold mt-1">
                  Chưa có Banner 3
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- NÚT LƯU -->

        <div
          class="pt-5 border-t flex justify-end"
        >
          <button
            type="submit"
            :disabled="
              saving ||
              uploading.logo ||
              uploading.banner1 ||
              uploading.banner2 ||
              uploading.banner3
            "
            class="py-3 px-7 bg-primary-700 hover:bg-primary-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold rounded-2xl text-sm shadow-sm transition-all duration-200"
          >
            <i
              v-if="saving"
              class="bi bi-arrow-clockwise animate-spin mr-2"
            ></i>

            <i
              v-else
              class="bi bi-floppy-fill mr-2"
            ></i>

            {{
              saving
                ? 'Đang lưu cấu hình...'
                : 'Lưu cấu hình hệ thống'
            }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
