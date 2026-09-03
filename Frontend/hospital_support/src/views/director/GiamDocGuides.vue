<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { ref, onMounted, watch } from 'vue'
import axios from '../../services/api'

const API_DM_HUONGDAN = '/danh-muc-huong-dan'
const API_HUONGDAN = '/huong-dan'

const categories = ref([])
const guides = ref([])
const selectedCategory = ref(null)
const searchText = ref('')
const isLoadingCats = ref(false)
const isLoadingGuides = ref(false)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

function showToast(msg, type = 'success') {
  toast.value = {
    show: true,
    message: msg,
    type: type
  }
  setTimeout(() => {
    toast.value.show = false
  }, 3000)
}

const showCatModal = ref(false)
const isEditingCat = ref(false)
const catForm = ref({
  id: null,
  tenDanhMuc: '',
  thuTu: 0
})

const showGuideModal = ref(false)
const isEditingGuide = ref(false)
const guideForm = ref({
  id: null,
  tieuDe: '',
  noiDung: '',
  thuTu: 0,
  trangThai: 1, 
  danhMucId: null
})

async function loadCategories() {
  isLoadingCats.value = true
  try {
    const res = await axios.get(API_DM_HUONGDAN)
    categories.value = res.data || []
    if (categories.value.length > 0 && !selectedCategory.value) {
      selectedCategory.value = categories.value[0]
    }
  } catch (err) {
    console.error(err)
    showToast('Không thể tải danh mục hướng dẫn!', 'error')
  } finally {
    isLoadingCats.value = false
  }
}

async function loadGuides() {
  isLoadingGuides.value = true
  try {
    const params = {}
    if (selectedCategory.value && selectedCategory.value.id !== 'all') {
      params.categoryId = selectedCategory.value.id
    }
    if (searchText.value.trim()) {
      params.search = searchText.value.trim()
    }
    const res = await axios.get(API_HUONGDAN, { params })
    guides.value = res.data || []
  } catch (err) {
    console.error(err)
    showToast('Không thể tải danh sách bài hướng dẫn!', 'error')
  } finally {
    isLoadingGuides.value = false
  }
}

watch([selectedCategory, searchText], () => {
  loadGuides()
})

onMounted(() => {
  loadCategories()
})

async function saveCategory() {
  if (!catForm.value.tenDanhMuc.trim()) {
    showToast('Tên danh mục không được bỏ trống!', 'error')
    return
  }
  try {
    const payload = {
      tenDanhMuc: catForm.value.tenDanhMuc,
      thuTu: catForm.value.thuTu
    }
    if (isEditingCat.value) {
      await axios.put(`${API_DM_HUONGDAN}/${catForm.value.id}`, payload)
      showToast('Cập nhật danh mục thành công!')
    } else {
      const res = await axios.post(API_DM_HUONGDAN, payload)
      if (!selectedCategory.value) {
        selectedCategory.value = res.data
      }
      showToast('Thêm danh mục thành công!')
    }
    showCatModal.value = false
    loadCategories()
  } catch (err) {
    console.error(err)
    showToast('Lỗi khi lưu danh mục!', 'error')
  }
}

async function deleteCategory(id) {
  if (!await confirm('Bạn có chắc chắn muốn xóa danh mục này? Tất cả các bài hướng dẫn trong danh mục sẽ mất liên kết.')) {
    return
  }
  try {
    await axios.delete(`${API_DM_HUONGDAN}/${id}`)
    showToast('Xóa danh mục thành công!')
    if (selectedCategory.value && selectedCategory.value.id === id) {
      selectedCategory.value = null
    }
    loadCategories()
  } catch (err) {
    console.error(err)
    showToast('Lỗi khi xóa danh mục!', 'error')
  }
}

function openAddCatModal() {
  isEditingCat.value = false
  catForm.value = { id: null, tenDanhMuc: '', thuTu: 0 }
  showCatModal.value = true
}

function openEditCatModal(cat) {
  isEditingCat.value = true
  catForm.value = { id: cat.id, tenDanhMuc: cat.tenDanhMuc, thuTu: cat.thuTu }
  showCatModal.value = true
}

async function saveGuide() {
  if (!guideForm.value.tieuDe.trim() || !guideForm.value.noiDung.trim()) {
    showToast('Tiêu đề và nội dung bài hướng dẫn không được bỏ trống!', 'error')
    return
  }
  if (!guideForm.value.danhMucId) {
    showToast('Vui lòng chọn danh mục cho bài hướng dẫn!', 'error')
    return
  }
  try {
    const selectedCatObj = categories.value.find(c => c.id === guideForm.value.danhMucId)
    const payload = {
      tieuDe: guideForm.value.tieuDe,
      noiDung: guideForm.value.noiDung,
      thuTu: guideForm.value.thuTu,
      trangThai: guideForm.value.trangThai,
      danhMuc: selectedCatObj
    }
    if (isEditingGuide.value) {
      await axios.put(`${API_HUONGDAN}/${guideForm.value.id}`, payload)
      showToast('Cập nhật hướng dẫn thành công!')
    } else {
      await axios.post(API_HUONGDAN, payload)
      showToast('Thêm hướng dẫn thành công!')
    }
    showGuideModal.value = false
    loadGuides()
  } catch (err) {
    console.error(err)
    showToast('Lỗi khi lưu bài hướng dẫn!', 'error')
  }
}

async function deleteGuide(id) {
  if (!await confirm('Bạn có chắc chắn muốn xóa bài hướng dẫn này?')) {
    return
  }
  try {
    await axios.delete(`${API_HUONGDAN}/${id}`)
    showToast('Xóa hướng dẫn thành công!')
    loadGuides()
  } catch (err) {
    console.error(err)
    showToast('Lỗi khi xóa hướng dẫn!', 'error')
  }
}

function openAddGuideModal() {
  isEditingGuide.value = false
  guideForm.value = {
    id: null,
    tieuDe: '',
    noiDung: '',
    thuTu: 0,
    trangThai: 1,
    danhMucId: selectedCategory.value && selectedCategory.value.id !== 'all' ? selectedCategory.value.id : null
  }
  showGuideModal.value = true
}

function openEditGuideModal(guide) {
  isEditingGuide.value = true
  guideForm.value = {
    id: guide.id,
    tieuDe: guide.tieuDe,
    noiDung: guide.noiDung,
    thuTu: guide.thuTu,
    trangThai: guide.trangThai,
    danhMucId: guide.danhMuc ? guide.danhMuc.id : null
  }
  showGuideModal.value = true
}
</script>

<template>
  <div class="space-y-6">
    <transition name="fade">
      <div 
        v-if="toast.show" 
        class="fixed top-6 right-6 z-9999 max-w-sm bg-white border border-gray-100 shadow-2xl rounded-2xl p-4 flex items-start gap-3 border-l-4"
        :class="toast.type === 'error' ? 'border-l-rose-500' : 'border-l-primary-500'"
      >
        <span class="text-lg">{{ toast.type === 'error' ? '⚠️' : '✅' }}</span>
        <div>
          <h5 class="text-xs font-black text-gray-800 uppercase tracking-wider">Hệ thống</h5>
          <p class="text-xs font-semibold text-gray-500 mt-0.5">{{ toast.message }}</p>
        </div>
      </div>
    </transition>

    <!-- Tiêu đề trang -->
    <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-gray-800 flex items-center gap-2">
          <i class="bi bi-info-circle text-primary-600"></i>Quản lý quy trình & Hướng dẫn
        </h2>
        <p class="text-sm text-gray-400 mt-1">Viết quy trình khám bệnh, sơ cứu hoặc chỉ dẫn dịch vụ hỗ trợ cho bệnh nhân và nhân viên.</p>
      </div>
      <div class="flex gap-2">
        <button 
          @click="openAddCatModal" 
          class="px-4 py-2.5 bg-primary-50 hover:bg-primary-100 border border-primary-200 text-primary-700 font-bold text-xs rounded-xl shadow-xs transition flex items-center gap-1.5"
        >
          <i class="bi bi-tag-fill"></i>Thêm danh mục
        </button>
        <button 
          @click="openAddGuideModal" 
          class="px-5 py-2.5 bg-primary-700 hover:bg-primary-800 text-white font-bold text-xs rounded-xl shadow-xs transition flex items-center gap-1.5"
        >
          <i class="bi bi-file-earmark-plus"></i>Thêm bài viết
        </button>
      </div>
    </div>

    <!-- Nội dung 2 cột: Danh mục + Danh sách bài viết -->
    <div class="grid grid-cols-1 lg:grid-cols-4 gap-6">
      <div class="lg:col-span-1 bg-white border border-gray-100 rounded-2xl p-4 shadow-xs space-y-3">
        <div class="flex items-center justify-between px-2 border-b border-gray-100 pb-2">
          <h3 class="text-xs font-bold uppercase tracking-wider text-gray-400">Danh mục</h3>
          <span class="text-[10px] font-black bg-primary-50 text-primary-700 px-2 py-0.5 rounded-full border border-primary-100">{{ categories.length }}</span>
        </div>

        <div v-if="isLoadingCats" class="text-center py-6 text-xs text-gray-400">
          <i class="bi bi-arrow-clockwise animate-spin text-lg block mb-1 text-primary-600"></i> Đang tải...
        </div>

        <div class="space-y-1.5">
          <div 
            @click="selectedCategory = { id: 'all', tenDanhMuc: 'Tất cả hướng dẫn' }"
            class="p-3 rounded-xl text-xs font-bold transition cursor-pointer border"
            :class="selectedCategory?.id === 'all' 
              ? 'bg-primary-50 border-primary-300 text-primary-700 shadow-xs font-black'
              : 'bg-white border-transparent text-gray-600 hover:bg-gray-50 hover:border-gray-200'"
          >
            <i class="bi bi-grid-fill mr-2 text-primary-600"></i>Tất cả hướng dẫn
          </div>

          <div 
            v-for="cat in categories" 
            :key="cat.id"
            @click="selectedCategory = cat"
            class="group p-3 rounded-xl text-xs font-bold transition flex items-center justify-between cursor-pointer border"
            :class="selectedCategory?.id === cat.id 
              ? 'bg-primary-50 border-primary-300 text-primary-700 shadow-xs font-black'
              : 'bg-white border-transparent text-gray-600 hover:bg-gray-50 hover:border-gray-200'"
          >
            <div class="flex items-center gap-2 truncate">
              <i class="bi" :class="selectedCategory?.id === cat.id ? 'bi-folder-fill text-primary-600' : 'bi-folder text-gray-400 group-hover:text-primary-500'"></i>
              <span class="truncate">{{ cat.tenDanhMuc }}</span>
            </div>
            
            <div class="flex gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
              <button 
                @click.stop="openEditCatModal(cat)" 
                class="w-5 h-5 rounded-md flex items-center justify-center bg-white border border-gray-200 hover:bg-primary-50 text-gray-600 hover:text-primary-700 text-[10px] shadow-xs transition"
              >
                <i class="bi bi-pencil"></i>
              </button>
              <button 
                @click.stop="deleteCategory(cat.id)" 
                class="w-5 h-5 rounded-md flex items-center justify-center bg-rose-50 border border-rose-200 hover:bg-rose-100 text-rose-600 text-[10px] shadow-xs transition"
              >
                <i class="bi bi-trash"></i>
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="lg:col-span-3 bg-white border border-gray-100 rounded-2xl p-6 shadow-xs min-h-[400px] space-y-6">
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-100 pb-4">
          <div>
            <h3 class="text-sm font-black text-gray-800 flex items-center gap-2">
              <i class="bi bi-collection text-primary-600"></i>{{ selectedCategory?.tenDanhMuc || 'Tất cả hướng dẫn' }}
            </h3>
            <p class="text-xs text-gray-400 mt-0.5">Danh sách các tài liệu hướng dẫn quy trình thuộc danh mục.</p>
          </div>
          <div class="relative w-full sm:w-64">
            <span class="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-gray-400">
              <i class="bi bi-search text-xs"></i>
            </span>
            <input 
              v-model="searchText"
              type="text" 
              placeholder="Tìm kiếm bài viết..." 
              class="w-full pl-8 pr-3 py-2 border border-gray-200 rounded-xl text-xs focus:outline-hidden focus:ring-1 focus:ring-primary-500 focus:border-primary-500"
            />
          </div>
        </div>

        <div v-if="isLoadingGuides" class="text-center py-16 text-xs text-gray-400">
          <i class="bi bi-arrow-clockwise animate-spin text-3xl block mb-2 text-primary-600"></i> Đang tải tài liệu hướng dẫn...
        </div>

        <div v-else-if="guides.length === 0" class="text-center py-16 border-2 border-dashed border-gray-100 rounded-2xl text-gray-400 italic">
          <i class="bi bi-journal-x text-4xl block mb-2 text-gray-300"></i>
          <span>Không tìm thấy bài viết hướng dẫn nào phù hợp.</span>
        </div>

        <div v-else class="space-y-4">
          <div 
            v-for="guide in guides" 
            :key="guide.id" 
            class="p-5 border border-gray-150 rounded-2xl bg-white hover:border-primary-300 hover:shadow-md transition duration-200"
          >
            <div class="flex items-start justify-between gap-3">
              <div>
                <span class="text-[10px] font-black bg-primary-50 text-primary-700 px-2.5 py-0.5 rounded-lg border border-primary-100 inline-block">
                  {{ guide.danhMuc ? guide.danhMuc.tenDanhMuc : 'Chưa phân mục' }}
                </span>
                <h4 class="text-sm font-black text-gray-800 mt-2 flex items-center gap-2">
                  {{ guide.tieuDe }}
                  <span v-if="Number(guide.trangThai) === 0" class="text-[10px] bg-amber-50 text-amber-700 border border-amber-200 font-bold px-1.5 py-0.5 rounded-sm">Nháp</span>
                </h4>
              </div>
              <div class="flex gap-1.5">
                <button 
                  @click="openEditGuideModal(guide)" 
                  class="w-8 h-8 rounded-lg bg-gray-50 border border-gray-200 text-gray-600 hover:bg-primary-50 hover:text-primary-700 transition flex items-center justify-center text-xs shadow-xs"
                  title="Chỉnh sửa bài viết"
                >
                  <i class="bi bi-pencil-fill"></i>
                </button>
                <button 
                  @click="deleteGuide(guide.id)" 
                  class="w-8 h-8 rounded-lg bg-gray-50 border border-gray-200 text-rose-600 hover:bg-rose-50 hover:text-rose-700 transition flex items-center justify-center text-xs shadow-xs"
                  title="Xóa bài viết"
                >
                  <i class="bi bi-trash-fill"></i>
                </button>
              </div>
            </div>
            
            <div class="mt-4 text-xs text-gray-700 whitespace-pre-wrap leading-relaxed bg-primary-50/30 p-4 border border-primary-100/60 rounded-xl">
              {{ guide.noiDung }}
            </div>
            
            <div class="mt-3 flex items-center justify-between text-[10px] text-gray-400 font-bold uppercase tracking-wider">
              <span>Độ ưu tiên: {{ guide.thuTu || 0 }}</span>
              <span>Mã bài: #{{ guide.id }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Danh mục -->
    <div v-if="showCatModal" class="fixed inset-0 z-10000 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
      <div class="bg-white rounded-2xl border border-gray-100 shadow-2xl p-6 max-w-sm w-full space-y-4 animate-scale-up">
        <div class="flex items-center justify-between border-b border-gray-100 pb-3">
          <h4 class="text-sm font-black text-gray-800">{{ isEditingCat ? 'Cập nhật danh mục' : 'Thêm danh mục mới' }}</h4>
          <button @click="showCatModal = false" class="text-gray-400 hover:text-gray-600 text-base">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>
        <div class="space-y-3">
          <div>
            <label class="text-xs font-bold text-gray-600 block mb-1">Tên danh mục</label>
            <input 
              v-model="catForm.tenDanhMuc" 
              type="text" 
              placeholder="Ví dụ: Quy trình khám Nội trú" 
              class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
            />
          </div>
          <div>
            <label class="text-xs font-bold text-gray-600 block mb-1">Số thứ tự hiển thị</label>
            <input 
              v-model.number="catForm.thuTu" 
              type="number" 
              class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
            />
          </div>
        </div>
        <div class="flex justify-end gap-2 pt-2 border-t border-gray-100">
          <button @click="showCatModal = false" class="px-4 py-2 bg-gray-100 text-gray-600 font-bold text-xs rounded-xl hover:bg-gray-200 transition">Hủy</button>
          <button @click="saveCategory" class="px-5 py-2 bg-primary-700 text-white font-bold text-xs rounded-xl shadow-xs hover:bg-primary-800 transition">Lưu lại</button>
        </div>
      </div>
    </div>

    <!-- Modal Hướng dẫn -->
    <div v-if="showGuideModal" class="fixed inset-0 z-10000 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs">
      <div class="bg-white rounded-2xl border border-gray-100 shadow-2xl p-6 max-w-2xl w-full space-y-4 animate-scale-up">
        <div class="flex items-center justify-between border-b border-gray-100 pb-3">
          <h4 class="text-sm font-black text-gray-800">{{ isEditingGuide ? 'Chỉnh sửa tài liệu hướng dẫn' : 'Thêm tài liệu hướng dẫn mới' }}</h4>
          <button @click="showGuideModal = false" class="text-gray-400 hover:text-gray-600 text-base">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <div class="space-y-3">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
            <div>
              <label class="text-xs font-bold text-gray-600 block mb-1">Tiêu đề bài hướng dẫn</label>
              <input 
                v-model="guideForm.tieuDe" 
                type="text" 
                placeholder="Ví dụ: Quy trình nộp viện phí qua thẻ" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
              />
            </div>
            
            <div>
              <label class="text-xs font-bold text-gray-600 block mb-1">Thuộc danh mục</label>
              <select 
                v-model="guideForm.danhMucId" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
              >
                <option :value="null">-- Chọn danh mục --</option>
                <option v-for="cat in categories" :key="cat.id" :value="cat.id">{{ cat.tenDanhMuc }}</option>
              </select>
            </div>
          </div>

          <div>
            <label class="text-xs font-bold text-gray-600 block mb-1">Nội dung chi tiết quy trình</label>
            <textarea 
              v-model="guideForm.noiDung" 
              placeholder="Mô tả các bước thực hiện chi tiết..." 
              rows="6" 
              class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
            ></textarea>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="text-xs font-bold text-gray-600 block mb-1">Thứ tự ưu tiên hiển thị</label>
              <input 
                v-model.number="guideForm.thuTu" 
                type="number" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
              />
            </div>

            <div>
              <label class="text-xs font-bold text-gray-600 block mb-1">Trạng thái công bố</label>
              <select 
                v-model.number="guideForm.trangThai" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-hidden"
              >
                <option :value="1">Công khai bài viết</option>
                <option :value="0">Lưu bản nháp</option>
              </select>
            </div>
          </div>
        </div>

        <div class="flex justify-end gap-2 pt-2 border-t border-gray-100">
          <button @click="showGuideModal = false" class="px-4 py-2 bg-gray-100 text-gray-600 font-bold text-xs rounded-xl hover:bg-gray-200 transition">Hủy</button>
          <button @click="saveGuide" class="px-5 py-2 bg-primary-700 text-white font-bold text-xs rounded-xl shadow-xs hover:bg-primary-800 transition">Lưu lại</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.animate-scale-up {
  animation: scaleUp 0.25s cubic-bezier(0.16, 1, 0.3, 1) forwards;
}
@keyframes scaleUp {
  from { transform: scale(0.95); opacity: 0; }
  to { transform: scale(1); opacity: 1; }
}
.fade-enter-active, .fade-leave-active {
  transition: opacity 0.3s;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
