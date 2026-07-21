ines<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
// Import components
import KhoThuocCatalog from './KhoThuocCatalog.vue'
import KhoThuocImport from './KhoThuocImport.vue'
 import KhoThuocExportHistory from './KhoThuocExportHistory.vue'
import KhoThuocExpiry from './KhoThuocExpiry.vue'
import KhoThuocHistory from './KhoThuocHistory.vue'
import KhoThuocProfile from './KhoThuocProfile.vue'

const activeMenu = ref('catalog') // catalog, import, classification, expiry
const stock = ref([])
const profile = ref({})
const API_THUOC = "http://localhost:8080/api/thuoc"
const API_NHAP = "http://localhost:8080/api/nhap-kho"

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

   const [thuocRes, nhapRes] = await Promise.all([
    axios.get(API_THUOC),
    axios.get(API_NHAP)
])

console.log("NHAP RES =", nhapRes)
console.log("NHAP DATA =", nhapRes.data)
console.log("IS ARRAY =", Array.isArray(nhapRes.data))

const thuocList = thuocRes.data
const loList = nhapRes.data

if (loList.length > 0) {
    profile.value = loList[0].nhanVien
}

console.log("PROFILE =", profile.value)

stock.value = loList.map(lo => ({
    id: lo.id,
    tenThuoc: lo.thuoc.tenThuoc,
    soLo: lo.soLo,
    soLuongNhap: lo.soLuongNhap,
    soLuongConLai: lo.soLuongConLai,
    donViTinh: lo.thuoc.donViTinh,
    donGiaNhap: lo.donGiaNhap,
    hanSuDung: lo.hanSuDung,
    ngayNhap: lo.ngayNhap,
    trangThai:
        lo.soLuongConLai <= 0
            ? "HET_HANG"
            : lo.soLuongConLai < 20
            ? "SAP_HET"
            : "HOAT_DONG"
}))

console.log("stock =", stock.value)
console.log(stock.value)
    calculateStats()


  } catch(e){

    console.error(
      "Không tải được dữ liệu kho thuốc",
      e
    )

  }
}

function calculateStats(){

  const list = stock.value


  stats.value.totalItems = list.length


  stats.value.totalQty =
  list.reduce(
    (sum, item) =>
      sum + (item.soLuongConLai || 0),
    0
  )

  const today = new Date()

  const limit = new Date()
  limit.setMonth(today.getMonth()+6)


  stats.value.nearExpiry =
    list.filter(item=>{

      const exp = new Date(item.hanSuDung)

      return exp > today && exp <= limit

    }).length



  stats.value.expiredCount =
    list.filter(item=>{

      const exp = new Date(item.hanSuDung)

      return exp <= today

    }).length

}

function handleQuickRestock() {
  alert("Đã bỏ chức năng nhập nhanh.")
}

async function handleImportSubmit(f) {
    try {

        const data = {
            thuoc: {
                tenThuoc: f.tenThuoc,
                donViTinh: f.donViTinh,
                donGia: f.donGiaNhap,
                soLuongToiThieu: 10
            },

            nhanVien: {
                id: 26
            },

            soLo: f.soLo,
            soLuongNhap: f.soLuongNhap,
            donGiaNhap: f.donGiaNhap,
            hanSuDung: f.hanSuDung,
            trangThai: f.trangThai
        }

        console.log(data)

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
          <button
  @click="activeMenu = 'history'"
  class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
  :class="activeMenu === 'history'
    ? 'bg-amber-50 text-amber-850 shadow-sm'
    : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
>
  <i class="bi bi-clock-history text-lg text-sky-600"></i>
  Lịch sử nhập kho
</button>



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
      />
      <KhoThuocImport 
        v-else-if="activeMenu === 'import'"
        :suppliers="suppliers"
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
<KhoThuocHistory
    v-else-if="activeMenu === 'history'"
    :stock="stock"
/>
<KhoThuocExportHistory
  v-else-if="activeMenu === 'export-history'"
/>

<KhoThuocProfile
    v-else-if="activeMenu === 'profile'"
    :profile="profile"
    :stock="stock"
/>
    </main>
  </div>
</template>
