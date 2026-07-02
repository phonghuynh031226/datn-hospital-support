<script setup>
import { ref } from 'vue'

const props = defineProps({
  staff: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-staff'])

const showAddStaffModal = ref(false)
const showScheduleModal = ref(false)

const staffForm = ref({ 
  name: '', 
  role: 'doctor', 
  specialty: 'Tim mạch', 
  phone: '', 
  schedule: 'Thứ 2 - Thứ 6 Ca sáng (08:00 - 12:00)', 
  bio: '' 
})

const selectedStaffMember = ref(null)
const scheduleForm = ref({
  days: [],
  shift: 'Ca sáng (08:00 - 12:00)',
  room: 'Phòng 101 (Tim mạch)'
})

function addStaff() {
  const f = staffForm.value
  if (!f.name || !f.phone) {
    alert('Vui lòng nhập đầy đủ thông tin nhân sự!')
    return
  }
  const newMember = {
    id: Date.now(),
    name: f.name,
    role: f.role === 'doctor' ? 'Bác sĩ chuyên khoa' : f.role === 'nurse' ? 'Điều dưỡng hành chính' : 'Dược sĩ cấp phát',
    specialty: f.specialty,
    phone: f.phone,
    schedule: f.schedule,
    room: f.role === 'doctor' ? 'Phòng 101 (Tim mạch)' : f.role === 'nurse' ? 'Quầy tiếp đón' : 'Quầy dược phẩm',
    status: 'Ngoại tuyến',
    bio: f.bio || 'Chưa cập nhật tiểu sử.'
  }
  
  const updatedStaff = [...props.staff, newMember]
  emit('update-staff', updatedStaff)
  
  staffForm.value = { name: '', role: 'doctor', specialty: 'Tim mạch', phone: '', schedule: 'Thứ 2 - Thứ 6 Ca sáng (08:00 - 12:00)', bio: '' }
  showAddStaffModal.value = false
  alert('Đã bổ sung nhân sự mới thành công!')
}

function removeStaff(id) {
  if (confirm('Xóa nhân sự này khỏi hệ thống?')) {
    const updatedStaff = props.staff.filter(s => s.id !== id)
    emit('update-staff', updatedStaff)
  }
}

function openScheduleModal(member) {
  selectedStaffMember.value = member
  scheduleForm.value = {
    days: member.schedule ? member.schedule.split(' Ca ')[0].split(', ') : [],
    shift: member.schedule && member.schedule.includes(' Ca ') ? 'Ca ' + member.schedule.split(' Ca ')[1] : 'Ca sáng (08:00 - 12:00)',
    room: member.room || 'Phòng 101 (Tim mạch)'
  }
  showScheduleModal.value = true
}

function saveSchedule() {
  if (scheduleForm.value.days.length === 0) {
    alert('Vui lòng chọn ít nhất một ngày làm việc!')
    return
  }
  
  const updatedStaff = props.staff.map(s => {
    if (s.id === selectedStaffMember.value.id) {
      const daysStr = scheduleForm.value.days.join(', ')
      const shiftStr = scheduleForm.value.shift
      return {
        ...s,
        schedule: `${daysStr} ${shiftStr}`,
        room: scheduleForm.value.room
      }
    }
    return s
  })
  
  emit('update-staff', updatedStaff)
  alert(`Đã phân công lịch trực cho ${selectedStaffMember.value.name}`)
  showScheduleModal.value = false
  selectedStaffMember.value = null
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div class="flex justify-between items-center">
      <div>
        <h2 class="text-2xl font-black text-gray-800">Quản lý nhân viên & Lịch làm việc</h2>
        <p class="text-sm text-gray-400">Danh sách nhân sự y khoa toàn viện kèm lịch trực chi tiết.</p>
      </div>
      <button 
        @click="showAddStaffModal = true"
        class="py-2.5 px-4 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-xs transition-colors flex items-center gap-1"
      >
        <i class="bi bi-person-plus-fill"></i> Thêm nhân viên
      </button>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3.5 px-6">Họ và tên</th>
              <th class="py-3.5 px-6">Vai trò</th>
              <th class="py-3.5 px-6">Khoa phụ trách</th>
              <th class="py-3.5 px-6">Phòng làm việc</th>
              <th class="py-3.5 px-6">Lịch làm việc trực</th>
              <th class="py-3.5 px-6">Số điện thoại</th>
              <th class="py-3.5 px-6 text-center">Trạng thái trực</th>
              <th class="py-3.5 px-6 text-center">Hành động</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="s in staff" :key="s.id" class="hover:bg-gray-50/20">
              <td class="py-4 px-6 font-bold text-gray-850">{{ s.name }}</td>
              <td class="py-4 px-6 text-gray-600 font-medium">{{ s.role }}</td>
              <td class="py-4 px-6 text-purple-700 font-semibold">{{ s.specialty }}</td>
              <td class="py-4 px-6 text-indigo-600 font-semibold text-xs">{{ s.room || '—' }}</td>
              <td class="py-4 px-6 text-gray-550 font-medium">{{ s.schedule }}</td>
              <td class="py-4 px-6 font-mono text-xs">{{ s.phone }}</td>
              <td class="py-4 px-6 text-center">
                <span class="text-[10px] font-bold px-2 py-0.5 rounded-full"
                      :class="s.status === 'Đang trực' ? 'bg-emerald-100 text-emerald-800' : 'bg-gray-100 text-gray-500'">
                  {{ s.status }}
                </span>
              </td>
              <td class="py-4 px-6 text-center">
                <button @click="openScheduleModal(s)" class="text-indigo-600 hover:bg-indigo-50 p-1.5 rounded-lg mr-1.5 transition-colors" title="Phân công lịch làm việc">
                  <i class="bi bi-calendar-event"></i>
                </button>
                <button @click="removeStaff(s.id)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors" title="Xóa nhân sự">
                  <i class="bi bi-trash"></i>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ==================== ADD STAFF MODAL ==================== -->
    <div v-if="showAddStaffModal" class="fixed inset-0 bg-black/55 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-lg w-full p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="flex justify-between items-center border-b pb-4">
          <h3 class="text-2xl font-black text-gray-800">Bổ Sung Nhân Sự Mới</h3>
          <button @click="showAddStaffModal = false" class="text-gray-400 hover:text-gray-600 text-2xl">
            <i class="bi bi-x-lg"></i>
          </button>
        </div>

        <form @submit.prevent="addStaff" class="space-y-4 text-sm">
          <div>
            <label for="staff-name" class="block text-sm font-semibold text-gray-700 mb-1.5">Họ và tên nhân sự:</label>
            <input 
              id="staff-name"
              v-model="staffForm.name" 
              type="text" 
              required 
              placeholder="Ví dụ: ThS.BS Nguyễn Văn B" 
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            />
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label for="staff-role" class="block text-sm font-semibold text-gray-700 mb-1.5">Vai trò làm việc:</label>
              <select 
                id="staff-role"
                v-model="staffForm.role" 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              >
                <option value="doctor">Bác sĩ chuyên khoa</option>
                <option value="nurse">Điều dưỡng hành chính</option>
                <option value="pharmacist">Dược sĩ cấp phát</option>
              </select>
            </div>
            <div>
              <label for="staff-specialty" class="block text-sm font-semibold text-gray-700 mb-1.5">Khoa chuyên môn:</label>
              <select 
                id="staff-specialty"
                v-model="staffForm.specialty" 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              >
                <option value="Tim mạch">Tim mạch</option>
                <option value="Sản phụ khoa">Sản phụ khoa</option>
                <option value="Ngoại khoa">Ngoại khoa</option>
                <option value="Nhi khoa">Nhi khoa</option>
                <option value="Mắt">Mắt</option>
                <option value="Nội tổng quát">Nội tổng quát</option>
                <option value="Tiếp đón">Tiếp đón / Hành chính</option>
                <option value="Nhà thuốc">Dược lâm sàng</option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label for="staff-phone" class="block text-sm font-semibold text-gray-700 mb-1.5">Số điện thoại liên hệ:</label>
              <input 
                id="staff-phone"
                v-model="staffForm.phone" 
                type="tel" 
                required 
                placeholder="Ví dụ: 0905123456" 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              />
            </div>
            <div>
              <label for="staff-schedule" class="block text-sm font-semibold text-gray-700 mb-1.5">Lịch trực mặc định:</label>
              <input 
                id="staff-schedule"
                v-model="staffForm.schedule" 
                type="text" 
                required 
                placeholder="Ví dụ: Thứ 2 - Thứ 6 Ca sáng" 
                class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label for="staff-bio" class="block text-sm font-semibold text-gray-700 mb-1.5">Tóm tắt tiểu sử:</label>
            <textarea 
              id="staff-bio"
              v-model="staffForm.bio" 
              rows="3" 
              placeholder="Nhập thông tin giới thiệu ngắn về bác sĩ/nhân viên..." 
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none resize-none"
            ></textarea>
          </div>

          <div class="flex gap-3 pt-3">
            <button 
              type="button" 
              @click="showAddStaffModal = false" 
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-650 hover:bg-gray-50 text-sm"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              class="flex-1 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-sm shadow"
            >
              Thêm nhân viên
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ==================== WORK SCHEDULE MODAL ==================== -->
    <div v-if="showScheduleModal" class="fixed inset-0 bg-black/55 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in">
      <div class="bg-white rounded-3xl shadow-2xl max-w-md w-full p-6 md:p-8 animate-fade-in-up space-y-6">
        <div class="text-center border-b pb-4">
          <h3 class="text-2xl font-black text-gray-800">Phân Công Lịch Trực</h3>
          <p class="text-sm text-gray-500 mt-1">Thiết lập lịch làm việc cho: <strong class="text-purple-700">{{ selectedStaffMember?.name }}</strong></p>
        </div>

        <form @submit.prevent="saveSchedule" class="space-y-5 text-sm">
          <div>
            <span class="block text-sm font-semibold text-gray-750 mb-2">Chọn ngày làm việc trực:</span>
            <div class="grid grid-cols-4 gap-2">
              <label 
                v-for="d in ['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ Nhật']" 
                :key="d"
                class="flex flex-col items-center justify-center p-2 border rounded-xl cursor-pointer text-xs font-bold transition-all text-center"
                :class="scheduleForm.days.includes(d) ? 'bg-purple-50 border-purple-500 text-purple-700 shadow-sm' : 'border-gray-200 text-gray-500 hover:bg-gray-50'"
              >
                <input type="checkbox" :value="d" v-model="scheduleForm.days" class="sr-only" />
                {{ d }}
              </label>
            </div>
          </div>

          <div>
            <label for="schedule-shift" class="block text-sm font-semibold text-gray-750 mb-2">Chọn ca trực:</label>
            <select 
              id="schedule-shift"
              v-model="scheduleForm.shift"
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            >
              <option value="Ca sáng (08:00 - 12:00)">Ca sáng (08:00 - 12:00)</option>
              <option value="Ca chiều (13:00 - 17:00)">Ca chiều (13:00 - 17:00)</option>
              <option value="Ca tối (17:00 - 21:00)">Ca tối (17:00 - 21:00)</option>
            </select>
          </div>

          <div>
            <label for="schedule-room" class="block text-sm font-semibold text-gray-750 mb-2">Phòng trực / Phòng khám:</label>
            <select 
              id="schedule-room"
              v-model="scheduleForm.room"
              class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none"
            >
              <option value="Phòng 101 (Tim mạch)">Phòng 101 (Tim mạch)</option>
              <option value="Phòng 102 (Sản phụ khoa)">Phòng 102 (Sản phụ khoa)</option>
              <option value="Phòng 201 (Nội tổng quát)">Phòng 201 (Nội tổng quát)</option>
              <option value="Phòng 202 (Ngoại khoa)">Phòng 202 (Ngoại khoa)</option>
              <option value="Phòng 203 (Nhi khoa)">Phòng 203 (Nhi khoa)</option>
              <option value="Phòng 204 (Mắt)">Phòng 204 (Mắt)</option>
              <option value="Quầy tiếp đón">Quầy tiếp đón</option>
              <option value="Quầy dược phẩm">Quầy dược phẩm</option>
              <option value="Kho dược phẩm">Kho dược phẩm</option>
            </select>
          </div>

          <div class="flex gap-3 pt-3">
            <button 
              type="button" 
              @click="showScheduleModal = false; selectedStaffMember = null" 
              class="flex-1 py-3 border border-gray-200 rounded-xl font-bold text-gray-650 hover:bg-gray-50 text-sm"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              class="flex-1 py-3 bg-purple-700 hover:bg-purple-800 text-white font-bold rounded-xl text-sm shadow"
            >
              Xác nhận phân công
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
