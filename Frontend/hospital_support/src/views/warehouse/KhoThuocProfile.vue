<script setup>
import { computed } from "vue"

import { ref } from "vue"

const showEdit = ref(false)
const showPassword = ref(false)

const showDetail = ref(false)
const selectedBatch = ref({})


    
const props = defineProps({
  profile: {
    type: Object,
    default: () => ({})
  },
  stock: {
    type: Array,
    default: () => []
  }
})

/* =========================
   Định dạng ngày
========================= */
function formatDate(date) {
  if (!date) return "Chưa cập nhật"

  return new Date(date).toLocaleDateString("vi-VN")
}

/* =========================
   Định dạng tiền
========================= */
function formatMoney(value) {
  return Number(value || 0).toLocaleString("vi-VN") + " đ"
}

/* =========================
   Avatar
========================= */
const avatar = computed(() => {
  if (!props.profile?.anhNhanVien)
    return "/images/default-avatar.png"

  return "http://localhost:8080" + props.profile.anhNhanVien
})

/* =========================
   Thống kê công việc
========================= */

const totalBatch = computed(() => props.stock.length)

const totalImport = computed(() =>
  props.stock.reduce(
    (sum, item) => sum + (item.soLuongNhap || 0),
    0
  )
)

const totalMoney = computed(() =>
  props.stock.reduce(
    (sum, item) => sum + item.soLuongNhap * item.donGiaNhap,
    0
  )
)

const activeBatch = computed(() =>
  props.stock.filter(
    item => item.trangThai === "HOAT_DONG"
  ).length
)

/* =========================
   Lịch sử hoạt động
========================= */

const activities = computed(() => {
  return [...props.stock]
    .sort(
      (a, b) => new Date(b.ngayNhap) - new Date(a.ngayNhap)
    )
    .map(item => ({
      ...item,

      date: item.ngayNhap,
      medicine: item.thuoc?.tenThuoc,
      quantity: item.soLuongNhap,
      status: item.trangThai
    }))
})


function openDetail(item) {

    selectedBatch.value = item

    showDetail.value = true

}
</script>

<template>

<div class="space-y-6">

    <!-- Tiêu đề -->
    <div class="bg-white rounded-2xl shadow-sm p-6">

        <h2 class="text-3xl font-bold">
            👤 Hồ sơ thủ kho
        </h2>

        <p class="text-gray-500 mt-2">
            Quản lý thông tin cá nhân và theo dõi hoạt động nhập kho.
        </p>

    </div>


    <!-- Thông tin + Lịch sử -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">

        <!-- Bên trái -->
        <div class="lg:col-span-1">

           <div class="bg-white rounded-2xl shadow-sm p-6">

    <!-- Avatar -->
    <div class="flex flex-col items-center">

      <div
  class="w-32 h-32 rounded-full bg-gradient-to-br from-blue-400 to-indigo-500
         flex items-center justify-center text-white text-6xl font-bold
         border-4 border-blue-200 shadow-lg"
>
  {{ profile.hoTen?.charAt(0) || "T" }}
</div>

        <h2 class="text-2xl font-bold mt-4">
            {{ profile.hoTen }}
        </h2>

        <span
            class="mt-2 px-4 py-1 rounded-full bg-purple-100 text-purple-700 text-sm font-semibold"
        >
            {{ profile.taiKhoan?.vaiTro }}
        </span>

    </div>

    <hr class="my-6">

    <!-- Thông tin -->
    <div class="space-y-4">

        <div class="flex justify-between">
            <span class="text-gray-500">📧 Email</span>
            <span>{{ profile.taiKhoan?.email }}</span>
        </div>

        <div class="flex justify-between">
            <span class="text-gray-500">📱 Điện thoại</span>
            <span>{{ profile.taiKhoan?.soDienThoai }}</span>
        </div>

        <div class="flex justify-between">
            <span class="text-gray-500">🚻 Giới tính</span>
            <span>{{ profile.gioiTinh || "Chưa cập nhật" }}</span>
        </div>

        <div class="flex justify-between">
            <span class="text-gray-500">🎂 Ngày sinh</span>
            <span>{{ formatDate(profile.ngaySinh) }}</span>
        </div>

        <div class="flex justify-between">
            <span class="text-gray-500">💼 Ngày làm</span>
            <span>{{ formatDate(profile.ngayLam) }}</span>
        </div>

        <div class="flex justify-between items-start">
            <span class="text-gray-500">📍 Địa chỉ</span>

            <span class="text-right max-w-[180px]">
                {{ profile.diaChi || "Chưa cập nhật" }}
            </span>
        </div>

    </div>

    <hr class="my-6">

    <!-- Nút -->
   <div class="grid grid-cols-2 gap-3">

    <button
        @click="showEdit = true"
        class="bg-blue-500 hover:bg-blue-600 text-white rounded-xl py-3 font-semibold duration-200"
    >
        ✏️ Chỉnh sửa
    </button>

    <button
        @click="showPassword = true"
        class="bg-orange-500 hover:bg-orange-600 text-white rounded-xl py-3 font-semibold duration-200"
    >
        🔒 Đổi mật khẩu
    </button>

</div>

</div>

        </div>


        <!-- Bên phải -->
        <div class="lg:col-span-2">

        <!-- Card lịch sử hoạt động -->
<div class="bg-white rounded-2xl shadow-sm p-6 h-full">

    <!-- Tiêu đề -->
    <div class="flex justify-between items-center mb-6">

        <div>
            <h2 class="text-2xl font-bold">
                📋 Lịch sử hoạt động
            </h2>

            <p class="text-gray-500 text-sm mt-1">
                Những lần nhập kho gần đây
            </p>
        </div>

        <span
            class="bg-blue-100 text-blue-700 px-4 py-2 rounded-xl text-sm font-semibold"
        >
            {{ activities.length }} hoạt động
        </span>

    </div>

    <!-- Timeline -->
    <div
        v-if="activities.length"
        class="space-y-5 max-h-[520px] overflow-y-auto pr-2"
    >

        <div
            v-for="item in activities"
            :key="item.id"
            class="flex gap-4"
        >

            <!-- Chấm timeline -->
            <div class="flex flex-col items-center">

                <div
                    class="w-4 h-4 rounded-full bg-green-500 border-4 border-green-200"
                ></div>

                <div
                    class="flex-1 w-[2px] bg-gray-200 mt-1"
                ></div>

            </div>

            <!-- Nội dung -->
            <div
                class="flex-1 border rounded-xl p-4 hover:bg-gray-50 transition"
            >

                <div class="flex justify-between items-center">

                    <h3 class="font-bold text-lg">
                        {{ item.medicine }}
                    </h3>

                    <span
                        class="text-sm text-gray-500"
                    >
                        {{ formatDate(item.date) }}
                    </span>

                </div>

                <div class="mt-3 grid grid-cols-2 gap-3 text-sm">

                    <div>
                        <span class="text-gray-500">
                            Số lô
                        </span>

                        <div class="font-semibold text-blue-600">
                            {{ item.soLo }}
                        </div>
                    </div>

                    <div>
                        <span class="text-gray-500">
                            Số lượng nhập
                        </span>

                        <div class="font-semibold">
                            {{ item.quantity }}
                        </div>
                    </div>

                </div>

                <div class="mt-4 flex justify-between items-center">

                    <span
                        class="bg-green-100 text-green-700 px-3 py-1 rounded-full text-sm"
                    >
                        {{ item.status }}
                    </span>

                    <button
    @click="openDetail(item)"
    class="bg-blue-500 hover:bg-blue-600 text-white px-5 py-2 rounded-xl"
>
    Xem chi tiết
</button>

                </div>

            </div>

        </div>

    </div>

    <!-- Không có dữ liệu -->
    <div
        v-else
        class="text-center text-gray-400 py-20"
    >

        📦

        <p class="mt-3">
            Chưa có hoạt động nào.
        </p>

    </div>

</div>

        </div>

    </div>


    <!-- Thống kê -->
    <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-6">

        <!-- Card 1 -->

        <!-- Card 2 -->

        <!-- Card 3 -->

        <!-- Card 4 -->

    </div>

</div>


<div
    v-if="showEdit"
    class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"
>

    <div class="bg-white rounded-2xl w-[650px] p-6 shadow-xl">

        <div class="flex justify-between items-center mb-6">

            <h2 class="text-2xl font-bold">
                ✏️ Chỉnh sửa thông tin
            </h2>

            <button
                @click="showEdit = false"
                class="text-2xl"
            >
                ✕
            </button>

        </div>

        <!-- Form -->

        <div class="space-y-4">

            <div>
                <label class="block mb-2 font-medium">Họ tên</label>
                <input
                    v-model="profile.hoTen"
                    class="w-full border rounded-xl px-4 py-3"
                >
            </div>

            <div>
                <label class="block mb-2 font-medium">Giới tính</label>

                <select
                    v-model="profile.gioiTinh"
                    class="w-full border rounded-xl px-4 py-3"
                >
                    <option>Nam</option>
                    <option>Nữ</option>
                </select>

            </div>

            <div>
                <label class="block mb-2 font-medium">Ngày sinh</label>

                <input
                    type="date"
                    v-model="profile.ngaySinh"
                    class="w-full border rounded-xl px-4 py-3"
                >
            </div>

            <div>
                <label class="block mb-2 font-medium">Địa chỉ</label>

                <textarea
                    rows="3"
                    v-model="profile.diaChi"
                    class="w-full border rounded-xl px-4 py-3"
                ></textarea>

            </div>

        </div>

        <div class="flex justify-end gap-3 mt-8">

            <button
                @click="showEdit = false"
                class="px-5 py-3 rounded-xl border"
            >
                Hủy
            </button>

            <button
                class="bg-blue-500 hover:bg-blue-600 text-white px-5 py-3 rounded-xl"
            >
                💾 Lưu thay đổi
            </button>

        </div>

    </div>

</div>




<div
    v-if="showPassword"
    class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"
>

    <!-- Khung popup -->
    <div class="bg-white rounded-2xl w-[500px] p-6 shadow-xl">

        <div class="flex justify-between items-center mb-6">

            <h2 class="text-2xl font-bold">
                🔒 Đổi mật khẩu
            </h2>

            <button
                @click="showPassword = false"
                class="text-2xl"
            >
                ✕
            </button>

        </div>

        <div class="space-y-5">

            <!-- Mật khẩu cũ -->
            <div>
                <label class="block mb-2 font-medium">
                    Mật khẩu hiện tại
                </label>

                <input
                    type="password"
                    placeholder="Nhập mật khẩu hiện tại"
                    class="w-full border rounded-xl px-4 py-3 focus:ring-2 focus:ring-orange-400 outline-none"
                />
            </div>

            <!-- Mật khẩu mới -->
            <div>
                <label class="block mb-2 font-medium">
                    Mật khẩu mới
                </label>

                <input
                    type="password"
                    placeholder="Nhập mật khẩu mới"
                    class="w-full border rounded-xl px-4 py-3 focus:ring-2 focus:ring-orange-400 outline-none"
                />
            </div>

            <!-- Xác nhận -->
            <div>
                <label class="block mb-2 font-medium">
                    Xác nhận mật khẩu
                </label>

                <input
                    type="password"
                    placeholder="Nhập lại mật khẩu mới"
                    class="w-full border rounded-xl px-4 py-3 focus:ring-2 focus:ring-orange-400 outline-none"
                />
            </div>

        </div>

        <div class="flex justify-end gap-3 mt-8">

            <button
                @click="showPassword = false"
                class="px-5 py-2 rounded-xl border hover:bg-gray-100"
            >
                Hủy
            </button>

            <button
                class="bg-orange-500 hover:bg-orange-600 text-white px-5 py-2 rounded-xl"
            >
                🔒 Đổi mật khẩu
            </button>

        </div>

    </div>

</div>

<div
    v-if="showDetail"
    class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"
>
   <div class="bg-white rounded-2xl w-[900px] p-6 shadow-xl max-h-[90vh] overflow-y-auto">
  
<div class="grid grid-cols-2 gap-6">

    <!-- Thông tin thuốc -->
    <div class="bg-blue-50 rounded-xl p-5">

        <h3 class="font-bold text-lg mb-4">
            💊 Thông tin thuốc
        </h3>

        <div class="space-y-3">

            <div class="flex justify-between">
                <span class="text-gray-500">Tên thuốc</span>
                <span class="font-semibold">{{ selectedBatch.thuoc?.tenThuoc }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">Mã lô</span>
                <span class="font-semibold text-blue-600">{{ selectedBatch.soLo }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">Đơn vị</span>
                <span>{{ selectedBatch.thuoc?.donViTinh }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">Giá nhập</span>
                <span class="font-semibold text-green-600">
                    {{ Number(selectedBatch.donGiaNhap).toLocaleString() }} đ
                </span>
            </div>

        </div>

    </div>

    <!-- Thông tin lô -->
    <div class="bg-orange-50 rounded-xl p-5">

        <h3 class="font-bold text-lg mb-4">
            📦 Thông tin lô
        </h3>

        <div class="space-y-3">

            <div class="flex justify-between">
                <span class="text-gray-500">SL nhập</span>
                <span class="font-semibold">{{ selectedBatch.soLuongNhap }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">SL còn</span>
                <span class="font-semibold text-green-600">{{ selectedBatch.soLuongConLai }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">Ngày nhập</span>
                <span>{{ selectedBatch.ngayNhap?.substring(0,10) }}</span>
            </div>

            <div class="flex justify-between">
                <span class="text-gray-500">Hạn sử dụng</span>
                <span>{{ selectedBatch.hanSuDung }}</span>
            </div>

        </div>

    </div>

</div>




<!-- Người nhập -->

<div class="mt-6 bg-gray-50 rounded-xl p-5">

    <h3 class="font-bold text-lg mb-4">
        👤 Người nhập kho
    </h3>

    <div class="flex items-center gap-4">

        <div
            class="w-14 h-14 rounded-full bg-blue-500 text-white flex items-center justify-center text-xl font-bold"
        >
            {{ selectedBatch.nhanVien?.hoTen?.charAt(0) }}
        </div>

        <div>

            <div class="font-semibold text-lg">
                {{ selectedBatch.nhanVien?.hoTen }}
            </div>

            <div class="text-gray-500">
                {{ selectedBatch.nhanVien?.taiKhoan?.vaiTro }}
            </div>

        </div>

    </div>

</div>

<!-- Thống kê -->

<div class="mt-6 grid grid-cols-3 gap-4">

    <div class="bg-green-50 rounded-xl p-4 text-center">

        <div class="text-gray-500">
            Đã xuất
        </div>

        <div class="text-2xl font-bold text-green-600">
            {{ selectedBatch.soLuongNhap - selectedBatch.soLuongConLai }}
        </div>

    </div>

    <div class="bg-blue-50 rounded-xl p-4 text-center">

        <div class="text-gray-500">
            Còn lại
        </div>

        <div class="text-2xl font-bold text-blue-600">
            {{ selectedBatch.soLuongConLai }}
        </div>

    </div>

    <div class="bg-yellow-50 rounded-xl p-4 text-center">

        <div class="text-gray-500">
            Trạng thái
        </div>

        <span
            class="inline-block mt-2 px-3 py-1 rounded-full bg-green-100 text-green-700 font-semibold"
        >
            {{ selectedBatch.trangThai }}
        </span>

    </div>

   
</div>

<!-- Footer -->

 <div class="flex justify-end mt-8">

    <button
        @click="showDetail = false"
        class="px-6 py-3 rounded-xl bg-blue-500 hover:bg-blue-600 text-white font-semibold"
    >
        Đóng
    </button>

</div>
</div>
</div>

</template>