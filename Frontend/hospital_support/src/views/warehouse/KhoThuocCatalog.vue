<script setup>
import { ref, computed } from 'vue'
import KhoThuocImport from './KhoThuocImport.vue'

const props = defineProps({
  stock: {
    type: Array,
    required: true
  },
  suppliers: {
    type: Array,
    default: () => []
  },
  medicines: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits([
  'view-history',
  'submit-import'
])

const searchQuery = ref('')
const showImportModal = ref(false)

const filteredStock = computed(() => {
  return props.stock.filter(item =>
    item.tenThuoc
      ?.toLowerCase()
      .includes(searchQuery.value.toLowerCase())
  )
})

function getStatus(item) {
  const khaDung = Number(item.soLuongKhaDung || 0)
  const toiThieu = Number(item.soLuongToiThieu || 0)

  if (khaDung <= 0) {
    return 'HET_HANG'
  }

  if (khaDung <= toiThieu) {
    return 'SAP_HET'
  }

  return 'HOAT_DONG'
}

function getStatusText(item) {
  const status = getStatus(item)

  if (status === 'HET_HANG') {
    return 'HẾT HÀNG'
  }

  if (status === 'SAP_HET') {
    return 'SẮP HẾT'
  }

  return 'ĐANG CÒN'
}

function viewImportHistory(item) {
  emit('view-history', item)
}

function onSubmitImport(payload) {
  emit('submit-import', payload)
  showImportModal.value = false
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <!-- HEADER -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">

      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Tồn kho dược phẩm thực tế
        </h2>

        <p class="text-sm text-gray-400">
          Theo dõi số lượng tồn kho và số lượng thuốc khả dụng.
        </p>
      </div>

      <!-- SEARCH AND ACTIONS -->
      <div class="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <!-- SEARCH -->
        <div class="relative w-64">
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Tìm tên thuốc..."
            class="w-full pl-9 pr-3 py-2 rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-primary-100 focus:border-primary-400 text-sm"
          />
          <i class="bi bi-search absolute left-3 top-2.5 text-gray-400"></i>
        </div>

        <!-- BTN NHẬP LÔ THUỐC -->
        <button
          @click="showImportModal = true"
          class="px-4 py-2 bg-primary-700 hover:bg-primary-800 text-white font-bold rounded-xl shadow-xs transition-all flex items-center justify-center gap-2 text-sm"
        >
          <i class="bi bi-plus-circle"></i>
          Nhập lô thuốc
        </button>
      </div>

    </div>


    <!-- TABLE -->
    <div class="bg-white rounded-3xl border border-gray-100 shadow-xs overflow-hidden">

      <div class="overflow-x-auto">

        <table class="w-full text-left border-collapse text-sm">

          <!-- HEADER TABLE -->
          <thead>

            <tr
              class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500"
            >

              <th class="py-3 px-6">
                Tên thuốc
              </th>

              <th class="py-3 px-6">
                Đơn vị
              </th>

              <th class="py-3 px-6 text-center">
                SL tồn
              </th>

              <th class="py-3 px-6 text-center">
                SL khả dụng
              </th>

              <th class="py-3 px-6 text-center">
                SL tối thiểu
              </th>

              <th class="py-3 px-6 text-center">
                Trạng thái
              </th>
<th class="py-3 px-6 text-center">
  Thao tác
</th>
            </tr>

          </thead>


          <!-- BODY -->
          <tbody class="divide-y divide-gray-100">

            <tr
              v-for="item in filteredStock"
              :key="item.id"
              class="hover:bg-gray-50"
            >

              <!-- TÊN THUỐC -->
              <td class="py-4 px-6 font-bold text-gray-800">
                {{ item.tenThuoc }}
              </td>


              <!-- ĐƠN VỊ -->
              <td class="py-4 px-6">
                {{ item.donViTinh }}
              </td>


              <!-- SL TỒN -->
              <td class="py-4 px-6 text-center font-bold text-gray-800">
                {{ Number(item.soLuongTon || 0).toLocaleString() }}
              </td>


              <!-- SL KHẢ DỤNG -->
              <td class="py-4 px-6 text-center font-bold text-green-700">
                {{ Number(item.soLuongKhaDung || 0).toLocaleString() }}
              </td>


              <!-- SL TỐI THIỂU -->
              <td class="py-4 px-6 text-center text-orange-600 font-bold">
                {{ Number(item.soLuongToiThieu || 0).toLocaleString() }}
              </td>


            <!-- TRẠNG THÁI -->
<td class="py-4 px-6 text-center whitespace-nowrap">

  <span
    class="inline-flex items-center px-3 py-1 rounded-full text-xs font-bold whitespace-nowrap"
    :class="{
      'bg-green-100 text-green-700':
        getStatus(item) === 'HOAT_DONG',

      'bg-orange-100 text-orange-700':
        getStatus(item) === 'SAP_HET',

      'bg-red-100 text-red-700':
        getStatus(item) === 'HET_HANG'
    }"
  >
    {{ getStatusText(item) }}
  </span>

</td>


<!-- XEM CHI TIẾT -->
<td class="py-4 px-6 text-center">
  <button
    @click="viewImportHistory(item)"
    class="px-3.5 py-1.5 rounded-xl bg-primary-50 hover:bg-primary-100 text-primary-700 border border-primary-100 font-bold text-xs transition shadow-xs"
  >
    <i class="bi bi-eye mr-1"></i>
    Chi tiết
  </button>
</td>
            </tr>


            <!-- KHÔNG CÓ DỮ LIỆU -->
            <tr v-if="filteredStock.length === 0">

              <td
                colspan="6"
                class="text-center py-8 text-gray-400"
              >
                Không có dữ liệu thuốc.
              </td>

            </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- POPUP NHẬP LÔ THUỐC MỚI (MODAL) -->
    <div
      v-if="showImportModal"
      class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4"
      @click.self="showImportModal = false"
    >
      <div class="bg-white rounded-3xl shadow-xl w-full max-w-xl max-h-[90vh] overflow-y-auto relative">
        <!-- Close Button -->
        <button
          @click="showImportModal = false"
          class="absolute right-6 top-6 w-10 h-10 rounded-full hover:bg-gray-100 text-gray-500 flex items-center justify-center z-10"
        >
          <i class="bi bi-x-lg"></i>
        </button>

        <div class="p-2">
          <KhoThuocImport
            :suppliers="suppliers"
            :stock="stock"
            :medicines="medicines"
            @submit-import="onSubmitImport"
          />
        </div>
      </div>
    </div>

  </div>
</template>