<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from '../../services/api'

const route = useRoute()
const router = useRouter()

const fontSizeClass = 'text-base md:text-lg leading-relaxed'

const article = ref({})
const relatedArticles = ref([])

const currentId = computed(() => parseInt(route.params.id) || 1)

async function loadArticle() {
  try {
    const res = await axios.get(`/tin-tuc/${currentId.value}`)
    const item = res.data
    article.value = {
      id: item.id,
      image: item.anhDaiDien || '',
      title: item.tieuDe,
      category: item.danhMuc ? item.danhMuc.tenDanhMuc : 'Tin tức',
      author: 'Ban Biên Tập',
      date: item.ngayTao ? new Date(item.ngayTao).toLocaleDateString('vi-VN') : '',
      content: item.noiDung
    }
    
    // Load related/other articles
    const relatedRes = await axios.get(`/tin-tuc?size=6`)
    const list = Array.isArray(relatedRes.data) ? relatedRes.data : (relatedRes.data?.content || [])
    relatedArticles.value = list
      .filter(a => a.id !== item.id)
      .slice(0, 5)
      .map(r => ({
        id: r.id,
        image: r.anhDaiDien || '',
        title: r.tieuDe,
        category: r.danhMuc ? r.danhMuc.tenDanhMuc : 'Tin tức',
        date: r.ngayTao ? new Date(r.ngayTao).toLocaleDateString('vi-VN') : ''
      }))
  } catch (err) {
    console.error('Không tải được bài viết', err)
  }
}

onMounted(() => {
  loadArticle()
})

watch(currentId, () => {
  loadArticle()
})
</script>

<template>
  <div class="bg-gray-50 min-h-[calc(100vh-140px)] pb-16 overflow-x-hidden">
    <div class="max-w-7xl mx-auto px-3 sm:px-6 lg:px-8 py-6 sm:py-8 animate-fade-in">
      <!-- Back Link -->
      <RouterLink
        to="/tin-tuc"
        class="inline-flex items-center gap-1.5 sm:gap-2 text-primary-700 font-bold text-sm sm:text-base hover:underline mb-4 sm:mb-6 transition"
      >
        <i class="bi bi-arrow-left text-base sm:text-lg"></i> Quay lại danh sách tin tức
      </RouterLink>

      <!-- 2-Column Layout: Main Content (Left) & Related Articles (Right) -->
      <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 sm:gap-8 items-start">
        
        <!-- ==================== CỘT TRÁI: NỘI DUNG CHI TIẾT ==================== -->
        <main class="lg:col-span-8 bg-white rounded-2xl sm:rounded-3xl p-4 sm:p-6 md:p-8 border border-gray-100 shadow-sm space-y-4 sm:space-y-6">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <span class="px-3 py-0.5 sm:px-3.5 sm:py-1 bg-primary-100 text-primary-700 font-bold rounded-full text-xs sm:text-sm">
              {{ article.category }}
            </span>
          </div>

          <h1 class="text-xl sm:text-2xl md:text-3xl lg:text-4xl font-extrabold text-gray-800 leading-snug sm:leading-tight">
            {{ article.title }}
          </h1>

          <div class="flex items-center gap-4 sm:gap-6 text-xs sm:text-sm text-gray-400 font-semibold border-b border-gray-100 pb-3 sm:pb-4">
            <span><i class="bi bi-calendar3 text-primary-600 mr-1.5"></i> Ngày: {{ article.date }}</span>
          </div>

          <!-- Article Main Image -->
          <div v-if="article.image" class="rounded-xl sm:rounded-2xl overflow-hidden max-h-[460px] bg-gray-100">
            <img
              :src="article.image"
              :alt="article.title"
              class="w-full h-full object-cover"
            />
          </div>

          <!-- Article Content -->
          <div
            class="text-gray-700 space-y-4 pt-2 text-justify ProseMirror leading-relaxed text-sm sm:text-base md:text-lg"
            v-html="article.content"
          >
          </div>
        </main>

        <!-- ==================== CỘT PHẢI: BÀI VIẾT LIÊN QUAN ==================== -->
        <aside class="lg:col-span-4 space-y-4 sm:space-y-6 lg:sticky lg:top-24">
          <div class="bg-white rounded-2xl sm:rounded-3xl p-4 sm:p-6 border border-gray-100 shadow-sm space-y-4 sm:space-y-5">
            <h3 class="text-lg sm:text-xl font-bold text-gray-800 flex items-center gap-2 border-b border-gray-100 pb-3">
              <i class="bi bi-newspaper text-primary-600"></i>
              Bài viết liên quan
            </h3>

            <div v-if="relatedArticles.length > 0" class="space-y-3 sm:space-y-4 divide-y divide-gray-50">
              <RouterLink
                v-for="(item, idx) in relatedArticles"
                :key="item.id"
                :to="`/tin-tuc/${item.id}`"
                class="pt-3 sm:pt-4 first:pt-0 flex gap-3 group cursor-pointer transition"
              >
                <!-- Thumbnail -->
                <div class="w-16 h-16 sm:w-20 sm:h-20 rounded-xl bg-gray-100 overflow-hidden flex-shrink-0 border border-gray-100">
                  <img
                    v-if="item.image"
                    :src="item.image"
                    :alt="item.title"
                    class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                  />
                  <div v-else class="w-full h-full flex items-center justify-center text-gray-300">
                    <i class="bi bi-image text-xl sm:text-2xl"></i>
                  </div>
                </div>

                <!-- Info -->
                <div class="flex flex-col justify-between min-w-0 flex-1">
                  <div>
                    <span class="text-[11px] sm:text-xs text-primary-700 font-bold line-clamp-1">{{ item.category }}</span>
                    <h4 class="text-xs sm:text-sm font-bold text-gray-800 mt-0.5 sm:mt-1 leading-snug line-clamp-2 group-hover:text-primary-700 transition-colors">
                      {{ item.title }}
                    </h4>
                  </div>
                  <span class="text-[11px] sm:text-xs text-gray-400 mt-1 flex items-center gap-1">
                    <i class="bi bi-calendar3 text-[11px]"></i> {{ item.date }}
                  </span>
                </div>
              </RouterLink>
            </div>

            <div v-else class="text-center py-6 text-gray-400 text-xs sm:text-sm">
              Không có bài viết liên quan.
            </div>
          </div>
        </aside>

      </div>
    </div>
  </div>
</template>
