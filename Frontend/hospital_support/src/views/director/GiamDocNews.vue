<script setup>
import { ref } from 'vue'
import axios from 'axios'
import TrinhSoanThao from '../../components/TrinhSoanThao.vue'

const props = defineProps({
  newsList: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['refresh-news'])

const showAddNewsModal = ref(false)
const isEditingNews = ref(false)
const newsForm = ref({
  id: null,
  title: '',
  content: '',
  category: 'Sự kiện',
  image: '',
  ghim: false,
  author: 'Phòng Ban Giám Đốc',
  date: ''
})

function openAddNewsModal() {
  isEditingNews.value = false
  newsForm.value = {
    id: null,
    title: '',
    content: '',
    category: 'Sự kiện',
    image: '',
    ghim: false,
    author: 'Phòng Ban Giám Đốc',
    date: ''
  }
  showAddNewsModal.value = true
}

function openEditNewsModal(item) {
  isEditingNews.value = true
  newsForm.value = { 
    id: item.id,
    title: item.title,
    content: item.content,
    category: item.category,
    image: item.image,
    ghim: item.ghim || false,
    author: item.author,
    date: item.date
  }
  showAddNewsModal.value = true
}

async function handleNewsImageFile(event) {
  const file = event.target.files[0]
  if (file) {
    const formData = new FormData()
    formData.append('file', file)
    try {
      const response = await axios.post('http://localhost:8080/api/tin-tuc/upload', formData, {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      })
      if (response.data && response.data.url) {
        newsForm.value.image = response.data.url
      }
    } catch (error) {
      console.error('Lỗi khi tải ảnh tin tức lên server:', error)
      alert('Không thể tải ảnh tin tức lên server! Vui lòng thử lại.')
    }
  }
}

async function saveNews() {
  const f = newsForm.value
  if (!f.title || !f.content) {
    alert('Vui lòng điền đầy đủ tiêu đề và nội dung tin tức!')
    return
  }

  const payload = {
    id: f.id,
    title: f.title,
    content: f.content,
    category: f.category,
    image: f.image,
    ghim: f.ghim || false
  }

  try {
    await axios.post('http://localhost:8080/api/tin-tuc', payload)
    emit('refresh-news')
    showAddNewsModal.value = false
    alert(isEditingNews.value ? 'Đã cập nhật bài viết thành công!' : 'Đã tạo bài viết tin tức mới thành công!')
  } catch (error) {
    console.error('Lỗi khi lưu bài viết:', error)
    alert('Lỗi khi lưu bài viết! Vui lòng thử lại.')
  }
}

async function deleteNews(id) {
  if (confirm('Bác có chắc chắn muốn xóa bài viết tin tức này không?')) {
    try {
      await axios.delete(`http://localhost:8080/api/tin-tuc/${id}`)
      emit('refresh-news')
      alert('Đã xóa bài viết thành công.')
    } catch (error) {
      console.error('Lỗi khi xóa bài viết:', error)
      alert('Lỗi khi xóa bài viết! Vui lòng thử lại.')
    }
  }
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div class="flex justify-between items-center">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Cổng thông tin báo chí & Tin tức</h2>
        <p class="text-sm text-gray-400">Xuất bản các hoạt động y khoa, cảnh báo dịch bệnh và cẩm nang chăm sóc sức khỏe.</p>
      </div>
      <button 
        @click="openAddNewsModal"
        class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1 shadow-sm"
      >
        <i class="bi bi-pencil-square"></i> Viết tin bài mới
      </button>
    </div>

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

    <!-- ==================== WRITE/EDIT NEWS MODAL ==================== -->
    <div v-if="showAddNewsModal" class="fixed inset-0 bg-black/55 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-3xl w-full max-h-[90vh] overflow-y-auto p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="flex justify-between items-center border-b pb-4">
          <h3 class="text-2xl font-black text-gray-800">
            {{ isEditingNews ? 'Chỉnh Sửa Bài Viết Tin Tức' : 'Viết Bài Tin Tức Mới' }}
          </h3>
          <button @click="showAddNewsModal = false" class="text-gray-400 hover:text-gray-600 text-2xl">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form @submit.prevent="saveNews" class="space-y-4 text-sm">
          <div class="grid grid-cols-1 md:grid-cols-12 gap-4">
            <div class="md:col-span-8">
              <label for="news-title" class="block text-sm font-semibold text-gray-700 mb-1.5">Tiêu đề bài viết</label>
              <input 
                id="news-title"
                v-model="newsForm.title" 
                type="text" 
                required 
                placeholder="Nhập tiêu đề tin tức..." 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              />
            </div>
            <div class="md:col-span-4">
              <label for="news-category" class="block text-sm font-semibold text-gray-700 mb-1.5">Chuyên mục</label>
              <select 
                id="news-category"
                v-model="newsForm.category" 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              >
                <option value="Sự kiện">Sự kiện</option>
                <option value="Y khoa">Y khoa</option>
                <option value="Hướng dẫn">Hướng dẫn</option>
                <option value="Dinh dưỡng">Dinh dưỡng</option>
              </select>
            </div>
          </div>

          <div class="flex items-center gap-2 py-1">
            <input 
              id="news-ghim"
              v-model="newsForm.ghim" 
              type="checkbox"
              class="w-4 h-4 text-purple-650 border-gray-300 rounded focus:ring-purple-500 cursor-pointer"
            />
            <label for="news-ghim" class="text-sm font-semibold text-gray-700 cursor-pointer select-none">
              Ghim bài viết này lên Trang chủ
            </label>
          </div>

          <div class="grid grid-cols-1 md:grid-cols-2 gap-4 items-end">
            <div>
              <label for="news-image" class="block text-sm font-semibold text-gray-700 mb-1.5">Ảnh bài viết (Nhập URL hoặc upload)</label>
              <input 
                id="news-image"
                v-model="newsForm.image" 
                type="text" 
                placeholder="https://..." 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none mb-1 text-xs"
              />
              <input type="file" @change="handleNewsImageFile" class="block w-full text-xs text-gray-500 file:mr-2 file:py-1 file:px-2 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-purple-50 file:text-purple-700 hover:file:bg-purple-100 cursor-pointer" accept="image/*" />
            </div>
            <div v-if="newsForm.image" class="h-24 overflow-hidden border rounded-2xl bg-gray-50 flex items-center justify-center">
              <img :src="newsForm.image" class="h-full object-cover rounded-xl" />
            </div>
          </div>

          <div>
            <label class="block text-sm font-semibold text-gray-700 mb-2">Nội dung chi tiết bài viết (Biên tập bằng Rich Text Editor CKEditor 5)</label>
            <TrinhSoanThao v-model="newsForm.content" />
          </div>

          <div class="flex gap-3 pt-4 border-t">
            <button 
              type="button" 
              @click="showAddNewsModal = false" 
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-650 hover:bg-gray-50 text-sm"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              class="flex-1 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-sm shadow"
            >
              Lưu bài viết công bố
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
