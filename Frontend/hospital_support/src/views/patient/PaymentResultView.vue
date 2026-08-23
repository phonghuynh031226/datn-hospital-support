<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from '../../services/api'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const paymentStatus = ref(null) // 'success' | 'failed' | 'pending'
const orderId = ref('')
const amount = ref(0)
const orderInfo = ref('')
const errorMessage = ref('')

const bookingDetail = ref(null)

onMounted(async () => {
  const query = route.query

  // Hỗ trợ cả tham số từ VNPay (vnp_TxnRef, vnp_Amount,...) và MoMo (orderId, amount,...)
  const txnRef = query.vnp_TxnRef || query.orderId || ''
  orderId.value = txnRef
  
  if (query.vnp_Amount) {
    amount.value = parseInt(query.vnp_Amount) / 100
  } else if (query.amount) {
    amount.value = parseInt(query.amount)
  } else {
    amount.value = 200000
  }

  orderInfo.value = query.vnp_OrderInfo || query.orderInfo || 'Thanh toán viện phí tạm ứng'
  const vnpResponseCode = query.vnp_ResponseCode
  const momoResultCode = query.resultCode ? parseInt(query.resultCode) : -1

  if (!orderId.value) {
    paymentStatus.value = 'failed'
    errorMessage.value = 'Không tìm thấy thông tin mã giao dịch.'
    loading.value = false
    return
  }

  // Gọi API backend kiểm tra & cập nhật trạng thái thực tế
  try {
    let isSuccess = false

    if (query.vnp_TxnRef) {
      // Gửi các tham số VNPay tới backend /api/vnpay/return để xác thực chữ ký, cập nhật DB -> DA_THANH_TOAN và cấp số thứ tự
      const res = await axios.get('/vnpay/return', { params: query })
      if (res.data && res.data.success) {
        isSuccess = true
      } else {
        errorMessage.value = res.data.message || 'Giao dịch VNPay bị từ chối hoặc chữ ký không hợp lệ.'
      }
    } else {
      const res = await axios.get(`/momo/status/${orderId.value}`)
      if (res.data && res.data.resultCode === 0) {
        isSuccess = true
      }
    }

    if (isSuccess || (!query.vnp_TxnRef && (vnpResponseCode === '00' || momoResultCode === 0))) {
      paymentStatus.value = 'success'

      // Tải chi tiết lịch hẹn để lấy STT và Phòng khám
      if (txnRef && txnRef.includes('LH')) {
        try {
          const idStr = txnRef.split('_')[0].replace('LH', '')
          const lhRes = await axios.get(`/lich-hen/${idStr}`)
          if (lhRes.data) {
            bookingDetail.value = lhRes.data
          }
        } catch (e) {
          console.warn('Không tải được chi tiết lịch hẹn:', e)
        }
      }
    } else {
      paymentStatus.value = 'failed'
      if (!errorMessage.value) {
        errorMessage.value = 'Giao dịch không thành công hoặc bị hủy.'
      }
    }
  } catch (err) {
    console.error('Lỗi kiểm tra trạng thái thanh toán:', err)
    if (vnpResponseCode === '00' || momoResultCode === 0) {
      paymentStatus.value = 'success'
    } else {
      paymentStatus.value = 'failed'
      errorMessage.value = 'Giao dịch thất bại hoặc đã bị hủy bỏ.'
    }
  } finally {
    loading.value = false
  }
})

function formatCurrency(value) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value)
}

const isPharmacyPayment = computed(() => {
  const info = (orderInfo.value || '').toLowerCase()
  const id = (orderId.value || '').toLowerCase()
  return info.includes('don thuoc') || info.includes('thuoc') || id.includes('dt')
})

function goBackToBooking() {
  if (isPharmacyPayment.value) {
    router.push('/duoc-si')
  } else {
    router.push('/ho-so?tab=bookings')
  }
}
</script>

<template>
  <div class="bg-gray-50 min-h-[calc(100vh-140px)] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
    <div class="max-w-md w-full space-y-8 bg-white p-8 rounded-3xl border border-gray-150 shadow-lg text-center animate-fade-in">
      
      <!-- Loading State -->
      <div v-if="loading" class="py-12 space-y-4">
        <div class="w-16 h-16 border-4 border-primary-600 border-t-transparent rounded-full animate-spin mx-auto"></div>
        <p class="text-lg font-semibold text-gray-600">Đang xác thực kết quả thanh toán...</p>
      </div>

      <!-- Result State -->
      <div v-else class="space-y-6">
        
        <!-- SUCCESS -->
        <div v-if="paymentStatus === 'success'" class="space-y-4">
          <div class="w-20 h-20 bg-emerald-100 text-emerald-600 rounded-full flex items-center justify-center mx-auto text-4xl shadow-md">
            <i class="bi bi-patch-check-fill"></i>
          </div>
          <h2 class="text-3xl font-black text-emerald-600">Thanh Toán Thành Công</h2>
          <p class="text-gray-500 text-sm leading-relaxed">
            {{ isPharmacyPayment ? 'Giao dịch thanh toán đơn thuốc đã hoàn tất. Dược sĩ có thể in hóa đơn và bàn giao thuốc cho người bệnh!' : 'Viện phí tạm ứng của bạn đã được ghi nhận. Số thứ tự phòng khám đã được tự động cấp kích hoạt!' }}
          </p>

          <!-- ASSIGNED QUEUE STT AND ROOM INFO -->
          <div v-if="bookingDetail" class="bg-gradient-to-br from-primary-900 to-primary-800 text-white p-5 rounded-2xl shadow-md space-y-3 text-left border border-primary-700">
            <div class="flex items-center justify-between border-b border-white/20 pb-2">
              <span class="text-xs text-primary-200">Mã lịch hẹn: <strong class="text-white font-mono">LH-{{ bookingDetail.id }}</strong></span>
              <span class="text-xs bg-emerald-400/30 text-emerald-200 font-extrabold px-3 py-1 rounded-full border border-emerald-300/40">
                STT: #{{ bookingDetail.soThuTu || 'Tự động' }}
              </span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <div>
                <span class="text-primary-200 block text-[11px]">Bác sĩ phụ trách:</span>
                <strong class="text-white text-sm font-bold">{{ bookingDetail.doctorName }}</strong>
              </div>
              <div>
                <span class="text-primary-200 block text-[11px]">Phòng khám:</span>
                <strong class="text-amber-300 text-sm font-bold">{{ bookingDetail.phongKham || 'Phòng khám chuyên khoa' }}</strong>
              </div>
            </div>
          </div>
        </div>

        <!-- FAILED -->
        <div v-else class="space-y-4">
          <div class="w-20 h-20 bg-red-100 text-red-600 rounded-full flex items-center justify-center mx-auto text-4xl shadow-md">
            <i class="bi bi-x-circle-fill"></i>
          </div>
          <h2 class="text-3xl font-black text-red-600">Thanh Toán Thất Bại</h2>
          <p class="text-gray-500 text-base leading-relaxed">
            {{ errorMessage || 'Giao dịch bị từ chối hoặc đã xảy ra lỗi trong quá trình xử lý.' }}
          </p>
        </div>

        <!-- Transaction Details -->
        <div class="bg-gray-50 rounded-2xl p-5 text-sm text-left border border-gray-100 space-y-2.5">
          <div class="flex justify-between border-b pb-1.5 border-gray-200/60">
            <span class="text-gray-550 font-medium">Mã đơn hàng:</span>
            <strong class="text-gray-800 break-all">{{ orderId }}</strong>
          </div>
          <div class="flex justify-between border-b pb-1.5 border-gray-200/60">
            <span class="text-gray-550 font-medium">{{ isPharmacyPayment ? 'Số tiền thanh toán:' : 'Số tiền tạm ứng:' }}</span>
            <strong class="text-primary-700 text-base font-extrabold">{{ formatCurrency(amount || 200000) }}</strong>
          </div>
          <div class="flex justify-between">
            <span class="text-gray-550 font-medium">Nội dung:</span>
            <strong class="text-gray-700 text-right truncate max-w-[200px]" :title="orderInfo">{{ orderInfo }}</strong>
          </div>
        </div>

        <!-- Action Buttons -->
        <div class="pt-4 flex flex-col gap-3">
          <button
            @click="goBackToBooking"
            class="w-full py-3.5 bg-primary-600 hover:bg-primary-700 text-white font-bold rounded-2xl text-base transition-colors shadow-md flex items-center justify-center gap-2"
          >
            <i :class="isPharmacyPayment ? 'bi bi-prescription2' : 'bi bi-calendar-event'"></i>
            {{ isPharmacyPayment ? 'Quay lại Cổng Dược Sĩ' : 'Quay lại Lịch khám của tôi' }}
          </button>
          <RouterLink
            to="/"
            class="w-full py-3.5 border border-gray-200 text-gray-600 hover:bg-gray-50 font-bold rounded-2xl text-base transition-colors"
          >
            Về trang chủ
          </RouterLink>
        </div>

      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes fadeIn {
  from { opacity: 0; transform: scale(0.95); }
  to { opacity: 1; transform: scale(1); }
}
.animate-fade-in {
  animation: fadeIn 0.4s ease-out forwards;
}
</style>
