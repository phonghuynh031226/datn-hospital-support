<script setup>
import { ref, watch } from 'vue'
import axios from 'axios'

const API_UPLOAD = 'http://localhost:8080/api/cai-dat/upload'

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

const saving = ref(false)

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
  },
  {
    deep: true,
    immediate: true
  }
)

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

    if (key === 'logo') {
      localConfig.value.duongDanLogo =
        response.data.url
    } else {
      localConfig.value[key] = response.data.url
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

function deleteLogo() {
  const confirmed = confirm(
    'Bạn có chắc chắn muốn xóa logo bệnh viện không?'
  )

  if (!confirmed) {
    return
  }

  localConfig.value.duongDanLogo = ''
}

function deleteBanner(key, bannerName) {
  const confirmed = confirm(
    `Bạn có chắc chắn muốn xóa ${bannerName} không?`
  )

  if (!confirmed) {
    return
  }

  localConfig.value[key] = ''
}

async function submitForm() {
  if (!localConfig.value.tenBenhVien?.trim()) {
    alert('Tên bệnh viện không được để trống.')
    return
  }

  saving.value = true

  try {
    const payload = {
      ...localConfig.value,
      tenBenhVien:
        localConfig.value.tenBenhVien.trim(),

      // Dùng chuỗi rỗng để backend cập nhật và xóa đường dẫn.
      duongDanLogo:
        localConfig.value.duongDanLogo || '',

      banner1:
        localConfig.value.banner1 || '',

      banner2:
        localConfig.value.banner2 || '',

      banner3:
        localConfig.value.banner3 || ''
    }

    emit('save-config', payload)
  } finally {
    setTimeout(() => {
      saving.value = false
    }, 800)
  }
}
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
      class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-6"
    >
      <form
        @submit.prevent="submitForm"
        class="space-y-7 text-sm"
      >

        <!-- THÔNG TIN CƠ BẢN -->

        <div>
          <h3
            class="text-base font-bold text-purple-800 border-b pb-3"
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
                class="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-purple-500 focus:ring-1 focus:ring-purple-500 outline-none transition-all text-sm"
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
                placeholder="Nhập liên kết logo..."
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500 transition-all"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.logo"
                @change="handleLogoFile"
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer disabled:opacity-50"
              />

              <p
                v-if="uploading.logo"
                class="text-xs font-semibold text-purple-700"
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
                    :src="localConfig.duongDanLogo"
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
        </div>

        <!-- DANH SÁCH BANNER -->

        <div>
          <div class="border-b pb-3">
            <h3
              class="text-base font-bold text-purple-800"
            >
              <i class="bi bi-images mr-2"></i>
              Danh sách banner trang chủ
            </h3>

            <p class="text-xs text-gray-400 mt-1">
              Có thể nhập đường dẫn hoặc chọn ảnh từ máy.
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
                placeholder="Nhập liên kết ảnh..."
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner1"
                @change="
                  handleBannerFile($event, 'banner1')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner1"
                class="text-xs font-semibold text-purple-700 mt-2"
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
                    :src="localConfig.banner1"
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
                placeholder="Nhập liên kết ảnh..."
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner2"
                @change="
                  handleBannerFile($event, 'banner2')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner2"
                class="text-xs font-semibold text-purple-700 mt-2"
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
                    :src="localConfig.banner2"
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
                placeholder="Nhập liên kết ảnh..."
                class="w-full px-3 py-2.5 rounded-xl border border-gray-200 mb-2 outline-none text-xs focus:border-purple-500 focus:ring-1 focus:ring-purple-500 bg-white"
              />

              <input
                type="file"
                accept="image/*"
                :disabled="uploading.banner3"
                @change="
                  handleBannerFile($event, 'banner3')
                "
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-2 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer"
              />

              <p
                v-if="uploading.banner3"
                class="text-xs font-semibold text-purple-700 mt-2"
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
                    :src="localConfig.banner3"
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
            class="py-3 px-7 bg-purple-700 hover:bg-purple-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold rounded-2xl text-sm shadow transition-all duration-200"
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