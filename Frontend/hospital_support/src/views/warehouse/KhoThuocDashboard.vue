<script setup>
import { ref, onMounted } from 'vue'

// Import components
import KhoThuocCatalog from './KhoThuocCatalog.vue'
import KhoThuocImport from './KhoThuocImport.vue'
import KhoThuocClassification from './KhoThuocClassification.vue'
import KhoThuocExpiry from './KhoThuocExpiry.vue'

const activeMenu = ref('catalog') // catalog, import, classification, expiry
const stock = ref([])

const suppliers = ref([
  { id: 1, name: 'Dược phẩm TW1 (Pharmedic)', contact: 'Bà Nguyễn Thị Hoa', phone: '028 3829 1234', address: 'Quận 1, TP.HCM' },
  { id: 2, name: 'Công ty cổ phần Traphaco', contact: 'Ông Trần Văn Nam', phone: '024 3766 2288', address: 'Quận Hoàng Mai, Hà Nội' },
  { id: 3, name: 'Dược Hậu Giang (DHG Pharma)', contact: 'Bà Lê Thu Trang', phone: '0292 3891 433', address: 'Bình Thủy, Cần Thơ' }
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

function loadStock() {
  const mockStock = [
    { name: 'Panadol Extra 500mg', qty: 120, heldQty: 0, unit: 'Viên', expiryDate: '2027-06-30', minStock: 20, price: 2000, category: 'Giảm đau & Hạ sốt' },
    { name: 'Concor 2.5mg (Bisoprolol fumarate)', qty: 85, heldQty: 0, unit: 'Viên', expiryDate: '2026-09-15', minStock: 25, price: 8000, category: 'Tim mạch' },
    { name: 'Nexium mups 20mg', qty: 15, heldQty: 0, unit: 'Viên', expiryDate: '2027-11-20', minStock: 30, price: 15000, category: 'Dạ dày & Tiêu hóa' },
    { name: 'Phosphalugel (Thuốc chữ P)', qty: 60, heldQty: 0, unit: 'Gói', expiryDate: '2026-08-01', minStock: 15, price: 6000, category: 'Dạ dày & Tiêu hóa' },
    { name: 'Pharmaton Essential', qty: 45, heldQty: 0, unit: 'Viên', expiryDate: '2027-04-10', minStock: 20, price: 5000, category: 'Vitamin & Bổ dưỡng' },
    { name: 'Amoxicillin 500mg', qty: 9, heldQty: 0, unit: 'Viên', expiryDate: '2027-09-30', minStock: 25, price: 3000, category: 'Kháng sinh' },
    { name: 'Siro ho Prospan (Chai)', qty: 30, heldQty: 0, unit: 'Chai', expiryDate: '2027-10-15', minStock: 5, price: 75000, category: 'Hô hấp' }
  ]
  const data = localStorage.getItem('warehouseStock')
  if (data) {
    const parsed = JSON.parse(data)
    stock.value = parsed.map(item => {
      const match = mockStock.find(m => m.name.toLowerCase() === item.name.toLowerCase())
      return {
        heldQty: 0,
        price: 5000,
        category: 'Khác',
        ...match,
        ...item
      }
    })
    if (!stock.value.some(s => s.name.toLowerCase().includes('siro ho'))) {
      const siro = mockStock.find(m => m.name.includes('Siro ho'))
      if (siro) {
        stock.value.push(siro)
        localStorage.setItem('warehouseStock', JSON.stringify(stock.value))
      }
    }
  } else {
    stock.value = mockStock
    localStorage.setItem('warehouseStock', JSON.stringify(mockStock))
  }
  calculateStats()
}

function calculateStats() {
  const list = stock.value
  stats.value.totalItems = list.length
  stats.value.totalQty = list.reduce((sum, item) => sum + item.qty, 0)
  
  const today = new Date()
  const limit = new Date()
  limit.setMonth(today.getMonth() + 6) // within 6 months

  stats.value.nearExpiry = list.filter(item => {
    const exp = new Date(item.expiryDate)
    return exp > today && exp <= limit
  }).length

  stats.value.expiredCount = list.filter(item => {
    const exp = new Date(item.expiryDate)
    return exp <= today
  }).length
}

function handleQuickRestock(name) {
  const list = [...stock.value]
  const idx = list.findIndex(item => item.name === name)
  if (idx !== -1) {
    list[idx].qty += 100
    localStorage.setItem('warehouseStock', JSON.stringify(list))
    stock.value = list
    calculateStats()
    alert(`⚡ Nhập nhanh bổ sung 100 đơn vị cho thuốc ${name}!`)
  }
}

function handleImportSubmit(f) {
  const list = [...stock.value]
  const idx = list.findIndex(item => item.name.toLowerCase() === f.name.trim().toLowerCase())

  if (idx !== -1) {
    list[idx].qty += f.qty
    list[idx].expiryDate = f.expiryDate
    if (f.category) list[idx].category = f.category
    if (f.price) list[idx].price = f.price
  } else {
    list.push({
      name: f.name.trim(),
      qty: f.qty,
      heldQty: 0,
      unit: f.unit,
      expiryDate: f.expiryDate,
      minStock: f.minStock,
      price: f.price || 5000,
      category: f.category || 'Khác'
    })
  }

  localStorage.setItem('warehouseStock', JSON.stringify(list))
  stock.value = list
  calculateStats()
  alert('🎉 Đã xác nhận nhập kho lô thuốc thành công!')
}

function handleUpdateClassification(payload) {
  const list = [...stock.value]
  const idx = list.findIndex(s => s.name === payload.medName)
  if (idx !== -1) {
    list[idx].category = payload.category
    stock.value = list
    localStorage.setItem('warehouseStock', JSON.stringify(list))
    alert(`🏷️ Đã phân loại thành công thuốc "${payload.medName}" vào nhóm "${payload.category}".`)
    calculateStats()
  }
}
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

          <button 
            @click="activeMenu = 'classification'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'classification' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-tags text-lg"></i>
            Phân loại thuốc
          </button>

          <button 
            @click="activeMenu = 'expiry'"
            class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-bold transition-all"
            :class="activeMenu === 'expiry' ? 'bg-amber-50 text-amber-850 shadow-sm' : 'text-gray-500 hover:text-gray-800 hover:bg-gray-50'"
          >
            <i class="bi bi-calendar-x-fill text-lg text-rose-600"></i>
            Báo cáo thuốc hết hạn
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
      <KhoThuocClassification 
        v-else-if="activeMenu === 'classification'"
        :stock="stock"
        @update-classification="handleUpdateClassification"
      />
      <KhoThuocExpiry 
        v-else-if="activeMenu === 'expiry'"
        :stock="stock"
      />

    </main>
  </div>
</template>
