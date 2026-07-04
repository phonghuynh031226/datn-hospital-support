<script setup>
const props = defineProps({
  accounts: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['update-accounts'])

function toggleAccountStatus(id) {
  const updatedAccounts = props.accounts.map(acc => {
    if (acc.id === id) {
      const nextStatus = acc.status === 'Hoạt động' ? 'Bị Khóa' : 'Hoạt động'
      alert(`Đã cập nhật trạng thái tài khoản: ${acc.username} thành [${nextStatus}]`)
      return {
        ...acc,
        status: nextStatus
      }
    }
    return acc
  })
  emit('update-accounts', updatedAccounts)
}
</script>

<template>
  <div class="space-y-6 animate-fade-in">
    <div>
      <h2 class="text-2xl font-black text-gray-800">Quản lý bảo mật tài khoản</h2>
      <p class="text-sm text-gray-400">Khóa hoặc kích hoạt lại tài khoản bệnh nhân và các vai trò nhân viên y tế để bảo mật thông tin.</p>
    </div>

    <div class="bg-white rounded-3xl border border-gray-100 shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 border-b border-gray-100 font-bold text-gray-500">
              <th class="py-3.5 px-6">Tên đăng nhập</th>
              <th class="py-3.5 px-6">Vai trò người dùng</th>
              <th class="py-3.5 px-6">Tên hiển thị</th>
              <th class="py-3.5 px-6 text-center">Trạng thái bảo mật</th>
              <th class="py-3.5 px-6 text-center">Hành động khóa</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 text-gray-700">
            <tr v-for="acc in accounts" :key="acc.id" class="hover:bg-gray-50/20">
              <td class="py-4 px-6 font-mono font-bold text-xs">{{ acc.username }}</td>
              <td class="py-4 px-6 font-medium text-gray-600">{{ acc.role }}</td>
              <td class="py-4 px-6 font-bold text-gray-800">{{ acc.name }}</td>
              <td class="py-4 px-6 text-center">
                <span 
                  class="text-[10px] font-bold px-2 py-0.5 rounded-full"
                  :class="acc.status === 'Hoạt động' ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'"
                >
                  {{ acc.status }}
                </span>
              </td>
              <td class="py-4 px-6 text-center">
                <button 
                  @click="toggleAccountStatus(acc.id)" 
                  class="text-xs font-bold py-1.5 px-3 rounded-lg border transition-all"
                  :class="acc.status === 'Hoạt động' ? 'border-rose-200 text-rose-600 hover:bg-rose-50' : 'border-emerald-250 text-emerald-600 hover:bg-emerald-50'"
                >
                  {{ acc.status === 'Hoạt động' ? 'Khóa Tài Khoản' : 'Mở Khóa' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
