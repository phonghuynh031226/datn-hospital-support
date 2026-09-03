<script setup>

import { notify as alert, confirmDialog as confirm, promptDialog as prompt } from '../../services/notification'
import { nextTick, onMounted, ref } from 'vue'
import axios from '../../services/api'

const API_NEWS =
  '/tin-tuc'
const API_UPLOAD =
  '/cai-dat/upload'
const API_CATEGORIES =
  '/danh-muc-tin-tuc'

const BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080'

const props = defineProps({
  newsList: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['refresh-news'])

const showAddNewsModal = ref(false)
const isEditingNews = ref(false)
const savingNews = ref(false)
const uploadingImage = ref(false)
const uploadingContentImage = ref(false)
const contentEditor = ref(null)
const contentImageInput = ref(null)

const newsForm = ref({
  id: null,
  title: '',
  content: '',
  category: '',
  image: '',
  ghim: false,
  author: 'Phòng Ban Giám Đốc',
  date: ''
})

function resetNewsForm() {
  newsForm.value = {
    id: null,
    title: '',
    content: '',
    category:
      categories.value.length > 0
        ? categories.value[0].tenDanhMuc
        : '',
    image: '',
    ghim: false,
    author: 'Phòng Ban Giám Đốc',
    date: ''
  }
}

async function openAddNewsModal() {
  isEditingNews.value = false

  uploadingImage.value = false
  uploadingContentImage.value = false

  if (categories.value.length === 0) {
    await loadCategories()
  }

  resetNewsForm()
  showAddNewsModal.value = true

  await nextTick()
  syncEditorFromModel()
}

async function openEditNewsModal(item) {
  isEditingNews.value = true

  uploadingImage.value = false
  uploadingContentImage.value = false

  newsForm.value = {
    id: item.id,
    title: item.title || '',
    content: normalizeContentImages(
  item.content || ''
),
    category: item.category || '',
    image: normalizeStoredImagePath(item.image || ''),
    ghim: item.ghim || false,
    author: item.author || 'Phòng Ban Giám Đốc',
    date: item.date || ''
  }

  showAddNewsModal.value = true

  await nextTick()
  syncEditorFromModel()
}

function syncEditorFromModel() {
  if (!contentEditor.value) {
    return
  }

  const normalizedContent = normalizeContentImages(
    newsForm.value.content || ''
  )

  newsForm.value.content = normalizedContent
  contentEditor.value.innerHTML = normalizedContent
}

function syncModelFromEditor() {
  if (!contentEditor.value) {
    return
  }

  newsForm.value.content =
    contentEditor.value.innerHTML
}

function runEditorCommand(command, value = null) {
  contentEditor.value?.focus()
  document.execCommand(command, false, value)
  syncModelFromEditor()
}

function setEditorBlock(event) {
  const tag = event.target.value

  if (!tag) {
    return
  }

  runEditorCommand('formatBlock', tag)
}

async function insertEditorLink() {
  const url = await prompt('Nhập đường dẫn liên kết:')

  if (!url) {
    return
  }

  runEditorCommand('createLink', url)
}

function openContentImagePicker() {
  contentImageInput.value?.click()
}

async function handleContentImageFile(event) {
  const file = event.target.files?.[0]

  if (!file) {
    return
  }

  if (!file.type.startsWith('image/')) {
    alert('Vui lòng chọn đúng định dạng ảnh.')
    event.target.value = ''
    return
  }

  const maxSize = 5 * 1024 * 1024

  if (file.size > maxSize) {
    alert('Ảnh không được vượt quá 5MB.')
    event.target.value = ''
    return
  }

  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', 'news')

  uploadingContentImage.value = true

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

    const imageUrl = getImageUrl(
      response.data?.url
    )

    if (!imageUrl) {
      throw new Error(
        'Server không trả về đường dẫn ảnh'
      )
    }

    contentEditor.value?.focus()

    document.execCommand(
      'insertHTML',
      false,
      `<p><img src="${imageUrl}" alt="Ảnh bài viết" style="max-width:100%;height:auto;border-radius:12px;margin:12px auto;display:block;"></p>`
    )

    syncModelFromEditor()
  } catch (error) {
    console.error(
      'Lỗi tải ảnh nội dung:',
      error
    )

    alert(
      error.response?.data?.error ||
        'Không thể tải ảnh nội dung lên server!'
    )
  } finally {
    uploadingContentImage.value = false

    if (event.target) {
      event.target.value = ''
    }
  }
}

async function handleNewsImageFile(event) {
  const input = event.target
  const file = input?.files?.[0]

  if (!file) {
    return
  }

  if (!file.type.startsWith('image/')) {
    alert('Vui lòng chọn đúng định dạng ảnh.')
    input.value = ''
    return
  }

  const maxSize = 5 * 1024 * 1024

  if (file.size > maxSize) {
    alert('Ảnh không được vượt quá 5MB.')
    input.value = ''
    return
  }

  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', 'news')

  uploadingImage.value = true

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

    const imagePath = normalizeStoredImagePath(
      response.data?.url
    )

    if (!imagePath.startsWith('/images/')) {
      throw new Error(
        'Server không trả về đường dẫn ảnh hợp lệ'
      )
    }

    newsForm.value.image = imagePath
  } catch (error) {
    console.error(
      'Lỗi khi tải ảnh tin tức lên server:',
      error
    )

    alert(
      error.response?.data?.error ||
        error.message ||
        'Không thể tải ảnh tin tức lên server!'
    )
  } finally {
    uploadingImage.value = false

    if (input) {
      input.value = ''
    }
  }
}

function normalizeStoredImagePath(value) {
  if (!value || typeof value !== 'string') {
    return ''
  }

  const imageValue = value
    .trim()
    .replaceAll('\\', '/')
    .replace(/^public\//, '')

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

function getImageUrl(image) {
  const imagePath = normalizeStoredImagePath(image)

  if (!imagePath) {
    return ''
  }

  if (imagePath.startsWith('/images/')) {
    return `${BACKEND_URL}${imagePath}`
  }

  return imagePath
}

function normalizeContentImages(html) {
  if (!html) {
    return ''
  }

  const container = document.createElement('div')
  container.innerHTML = html

  const images = container.querySelectorAll('img')

  images.forEach((image) => {
    const currentSrc = image.getAttribute('src')

    if (!currentSrc) {
      return
    }

    let normalizedSrc = currentSrc
      .trim()
      .replaceAll('\\', '/')
      .replace(/^public\//, '')
      .replace(/^https?:\/\/localhost:\d+\//, '/')

    if (
      !normalizedSrc.startsWith('http://') &&
      !normalizedSrc.startsWith('https://') &&
      !normalizedSrc.startsWith('data:') &&
      !normalizedSrc.startsWith('blob:') &&
      !normalizedSrc.startsWith('/')
    ) {
      normalizedSrc = `/${normalizedSrc}`
    }

    image.setAttribute('src', normalizedSrc)
  })

  return container.innerHTML
}

async function saveNews() {
  const form = newsForm.value

  if (!form.title.trim()) {
    alert('Vui lòng nhập tiêu đề bài viết.')
    return
  }

  if (!form.content || !form.content.trim()) {
    alert('Vui lòng nhập nội dung bài viết.')
    return
  }

  if (!form.category) {
    alert('Vui lòng chọn chuyên mục tin tức.')
    return
  }

  const imagePath = normalizeStoredImagePath(
    form.image
  )

  if (!imagePath || !imagePath.startsWith('/images/')) {
    alert('Tin tức bắt buộc phải có ảnh đại diện được tải lên từ máy.')
    return
  }

  const payload = {
    id: form.id,
    title: form.title.trim(),
    content: form.content,
    category: form.category,
    image: imagePath,
    ghim: form.ghim || false
  }

  savingNews.value = true

  try {
    await axios.post(API_NEWS, payload)

    showAddNewsModal.value = false
    emit('refresh-news')

    alert(
      isEditingNews.value
        ? 'Đã cập nhật bài viết thành công!'
        : 'Đã tạo bài viết tin tức mới thành công!'
    )
  } catch (error) {
    console.error('Lỗi khi lưu bài viết:', error)

    alert(
      error.response?.data?.error ||
        'Lỗi khi lưu bài viết! Vui lòng thử lại.'
    )
  } finally {
    savingNews.value = false
  }
}

async function deleteNews(id) {
  const confirmed = await confirm(
    'Bạn có chắc chắn muốn xóa bài viết tin tức này không?'
  )

  if (!confirmed) {
    return
  }

  try {
    await axios.delete(`${API_NEWS}/${id}`)
    emit('refresh-news')
    alert('Đã xóa bài viết thành công.')
  } catch (error) {
    console.error('Lỗi khi xóa bài viết:', error)

    alert(
      error.response?.data?.error ||
        'Lỗi khi xóa bài viết! Vui lòng thử lại.'
    )
  }
}


const categories = ref([])
const loadingCategories = ref(false)
const savingCategory = ref(false)
const deletingCategoryId = ref(null)

const showCategoryModal = ref(false)
const isEditingCategory = ref(false)

const categoryForm = ref({
  id: null,
  tenDanhMuc: ''
})

async function loadCategories() {
  loadingCategories.value = true

  try {
    const response = await axios.get(API_CATEGORIES)

    categories.value = Array.isArray(response.data)
      ? response.data
      : []

    if (
      !newsForm.value.category &&
      categories.value.length > 0
    ) {
      newsForm.value.category =
        categories.value[0].tenDanhMuc
    }
  } catch (error) {
    console.error('Lỗi khi tải danh mục:', error)

    alert(
      error.response?.data?.error ||
        'Không thể tải danh mục tin tức.'
    )
  } finally {
    loadingCategories.value = false
  }
}

async function openCategoryModal() {
  resetCategoryForm()
  showCategoryModal.value = true
  await loadCategories()
}

function closeCategoryModal() {
  showCategoryModal.value = false
  resetCategoryForm()
}

function resetCategoryForm() {
  isEditingCategory.value = false

  categoryForm.value = {
    id: null,
    tenDanhMuc: ''
  }
}

function editCategory(category) {
  isEditingCategory.value = true

  categoryForm.value = {
    id: category.id,
    tenDanhMuc: category.tenDanhMuc || ''
  }
}

async function saveCategory() {
  const tenDanhMuc =
    categoryForm.value.tenDanhMuc.trim()

  if (!tenDanhMuc) {
    alert('Tên danh mục không được để trống.')
    return
  }

  if (!/^[\p{L}\s]+$/u.test(tenDanhMuc)) {
    alert('Tên danh mục chỉ được chứa chữ cái và khoảng trắng.')
    return
  }

  savingCategory.value = true

  try {
    if (isEditingCategory.value) {
      await axios.put(
        `${API_CATEGORIES}/${categoryForm.value.id}`,
        {
          tenDanhMuc
        }
      )

      alert('Đã cập nhật danh mục thành công.')
    } else {
      await axios.post(API_CATEGORIES, {
        tenDanhMuc
      })

      alert('Đã thêm danh mục thành công.')
    }

    resetCategoryForm()
    await loadCategories()
  } catch (error) {
    console.error('Lỗi khi lưu danh mục:', error)

    alert(
      error.response?.data?.error ||
        'Không thể lưu danh mục tin tức.'
    )
  } finally {
    savingCategory.value = false
  }
}

async function deleteCategory(category) {
  const confirmed = await confirm(
    `Bạn có chắc chắn muốn xóa danh mục "${category.tenDanhMuc}" không?`
  )

  if (!confirmed) {
    return
  }

  deletingCategoryId.value = category.id

  try {
    await axios.delete(
      `${API_CATEGORIES}/${category.id}`
    )

    if (
      newsForm.value.category ===
      category.tenDanhMuc
    ) {
      newsForm.value.category = ''
    }

    await loadCategories()
    alert('Đã xóa danh mục thành công.')
  } catch (error) {
    console.error('Lỗi khi xóa danh mục:', error)

    alert(
      error.response?.data?.error ||
        'Không thể xóa danh mục. Danh mục có thể đang được bài viết sử dụng.'
    )
  } finally {
    deletingCategoryId.value = null
  }
}

onMounted(() => {
  loadCategories()
})
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <!-- TIÊU ĐỀ -->

    <div
      class="flex flex-col md:flex-row md:justify-between md:items-center gap-4"
    >
      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Cổng thông tin báo chí & Tin tức
        </h2>

        <p class="text-sm text-gray-400">
          Xuất bản các hoạt động y khoa, cảnh báo
          dịch bệnh và cẩm nang chăm sóc sức khỏe.
        </p>
      </div>

      <div class="flex flex-wrap gap-2">
        <button
          type="button"
          @click="openCategoryModal"
          class="py-2.5 px-4 bg-white border border-primary-200 text-primary-700 hover:bg-primary-50 font-bold rounded-xl text-xs transition-colors flex items-center gap-2 shadow-xs"
        >
          <i class="bi bi-tags-fill"></i>
          Quản lý danh mục
        </button>

        <button
          type="button"
          @click="openAddNewsModal"
          class="py-2.5 px-4 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-2 shadow-xs"
        >
          <i class="bi bi-pencil-square"></i>
          Viết tin bài mới
        </button>
      </div>
    </div>

    <!-- BẢNG BÀI VIẾT -->

    <div
      class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden"
    >
      <div
        v-if="newsList.length === 0"
        class="py-16 text-center text-gray-400"
      >
        <i class="bi bi-newspaper text-4xl"></i>

        <p class="font-semibold mt-3">
          Chưa có bài viết tin tức
        </p>
      </div>

      <div v-else class="overflow-x-auto">
        <table
          class="w-full min-w-[950px] text-left border-collapse text-sm"
        >
          <thead>
            <tr
              class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500"
            >
              <th class="py-3.5 px-6">
                Ảnh bài viết
              </th>

              <th class="py-3.5 px-6">
                Tiêu đề tin tức
              </th>

              <th class="py-3.5 px-6">
                Chuyên mục
              </th>

              <th class="py-3.5 px-6">
                Ngày đăng
              </th>

              <th class="py-3.5 px-6">
                Tác giả
              </th>

              <th class="py-3.5 px-6 text-center">
                Hành động
              </th>
            </tr>
          </thead>

          <tbody
            class="divide-y divide-gray-100 text-gray-700"
          >
            <tr
              v-for="item in newsList"
              :key="item.id"
              class="hover:bg-primary-50/20 transition-colors"
            >
              <td class="py-4 px-6">
                <div
                  class="w-16 h-12 rounded-lg overflow-hidden border bg-gray-50 flex items-center justify-center"
                >
                  <img
                    v-if="item.image"
                    :src="item.image"
                    :alt="item.title"
                    class="w-full h-full object-cover"
                  />

                  <i
                    v-else
                    class="bi bi-image text-gray-300 text-xl"
                  ></i>
                </div>
              </td>

              <td
                class="py-4 px-6 font-bold text-gray-800 max-w-xs"
              >
                <div class="line-clamp-2">
                  {{ item.title }}
                </div>

                <span
                  v-if="item.ghim"
                  class="inline-flex mt-1 px-2 py-0.5 rounded-full bg-amber-50 text-amber-700 text-[10px] font-bold"
                >
                  <i class="bi bi-pin-angle-fill mr-1"></i>
                  Đã ghim
                </span>
              </td>

              <td
                class="py-4 px-6 text-primary-700 font-semibold"
              >
                {{ item.category || 'Chưa phân loại' }}
              </td>

              <td
                class="py-4 px-6 font-mono text-xs"
              >
                {{ item.date || 'Chưa cập nhật' }}
              </td>

              <td
                class="py-4 px-6 text-gray-500 font-semibold"
              >
                {{ item.author || 'Ban biên tập' }}
              </td>

              <td class="py-4 px-6 text-center">
                <button
                  type="button"
                  @click="openEditNewsModal(item)"
                  class="text-blue-600 hover:bg-blue-50 p-2 rounded-lg mr-1.5 transition-colors"
                  title="Sửa bài viết"
                >
                  <i class="bi bi-pencil-fill"></i>
                </button>

                <button
                  type="button"
                  @click="deleteNews(item.id)"
                  class="text-rose-500 hover:bg-rose-50 p-2 rounded-lg transition-colors"
                  title="Xóa bài viết"
                >
                  <i class="bi bi-trash"></i>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- THÊM / SỬA BÀI VIẾT -->

    <div
      v-if="showAddNewsModal"
      class="fixed inset-0 bg-black/55 backdrop-blur-xs z-50 flex items-center justify-center p-4 animate-fade-in"
    >
      <div
        class="bg-white rounded-3xl shadow-2xl max-w-3xl w-full max-h-[90vh] overflow-y-auto p-6 md:p-8 animate-fade-in-up space-y-6"
      >
        <div
          class="flex justify-between items-center border-b pb-4"
        >
          <h3
            class="text-2xl font-black text-gray-800"
          >
            {{
              isEditingNews
                ? 'Chỉnh sửa bài viết tin tức'
                : 'Viết bài tin tức mới'
            }}
          </h3>

          <button
            type="button"
            @click="showAddNewsModal = false"
            class="text-gray-400 hover:text-gray-600 text-2xl"
          >
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form
          @submit.prevent="saveNews"
          class="space-y-4 text-sm"
        >
          <div
            class="grid grid-cols-1 md:grid-cols-12 gap-4"
          >
            <div class="md:col-span-8">
              <label
                for="news-title"
                class="block text-sm font-semibold text-gray-700 mb-1.5"
              >
                Tiêu đề bài viết
              </label>

              <input
                id="news-title"
                v-model="newsForm.title"
                type="text"
                required
                maxlength="300"
                placeholder="Nhập tiêu đề tin tức..."
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100"
              />
            </div>

            <div class="md:col-span-4">
              <label
                for="news-category"
                class="block text-sm font-semibold text-gray-700 mb-1.5"
              >
                Chuyên mục
              </label>

              <select
                id="news-category"
                v-model="newsForm.category"
                required
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 bg-white"
              >
                <option value="" disabled>
                  Chọn chuyên mục
                </option>

                <option
                  v-for="category in categories"
                  :key="category.id"
                  :value="category.tenDanhMuc"
                >
                  {{ category.tenDanhMuc }}
                </option>
              </select>

              <p
                v-if="categories.length === 0"
                class="text-xs text-rose-500 mt-1"
              >
                Chưa có danh mục. Hãy tạo danh mục trước.
              </p>
            </div>
          </div>

          <div class="flex items-center gap-2 py-1">
            <input
              id="news-ghim"
              v-model="newsForm.ghim"
              type="checkbox"
              class="w-4 h-4 text-primary-700 border-gray-300 rounded-sm focus:ring-primary-500 cursor-pointer"
            />

            <label
              for="news-ghim"
              class="text-sm font-semibold text-gray-700 cursor-pointer select-none"
            >
              Ghim bài viết này lên Trang chủ
            </label>
          </div>

          <div
            class="grid grid-cols-1 md:grid-cols-2 gap-4 items-end"
          >
            <div>
              <label
                for="news-image"
                class="block text-sm font-semibold text-gray-700 mb-1.5"
              >
                Ảnh bài viết
              </label>

              <input
                id="news-image"
                v-model="newsForm.image"
                type="text"
                readonly
                placeholder="Chọn ảnh để hệ thống tự lưu đường dẫn"
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-hidden focus:border-primary-500 text-xs mb-2 bg-gray-50"
              />

              <input
                type="file"
                @change="handleNewsImageFile"
                class="block w-full text-xs text-gray-500 file:mr-2 file:py-2 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-primary-50 file:text-primary-700 hover:file:bg-primary-100 cursor-pointer"
                accept="image/*"
                :disabled="uploadingImage"
              />

              <p
                v-if="uploadingImage"
                class="text-xs text-primary-600 font-semibold mt-2"
              >
                <i
                  class="bi bi-arrow-clockwise animate-spin mr-1"
                ></i>
                Đang tải ảnh...
              </p>
            </div>

            <div
              v-if="newsForm.image"
              class="h-28 overflow-hidden border rounded-2xl bg-gray-50 flex items-center justify-center"
            >
              <img
                :src="getImageUrl(newsForm.image)"
                alt="Ảnh xem trước"
                class="w-full h-full object-cover"
              />
            </div>
          </div>

          <div>
            <label
              class="block text-sm font-semibold text-gray-700 mb-2"
            >
              Nội dung chi tiết bài viết
            </label>

            <div class="news-editor border border-gray-200 rounded-2xl overflow-hidden bg-white focus-within:border-primary-500 focus-within:ring-2 focus-within:ring-primary-100 transition-all">
              <div class="news-editor-toolbar flex flex-wrap items-center gap-1.5 p-2.5 border-b border-gray-200 bg-gray-50">
                <select
                  class="h-9 px-3 border border-gray-200 rounded-lg bg-white text-sm font-semibold text-gray-700 focus:outline-hidden focus:border-primary-500"
                  @change="setEditorBlock"
                >
                  <option value="p">Đoạn văn</option>
                  <option value="h2">Tiêu đề lớn</option>
                  <option value="h3">Tiêu đề nhỏ</option>
                  <option value="blockquote">Trích dẫn</option>
                </select>

                <span class="w-px h-6 bg-gray-200 mx-1"></span>

                <button type="button" class="editor-tool" title="In đậm" @click="runEditorCommand('bold')">
                  <i class="bi bi-type-bold"></i>
                </button>

                <button type="button" class="editor-tool" title="In nghiêng" @click="runEditorCommand('italic')">
                  <i class="bi bi-type-italic"></i>
                </button>

                <button type="button" class="editor-tool" title="Gạch chân" @click="runEditorCommand('underline')">
                  <i class="bi bi-type-underline"></i>
                </button>

                <button type="button" class="editor-tool" title="Chèn liên kết" @click="insertEditorLink">
                  <i class="bi bi-link-45deg"></i>
                </button>

                <span class="w-px h-6 bg-gray-200 mx-1"></span>

                <button type="button" class="editor-tool" title="Danh sách chấm" @click="runEditorCommand('insertUnorderedList')">
                  <i class="bi bi-list-ul"></i>
                </button>

                <button type="button" class="editor-tool" title="Danh sách số" @click="runEditorCommand('insertOrderedList')">
                  <i class="bi bi-list-ol"></i>
                </button>

                <button type="button" class="editor-tool" title="Căn trái" @click="runEditorCommand('justifyLeft')">
                  <i class="bi bi-text-left"></i>
                </button>

                <button type="button" class="editor-tool" title="Căn giữa" @click="runEditorCommand('justifyCenter')">
                  <i class="bi bi-text-center"></i>
                </button>

                <button type="button" class="editor-tool" title="Căn phải" @click="runEditorCommand('justifyRight')">
                  <i class="bi bi-text-right"></i>
                </button>

                <span class="w-px h-6 bg-gray-200 mx-1"></span>

                <button
                  type="button"
                  class="editor-tool text-primary-700"
                  title="Thêm ảnh vào nội dung"
                  :disabled="uploadingContentImage"
                  @click="openContentImagePicker"
                >
                  <i
                    :class="uploadingContentImage ? 'bi bi-arrow-clockwise animate-spin' : 'bi bi-image-fill'"
                  ></i>
                </button>

                <input
                  ref="contentImageInput"
                  type="file"
                  accept="image/*"
                  class="hidden"
                  @change="handleContentImageFile"
                />

                <button type="button" class="editor-tool" title="Hoàn tác" @click="runEditorCommand('undo')">
                  <i class="bi bi-arrow-counterclockwise"></i>
                </button>

                <button type="button" class="editor-tool" title="Làm lại" @click="runEditorCommand('redo')">
                  <i class="bi bi-arrow-clockwise"></i>
                </button>
              </div>

              <div
                ref="contentEditor"
                contenteditable="true"
                class="news-editor-content min-h-[260px] px-5 py-4 text-sm leading-7 text-gray-700 focus:outline-hidden"
                data-placeholder="Nhập nội dung chi tiết bài viết..."
                @input="syncModelFromEditor"
              ></div>
            </div>
          </div>

          <div class="flex gap-3 pt-4 border-t">
            <button
              type="button"
              @click="showAddNewsModal = false"
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-600 hover:bg-gray-50 text-sm transition"
            >
              Hủy
            </button>

            <button
              type="submit"
              :disabled="
                savingNews ||
                uploadingImage ||
                categories.length === 0
              "
              class="flex-1 py-3 bg-primary-700 hover:bg-primary-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold rounded-xl text-sm shadow-sm transition"
            >
              <i
                v-if="savingNews"
                class="bi bi-arrow-clockwise animate-spin mr-2"
              ></i>

              {{
                savingNews
                  ? 'Đang lưu...'
                  : 'Lưu bài viết công bố'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>


    <div
      v-if="showCategoryModal"
      class="fixed inset-0 bg-black/55 backdrop-blur-xs z-60 flex items-center justify-center p-4 animate-fade-in"
    >
      <div
        class="bg-white rounded-3xl shadow-2xl max-w-2xl w-full max-h-[88vh] overflow-y-auto p-6 md:p-8 animate-fade-in-up"
      >
        <div
          class="flex justify-between items-center border-b pb-4"
        >
          <div>
            <h3
              class="text-2xl font-black text-gray-800"
            >
              Quản lý danh mục tin tức
            </h3>

            <p class="text-sm text-gray-400 mt-1">
              Thêm, chỉnh sửa hoặc xóa chuyên mục bài viết.
            </p>
          </div>

          <button
            type="button"
            @click="closeCategoryModal"
            class="text-gray-400 hover:text-gray-600 text-2xl"
          >
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form
          @submit.prevent="saveCategory"
          class="mt-6 bg-primary-50/60 border border-primary-100 rounded-2xl p-4"
        >
          <label
            for="category-name"
            class="block text-sm font-bold text-gray-700 mb-2"
          >
            {{
              isEditingCategory
                ? 'Cập nhật tên danh mục'
                : 'Tên danh mục mới'
            }}
          </label>

          <div
            class="flex flex-col sm:flex-row gap-3"
          >
            <input
              id="category-name"
              v-model="categoryForm.tenDanhMuc"
              type="text"
              maxlength="100"
              required
              placeholder="Ví dụ: Tin y tế"
              class="flex-1 px-4 py-3 rounded-xl border border-gray-200 focus:outline-hidden focus:border-primary-500 focus:ring-2 focus:ring-primary-100 bg-white"
            />

            <button
              type="submit"
              :disabled="savingCategory"
              class="px-5 py-3 rounded-xl bg-primary-700 hover:bg-primary-800 disabled:opacity-50 text-white font-bold text-sm transition"
            >
              <i
                v-if="savingCategory"
                class="bi bi-arrow-clockwise animate-spin mr-1"
              ></i>

              {{
                isEditingCategory
                  ? 'Cập nhật'
                  : 'Thêm danh mục'
              }}
            </button>

            <button
              v-if="isEditingCategory"
              type="button"
              @click="resetCategoryForm"
              class="px-5 py-3 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-600 font-bold text-sm transition"
            >
              Hủy sửa
            </button>
          </div>
        </form>

        <div class="mt-6">
          <div
            class="flex items-center justify-between mb-4"
          >
            <h4 class="font-black text-gray-800">
              Danh sách danh mục
            </h4>

            <span
              class="text-xs font-bold text-primary-700 bg-primary-50 px-3 py-1.5 rounded-full"
            >
              {{ categories.length }} danh mục
            </span>
          </div>

          <div
            v-if="loadingCategories"
            class="py-12 text-center text-gray-400"
          >
            <i
              class="bi bi-arrow-clockwise animate-spin text-2xl text-primary-700"
            ></i>

            <p class="mt-2 font-semibold">
              Đang tải danh mục...
            </p>
          </div>

          <div
            v-else-if="categories.length === 0"
            class="py-12 text-center bg-gray-50 rounded-2xl text-gray-400"
          >
            <i class="bi bi-tags text-3xl"></i>

            <p class="mt-2 font-semibold">
              Chưa có danh mục tin tức
            </p>
          </div>

          <div v-else class="space-y-3">
            <div
              v-for="category in categories"
              :key="category.id"
              class="flex items-center justify-between gap-4 border border-gray-100 rounded-2xl px-4 py-3 hover:border-primary-200 hover:bg-primary-50/30 transition-colors"
            >
              <div class="min-w-0">
                <p
                  class="font-bold text-gray-800 truncate"
                >
                  {{ category.tenDanhMuc }}
                </p>

                <p
                  class="text-xs text-gray-400 mt-0.5 truncate"
                >
                  Slug: {{ category.slug }}
                </p>
              </div>

              <div class="flex items-center gap-1">
                <button
                  type="button"
                  @click="editCategory(category)"
                  class="p-2 rounded-lg text-blue-600 hover:bg-blue-50 transition-colors"
                  title="Sửa danh mục"
                >
                  <i class="bi bi-pencil-fill"></i>
                </button>

                <button
                  type="button"
                  @click="deleteCategory(category)"
                  :disabled="
                    deletingCategoryId === category.id
                  "
                  class="p-2 rounded-lg text-rose-500 hover:bg-rose-50 disabled:opacity-50 transition-colors"
                  title="Xóa danh mục"
                >
                  <i
                    v-if="
                      deletingCategoryId === category.id
                    "
                    class="bi bi-arrow-clockwise animate-spin"
                  ></i>

                  <i
                    v-else
                    class="bi bi-trash"
                  ></i>
                </button>
              </div>
            </div>
          </div>
        </div>

        <div class="mt-6 pt-4 border-t">
          <button
            type="button"
            @click="closeCategoryModal"
            class="w-full py-3 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold text-sm transition"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.editor-tool {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 9px;
  color: #4b5563;
  transition: 0.2s ease;
}

.editor-tool:hover:not(:disabled) {
  background: #e0effe;
  color: #025ba1;
}

.editor-tool:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.news-editor-toolbar {
  overflow: visible;
}

.news-editor-content:empty::before {
  content: attr(data-placeholder);
  color: #9ca3af;
  pointer-events: none;
}

.news-editor-content :deep(h2) {
  font-size: 1.5rem;
  line-height: 2rem;
  font-weight: 800;
  color: #1f2937;
  margin: 1rem 0 0.5rem;
}

.news-editor-content :deep(h3) {
  font-size: 1.25rem;
  line-height: 1.75rem;
  font-weight: 800;
  color: #374151;
  margin: 0.9rem 0 0.4rem;
}

.news-editor-content :deep(p) {
  margin: 0.45rem 0;
}

.news-editor-content :deep(ul) {
  list-style: disc;
  padding-left: 1.5rem;
}

.news-editor-content :deep(ol) {
  list-style: decimal;
  padding-left: 1.5rem;
}

.news-editor-content :deep(blockquote) {
  border-left: 4px solid #0272c7;
  background: #f0f7ff;
  color: #025ba1;
  padding: 0.75rem 1rem;
  margin: 0.75rem 0;
  border-radius: 0 0.75rem 0.75rem 0;
}

.news-editor-content :deep(a) {
  color: #0272c7;
  text-decoration: underline;
}

.news-editor-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 0.75rem;
}
</style>
