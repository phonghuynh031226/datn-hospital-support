<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  currentUser: {
    type: Object,
    required: true
  }
})

const emit = defineEmits(['save-profile'])

const isEditingProfile = ref(false)
const localProfile = ref(JSON.parse(JSON.stringify(props.currentUser)))

watch(() => props.currentUser, (newVal) => {
  localProfile.value = JSON.parse(JSON.stringify(newVal))
}, { deep: true })

function saveProfile() {
  emit('save-profile', localProfile.value)
  isEditingProfile.value = false
}
</script>

<template>
  <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    
    <div class="lg:col-span-5 flex flex-col items-center">
      <div class="w-full max-w-[320px] bg-gradient-to-br from-blue-500 via-sky-600 to-blue-700 border border-blue-400 rounded-3xl p-6 shadow-2xl relative overflow-hidden flex flex-col justify-between items-center text-center space-y-6 aspect-[2/3] group transition-all duration-350 hover:shadow-blue-500/15 text-white">
        <div class="absolute top-8 left-6 w-10 h-8 rounded bg-gradient-to-br from-amber-300 to-amber-600 border border-amber-400 flex flex-col justify-between p-1 opacity-90">
          <div class="flex justify-between"><span class="w-2 h-0.5 bg-slate-900/20"></span><span class="w-2 h-0.5 bg-slate-900/20"></span></div>
          <div class="w-full h-px bg-slate-900/20"></div>
          <div class="flex justify-between"><span class="w-2 h-0.5 bg-slate-900/20"></span><span class="w-2 h-0.5 bg-slate-900/20"></span></div>
        </div>

        <div class="w-full flex justify-end">
          <div>
            <h5 class="text-[9px] font-black text-blue-100 tracking-widest text-right">METRO HOSPITAL</h5>
            <span class="text-[8px] text-blue-200/90 block font-bold text-right uppercase mt-0.5">Thẻ nhân viên nội bộ</span>
          </div>
        </div>

        <div class="relative">
          <div class="w-28 h-28 rounded-full border-2 border-white/40 overflow-hidden shadow-lg p-1 bg-white">
            <img :src="localProfile.avatar" alt="Avatar" class="w-full h-full object-cover rounded-full" />
          </div>
          <span class="absolute bottom-1 right-2 w-4 h-4 bg-emerald-500 border-2 border-blue-600 rounded-full shadow" title="Đang trực tuyến"></span>
        </div>

        <div class="space-y-1">
          <h3 class="text-lg font-black tracking-wide text-white">{{ localProfile.fullName }}</h3>
          <p class="text-[10px] text-blue-100 font-bold uppercase tracking-wider">{{ localProfile.specialty }}</p>
          <p class="text-[9px] text-blue-200/80 font-mono">{{ localProfile.department }}</p>
        </div>

        <div class="w-full space-y-1.5 flex flex-col items-center">
          <div class="w-full h-8 bg-white rounded-lg flex items-center justify-around px-4 overflow-hidden shadow-inner">
            <div class="w-0.5 h-6 bg-slate-900"></div>
            <div class="w-1 h-6 bg-slate-900"></div>
            <div class="w-px h-6 bg-slate-900"></div>
            <div class="w-1.5 h-6 bg-slate-900"></div>
            <div class="w-0.5 h-6 bg-slate-900"></div>
            <div class="w-px h-6 bg-slate-900"></div>
            <div class="w-2 h-6 bg-slate-900"></div>
            <div class="w-px h-6 bg-slate-900"></div>
            <div class="w-0.5 h-6 bg-slate-900"></div>
            <div class="w-1 h-6 bg-slate-900"></div>
            <div class="w-1.5 h-6 bg-slate-900"></div>
            <div class="w-px h-6 bg-slate-900"></div>
            <div class="w-0.5 h-6 bg-slate-900"></div>
          </div>
          <span class="font-mono text-[9px] text-blue-100/90 tracking-widest uppercase font-bold">{{ localProfile.staffId }}</span>
        </div>

        <div class="w-full border-t border-white/20 pt-3 flex justify-between items-center text-[9px] text-blue-100/80">
          <span>Ngày cấp: {{ localProfile.joinDate }}</span>
          <span class="text-emerald-350 font-bold flex items-center gap-1">
            <span class="w-1.5 h-1.5 bg-emerald-450 rounded-full animate-ping"></span> RFID ACTIVE
          </span>
        </div>
      </div>
      <p class="text-[10px] text-slate-505 text-center mt-3 max-w-[280px]">
        * Thẻ nhân viên được tích hợp chip cảm ứng RFID dùng để mở khóa kho và đăng nhập thiết bị chuyên dụng tại quầy thuốc.
      </p>
    </div>

    <div class="lg:col-span-7 bg-white p-6 rounded-3xl border border-blue-100 shadow-sm space-y-6">
      <div class="flex justify-between items-center border-b border-blue-50 pb-3">
        <h3 class="text-base font-bold text-slate-800">Thông Tin Hồ Sơ Cá Nhân</h3>
        <button 
          @click="isEditingProfile ? saveProfile() : (isEditingProfile = true)"
          class="py-1.5 px-4 font-bold rounded-xl text-xs transition-colors flex items-center gap-1.5 bg-blue-50 text-blue-600 border border-blue-200 hover:bg-blue-100"
        >
          <i :class="isEditingProfile ? 'bi bi-check-lg' : 'bi bi-pencil-square'"></i>
          {{ isEditingProfile ? 'Lưu cập nhật' : 'Chỉnh sửa hồ sơ' }}
        </button>
      </div>

      <div v-if="isEditingProfile" class="space-y-4 text-xs">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Họ và tên nhân viên</label>
            <input type="text" v-model="localProfile.fullName" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850 focus:outline-none focus:ring-2 focus:ring-blue-100" />
          </div>
          <div> 
            <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Số điện thoại</label>
            <input type="tel" v-model="localProfile.phone" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850 focus:outline-none focus:ring-2 focus:ring-blue-100" />
          </div>
        </div>
        <div>
          <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Địa chỉ Email</label>
          <input type="email" v-model="localProfile.email" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850 focus:outline-none focus:ring-2 focus:ring-blue-100" />
        </div>
        <div>
          <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Chức danh / Học hàm học vị</label>
          <input type="text" v-model="localProfile.specialty" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850 focus:outline-none focus:ring-2 focus:ring-blue-100" />
        </div>
        <div>
          <label class="block text-[10px] text-slate-505 font-bold uppercase mb-1.5">Bộ phận / Nơi công tác</label>
          <input type="text" v-model="localProfile.department" class="w-full bg-white border border-blue-100 rounded-xl px-3 py-2.5 text-slate-850 focus:outline-none focus:ring-2 focus:ring-blue-100" />
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <button type="button" @click="isEditingProfile = false" class="py-2 px-4 border border-slate-200 hover:bg-slate-50 rounded-xl text-slate-500 font-bold text-xs">
            Hủy bỏ
          </button>
        </div>
      </div>

      <div v-else class="space-y-4 text-xs">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4.5">
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-450 font-bold uppercase tracking-wider block mb-1">Mã nhân viên:</span>
            <span class="font-mono text-sm font-bold text-slate-800">{{ localProfile.staffId }}</span>
          </div>
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block mb-1">Họ & Tên:</span>
            <span class="text-sm font-bold text-slate-850">{{ localProfile.fullName }}</span>
          </div>
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block mb-1">Số điện thoại di động:</span>
            <span class="font-mono text-sm font-bold text-slate-800">{{ localProfile.phone }}</span>
          </div>
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block mb-1">Địa chỉ hòm thư điện tử:</span>
            <span class="text-sm font-bold text-slate-850">{{ localProfile.email }}</span>
          </div>
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block mb-1">Bằng cấp & Chức danh:</span>
            <span class="text-sm font-bold text-slate-850">{{ localProfile.specialty }}</span>
          </div>
          <div class="bg-slate-50/60 border border-blue-50 p-3.5 rounded-2xl">
            <span class="text-[9px] text-slate-455 font-bold uppercase tracking-wider block mb-1">Vị trí đảm nhận:</span>
            <span class="text-sm font-bold text-slate-850">{{ localProfile.department }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
