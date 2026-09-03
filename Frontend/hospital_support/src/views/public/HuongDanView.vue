<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import axios from '../../services/api'

const searchQuery = ref('')
const expandedGuide = ref(null)

const guides = ref([])

async function loadGuides() {
  try {
    const res = await axios.get(`/huong-dan?search=${encodeURIComponent(searchQuery.value)}`)
    guides.value = res.data.map(item => ({
      id: item.id,
      category: item.danhMuc ? item.danhMuc.tenDanhMuc : 'Hướng dẫn',
      title: item.tieuDe,
      content: item.noiDung
    }))
  } catch (err) {
    console.error(err)
  }
}

onMounted(() => {
  loadGuides()
})

watch(searchQuery, () => {
  loadGuides()
})

const filteredGuides = computed(() => {
  return guides.value
})

function toggleGuide(id) {
  if (expandedGuide.value === id) {
    expandedGuide.value = null
  } else {
    expandedGuide.value = id
  }
}
</script>

<template>
  <div class="min-h-[calc(100vh-140px)] bg-slate-50 pb-12 sm:pb-16">
    <div class="mx-auto max-w-5xl px-4 pt-6 sm:px-6 sm:pt-8">
      <h1 class="text-2xl font-bold tracking-tight text-slate-800">Hướng dẫn cho bệnh nhân</h1>
      <p class="mt-2 text-sm leading-6 text-slate-500">Tìm thông tin cần thiết cho quá trình khám và điều trị.</p>

      <section aria-label="Tìm kiếm hướng dẫn" class="mt-5 rounded-2xl border border-slate-200 bg-white p-4 sm:mt-6 sm:p-5">
        <label for="search-guide-input" class="sr-only">Tìm kiếm hướng dẫn</label>
        <div class="relative">
          <i class="bi bi-search pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-slate-400" aria-hidden="true"></i>
          <input id="search-guide-input" v-model="searchQuery" type="search" placeholder="Tìm hướng dẫn: đặt lịch, thanh toán, bảo hiểm…" class="w-full rounded-xl border border-slate-200 bg-slate-50 py-3 pl-11 pr-4 text-sm text-slate-800 placeholder:text-slate-400 focus:border-primary-600 focus:bg-white focus:outline-hidden focus:ring-2 focus:ring-primary-100" />
        </div>
      </section>

      <div class="mb-3 mt-6 flex items-center justify-between gap-3">
        <h2 class="text-base font-semibold text-slate-800">{{ searchQuery ? 'Kết quả tìm kiếm' : 'Các hướng dẫn' }}</h2>
        <span class="text-xs text-slate-500" aria-live="polite">{{ filteredGuides.length }} hướng dẫn</span>
      </div>

      <div v-if="filteredGuides.length" class="overflow-hidden rounded-2xl border border-slate-200 bg-white divide-y divide-slate-100">
        <article v-for="guide in filteredGuides" :key="guide.id">
          <h3>
            <button :id="`guide-trigger-${guide.id}`" type="button" @click="toggleGuide(guide.id)" :aria-expanded="expandedGuide === guide.id" :aria-controls="`guide-content-${guide.id}`" class="flex w-full items-center gap-3 p-4 text-left transition-colors hover:bg-slate-50 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary-600 sm:gap-4 sm:p-5" :class="expandedGuide === guide.id ? 'bg-primary-50/40' : ''">
              <span class="flex size-10 shrink-0 items-center justify-center rounded-xl bg-primary-50 text-primary-700" aria-hidden="true"><i class="bi bi-journal-text text-lg"></i></span>
              <span class="min-w-0 flex-1">
                <span class="mb-1 block text-xs font-medium text-slate-500">{{ guide.category }}</span>
                <span class="block text-sm font-semibold leading-6 text-slate-800 sm:text-base">{{ guide.title }}</span>
              </span>
              <i class="bi bi-chevron-down shrink-0 text-sm text-slate-400 transition-transform" :class="expandedGuide === guide.id ? 'rotate-180 text-primary-700' : ''" aria-hidden="true"></i>
            </button>
          </h3>
          <div :id="`guide-content-${guide.id}`" v-show="expandedGuide === guide.id" role="region" :aria-labelledby="`guide-trigger-${guide.id}`" class="border-t border-slate-100 px-4 py-5 sm:pl-19 sm:pr-6">
            <p class="whitespace-pre-wrap break-words text-sm leading-7 text-slate-600">{{ guide.content || 'Nội dung hướng dẫn đang được cập nhật.' }}</p>
          </div>
        </article>
      </div>
      <div v-else class="rounded-2xl border border-dashed border-slate-200 bg-white px-5 py-12 text-center">
        <i class="bi bi-search text-3xl text-slate-300" aria-hidden="true"></i>
        <p class="mt-3 text-sm font-semibold text-slate-700">{{ searchQuery ? 'Không tìm thấy hướng dẫn phù hợp' : 'Hướng dẫn đang được cập nhật' }}</p>
        <p v-if="searchQuery" class="mt-2 text-sm text-slate-500">Thử từ khóa ngắn hơn hoặc tìm theo chủ đề khác.</p>
        <button v-if="searchQuery" type="button" @click="searchQuery = ''" class="mt-4 text-sm font-semibold text-primary-700 hover:underline">Xóa tìm kiếm</button>
      </div>

      <div class="mt-6 flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-4 sm:flex-row sm:items-center sm:justify-between sm:p-5">
        <div><h2 class="text-sm font-semibold text-slate-800">Bạn cần hỗ trợ thêm?</h2><p class="mt-1 text-sm text-slate-500">Gửi câu hỏi để bệnh viện hỗ trợ bạn.</p></div>
        <RouterLink to="/lien-he" class="inline-flex items-center justify-center gap-2 self-start rounded-xl border border-primary-200 bg-primary-50 px-4 py-2.5 text-sm font-semibold text-primary-700 transition-colors hover:bg-primary-100 sm:shrink-0">Liên hệ bệnh viện <i class="bi bi-arrow-right" aria-hidden="true"></i></RouterLink>
      </div>
    </div>
  </div>
</template>
