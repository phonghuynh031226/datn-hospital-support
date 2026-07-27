<!-- <script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  stock: {
    type: Array,
    default: () => []
  }
})
/* ==========================
        SEARCH + FILTER
========================== */
const keyword = ref("")
const filter = ref("all")
const sort = ref("newest")
/* ==========================
          MODAL
========================== */
const showModal = ref(false)
const selectedLot = ref(null)

function openDetail(item) {
  selectedLot.value = item
  showModal.value = true
}

function closeDetail() {
  showModal.value = false
  selectedLot.value = null
}
/* ==========================
          FORMAT
========================== */
function formatPrice(price) {
  return Number(price || 0).toLocaleString("vi-VN") + " đ"
}

function formatDate(date) {
  if (!date) return ""
  return new Date(date).toLocaleDateString("vi-VN")
}

/* ==========================
      STATUS DISPLAY
========================== */

function statusText(status) {

  switch (status) {
    case "HOAT_DONG":
      return "Hoạt động"
    case "SAP_HET_HAN":
      return "Sắp hết hạn"
    case "HET_HAN":
      return "Đã hết hạn"
    case "DA_HUY":
      return "Đã hủy"
    default:
      return status
  }

}

function statusColor(status) {

  switch (status) {
    case "HOAT_DONG":
      return "bg-green-100 text-green-700"
    case "SAP_HET_HAN":
      return "bg-yellow-100 text-yellow-700"
    case "HET_HAN":
      return "bg-red-100 text-red-700"
    case "DA_HUY":
      return "bg-gray-200 text-gray-700"
    default:
      return "bg-gray-100"
  }
}

/* ==========================
        FILTER DATA
========================== */

const history = computed(() => {
  let data = [...props.stock]
  // tìm kiếm
  if (keyword.value) {
    data = data.filter(item => {
      return (
        item.tenThuoc?.toLowerCase().includes(keyword.value.toLowerCase()) ||
        item.soLo?.toLowerCase().includes(keyword.value.toLowerCase())
      )
    })
  }

  // lọc thời gian

  const today = new Date()
  if (filter.value == "today") {
    data = data.filter(item => {
      return new Date(item.ngayNhap).toDateString()
        ==
        today.toDateString()
    })
  }

  if (filter.value == "month") {
    data = data.filter(item => {
      const d = new Date(item.ngayNhap)
      return (
        d.getMonth() == today.getMonth()
        &&
        d.getFullYear() == today.getFullYear()
      )
    })
  }

  // sắp xếp

  data.sort((a, b) => {
    if (sort.value == "newest") {
      return new Date(b.ngayNhap) - new Date(a.ngayNhap)
    }
    return new Date(a.ngayNhap) - new Date(b.ngayNhap)
  })
  return data
})

/* ==========================
        DASHBOARD
========================== */

const totalLots = computed(() => {
  return history.value.length

})

const totalQuantity = computed(() => {
  return history.value.reduce((s, x) => {
    return s + x.soLuongNhap
  }, 0)
})

const totalMoney = computed(() => {
  return history.value.reduce((s, x) => {
    return s + x.soLuongNhap * x.donGiaNhap
  }, 0)
})

const totalMedicine = computed(() => {
  const set = new Set()
  history.value.forEach(item => {
    set.add(item.tenThuoc)
  })
  return set.size
})

/* ==========================
        PAGINATION
========================== */

const page = ref(1)
const pageSize = ref(8)
const totalPages = computed(() => {

  return Math.ceil(history.value.length / pageSize.value) || 1
})

const pageData = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return history.value.slice(
    start,
    start + pageSize.value
  )
})

function nextPage() {

  if (page.value < totalPages.value) {
    page.value++
  }
}

function prevPage() {
  if (page.value > 1) {
    page.value--
  }
}

function goPage(number) {
  page.value = number
}

const pageNumbers = computed(() => {
  return Array.from(
    { length: totalPages.value },
    (_, i) => i + 1
  )
})
</script> -->

<!-- <template>
  <div class="bg-white rounded-3xl shadow-sm p-6"> -->

    <!-- Header -->
    <!-- <div class="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4 mb-6">

      <div>
        <h2 class="text-3xl font-bold text-gray-800">
          📋 Lịch sử nhập kho
        </h2>

        <p class="text-gray-500 mt-1">
          Theo dõi toàn bộ các lô thuốc đã nhập vào kho
        </p>
      </div>

      <div class="flex flex-wrap gap-3">

        <input v-model="keyword" type="text" placeholder="🔍 Tìm tên thuốc hoặc số lô..."
          class="border rounded-xl px-4 py-2 w-72 focus:ring-2 focus:ring-blue-300 outline-none" />

        <select v-model="filter" class="border rounded-xl px-4 py-2">
          <option value="all">Tất cả</option>
          <option value="today">Hôm nay</option>
          <option value="month">Tháng này</option>
        </select>

        <select v-model="sort" class="border rounded-xl px-4 py-2">
          <option value="newest">Mới nhất</option>
          <option value="oldest">Cũ nhất</option>
        </select>

      </div>

    </div> -->

    <!-- Dashboard -->
    <!-- <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-5 mb-7">

      <div class="rounded-2xl bg-blue-50 p-5">
        <div class="text-4xl mb-2">📦</div>

        <div class="text-gray-500">
          Tổng lô thuốc
        </div>

        <div class="text-3xl font-bold text-blue-600 mt-2">
          {{ totalLots }}
        </div>
      </div>

      <div class="rounded-2xl bg-green-50 p-5">
        <div class="text-4xl mb-2">💊</div>

        <div class="text-gray-500">
          Tổng loại thuốc
        </div>

        <div class="text-3xl font-bold text-green-600 mt-2">
          {{ totalMedicine }}
        </div>
      </div>

      <div class="rounded-2xl bg-yellow-50 p-5">
        <div class="text-4xl mb-2">📥</div>

        <div class="text-gray-500">
          Tổng số lượng nhập
        </div>

        <div class="text-3xl font-bold text-yellow-600 mt-2">
          {{ totalQuantity }}
        </div>
      </div>

      <div class="rounded-2xl bg-pink-50 p-5">
        <div class="text-4xl mb-2">💰</div>

        <div class="text-gray-500">
          Tổng giá trị nhập
        </div>

        <div class="text-3xl font-bold text-pink-600 mt-2">
          {{ formatPrice(totalMoney) }}
        </div>
      </div>

    </div> -->

    <!-- Table -->
    <!-- <div class="overflow-x-auto rounded-2xl border">

      <table class="min-w-full"> -->

        <!-- <thead class="bg-gray-100">

           <tr class="text-gray-700">

            <th class="px-4 py-3 text-left">
              ID
            </th>

            <th class="px-4 py-3 text-left">
              Tên thuốc
            </th>

            <th class="px-4 py-3 text-left">
              Số lô
            </th>

            <th class="px-4 py-3 text-center">
              SL nhập
            </th>

            <th class="px-4 py-3 text-center">
              SL còn
            </th>

            <th class="px-4 py-3 text-center">
              Giá nhập
            </th>

            <th class="px-4 py-3 text-center">
              Ngày nhập
            </th>

            <th class="px-4 py-3 text-center">
              HSD
            </th>

            <th class="px-4 py-3 text-center">
              Trạng thái
            </th>

            <th class="px-4 py-3 text-center">
              Thao tác
            </th>

          </tr> 

        </thead> -->

        <!-- <tbody>

          <tr v-for="item in pageData" :key="item.id" class="border-t hover:bg-blue-50 duration-200">

            <td class="px-4 py-4 font-bold text-blue-700">
              #{{ item.id }}
            </td>

            <td class="px-4 py-4 font-semibold">
              {{ item.tenThuoc }}
            </td>

            <td class="px-4 py-4 text-blue-600">
              {{ item.soLo }}
            </td>

            <td class="px-4 py-4 text-center">
              {{ item.soLuongNhap }}
            </td>

            <td class="px-4 py-4 text-center text-green-700 font-bold">
              {{ item.soLuongConLai }}
            </td>

            <td class="px-4 py-4 text-center">
              {{ formatPrice(item.donGiaNhap) }}
            </td>

            <td class="px-4 py-4 text-center">
              {{ formatDate(item.ngayNhap) }}
            </td>

            <td class="px-4 py-4 text-center">
              {{ formatDate(item.hanSuDung) }}
            </td>

            <td class="px-4 py-4 text-center">

              <span :class="[
                'px-3 py-1 rounded-full text-sm font-semibold',
                statusColor(item.trangThai)
              ]">
                {{ statusText(item.trangThai) }}
              </span>

            </td>

            <td class="px-4 py-4 text-center">

              <button @click="openDetail(item)" class="bg-blue-500 hover:bg-blue-600 text-white rounded-lg px-4 py-2">
                👁 Chi tiết
              </button>

            </td>

          </tr>

          <tr v-if="pageData.length == 0">

            <td colspan="10" class="py-12 text-center text-gray-400">
              Chưa có dữ liệu lịch sử nhập kho.
            </td>

          </tr>

        </tbody> -->

      <!-- </table> -->
      <!-- Pagination -->
      <!-- Modal -->

      <!-- <div v-if="showModal" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"> -->

        <!-- <div class="bg-white rounded-3xl w-[700px] max-w-[95%] shadow-2xl overflow-hidden">

          <!-- Header -->

          <!-- <div class="bg-blue-600 text-white px-6 py-4 flex justify-between items-center">

            <h2 class="text-xl font-bold">

              📦 Chi tiết lô thuốc

            </h2>

            <button @click="closeDetail" class="text-2xl">

              ✕

            </button>

          </div> -->

          <!-- Body -->
<!-- 
          <div class="p-6">

            <div class="grid grid-cols-2 gap-5">

              <div>

                <p class="text-gray-400">

                  ID lô

                </p>

                <h3 class="font-bold text-lg">

                  #{{ selectedLot.id }}

                </h3>

              </div>

              <div>

                <p class="text-gray-400">

                  Số lô

                </p>

                <h3 class="font-bold">

                  {{ selectedLot.soLo }}

                </h3>

              </div>

              <div>

                <p class="text-gray-400">

                  Tên thuốc

                </p>

                <h3 class="font-semibold">

                  {{ selectedLot.tenThuoc }}

                </h3>

              </div>

              <div>

                <p class="text-gray-400">

                  Đơn vị

                </p>
                <h3>
                  {{ selectedLot.donViTinh }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Số lượng nhập
                </p>
                <h3 class="font-bold text-blue-600">
                  {{ selectedLot.soLuongNhap }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Số lượng còn
                </p>
                <h3 class="font-bold text-green-600">
                  {{ selectedLot.soLuongConLai }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Đơn giá nhập
                </p>
                <h3>
                  {{ formatPrice(selectedLot.donGiaNhap) }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Ngày nhập
                </p>
                <h3>
                  {{ formatDate(selectedLot.ngayNhap) }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Hạn sử dụng
                </p>
                <h3>
                  {{ formatDate(selectedLot.hanSuDung) }}
                </h3>
              </div>
              <div>
                <p class="text-gray-400">
                  Trạng thái
                </p>
                <span :class="[
                  'px-3 py-1 rounded-full',
                  statusColor(selectedLot.trangThai)
                ]">
                  {{ statusText(selectedLot.trangThai) }}
                </span>
              </div>
            </div>
          </div> -->

          <!-- Footer -->

          <!-- <div class="bg-gray-50 px-6 py-4 flex justify-end gap-3">

            <button @click="closeDetail" class="bg-gray-500 hover:bg-gray-600 text-white px-5 py-2 rounded-xl">
              Đóng
            </button>
          </div> -->
        <!-- </div>
      </div> -->
      <!-- <div class="flex flex-col md:flex-row justify-between items-center mt-6 gap-4">
        <div class="text-gray-500 text-sm">
          Hiển thị
          <b>
            {{ history.length == 0 ? 0 : (page - 1) * pageSize + 1 }}
          </b>
          -
          <b>
            {{
              Math.min(page * pageSize, history.length)
            }}
          </b>
          trong
          <b>
            {{ history.length }}
          </b>
          lô thuốc
        </div>
        <div class="flex items-center gap-2">

          <button @click="prevPage" :disabled="page == 1"
            class="px-4 py-2 rounded-xl border hover:bg-gray-100 disabled:opacity-40">
            ◀
          </button>

          <button v-for="number in pageNumbers" :key="number" @click="goPage(number)" :class="[
            'w-10 h-10 rounded-xl',
            page == number
              ? 'bg-blue-600 text-white'
              : 'border hover:bg-gray-100'
          ]">
            {{ number }}
          </button>

          <button @click="nextPage" :disabled="page == totalPages"
            class="px-4 py-2 rounded-xl border hover:bg-gray-100 disabled:opacity-40">
            ▶
          </button>
        </div>
      </div> -->
    <!-- </div>
  </div> -->
<!-- </template> -->