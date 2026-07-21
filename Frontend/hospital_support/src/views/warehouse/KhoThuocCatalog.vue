<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})

const searchQuery = ref('')

const filteredStock = computed(() => {
  return props.stock.filter(item =>
    item.tenThuoc
      ?.toLowerCase()
      .includes(searchQuery.value.toLowerCase())
  )
})
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-gray-800">
          Tồn kho dược phẩm thực tế
        </h2>

        <p class="text-sm text-gray-400">
          Theo dõi tồn kho và các lô thuốc trong kho.
        </p>
      </div>

      <div class="relative w-72">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Tìm tên thuốc..."
          class="w-full pl-9 pr-3 py-2 rounded-xl border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200"
        />

        <i class="bi bi-search absolute left-3 top-2.5 text-gray-400"></i>
      </div>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">

      <div class="overflow-x-auto">

        <table class="w-full text-left border-collapse text-sm">

          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">

              <th class="py-3 px-6">Tên thuốc</th>

              <th class="py-3 px-6">Số lô</th>

              <th class="py-3 px-6 text-center">SL Nhập</th>

              <th class="py-3 px-6 text-center">SL Còn</th>

              <th class="py-3 px-6">Đơn vị</th>

              <th class="py-3 px-6">Giá nhập</th>

              <th class="py-3 px-6">Ngày nhập</th>

              <th class="py-3 px-6">Hạn sử dụng</th>

              <th class="py-3 px-6 text-center">Trạng thái</th>

            </tr>
          </thead>

          <tbody class="divide-y divide-gray-100">

            <tr
              v-for="item in filteredStock"
              :key="item.id"
              class="hover:bg-gray-50"
            >

              <td class="py-4 px-6 font-bold text-gray-800">
                {{ item.tenThuoc }}
              </td>

              <td class="py-4 px-6 font-mono text-blue-700">
                {{ item.soLo }}
              </td>

              <td class="py-4 px-6 text-center font-bold">
                {{ item.soLuongNhap }}
              </td>

              <td class="py-4 px-6 text-center text-green-700 font-bold">
                {{ item.soLuongConLai }}
              </td>

              <td class="py-4 px-6">
                {{ item.donViTinh }}
              </td>

              <td class="py-4 px-6">
                {{ Number(item.donGiaNhap || 0).toLocaleString() }} đ
              </td>

              <td class="py-4 px-6">
                {{ item.ngayNhap }}
              </td>

              <td class="py-4 px-6">
                {{ item.hanSuDung }}
              </td>

              <td class="py-4 px-6 text-center">

                <span
                  class="px-3 py-1 rounded-full text-xs font-bold"
                 :class="{
  'bg-green-100 text-green-700': item.trangThai === 'HOAT_DONG',

  'bg-orange-100 text-orange-700': item.trangThai === 'SAP_HET',

  'bg-yellow-100 text-yellow-700': item.trangThai === 'HET_HANG',

  'bg-red-100 text-red-700': item.trangThai === 'HET_HAN',

  'bg-gray-100 text-gray-700': item.trangThai === 'DA_XUAT'
}"
                >
                  {{ item.trangThai }}
                </span>

              </td>

            </tr>

            <tr v-if="filteredStock.length === 0">

              <td
                colspan="9"
                class="text-center py-8 text-gray-400"
              >
                Không có dữ liệu thuốc.
              </td>

            </tr>

          </tbody>

        </table>

      </div>

    </div>

  </div>
</template>