<script setup>

import { confirmDialog as confirm } from '../../services/notification'
import { ref, onMounted, watch } from 'vue'
import axios from '../../services/api'

const API_SODO = '/so-do-benh-vien'
const API_PHONG = '/vi-tri-phong'

const floors = ref([])
const rooms = ref([])
const selectedFloor = ref(null)
const isLoadingFloors = ref(false)
const isLoadingRooms = ref(false)

const toast = ref({
  show: false,
  message: '',
  type: 'success'
})

function showToast(msg, type = 'success') {
  toast.value = {
    show: true,
    message: msg,
    type: type
  }
  setTimeout(() => {
    toast.value.show = false
  }, 3000)
}

const showFloorModal = ref(false)
const isEditingFloor = ref(false)
const floorForm = ref({
  id: null,
  tenTang: ''
})

const showRoomModal = ref(false)
const isEditingRoom = ref(false)
const roomForm = ref({
  id: null,
  soPhong: '',
  tenPhong: '',
  moTa: '',
  soDo: null
})

async function loadFloors() {
  isLoadingFloors.value = true
  try {
    const res = await axios.get(API_SODO)
    floors.value = res.data || []
    if (floors.value.length > 0 && !selectedFloor.value) {
      selectedFloor.value = floors.value[0]
    }
  } catch (err) {
    console.error('Lỗi khi tải danh sách tầng:', err)
    showToast('Không thể tải danh sách tầng!', 'error')
  } finally {
    isLoadingFloors.value = false
  }
}

async function loadRooms() {
  if (!selectedFloor.value) {
    rooms.value = []
    return
  }
  isLoadingRooms.value = true
  try {
    const res = await axios.get(`${API_PHONG}/sodo/${selectedFloor.value.id}`)
    rooms.value = res.data || []
  } catch (err) {
    console.error('Lỗi khi tải phòng:', err)
    showToast('Không thể tải danh sách phòng của tầng!', 'error')
  } finally {
    isLoadingRooms.value = false
  }
}

watch(selectedFloor, () => {
  loadRooms()
})

onMounted(() => {
  loadFloors()
})

async function saveFloor() {
  if (!floorForm.value.tenTang.trim()) {
    showToast('Tên tầng không được để trống!', 'error')
    return
  }
  try {
    if (isEditingFloor.value) {
      await axios.put(`${API_SODO}/${floorForm.value.id}`, {
        tenTang: floorForm.value.tenTang
      })
      showToast('Cập nhật tầng thành công!')
    } else {
      const res = await axios.post(API_SODO, {
        tenTang: floorForm.value.tenTang
      })
      if (!selectedFloor.value) {
        selectedFloor.value = res.data
      }
      showToast('Thêm tầng mới thành công!')
    }
    showFloorModal.value = false
    loadFloors()
  } catch (err) {
    console.error(err)
    showToast('Không thể lưu thông tin tầng!', 'error')
  }
}

async function deleteFloor(id) {
  if (!await confirm('Bạn có chắc chắn muốn xóa tầng này và tất cả các phòng thuộc tầng này?')) {
    return
  }
  try {
    await axios.delete(`${API_SODO}/${id}`)
    showToast('Xóa tầng thành công!')
    if (selectedFloor.value && selectedFloor.value.id === id) {
      selectedFloor.value = null
    }
    loadFloors()
  } catch (err) {
    console.error(err)
    showToast('Không thể xóa tầng!', 'error')
  }
}

function openAddFloorModal() {
  isEditingFloor.value = false
  floorForm.value = { id: null, tenTang: '' }
  showFloorModal.value = true
}

function openEditFloorModal(floor) {
  isEditingFloor.value = true
  floorForm.value = { id: floor.id, tenTang: floor.tenTang }
  showFloorModal.value = true
}

async function saveRoom() {
  if (!roomForm.value.soPhong.trim() || !roomForm.value.tenPhong.trim()) {
    showToast('Mã/Số phòng và Tên phòng không được để trống!', 'error')
    return
  }
  try {
    const payload = {
      soPhong: roomForm.value.soPhong,
      tenPhong: roomForm.value.tenPhong,
      moTa: roomForm.value.moTa,
      soDo: selectedFloor.value
    }
    if (isEditingRoom.value) {
      await axios.put(`${API_PHONG}/${roomForm.value.id}`, payload)
      showToast('Cập nhật phòng thành công!')
    } else {
      await axios.post(API_PHONG, payload)
      showToast('Thêm phòng mới thành công!')
    }
    showRoomModal.value = false
    loadRooms()
  } catch (err) {
    console.error(err)
    showToast('Không thể lưu thông tin phòng!', 'error')
  }
}

async function deleteRoom(id) {
  if (!await confirm('Bạn có chắc chắn muốn xóa phòng này?')) {
    return
  }
  try {
    await axios.delete(`${API_PHONG}/${id}`)
    showToast('Xóa phòng thành công!')
    loadRooms()
  } catch (err) {
    console.error(err)
    showToast('Không thể xóa phòng!', 'error')
  }
}

function openAddRoomModal() {
  isEditingRoom.value = false
  roomForm.value = {
    id: null,
    soPhong: '',
    tenPhong: '',
    moTa: '',
    soDo: selectedFloor.value
  }
  showRoomModal.value = true
}

function openEditRoomModal(room) {
  isEditingRoom.value = true
  roomForm.value = {
    id: room.id,
    soPhong: room.soPhong,
    tenPhong: room.tenPhong,
    moTa: room.moTa,
    soDo: selectedFloor.value
  }
  showRoomModal.value = true
}
</script>

<template>
  <div class="space-y-6">
    <transition name="fade">
      <div 
        v-if="toast.show" 
        class="fixed top-6 right-6 z-[9999] max-w-sm bg-white border border-gray-100 shadow-2xl rounded-2xl p-4 flex items-start gap-3 border-l-4"
        :class="toast.type === 'error' ? 'border-l-rose-500' : 'border-l-primary-500'"
      >
        <span class="text-lg">{{ toast.type === 'error' ? '⚠️' : '✅' }}</span>
        <div>
          <h5 class="text-xs font-black text-gray-800 uppercase tracking-wider">Hệ thống</h5>
          <p class="text-xs font-semibold text-gray-500 mt-0.5">{{ toast.message }}</p>
        </div>
      </div>
    </transition>

    <!-- Tiêu đề trang -->
    <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <h2 class="text-2xl font-black text-gray-800 flex items-center gap-2">
          <i class="bi bi-map text-primary-600"></i>Sơ đồ bệnh viện & Phòng khám
        </h2>
        <p class="text-sm text-gray-400 mt-1">Cấu hình các tòa nhà, tầng (Floors) và phân bố danh sách phòng khám (Rooms) trong bệnh viện.</p>
      </div>
      <div class="flex gap-2">
        <button 
          @click="openAddFloorModal" 
          class="px-4 py-2.5 bg-primary-50 hover:bg-primary-100 border border-primary-200 text-primary-700 font-bold text-xs rounded-xl shadow-sm transition flex items-center gap-1.5"
        >
          <i class="bi bi-plus-circle"></i>Thêm tầng mới
        </button>
        <button 
          @click="openAddRoomModal" 
          :disabled="!selectedFloor"
          class="px-5 py-2.5 bg-primary-700 hover:bg-primary-800 text-white font-bold text-xs rounded-xl shadow-sm transition disabled:opacity-50 flex items-center gap-1.5"
        >
          <i class="bi bi-house-add"></i>Thêm phòng mới
        </button>
      </div>
    </div>

    <!-- Nội dung 2 cột: Danh sách tầng + Danh sách phòng -->
    <div class="grid grid-cols-1 lg:grid-cols-4 gap-6">
      <div class="lg:col-span-1 bg-white border border-gray-100 rounded-2xl p-4 shadow-sm flex flex-col space-y-3">
        <h3 class="text-xs font-bold uppercase tracking-wider text-gray-400 px-2 flex items-center justify-between">
          <span>Danh sách tầng</span>
          <span class="bg-primary-50 text-primary-700 text-[10px] px-2 py-0.5 rounded-full font-black border border-primary-100">{{ floors.length }}</span>
        </h3>
        
        <div v-if="isLoadingFloors" class="text-center py-6 text-xs text-gray-400">
          <i class="bi bi-arrow-clockwise animate-spin text-lg block mb-1 text-primary-600"></i> Đang tải...
        </div>

        <div v-else-if="floors.length === 0" class="text-center py-8 text-xs text-gray-400 italic">
          <i class="bi bi-folder-x text-2xl block mb-1"></i> Chưa có tầng nào.
        </div>

        <div v-else class="space-y-1.5">
          <div 
            v-for="floor in floors" 
            :key="floor.id"
            @click="selectedFloor = floor"
            class="group p-3 rounded-xl text-xs font-bold transition flex items-center justify-between cursor-pointer border"
            :class="selectedFloor?.id === floor.id 
              ? 'bg-primary-50 border-primary-300 text-primary-700 shadow-sm font-black' 
              : 'bg-white border-transparent text-gray-600 hover:bg-gray-50 hover:border-gray-200'"
          >
            <div class="flex items-center gap-2.5">
              <i class="bi" :class="selectedFloor?.id === floor.id ? 'bi-building-fill text-primary-600' : 'bi-building text-gray-400 group-hover:text-primary-500'"></i>
              <span>{{ floor.tenTang }}</span>
            </div>
            
            <div class="flex gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
              <button 
                @click.stop="openEditFloorModal(floor)" 
                class="w-6 h-6 rounded-lg flex items-center justify-center bg-white border border-gray-200 hover:bg-primary-50 text-gray-600 hover:text-primary-700 shadow-sm transition"
              >
                <i class="bi bi-pencil"></i>
              </button>
              <button 
                @click.stop="deleteFloor(floor.id)" 
                class="w-6 h-6 rounded-lg flex items-center justify-center bg-rose-50 border border-rose-200 hover:bg-rose-100 text-rose-600 shadow-sm transition"
              >
                <i class="bi bi-trash"></i>
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="lg:col-span-3 bg-white border border-gray-100 rounded-2xl p-6 shadow-sm min-h-[400px]">
        <div v-if="!selectedFloor" class="h-full flex flex-col items-center justify-center text-center text-gray-400 py-16">
          <i class="bi bi-geo-alt text-5xl text-gray-300 mb-2"></i>
          <h4 class="font-bold text-gray-700">Chưa chọn tầng hoạt động</h4>
          <p class="text-xs text-gray-400 mt-1 max-w-sm">Vui lòng click chọn 1 tầng ở danh sách bên trái hoặc nhấn nút Thêm tầng mới để bắt đầu quản lý phòng.</p>
        </div>

        <div v-else class="space-y-6">
          <div class="flex items-center justify-between border-b border-gray-100 pb-4">
            <div>
              <h3 class="text-base font-black text-gray-800 flex items-center gap-2">
                <i class="bi bi-door-open text-primary-600"></i> {{ selectedFloor.tenTang }}
              </h3>
              <p class="text-xs text-gray-400 mt-0.5">Danh sách các phòng nằm trong tầng này.</p>
            </div>
            <span class="bg-primary-50 border border-primary-100 text-primary-700 font-bold text-xs px-3 py-1.5 rounded-xl">
              {{ rooms.length }} phòng đang hoạt động
            </span>
          </div>

          <div v-if="isLoadingRooms" class="text-center py-12 text-xs text-gray-400">
            <i class="bi bi-arrow-clockwise animate-spin text-2xl block mb-2 text-primary-600"></i> Đang tải danh sách phòng...
          </div>

          <div v-else-if="rooms.length === 0" class="text-center py-16 border-2 border-dashed border-gray-100 rounded-2xl text-gray-400">
            <i class="bi bi-house-door text-4xl text-gray-300 block mb-2"></i>
            <h5 class="font-bold text-gray-700">Không có phòng khám nào tại {{ selectedFloor.tenTang }}</h5>
            <p class="text-xs text-gray-400 mt-1 mb-4">Hãy nhấn nút bên dưới để tạo phòng khám/phòng chức năng đầu tiên.</p>
            <button 
              @click="openAddRoomModal" 
              class="px-5 py-2.5 bg-primary-700 hover:bg-primary-800 text-white font-bold text-xs rounded-xl shadow-sm transition"
            >
              Thêm phòng mới
            </button>
          </div>

          <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div 
              v-for="room in rooms" 
              :key="room.id" 
              class="p-4 bg-white border border-gray-150 hover:border-primary-300 rounded-xl flex flex-col justify-between space-y-3 hover:shadow-md transition duration-200"
            >
              <div>
                <div class="flex items-start justify-between">
                  <div>
                    <span class="text-[10px] font-black uppercase text-primary-700 tracking-wider bg-primary-50 border border-primary-100 px-2.5 py-0.5 rounded-lg inline-block">
                      Mã: {{ room.soPhong }}
                    </span>
                    <h4 class="text-sm font-black text-gray-800 mt-1.5">{{ room.tenPhong }}</h4>
                  </div>
                  
                  <div class="flex gap-1.5">
                    <button 
                      @click="openEditRoomModal(room)" 
                      class="w-7 h-7 rounded-lg bg-gray-50 border border-gray-200 text-gray-600 hover:bg-primary-50 hover:text-primary-700 transition flex items-center justify-center text-xs shadow-sm"
                      title="Chỉnh sửa phòng"
                    >
                      <i class="bi bi-pencil-fill"></i>
                    </button>
                    <button 
                      @click="deleteRoom(room.id)" 
                      class="w-7 h-7 rounded-lg bg-gray-50 border border-gray-200 text-rose-600 hover:bg-rose-50 hover:text-rose-700 transition flex items-center justify-center text-xs shadow-sm"
                      title="Xóa phòng"
                    >
                      <i class="bi bi-trash-fill"></i>
                    </button>
                  </div>
                </div>
                <p class="text-xs text-gray-500 mt-2 line-clamp-2 leading-relaxed">{{ room.moTa || 'Không có mô tả chi tiết cho phòng khám này.' }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Tầng -->
    <div v-if="showFloorModal" class="fixed inset-0 z-[10000] flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
      <div class="bg-white rounded-2xl border border-gray-100 shadow-2xl p-6 max-w-sm w-full space-y-4 animate-scale-up">
        <div class="flex items-center justify-between border-b border-gray-100 pb-3">
          <h4 class="text-sm font-black text-gray-800">
            {{ isEditingFloor ? 'Sửa thông tin tầng' : 'Thêm tầng mới' }}
          </h4>
          <button @click="showFloorModal = false" class="text-gray-400 hover:text-gray-600 text-base">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>
        <div class="space-y-3">
          <div>
            <label class="text-xs font-bold text-gray-600 block mb-1">Tên Tầng (Ví dụ: Tầng 1 - Khu A)</label>
            <input 
              v-model="floorForm.tenTang" 
              type="text" 
              placeholder="Nhập tên tầng..." 
              class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-none" 
            />
          </div>
        </div>
        <div class="flex justify-end gap-2 pt-2 border-t border-gray-100">
          <button @click="showFloorModal = false" class="px-4 py-2 bg-gray-100 text-gray-600 font-bold text-xs rounded-xl hover:bg-gray-200 transition">Hủy</button>
          <button @click="saveFloor" class="px-5 py-2 bg-primary-700 text-white font-bold text-xs rounded-xl shadow-sm hover:bg-primary-800 transition">Lưu lại</button>
        </div>
      </div>
    </div>

    <!-- Modal Phòng -->
    <div v-if="showRoomModal" class="fixed inset-0 z-[10000] flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
      <div class="bg-white rounded-2xl border border-gray-100 shadow-2xl p-6 max-w-md w-full space-y-4 animate-scale-up">
        <div class="flex items-center justify-between border-b border-gray-100 pb-3">
          <h4 class="text-sm font-black text-gray-800">
            {{ isEditingRoom ? 'Chỉnh sửa phòng khám' : 'Thêm phòng mới' }}
          </h4>
          <button @click="showRoomModal = false" class="text-gray-400 hover:text-gray-600 text-base">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>
        
        <div class="p-2.5 bg-primary-50 text-primary-800 text-[11px] font-bold rounded-xl flex items-center gap-1.5 border border-primary-100">
          <i class="bi bi-info-circle-fill text-primary-600"></i>
          <span>Vị trí thuộc: <strong>{{ selectedFloor?.tenTang }}</strong></span>
        </div>

        <div class="space-y-3">
          <div class="grid grid-cols-3 gap-3">
            <div class="col-span-1">
              <label class="text-xs font-bold text-gray-600 block mb-1">Mã/Số phòng</label>
              <input 
                v-model="roomForm.soPhong" 
                type="text" 
                placeholder="P.101" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-none" 
              />
            </div>
            <div class="col-span-2">
              <label class="text-xs font-bold text-gray-600 block mb-1">Tên phòng khám / Chức năng</label>
              <input 
                v-model="roomForm.tenPhong" 
                type="text" 
                placeholder="Phòng khám Nội tổng quát" 
                class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-none" 
              />
            </div>
          </div>

          <div>
            <label class="text-xs font-bold text-gray-600 block mb-1">Mô tả chi tiết phòng</label>
            <textarea 
              v-model="roomForm.moTa" 
              placeholder="Ghi chú về chuyên môn, bác sĩ trực hoặc hướng dẫn bệnh nhân..." 
              rows="3" 
              class="w-full px-3 py-2.5 border border-gray-200 rounded-xl text-xs focus:ring-1 focus:ring-primary-500 focus:border-primary-500 outline-none"
            ></textarea>
          </div>
        </div>
        
        <div class="flex justify-end gap-2 pt-2 border-t border-gray-100">
          <button @click="showRoomModal = false" class="px-4 py-2 bg-gray-100 text-gray-600 font-bold text-xs rounded-xl hover:bg-gray-200 transition">Hủy</button>
          <button @click="saveRoom" class="px-5 py-2 bg-primary-700 text-white font-bold text-xs rounded-xl shadow-sm hover:bg-primary-800 transition">Xác nhận lưu</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.animate-scale-up {
  animation: scaleUp 0.25s cubic-bezier(0.16, 1, 0.3, 1) forwards;
}
@keyframes scaleUp {
  from { transform: scale(0.95); opacity: 0; }
  to { transform: scale(1); opacity: 1; }
}
.fade-enter-active, .fade-leave-active {
  transition: opacity 0.3s;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
