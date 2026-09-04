<script setup>
defineProps({
  currentCallingPatient: {
    type: Object,
    default: null
  },
  queueList: {
    type: Array,
    default: () => []
  }
})
</script>

<template>
  <div class="space-y-6 animate-fade-in">

    <div class="bg-white p-4 rounded-2xl border border-blue-100 shadow-2xs">
      <h2 class="text-lg font-black text-slate-800 flex items-center gap-2">
        <i class="bi bi-megaphone-fill text-blue-600"></i>
        Màn Hình Thứ Tự Nhận Thuốc 
      </h2>

      <p class="text-xs text-slate-500 mt-0.5">
        Màn hình giám sát và hiển thị tiến trình gọi tên phát thuốc tự động tại Nhà thuốc.
      </p>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">

      <!-- BỆNH NHÂN ĐANG ĐƯỢC GỌI -->
      <div
        class="lg:col-span-8 bg-white p-6 md:p-8 rounded-3xl border border-blue-100 flex flex-col justify-between space-y-6 shadow-md relative overflow-hidden"
      >

        <div
          class="absolute top-0 right-0 w-80 h-80 bg-blue-500/5 rounded-full blur-3xl -mr-20 -mt-20"
        ></div>

        <div class="space-y-6 z-10 relative">

          <span
            class="text-[9px] font-black tracking-widest bg-blue-50 text-blue-600 border border-blue-100 px-3 py-1 rounded-full uppercase"
          >
            📢 HỆ THỐNG PHÁT LOA TỰ ĐỘNG (TTS ON)
          </span>

          <div class="space-y-4">

            <h3 class="text-slate-600 text-xs font-bold uppercase tracking-wider">
              Số Thứ Tự Đang Được Gọi:
            </h3>

            <div
              v-if="currentCallingPatient"
              class="bg-blue-50/60 border border-blue-200 rounded-3xl p-6 md:p-8 text-center space-y-4 shadow-xs"
            >

              <div
                class="animate-bounce inline-block bg-blue-600 text-white font-black text-xs px-4 py-1.5 rounded-full shadow-lg"
              >
                XIN MỜI BỆNH NHÂN
              </div>

              <h1
                class="text-3xl md:text-5xl font-black text-blue-700 font-sans tracking-wide"
              >
                {{ currentCallingPatient.name }}
              </h1>

              <div class="flex justify-center items-center gap-8 mt-2">

                <div>
                  <span class="text-[10px] text-slate-500 uppercase block font-bold">
                    Mã Đơn
                  </span>

                  <span class="font-mono text-lg font-bold text-slate-800">
                    {{ currentCallingPatient.code }}
                  </span>
                </div>

                <div class="w-px h-8 bg-slate-200"></div>

                <div>
                  <span class="text-[10px] text-slate-500 uppercase block font-bold">
                    Địa Điểm Nhận
                  </span>

                  <span class="text-base font-black text-blue-700 uppercase">
                    Nhà thuốc bệnh viện
                  </span>
                </div>

              </div>
            </div>

            <div
              v-else
              class="bg-slate-50 border border-blue-50 rounded-3xl p-16 text-center text-slate-450"
            >
              <span class="text-4xl block mb-3 opacity-60">📢</span>

              <p class="font-bold text-slate-700">
                Không có bệnh nhân nào đang được phát loa gọi tên.
              </p>

              <p class="text-[11px] text-slate-450 mt-1">
                Dược sĩ hãy nhấn "Phát loa gọi tên" trong tab Xử lý đơn thuốc
                để gọi bệnh nhân tiếp theo.
              </p>
            </div>

          </div>
        </div>

        <div
          class="bg-blue-50/80 border border-blue-100/50 p-4 rounded-2xl text-xs text-slate-600 flex items-center gap-2.5 z-10 relative"
        >
          <span class="text-lg">📢</span>

          <span>
            <strong>Mẹo nhỏ:</strong>
            Hệ thống tự động chuyển đổi mã đơn thuốc và gọi tên bệnh nhân
            bằng tiếng Việt chuẩn thông qua công nghệ Voice Synthesis trên trình duyệt.
          </span>
        </div>

      </div>

      <!-- HÀNG ĐỢI -->
      <div
        class="lg:col-span-4 bg-white p-5 rounded-3xl border border-blue-100 shadow-xs space-y-4"
      >

        <h3
          class="text-xs font-bold text-slate-800 flex items-center justify-between border-b border-blue-50 pb-2"
        >
          <span>Hàng đợi tiếp nhận lấy thuốc</span>

          <span
            class="text-[10px] bg-blue-50 text-blue-600 px-2 py-0.5 rounded-sm font-mono"
          >
            {{ queueList.length }} ca
          </span>
        </h3>

        <div class="space-y-2.5 max-h-[400px] overflow-y-auto pr-1">

          <div
            v-for="item in queueList"
            :key="item.code"
            class="p-3.5 bg-slate-50 border rounded-2xl flex items-center justify-between transition-all"
            :class="
              item.status === 'Đang soạn thuốc'
                ? 'border-blue-400/55 bg-blue-50/60'
                : 'border-slate-100'
            "
          >

            <div>
              <div class="flex items-center gap-2">

                <span
                  class="font-mono text-xs font-bold"
                  :class="
                    item.status === 'Đang soạn thuốc'
                      ? 'text-blue-600'
                      : 'text-slate-650'
                  "
                >
                  {{ item.code }}
                </span>

                <span
                  class="text-[8px] font-bold px-1.5 py-0.5 rounded-sm"
                  :class="
                    item.status === 'Đang soạn thuốc'
                      ? 'bg-blue-100 text-blue-800'
                      : 'bg-amber-100 text-amber-800'
                  "
                >
                  {{ item.status === 'Đang soạn thuốc' ? 'Đang soạn' : 'Chờ gọi' }}
                </span>

              </div>

              <h4 class="font-semibold text-slate-800 mt-1 text-xs">
                {{ item.name }}
              </h4>
            </div>

            <div class="text-right">

              <span class="text-[10px] text-slate-450 block font-bold">
                STT nhận
              </span>

              <span class="font-bold text-slate-700 font-mono text-sm">
                #{{ item.stt }}
              </span>

            </div>

          </div>

          <div
            v-if="queueList.length === 0"
            class="text-center py-16 text-slate-400 text-xs"
          >
            Không có bệnh nhân chờ nhận thuốc.
          </div>

        </div>
      </div>

    </div>
  </div>
</template>