<script setup>
import { ref, onMounted, computed } from 'vue'
import axios from 'axios'
import KhoThuocCatalog from './KhoThuocCatalog.vue'
import KhoThuocExpiry from './KhoThuocExpiry.vue'
import KhoThuocProfile from './KhoThuocProfile.vue'

const activeMenu = ref('catalog') // catalog, import, classification, expiry
const stock = ref([])
const medicines = ref([])
const profile = ref({})
const currentUser = ref(null)
const employeeProfile = ref(null)

const avatarUrl = computed(() => {
  const path = employeeProfile.value?.anhNhanVien || currentUser.value?.anhNhanVien || currentUser.value?.avatar
  if (!path) return null
  if (path.startsWith('http')) return path
  return `${path}`
})
const API_THUOC = "/api/thuoc"
const API_NHAP = "/api/nhap-kho"
const selectedMedicine = ref(null)

function viewImportHistory(item) {
  console.log('THUỐC ĐƯỢC CHỌN:', item)

  selectedMedicine.value = item
}
// Chưa có API nhà cung cấp: để trống thay vì hiển thị dữ liệu giả.
const suppliers = ref([])

const stats = ref({
  totalItems: 0,
  totalQty: 0,
  nearExpiry: 0,
  expiredCount: 0
})

onMounted(async () => {
  const userJson = localStorage.getItem('currentUser')
  if (userJson) {
    currentUser.value = JSON.parse(userJson)
    if (currentUser.value?.id) {
      try {
        const res = await axios.get(`/api/bac-si/profile/${currentUser.value.id}`)
        employeeProfile.value = res.data
        console.log("Dashboard loaded employee profile:", employeeProfile.value)
      } catch (err) {
        console.error("Lỗi lấy hồ sơ nhân viên trong Dashboard:", err)
      }
    }
  }
  loadStock()
})

async function loadStock() {
  try {

    // Lấy danh sách thuốc + danh sách lô nhập
    const [thuocRes, nhapRes] = await Promise.all([
      axios.get(API_THUOC),
      axios.get(API_NHAP)
    ])

    console.log("THUOC DATA =", thuocRes.data)
    console.log("NHAP DATA =", nhapRes.data)

    const thuocList = thuocRes.data
    const loList = nhapRes.data
medicines.value = thuocList

console.log("MEDICINES =", medicines.value)

    medicines.value = thuocList

    stock.value = thuocList.map(thuoc => {

      // =========================
      // LẤY CÁC LÔ NHẬP CỦA THUỐC
      // =========================
      const lots = loList.filter(
        lo => Number(lo.thuoc?.id) === Number(thuoc.id)
      )

      console.log(
        "THUỐC:",
        thuoc.tenThuoc,
        "SỐ LÔ:",
        lots.length
      )


      // =========================
      // SỐ LƯỢNG TỒN
      // =========================
      const soLuongTon = Number(
        thuoc.soLuongTon ??
        thuoc.so_luong_ton ??
        0
      )


      // =========================
      // SỐ LƯỢNG KHẢ DỤNG
      // =========================
      const soLuongKhaDung = Number(
        thuoc.soLuongKhaDung ??
        thuoc.so_luong_kha_dung ??
        0
      )


      // =========================
      // SỐ LƯỢNG TỐI THIỂU
      // =========================
      const soLuongToiThieu = Number(
        thuoc.soLuongToiThieu ??
        thuoc.so_luong_toi_thieu ??
        0
      )


      // =========================
      // TRẠNG THÁI
      // =========================
      let trangThai = "HOAT_DONG"

      if (soLuongKhaDung <= 0) {

        trangThai = "HET_HANG"

      } else if (
        soLuongKhaDung <= soLuongToiThieu
      ) {

        trangThai = "SAP_HET"

      }


      // =========================
      // TRẢ VỀ THUỐC
      // =========================
      return {

        id: thuoc.id,

        tenThuoc:
          thuoc.tenThuoc ??
          thuoc.ten_thuoc,

        donViTinh:
          thuoc.donViTinh ??
          thuoc.don_vi_tinh,

        soLuongTon,

        soLuongKhaDung,

        soLuongToiThieu,

        trangThai,

        // ⭐ QUAN TRỌNG
        // Lưu danh sách lô nhập của riêng thuốc
        lots: lots

      }

    })


    console.log(
      "STOCK SAU KHI MAP =",
      stock.value
    )


    calculateStats()


  } catch (e) { 

    console.error(
      "Không tải được dữ liệu tồn kho thuốc",
      e
    )

  }
}
function calculateStats() {

  // Tổng số mặt hàng
  stats.value.totalItems = stock.value.length


  // Tổng số lượng tồn kho
  stats.value.totalQty = stock.value.reduce(
    (sum, item) =>
      sum + Number(item.soLuongTon || 0),
    0
  )


  // Hết hàng
  stats.value.expiredCount = stock.value.filter(
    item =>
      Number(item.soLuongKhaDung || 0) <= 0
  ).length


  // Sắp hết
  stats.value.nearExpiry = stock.value.filter(
    item => {

      const khaDung =
        Number(item.soLuongKhaDung || 0)

      const toiThieu =
        Number(item.soLuongToiThieu || 0)

      return (
        khaDung > 0 &&
        khaDung <= toiThieu
      )

    }
  ).length


  console.log("THỐNG KÊ =", stats.value)
}

function handleQuickRestock() {
  alert("Đã bỏ chức năng nhập nhanh.")
}

async function handleImportSubmit(f) {
    try {

<<<<<<< HEAD
        let thuoc = {}

        // Nếu chọn thuốc có sẵn
        if (f.medicineId) {

            thuoc = {
                id: f.medicineId
            }

        } else {

            // Nếu tự nhập thuốc mới
            thuoc = {
                tenThuoc: f.tenThuoc,
                donViTinh: f.donViTinh,
                donGia: f.donGiaNhap,
                soLuongToiThieu: 10
            }

        }

        const data = {

            thuoc,

            nhanVien: {
                id: 1
=======
        const data = {
            thuoc: {
                id: f.thuocId || null,
                tenThuoc: f.tenThuoc,
                donViTinh: f.donViTinh,
                donGia: f.donGiaBan,
                soLuongToiThieu: f.soLuongToiThieu !== undefined ? f.soLuongToiThieu : 10
            },

            nhanVien: {
                id: employeeProfile.value?.id || 26
>>>>>>> develop
            },

            soLo: f.soLo,
            soLuongNhap: f.soLuongNhap,
            donGiaNhap: f.donGiaNhap,
            hanSuDung: f.hanSuDung,
            trangThai: f.trangThai
        }

<<<<<<< HEAD
        console.log("DATA GỬI =", data)
console.log("f =", f)
console.log("thuoc =", thuoc)
console.log("data =", JSON.stringify(data, null, 2))
=======
        console.log("Submitting import batch data:", data)

>>>>>>> develop
        await axios.post(API_NHAP, data)

        await loadStock()

        alert("🎉 Nhập kho lô thuốc mới thành công!")

    } catch (e) {

        console.log(e)

        alert(e.response?.data?.message || e.message)

    }
} 

</script>

<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Brand/User Header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <div v-if="avatarUrl" class="w-10 h-10 rounded-full shadow-sm border border-amber-100 overflow-hidden bg-white flex-shrink-0">
            <img :src="avatarUrl" alt="Avatar" class="w-full h-full object-cover" />
          </div>
          <div v-else class="w-10 h-10 rounded-full shadow-sm border border-amber-100 bg-gradient-to-br from-amber-400 to-amber-600 flex items-center justify-center text-white text-base font-bold flex-shrink-0">
            {{ (employeeProfile?.hoTen || currentUser?.fullName || 'K').charAt(0).toUpperCase() }}
          </div>
          <div>
            <h4 class="text-sm font-bold text-gray-800">Kho Dược Phẩm</h4>
            <span class="text-xs font-bold text-amber-700 leading-tight">
              {{ employeeProfile?.hoTen || currentUser?.hoTen || currentUser?.fullName || 'Nguyễn Minh Nhựt' }}
            </span>
          </div>
        </div>

        <!-- Sidebar menu -->
        <nav class="space-y-1">
          <button 
            @click="activeMenu = 'catalog'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'catalog' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-box-seam text-lg"></i>
            Xem tồn kho thuốc
          </button>

          <!-- <button 
            @click="activeMenu = 'classification'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'classification' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-tags text-lg"></i>
            Phân loại thuốc
          </button> -->

          <button 
            @click="activeMenu = 'expiry'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'expiry' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar-x-fill text-lg text-rose-600"></i>
            Báo cáo & Lịch sử xuất
          </button>



          <button
  @click="activeMenu = 'profile'"
  class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
  :class="activeMenu === 'profile'
    ? 'bg-amber-50 text-amber-850 shadow-sm'
    : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
>
  <i class="bi bi-person-circle text-lg text-blue-600"></i>
  Hồ sơ cá nhân
</button>

        </nav>
      </div>


    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 p-6 md:p-8 overflow-y-auto">
      
      <!-- Statistics summary boxes customized for the warehouse keeper roles -->
      <div v-if="activeMenu === 'catalog'" class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        <div class="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
          <div>
            <span class="text-xs text-gray-400 font-bold uppercase">Tổng Số Mặt Hàng</span>
            <h4 class="text-2xl font-black text-amber-700 mt-1">{{ stats.totalItems }}</h4>
          </div>
          <span class="text-3xl">💊</span>
        </div>
        <div class="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between">
          <div>
            <span class="text-xs text-gray-400 font-bold uppercase">Tổng Tồn Kho</span>
            <h4 class="text-2xl font-black text-gray-800 mt-1">{{ stats.totalQty }}</h4>
          </div>
          <span class="text-3xl">📦</span>
        </div>
        <div class="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between"
             :class="stats.expiredCount > 0 ? 'bg-rose-50 border-rose-200' : ''">
          <div>
            <span class="text-xs text-gray-400 font-bold uppercase">Đã Hết Hạn</span>
            <h4 class="text-2xl font-black text-rose-600 mt-1">{{ stats.expiredCount }}</h4>
          </div>
          <span class="text-3xl">🚨</span>
        </div>
        <div class="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm flex items-center justify-between"
             :class="stats.nearExpiry > 0 ? 'bg-amber-50 border-amber-200' : ''">
          <div>
            <span class="text-xs text-gray-400 font-bold uppercase">Cận Hạn (6T)</span>
            <h4 class="text-2xl font-black text-amber-600 mt-1">{{ stats.nearExpiry }}</h4>
          </div>
          <span class="text-3xl">⏳</span>
        </div>
      </div>

      <!-- Render child components conditionals -->
      <KhoThuocCatalog 
        v-if="activeMenu === 'catalog'"
        :stock="stock"
        :suppliers="suppliers"
        :medicines="medicines"
        @quick-restock="handleQuickRestock"
        @view-history="viewImportHistory"
        @submit-import="handleImportSubmit"
      />
      <!-- <KhoThuocClassification 
        v-else-if="activeMenu === 'classification'"
        :stock="stock"
        @update-classification="handleUpdateClassification"
      /> -->
 <KhoThuocExpiry 
  v-else-if="activeMenu === 'expiry'"
  :stock="stock"
  @refresh-stock="loadStock"
/>


<KhoThuocProfile
    v-else-if="activeMenu === 'profile'"
    :profile="profile"
    :stock="stock"
/>
    </main>
    <!-- POPUP CHI TIẾT LỊCH SỬ NHẬP THUỐC -->
<div
  v-if="selectedMedicine"
  class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4"
  @click.self="selectedMedicine = null"
>

  <div
    class="bg-white rounded-3xl shadow-xl w-full max-w-5xl max-h-[90vh] overflow-hidden"
  >

    <!-- HEADER -->
    <div class="flex items-center justify-between px-6 py-5 border-b">

      <div>
        <h2 class="text-xl font-black text-gray-800">
          Lịch sử nhập thuốc
        </h2>

        <p class="text-sm text-gray-500 mt-1">
          {{ selectedMedicine.tenThuoc }}
        </p>
      </div>

      <button
        @click="selectedMedicine = null"
        class="w-10 h-10 rounded-full hover:bg-gray-100 text-gray-500"
      >
        <i class="bi bi-x-lg"></i>
      </button>

    </div>


    <!-- THÔNG TIN THUỐC -->
    <div class="p-6 bg-gray-50">

      <div class="grid grid-cols-2 md:grid-cols-4 gap-4">

        <div class="bg-white p-4 rounded-2xl">
          <p class="text-xs text-gray-400">
            Tên thuốc
          </p>

          <p class="font-bold text-gray-800 mt-1">
            {{ selectedMedicine.tenThuoc }}
          </p>
        </div>


        <div class="bg-white p-4 rounded-2xl">
          <p class="text-xs text-gray-400">
            Đơn vị
          </p>

          <p class="font-bold text-gray-800 mt-1">
            {{ selectedMedicine.donViTinh }}
          </p>
        </div>


        <div class="bg-white p-4 rounded-2xl">
          <p class="text-xs text-gray-400">
            Tổng SL tồn
          </p>

          <p class="font-bold text-green-600 mt-1">
            {{ Number(selectedMedicine.soLuongTon || 0).toLocaleString() }}
          </p>
        </div>


        <div class="bg-white p-4 rounded-2xl">
          <p class="text-xs text-gray-400">
            Số lô
          </p>

          <p class="font-bold text-blue-600 mt-1">
            {{ selectedMedicine.lots?.length || 0 }}
          </p>
        </div>

      </div>

    </div>


    <!-- DANH SÁCH LÔ -->
    <div class="p-6 overflow-y-auto max-h-[50vh]">

      <h3 class="font-black text-gray-800 mb-4">
        Chi tiết các lô nhập
      </h3>


      <div
        v-if="selectedMedicine.lots?.length"
        class="overflow-x-auto"
      >

        <table class="w-full text-sm">

          <thead>

            <tr class="bg-gray-50 text-gray-500 font-bold">

              <th class="px-4 py-3 text-left">
                Số lô
              </th>

              <th class="px-4 py-3 text-center">
                SL nhập
              </th>

              <th class="px-4 py-3 text-center">
                SL còn
              </th>

              <th class="px-4 py-3 text-right">
                Giá nhập
              </th>

              <th class="px-4 py-3">
                Ngày nhập
              </th>

              <th class="px-4 py-3">
                Hạn sử dụng
              </th>

              <th class="px-4 py-3 text-center">
                Trạng thái
              </th>

            </tr>

          </thead>


          <tbody class="divide-y">

            <tr
              v-for="lot in selectedMedicine.lots"
              :key="lot.id"
              class="hover:bg-gray-50"
            >

              <td class="px-4 py-4 font-bold text-blue-600">
                {{ lot.soLo }}
              </td>


              <td class="px-4 py-4 text-center">
                {{ Number(lot.soLuongNhap || 0).toLocaleString() }}
              </td>


              <td class="px-4 py-4 text-center font-bold text-green-600">
                {{ Number(lot.soLuongConLai || 0).toLocaleString() }}
              </td>


              <td class="px-4 py-4 text-right">
                {{ Number(lot.donGiaNhap || 0).toLocaleString() }} đ
              </td>


              <td class="px-4 py-4">
                {{ lot.ngayNhap || '-' }}
              </td>


              <td class="px-4 py-4">
                {{ lot.hanSuDung || '-' }}
              </td>


              <td class="px-4 py-4 text-center">

                <span
                  class="px-3 py-1 rounded-full text-xs font-bold"
                  :class="
                    lot.trangThai === 'HOAT_DONG'
                      ? 'bg-green-100 text-green-700'
                      : 'bg-red-100 text-red-700'
                  "
                >
                  {{ lot.trangThai }}
                </span>

              </td>

            </tr>

          </tbody>

        </table>

      </div>


      <!-- CHƯA CÓ LÔ -->
      <div
        v-else
        class="text-center py-10 text-gray-400"
      >

        <i class="bi bi-inbox text-4xl"></i>

        <p class="mt-3">
          Thuốc này chưa có lịch sử nhập kho.
        </p>

      </div>

    </div>


    <!-- FOOTER -->
    <div class="px-6 py-4 border-t flex justify-end">

      <button
        @click="selectedMedicine = null"
        class="px-5 py-2.5 rounded-xl bg-gray-100 text-gray-700 font-bold hover:bg-gray-200"
      >
        Đóng
      </button>

    </div>

  </div>

</div>
  </div>
</template>
