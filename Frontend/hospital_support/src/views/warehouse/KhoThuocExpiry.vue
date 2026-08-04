<script setup>
import axios from 'axios'
import { ref, computed, watch  } from 'vue'

const showDestroyModal = ref(false)
const emit = defineEmits(['refresh-stock'])


function openDestroyModal() {
    showDestroyModal.value = true
}

function closeDestroyModal() {
    showDestroyModal.value = false    
}

async function confirmDestroy() {

    if (!selectedMedicine.value) {
        alert("Vui lòng chọn thuốc!")
        return
    }

    if (destroyQuantity.value <= 0) {
        alert("Nhập số lượng hợp lệ!")
        return
    }

   if (destroyQuantity.value > selectedMedicine.value.soLuongTon) {
        alert("Số lượng hủy lớn hơn tồn kho!")
        return
    }

    try {

        const body = {
            loThuoc: {
                id: selectedMedicine.value.id
            },
            nhanVien: {
                id: 1
            },
               soLuongXuat: Number(destroyQuantity.value),
            lyDo: "HET_HAN",
            ghiChu: destroyNote.value
        }

        await axios.post(
            "http://localhost:8080/api/xuat-kho",
            body
        )

        alert("Xuất thuốc thành công")

        // Đóng modal
        closeDestroyModal()

        // Reset form
        selectedMedicine.value = null
        destroyQuantity.value = 0
        destroyNote.value = ''

        // 🔥 Báo Dashboard tải lại dữ liệu kho
        emit('refresh-stock')

    } catch (e) {

        console.error("Lỗi xuất thuốc:", e)

        alert(
            e.response?.data?.message ||
            "Xuất thuốc thất bại"
        )
    }
}



const filterType = ref('all')
const expiredFilter = ref('all')
const nearExpiryFilter = ref('6month')
const selectedMedicine = ref(null)
const destroyQuantity = ref(0)
const destroyNote = ref('')

watch(selectedMedicine, (value) => {
    console.log("ID:", value?.id)
    console.log("Tên thuốc:", value?.tenThuoc)
    console.log("HSD:", value?.hanSuDung)
    console.log("Số lượng:", value?.soLuongConLai)
// console.log("THUỐC ĐƯỢC CHỌN:", JSON.stringify(value, null, 2))

    console.log(value)
})

const filteredList = computed(() => {
  const today = new Date()

  return props.stock.filter(item => {
    const exp = new Date(item.hanSuDung)

    switch (filterType.value) {
      case 'expired':
        return exp <= today

      case '1month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 1)
        return exp > today && exp <= limit
      }

      case '3month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 3)
        return exp > today && exp <= limit
      }

      case '6month': {
        const limit = new Date()
        limit.setMonth(limit.getMonth() + 6)
        return exp > today && exp <= limit
      }

      default:
        return true
    }
  })
})

const props = defineProps({
  stock: {
    type: Array,
    required: true
  }
})
console.log(props.stock[0])
const expiredList = computed(() => {
  const today = new Date()

  return props.stock.filter(item => {
    const exp = new Date(item.hanSuDung)

    if (exp > today) return false

    if (expiredFilter.value === 'all') return true

    if (expiredFilter.value === '30day') {
      const before30 = new Date(today)
      before30.setDate(before30.getDate() - 30)
      return exp >= before30
    }

    if (expiredFilter.value === '90day') {
      const before90 = new Date(today)
      before90.setDate(before90.getDate() - 90)
      return exp >= before90
    }

    return true
  })
})
const formatDate = (date) =>
  new Date(date).toLocaleDateString('vi-VN')

const nearExpiryList = computed(() => {
  const today = new Date()

  return props.stock.filter(item => {
    const exp = new Date(item.hanSuDung)

    if (exp <= today) return false

    const limit = new Date(today)

    switch (nearExpiryFilter.value) {
      case '1month':
        limit.setMonth(limit.getMonth() + 1)
        break

      case '3month':
        limit.setMonth(limit.getMonth() + 3)
        break

      case '6month':
        limit.setMonth(limit.getMonth() + 6)
        break

      default:
        return true
    }

    return exp <= limit
  })
})
</script>

<template>
  <div class="space-y-6 animate-fade-in text-xs">



    <div>
      <h2 class="text-2xl font-black text-rose-800">Báo cáo thuốc hết hạn & Cận hạn sử dụng</h2>
      <p class="text-sm text-gray-400">Danh mục thuốc đã quá hạn sử dụng cần hủy bỏ và thuốc cận hạn dưới 6 tháng cần ưu tiên phân phối.</p>
    </div>

    <div class="grid grid-cols-1 md:grid-cols-2 gap-8">
      
      <!-- Hết hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-red-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-red-700 border-b pb-2 flex items-center justify-between border-red-50">
          <span>🚨 ĐÃ HẾT HẠN SỬ DỤNG</span>
          <span class="text-xs font-black px-2 py-0.5 bg-red-100 rounded text-red-800">
    Cần xử lý hủy
  </span>
          <button
            @click="openDestroyModal"
            class="px-3 py-1 rounded-lg bg-red-600 text-white text-xs hover:bg-red-700"
        >
            Xuất thuốc hủy
        </button>
        </h3>
         <select
        v-model="expiredFilter"
        class="border rounded-lg px-2 py-1 text-sm"
    >
        <option value="all">Tất cả</option>
        <option value="30day">30 ngày gần đây</option>
        <option value="90day">90 ngày gần đây</option>
    </select>

        <div class="divide-y divide-gray-50">

  <div
    v-for="med in expiredList"
    :key="med.id"
    class="py-5 flex justify-between items-center"
  >

    <!-- Bên trái -->
    <div>
      <h4 class="text-lg font-bold text-gray-800">
        Tên thuốc: {{ med.tenThuoc }}
      </h4>
    </div>

    <!-- Bên phải -->
    <div class="flex items-center gap-8">

      <span class="text-sm font-semibold text-red-600">
        HSD: {{ formatDate(med.hanSuDung) }}
      </span>

      <span class="text-sm text-red-500">
        Số lượng tồn kho:
        <b>{{ med.soLuongConLai }}</b>
      </span>

    </div>

  </div>

  <div
    v-if="expiredList.length === 0"
    class="py-8 text-center text-gray-400 italic"
  >
    Tuyệt vời! Hiện tại không có loại thuốc nào bị hết hạn sử dụng.
  </div>

</div>
      </div>

      <!-- Cận hạn sử dụng -->
      <div class="bg-white p-6 rounded-3xl border border-amber-100 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-amber-700 border-b pb-2 flex items-center justify-between border-amber-50">
          <span>⏳ CẬN HẠN SỬ DỤNG (DƯỚI 6 THÁNG)</span>
          <span class="text-xs font-black px-2 py-0.5 bg-amber-100 rounded text-amber-800">Ưu tiên xuất kê</span>
        </h3>
        <select
        v-model="nearExpiryFilter"
        class="border rounded-lg px-2 py-1 text-sm"
    >
        <option value="1month">1 tháng</option>
        <option value="3month">3 tháng</option>
        <option value="6month">6 tháng</option>
    </select>
        <div class="divide-y divide-gray-50">
          <div v-for="med in nearExpiryList" :key="med.id" class="py-3 flex justify-between items-center">
            <div>
              <h4 class="text-lg font-bold text-gray-800">{{ med.thuoc?.tenThuoc }}</h4>
              <p class="text-lg font-bold text-gray-800">Tên thuốc: {{  med.tenThuoc }}</p>
            </div>
            <div class="text-right">
              <span class="text-sm font-semibold text-orange-700">
                HSD:{{ formatDate(med.hanSuDung) }}
              </span>
</div>
<div>
              <span class="text-sm text-gray-500">
                Số lượng tồn kho: {{ med.soLuongConLai }} {{ med.donVi }}
              </span>
            </div>
          </div>

          <div v-if="nearExpiryList.length === 0" class="py-8 text-center text-gray-405 italic">
            Không có thuốc cận hạn sử dụng nào dưới 6 tháng.
          </div>
        </div>
      </div>

    </div>
  </div>



<div
    v-if="showDestroyModal"
    class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"
>

<div class="bg-white rounded-2xl w-[500px] p-6 space-y-5">

<h2 class="text-xl font-bold">
Xuất thuốc hủy
</h2>

<div>

<label>Tên thuốc</label>

<select v-model="selectedMedicine">
    <option
        v-for="item in expiredList"
        :key="item.id"
        :value="item"
    >
        {{ item.tenThuoc }}
    </option>
</select>

<!-- <pre>{{ selectedMedicine }}</pre> -->
</div>

<div
  v-if="selectedMedicine"
  class="mt-3 p-3 rounded-lg bg-blue-50 border border-blue-200"
>
    <p class="font-semibold">
        📦 Thuốc:
        {{ selectedMedicine.tenThuoc }}
    </p>

    <p>
        📋 Lô:
        {{ selectedMedicine.lots[0]?.soLo }}
    </p>

    <p>
        💊 Còn:
        {{ selectedMedicine.lots[0]?.soLuongConLai }}
        {{ selectedMedicine.donViTinh }}
    </p>
</div>


<div>

<label>Số lượng hủy</label>

<textarea
    v-model="destroyQuantity"
    class="w-full border rounded-lg p-2"
/>

</div>

<div>

<label>Ghi chú</label>

<textarea
    v-model="destroyNote"
    class="w-full border rounded-lg p-2"
/>

</div>

<div class="flex justify-end gap-3">

<button
class="px-4 py-2 rounded-lg border"
@click="closeDestroyModal"
>
Hủy
</button>

<button
    @click="confirmDestroy"
    class="px-4 py-2 rounded-lg bg-red-600 text-white"
>
    Xác nhận
</button>
</div>

</div>

</div>

</template>
