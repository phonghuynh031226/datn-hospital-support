<script setup>
const qaList = [
  { q: 'Bảo hiểm y tế (BHYT) đồng chi trả như thế nào?', a: 'Khám đúng tuyến hỗ trợ 80% - 100%, trái tuyến hỗ trợ 40% chi phí điều trị nội trú.' },
  { q: 'Làm thế nào để lấy số khám ưu tiên?', a: 'Bệnh nhân đặt lịch trực tuyến và thanh toán online trước sẽ được cấp STT ưu tiên.' },
  { q: 'Phòng xét nghiệm ở đâu?', a: 'Tầng trệt, phòng P.104 (X-Quang & Siêu âm) và P.105 (Xét nghiệm máu).' },
  { q: 'Bệnh nhân đi xét nghiệm xong quay lại có cần lấy số mới không?', a: 'Không. Bệnh nhân giữ nguyên STT cũ, quay lại gặp điều dưỡng trước phòng khám để được xếp vào Làn 2 (ưu tiên đọc kết quả nhanh).' }
]
</script>

<template>
  <div class="grid grid-cols-1 md:grid-cols-2 gap-8 animate-fade-in bg-gray-50 p-6 md:p-8 min-h-[calc(100vh-112px)]">
    <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-4">
      <h3 class="text-lg font-bold text-indigo-800 border-b pb-2 flex items-center gap-1.5"><i class="bi bi-signpost-split-fill"></i>Quy trình phân luồng 2 làn đường</h3>
      <ul class="space-y-3.5 text-sm text-gray-700">
        <li class="flex items-start gap-2.5"><span class="w-5 h-5 rounded-full bg-blue-100 text-blue-700 font-bold text-xs flex items-center justify-center flex-shrink-0">1</span><span><strong>Làn 1 — Khám mới:</strong> BN chưa có kết quả gì, cần bác sĩ hỏi bệnh, nghe tim phổi, viết chỉ định (tốn thời gian nhất).</span></li>
        <li class="flex items-start gap-2.5"><span class="w-5 h-5 rounded-full bg-emerald-100 text-emerald-700 font-bold text-xs flex items-center justify-center flex-shrink-0">2</span><span><strong>Làn 2 — Có kết quả:</strong> BN đã xét nghiệm xong, chỉ cần BS đọc KQ và kê đơn (rất nhanh, 1-2 phút).</span></li>
        <li class="flex items-start gap-2.5"><span class="w-5 h-5 rounded-full bg-purple-100 text-purple-700 font-bold text-xs flex items-center justify-center flex-shrink-0">3</span><span><strong>Quy tắc so le:</strong> Gọi 1 người Làn 1 → 1 người Làn 2 → luân phiên. Nếu 1 làn hết → gọi từ làn còn lại.</span></li>
        <li class="flex items-start gap-2.5"><span class="w-5 h-5 rounded-full bg-amber-100 text-amber-700 font-bold text-xs flex items-center justify-center flex-shrink-0">4</span><span><strong>BN quay lại:</strong> Giữ nguyên STT cũ, được ưu tiên xếp vào Làn 2 để đọc kết quả nhanh.</span></li>
      </ul>
    </div>
    <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-4">
      <h3 class="text-lg font-bold text-indigo-800 border-b pb-2 flex items-center gap-1.5"><i class="bi bi-chat-dots-fill"></i>Giải đáp thắc mắc thường gặp</h3>
      <div class="space-y-3">
        <div v-for="(item, idx) in qaList" :key="idx" class="p-3.5 bg-gray-50 rounded-2xl border text-sm space-y-1 border-gray-100">
          <p class="font-bold text-gray-800">Q: {{ item.q }}</p>
          <p class="text-gray-600 leading-relaxed">A: {{ item.a }}</p>
        </div>
      </div>
    </div>
  </div>
</template>
