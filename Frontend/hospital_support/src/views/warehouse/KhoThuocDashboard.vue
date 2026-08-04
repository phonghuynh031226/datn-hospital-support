ines<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
// Import components
import KhoThuocCatalog from './KhoThuocCatalog.vue'
import KhoThuocImport from './KhoThuocImport.vue'
 import KhoThuocExportHistory from './KhoThuocExportHistory.vue'
import KhoThuocExpiry from './KhoThuocExpiry.vue'
// import KhoThuocHistory from './KhoThuocHistory.vue'
import KhoThuocProfile from './KhoThuocProfile.vue'

const activeMenu = ref('catalog') // catalog, import, classification, expiry
const stock = ref([])
const medicines = ref([])
const profile = ref({})
const API_THUOC = "http://localhost:8080/api/thuoc"
const API_NHAP = "http://localhost:8080/api/nhap-kho"
// async function loadMedicines() {
//   try {
//     const res = await axios.get(API_THUOC)

//     console.log('DANH SÁCH THUỐC:', res.data)

//     stock.value = res.data

//   } catch (error) {
//     console.error('Lỗi lấy danh sách thuốc:', error)
//   }
// }

// onMounted(() => {
//   loadMedicines()
// })

// async function loadData() {
//   try {

//     // =========================
//     // LẤY DANH SÁCH THUỐC
//     // =========================
//     const thuocRes = await axios.get(API_THUOC)

//     console.log('DANH SÁCH THUỐC:', thuocRes.data)

//     medicines.value = thuocRes.data


//     // =========================
//     // LẤY DANH SÁCH LÔ NHẬP
//     // =========================
//     const nhapRes = await axios.get(API_NHAP)

//     console.log('DANH SÁCH LÔ NHẬP:', nhapRes.data)

//     stock.value = nhapRes.data

//   } catch (error) {

//     console.error('LỖI LOAD DỮ LIỆU:', error)

//   }
// }
// onMounted(() => {
//   loadData()
// })
const selectedMedicine = ref(null)

function viewImportHistory(item) {
  console.log('THUỐC ĐƯỢC CHỌN:', item)

  selectedMedicine.value = item
}
const suppliers = ref([
  { id: 1, name: 'Dược phẩm TW1 (Pharmedic)', contact: 'Bà Nguyễn Thị Hoa', phone: '028 3829 1234', address: 'Quận 1, TP.HCM' },
  { id: 2, name: 'Công ty cổ phần Traphaco', contact: 'Ông Trần Văn Nam', phone: '024 3766 2288', address: 'Quận Hoàng Mai, Hà Nội' },
  { id: 3, name: 'Dược Hậu Giang (DHG Pharma)', contact: 'Bà Lê Thu Trang', phone: '0292 3891 433', address: 'Bình Thủy, Cần Thơ' },
   { id: 4, name: 'Stellapharm', contact: 'Ông Phạm Minh Đức', phone: '028 3812 5678', address: 'TP.HCM' },
  { id: 5, name: 'Pymepharco', contact: 'Bà Võ Thanh Mai', phone: '0257 3822 999', address: 'Phú Yên' },
  { id: 6, name: 'Imexpharm', contact: 'Ông Nguyễn Quốc Huy', phone: '0277 3851 941', address: 'Đồng Tháp' },
  { id: 7, name: 'Boston Pharma', contact: 'Bà Trần Kim Ngân', phone: '024 3681 5678', address: 'Hà Nội' },
  { id: 8, name: 'Mekophar', contact: 'Ông Lê Văn Thành', phone: '028 3862 1234', address: 'TP.HCM' },
  { id: 9, name: 'Bidiphar', contact: 'Bà Nguyễn Thị Lan', phone: '0256 3846 789', address: 'Bình Định' },
  { id: 10, name: 'Sanofi Việt Nam', contact: 'Ông Jean Pierre', phone: '028 3829 4567', address: 'TP.HCM' }

])

const stats = ref({
  totalItems: 0,
  totalQty: 0,
  nearExpiry: 0,
  expiredCount: 0
})

onMounted(() => {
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
            },

            soLo: f.soLo,
            soLuongNhap: f.soLuongNhap,
            donGiaNhap: f.donGiaNhap,
            hanSuDung: f.hanSuDung,
            trangThai: f.trangThai
        }

        console.log("DATA GỬI =", data)
console.log("f =", f)
console.log("thuoc =", thuoc)
console.log("data =", JSON.stringify(data, null, 2))
        await axios.post(API_NHAP, data)

        await loadStock()

        alert("🎉 Nhập kho thành công")

    } catch (e) {

        console.log(e)

        alert(e.response?.data?.message || e.message)

    }
} 

// function handleUpdateClassification(payload) {
//   const list = [...stock.value]
//   const idx = list.findIndex(s => s.name === payload.medName)
//   if (idx !== -1) {
//     list[idx].category = payload.category
//     stock.value = list
//     localStorage.setItem('warehouseStock', JSON.stringify(list))
//     alert(`🏷️ Đã phân loại thành công thuốc "${payload.medName}" vào nhóm "${payload.category}".`)
//     calculateStats()
//   }
// }
// function handleUpdateClassification(){

//     alert("Chức năng phân loại chưa được xây dựng ở Backend.")

// }
</script>

<template>
  <div class="min-h-[calc(100vh-112px)] bg-gray-50 flex">
    <!-- Left Navigation Sidebar -->
    <aside class="w-64 bg-white border-r border-gray-150 flex flex-col justify-between p-4 flex-shrink-0">
      <div class="space-y-6">
        <!-- Logo and header -->
        <div class="flex items-center gap-3 p-2 pb-4 border-b border-gray-100">
          <img 
            src="https://i.ibb.co/4gXZ9qs4/z7939748517288-6fea6e7a88629fd0c0ef6ce9326fd25f.png" 
            alt="Logo" 
            class="w-10 h-10 object-contain rounded-lg bg-gray-50 p-0.5 shadow-sm"
          />
          <div>
            <h4 class="text-sm font-bold text-gray-800">Kho Dược Phẩm</h4>
            <span class="text-xs text-amber-600 font-semibold">Thủ kho Phạm M. Tuấn</span>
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
          
          <button 
            @click="activeMenu = 'import'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'import' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-file-earmark-plus text-lg"></i>
            Nhập lô thuốc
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
            Báo cáo thuốc hết hạn
          </button>
          <!-- <button
  @click="activeMenu = 'history'"
  class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
  :class="activeMenu === 'history'
    ? 'bg-amber-50 text-amber-850 shadow-sm'
    : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
>
  <i class="bi bi-clock-history text-lg text-sky-600"></i>
  Lịch sử nhập kho
</button> -->



<button
  @click="activeMenu = 'export-history'"
  class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
  :class="activeMenu === 'export-history'
    ? 'bg-amber-50 text-amber-850 shadow-sm'
    : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
>
  <i class="bi bi-box-arrow-up text-lg text-red-600"></i>
  Lịch sử xuất kho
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

      <div class="p-2 border-t text-xs text-gray-400 text-center">
        Hospital Inventory v3.0
      </div>
    </aside>

    <!-- Main Content Area -->
    <main class="flex-1 p-6 md:p-8 overflow-y-auto">
      
      <!-- Statistics summary boxes customized for the warehouse keeper roles -->
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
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
        @quick-restock="handleQuickRestock"
         @view-history="viewImportHistory"
      />
      <KhoThuocImport 
        v-else-if="activeMenu === 'import'"
        :suppliers="suppliers"
        :stock="stock"
        :medicines="medicines"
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
<!-- <KhoThuocHistory
    v-else-if="activeMenu === 'history'"
    :stock="stock"
/> -->
<KhoThuocExportHistory
  v-else-if="activeMenu === 'export-history'"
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
