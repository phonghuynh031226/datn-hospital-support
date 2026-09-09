<template>
  <div class="lg:col-span-8 bg-white p-6 rounded-3xl border border-blue-100 shadow-xs min-h-[500px] flex flex-col justify-between">
    <div v-if="activePrescription && activePrescription.id" class="space-y-6 flex-1 flex flex-col justify-between animate-fade-in">
      
      <!-- STEP-BY-STEP PROGRESS BAR -->
      <div class="flex items-center justify-between border-b border-blue-50 pb-4">
        <div class="flex items-center gap-3">
          <span class="font-bold text-xs text-blue-800">Quy trình cấp phát:</span>
          <div class="flex items-center gap-2">
            <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                  :class="currentDispenseStep === 'detail' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
              1. Chi tiết đơn
            </span>
            <span class="text-slate-400 text-[10px]">/</span>
            <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                  :class="currentDispenseStep === 'verify' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
              2. Soạn & Nhập số lượng
            </span>
            <span class="text-slate-400 text-[10px]">/</span>
            <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                  :class="currentDispenseStep === 'payment' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
              3. Thanh toán
            </span>
            <span class="text-slate-400 text-[10px]">/</span>
            <span class="px-2.5 py-1 text-[10px] font-bold rounded-lg"
                  :class="currentDispenseStep === 'complete' ? 'bg-blue-600 text-white shadow-xs' : 'bg-blue-50 text-blue-700'">
              4. In nhãn & hóa đơn
            </span>
          </div>
        </div>
        <button 
          @click="$emit('reset-flow')" 
          class="text-xs font-bold text-slate-500 hover:text-slate-700 px-3 py-1 bg-slate-100 rounded-lg"
        >
          Đóng
        </button>
      </div>

      <!-- ==================== STEP 1: DETAILS ==================== -->
      <div v-if="currentDispenseStep === 'detail'" class="space-y-6 flex-1 flex flex-col justify-between">
        <div class="space-y-6">
          <div class="flex flex-col sm:flex-row justify-between items-start sm:items-center border-b border-blue-50 pb-3 gap-2">
            <div>
              <h3 class="text-base font-extrabold text-slate-800 flex items-center gap-2">
                Đơn thuốc: <span class="font-mono text-blue-600 font-black text-lg">{{ activePrescription.code }}</span>
              </h3>
              <p class="text-xs text-slate-500 mt-0.5">
                Bệnh nhân: <strong class="text-slate-800">{{ activePrescription.patientName }}</strong> ({{ activePrescription.patientAge }} tuổi) | Bác sĩ: <span class="italic text-slate-700 font-semibold">{{ activePrescription.doctor }}</span> | Ngày kê đơn: <span class="font-mono text-slate-700 font-semibold">{{ activePrescription.date }}</span>
              </p>
            </div>
            <span class="text-[10px] font-bold px-3 py-1 rounded-full uppercase bg-amber-100 text-amber-800 border border-amber-200">
              {{ activePrescription.status }}
            </span>
          </div>

          <div class="bg-blue-50/60 p-3.5 rounded-2xl border border-blue-100/50 text-xs">
            <span class="text-[9px] text-blue-600/85 font-bold uppercase block tracking-wider mb-0.5">Chẩn đoán từ bác sĩ:</span>
            <p class="font-semibold text-slate-800 italic">"{{ activePrescription.diagnose }}"</p>
          </div>

          <div class="space-y-3">
            <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Danh mục thuốc BHYT chỉ định:</h4>
            <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
              <table class="w-full text-left text-xs border-collapse">
                <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
                  <tr>
                    <th class="py-2.5 px-4">Tên thuốc</th>
                    <th class="py-2.5 px-4 text-center">Số lượng kê đơn</th>
                    <th class="py-2.5 px-4">Đơn vị</th>
                    <th class="py-2.5 px-4">Hướng dẫn sử dụng chi tiết</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                  <tr v-for="item in activePrescription?.medicines" :key="item.id">
                    <td class="py-3 px-4 text-xs font-semibold">{{ item.medicine?.tenThuoc }}</td>
                    <td class="py-3 px-4 text-xs text-center font-mono font-bold text-blue-600">{{ item.soLuong }}</td>
                    <td class="py-3 px-4 text-xs">{{ item.medicine?.donViTinh }}</td>
                    <td class="py-3 px-4 text-xs italic text-slate-500">{{ item.huongDanSuDung }}</td>
                  </tr>
                  <tr v-if="!activePrescription?.medicines || activePrescription.medicines.length === 0">
                    <td colspan="4" class="py-6 text-center text-slate-400 text-xs">Đang tải danh sách thuốc...</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div class="border-t border-blue-100 pt-5 mt-6 flex justify-end gap-3 shrink-0">
          <button 
            v-if="activePrescription.status !== 'Đã nhận thuốc'"
            @click="$emit('start-dispense')"
            class="py-3 px-6 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-2xl text-xs shadow-md shadow-blue-200 transition-all flex items-center gap-2"
          >
            <i class="bi bi-play-fill text-sm"></i> Bắt đầu soạn & lấy thuốc
          </button>
          <button v-else 
            @click="$emit('open-receipt', activePrescription)"
            class="py-3 px-5 bg-slate-100 hover:bg-slate-200 border border-slate-250 text-slate-700 font-bold rounded-2xl text-xs transition-all flex items-center gap-2"
          >
            <i class="bi bi-printer"></i> In hóa đơn biên lai
          </button>
        </div>
      </div>

      <!-- ==================== STEP 2: VERIFY ==================== -->
      <div v-else-if="currentDispenseStep === 'verify'" class="space-y-6 flex-1 flex flex-col justify-between">
        <div class="space-y-6">
          <div class="flex justify-between items-center border-b border-blue-50 pb-2">
            <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 2: Soạn thuốc & Kiểm tra tồn kho cấp phát:</h4>
            <span class="text-[10px] text-slate-450 font-medium">* Dược sĩ phát đúng và đủ số lượng theo đơn chỉ định của Bác sĩ</span>
          </div>

          <div class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
            <table class="w-full text-left text-xs border-collapse">
              <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
                <tr>
                  <th class="py-2.5 px-4">Tên thuốc chỉ định</th>
                  <th class="py-2.5 px-3 text-center">Đơn kê</th>
                  <th class="py-2.5 px-3 text-center">Thực cấp</th>
                  <th class="py-2.5 px-4">Tồn kho quầy</th>
                  <th class="py-2.5 px-4 text-center">Tác vụ</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-blue-50 text-slate-700 bg-white">
                <tr v-for="m in verifiedMedicines" :key="m.name">
                  <td class="py-3 px-4">
                    <p class="font-bold text-slate-800">{{ m.name }}</p>
                    <p class="text-[10px] text-slate-500 mt-0.5 leading-normal font-mono italic">{{ m.use }}</p>
                  </td>
                  <td class="py-3 px-3 text-center font-mono font-semibold text-slate-600">
                    {{ m.qty }} <span class="text-[10px] text-slate-400 font-normal">{{ m.unit }}</span>
                  </td>
                  <td class="py-3 px-3 text-center">
                    <div class="flex items-center justify-center gap-1">
                      <span class="inline-block bg-blue-50 border border-blue-200 rounded-lg px-2.5 py-1 text-center text-blue-750 font-bold text-xs font-mono">
                        {{ m.qty }}
                      </span>
                      <span class="text-[10px] text-slate-500">{{ m.unit }}</span>
                    </div>
                  </td>
                  <td class="py-3 px-4">
                    <div class="flex items-center gap-2">
                      <span class="inline-block w-2 h-2 rounded-full" 
                            :class="checkStock(m.name, m.verifiedQty).ok ? 'bg-emerald-500' : 'bg-rose-500'">
                      </span>
                      <span class="font-bold text-[11px]" 
                            :class="checkStock(m.name, m.verifiedQty).ok ? 'text-emerald-600' : 'text-rose-600'">
                        {{ checkStock(m.name, m.verifiedQty).text }}
                      </span>
                    </div>
                  </td>
                  <td class="py-3 px-4 text-center">
                    <span v-if="!checkStock(m.name, m.verifiedQty).ok" class="text-[10px] text-rose-500 font-bold">Thiếu hàng</span>
                    <span v-else class="text-[10px] text-emerald-600 font-bold">✓ Đủ thuốc</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- Mua thêm -->
          <div class="space-y-3 pt-2">
            <div class="flex justify-between items-center border-t border-blue-50 pt-4">
              <h4 class="text-xs font-bold text-emerald-600 uppercase tracking-wider flex items-center gap-1.5">
                <i class="bi bi-cart-plus-fill"></i> Bệnh nhân có yêu cầu mua thêm thuốc ngoài đơn:
              </h4>
              <button 
                @click="$emit('update:show-add-extra', !showAddExtraForm)"
                class="py-1 px-3 border border-emerald-250 hover:border-emerald-500 bg-emerald-50 text-emerald-600 font-bold rounded-xl text-[10px] transition-colors"
              >
                {{ showAddExtraForm ? 'Hủy bỏ' : '+ Thêm thuốc mua kèm' }}
              </button>
            </div>

            <div v-if="showAddExtraForm" class="bg-emerald-50/30 border border-emerald-100 p-4 rounded-2xl space-y-3.5 animate-fade-in text-xs">
              <div class="grid grid-cols-1 md:grid-cols-12 gap-3.5 items-end">
                <div class="md:col-span-6">
                  <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1">Chọn dược phẩm từ kho</label>
                  <select 
                    :value="selectedExtraMed" 
                    @change="$emit('update:selected-extra', $event.target.value)"
                    class="w-full bg-white border border-blue-100 rounded-xl p-2.5 text-slate-750"
                  >
                    <option value="" disabled>-- Chọn thuốc còn hàng --</option>
                    <option v-for="item in availableExtraMedicines" :key="item.name" :value="item.name">
                      {{ item.name }} (Còn: {{ item.qty }} {{ item.unit }} - {{ item.price.toLocaleString('vi-VN') }}đ)
                    </option>
                  </select>
                </div>
                <div class="md:col-span-3">
                  <label class="block text-[10px] text-slate-500 font-bold uppercase mb-1 text-center">Số lượng mua</label>
                  <input 
                    type="number" min="1" 
                    :value="extraQty"
                    @input="$emit('update:extra-qty', Number($event.target.value))"
                    class="w-full bg-white border border-blue-100 rounded-xl p-2 text-center text-slate-750" 
                  />
                </div>
                <div class="md:col-span-3">
                  <button 
                    @click="$emit('add-extra', { name: selectedExtraMed, selectedQty: extraQty })"
                    type="button" 
                    :disabled="!selectedExtraMed || extraQty < 1"
                    :class="(!selectedExtraMed || extraQty < 1) ? 'bg-slate-300 cursor-not-allowed' : 'bg-emerald-600 hover:bg-emerald-700'"
                    class="w-full py-2.5 text-white font-bold rounded-xl shadow-sm transition-colors"
                  >
                    Thêm vào danh sách
                  </button>
                </div>
              </div>
            </div>

            <div v-if="activePrescription.extraMedicines && activePrescription.extraMedicines.length > 0" class="border border-blue-100 rounded-2xl overflow-hidden shadow-xs">
              <table class="w-full text-left text-xs border-collapse">
                <thead class="bg-blue-50 border-b border-blue-100 font-bold text-slate-650">
                  <tr>
                    <th class="py-2.5 px-4">Tên thuốc mua kèm thêm</th>
                    <th class="py-2.5 px-3 text-center">Số lượng</th>
                    <th class="py-2.5 px-4 text-right">Đơn giá</th>
                    <th class="py-2.5 px-4 text-right">Thành tiền</th>
                    <th class="py-2.5 px-4 text-center">Xóa</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-blue-50 text-slate-600 bg-white">
                  <tr v-for="(em, idx) in activePrescription.extraMedicines" :key="em.name + idx">
                    <td class="py-3 px-4 font-bold text-slate-800">{{ em.name }}</td>
                    <td class="py-3 px-3 text-center font-mono font-bold text-emerald-600">
                      {{ em.qty }} <span class="text-[10px] text-slate-500 font-normal">{{ em.unit }}</span>
                    </td>
                    <td class="py-3 px-4 text-right font-mono font-medium">{{ em.price.toLocaleString('vi-VN') }}đ</td>
                    <td class="py-3 px-4 text-right font-mono font-bold text-emerald-600">{{ (em.qty * em.price).toLocaleString('vi-VN') }}đ</td>
                    <td class="py-3 px-4 text-center">
                      <button @click="$emit('remove-extra', idx)" class="text-rose-500 hover:bg-rose-50 p-1.5 rounded-lg transition-colors">
                        <i class="bi bi-trash"></i>
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div class="border-t border-blue-50 pt-5 flex justify-between items-center mt-auto">
          <button 
            @click="$emit('update:step', 'detail')"
            class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs transition-all duration-200"
          >
            Quay lại bước 1
          </button>
          <div class="flex gap-3">
            <button 
              @click="$emit('call-patient')"
              class="py-3 px-5 bg-blue-50 hover:bg-blue-100 text-blue-750 font-bold rounded-2xl text-xs transition-all border border-blue-200 shadow-xs flex items-center gap-2"
            >
              <i class="bi bi-megaphone"></i> Gọi tên bệnh nhân
            </button>
            <button 
              @click="$emit('proceed-payment')"
              class="py-3 px-6 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-2xl text-xs shadow-md shadow-blue-200 flex items-center gap-1.5 transition-all duration-200"
            >
              Xác nhận & Chuyển sang thanh toán 
              <i class="bi bi-arrow-right-short text-base"></i>
            </button>
          </div>
        </div>
      </div>

      <!-- ==================== STEP 3: PAYMENT ==================== -->
      <div v-else-if="currentDispenseStep === 'payment'" class="space-y-6 flex-1 flex flex-col justify-between">
        <div class="space-y-6">
          <div class="flex justify-between items-center border-b border-blue-50 pb-2">
            <h4 class="text-xs font-bold text-blue-700 uppercase tracking-wider">Bước 3: Thực hiện thu phí & thanh toán quầy thuốc</h4>
            <span class="text-[10px] text-slate-450 font-medium">BHYT</span>
          </div>

          <div class="bg-blue-50/50 border border-blue-100 rounded-3xl p-5 grid grid-cols-1 md:grid-cols-3 text-xs text-slate-700">
            <div class="space-y-1">
              <span class="text-[9px] text-slate-500 uppercase block font-bold tracking-wider">Tiền toa gốc</span>
              <p class="font-mono text-sm font-bold text-slate-800">{{ activePrescriptionCosts.base.toLocaleString('vi-VN') }}đ</p>
            </div>
            <div class="space-y-1">
              <span class="text-[9px] text-slate-500 uppercase block font-bold tracking-wider">Tiền mua kèm ngoài toa:</span>
              <p class="font-mono text-sm font-bold text-emerald-600">+{{ activePrescriptionCosts.extra.toLocaleString('vi-VN') }}đ</p>
            </div>
            <div class="space-y-1 bg-white p-2.5 rounded-xl border border-blue-100">
              <span class="text-[9px] text-blue-600 uppercase block font-black tracking-wider">TỔNG TIỀN PHẢI THU:</span>
              <p class="font-mono text-base font-black text-blue-600">{{ activePrescriptionCosts.total.toLocaleString('vi-VN') }}đ</p>
            </div>
          </div>

          <div class="space-y-3">
            <span class="block text-xs font-bold text-slate-800 uppercase tracking-wider">Phương thức thanh toán:</span>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <!-- Tiền mặt -->
              <label class="p-4 border rounded-2xl cursor-pointer flex flex-col justify-between transition-all"
                     :class="paymentMethod === 'cash' ? 'bg-blue-50 border-blue-500 text-blue-800 shadow-xs font-bold' : 'border-slate-200 text-slate-600 bg-white hover:bg-slate-50/50'">
                <div class="flex items-center justify-between">
                  <span class="flex items-center gap-2 text-xs">
                    <input type="radio" value="cash" :checked="paymentMethod === 'cash'" @change="$emit('update:payment-method', 'cash')" class="text-blue-600 focus:ring-blue-500" />
                    💵 Tiền mặt tại quầy
                  </span>
                  <span class="text-[10px] text-slate-400 font-normal">Thu ngân trực tiếp</span>
                </div>
                <div v-if="paymentMethod === 'cash'" class="mt-4 pt-3 border-t border-blue-100 text-xs text-slate-700 space-y-3 animate-fade-in">
                  <div>
                    <label class="block text-[9px] text-slate-500 uppercase font-bold mb-1">Số tiền mặt khách đưa:</label>
                    <input 
                      type="number" 
                      :value="cashAmountGiven"
                      @input="$emit('update:cash-amount', Number($event.target.value))"
                      class="w-full bg-white border border-blue-200 rounded-lg p-2 font-mono font-bold text-blue-700 focus:outline-hidden focus:ring-1 focus:ring-blue-500"
                    />
                  </div>
                  <div class="flex justify-between items-center text-xs pt-1">
                    <span class="font-semibold text-slate-600">Tiền thừa trả lại:</span>
                    <span class="font-mono font-black text-xs" :class="changeAmountDue >= 0 ? 'text-emerald-600' : 'text-rose-600'">
                      {{ changeAmountDue >= 0 ? changeAmountDue.toLocaleString('vi-VN') + 'đ' : 'Không đủ (Thiếu ' + Math.abs(changeAmountDue).toLocaleString('vi-VN') + 'đ)' }}
                    </span>
                  </div>
                </div>
              </label>

              <!-- VNPay -->
              <label 
                class="border rounded-2xl p-4 flex flex-col items-center justify-center gap-2 cursor-pointer transition-all"
                :class="paymentMethod === 'vnpay' ? 'bg-blue-50/80 border-blue-500 shadow-xs text-blue-800' : 'border-blue-100 hover:bg-slate-50 text-slate-600'"
              >
                <input type="radio" value="vnpay" :checked="paymentMethod === 'vnpay'" @change="$emit('update:payment-method', 'vnpay')" class="sr-only" />
                <span class="text-xl">🌐</span>
                <span class="text-xs font-bold">VNPay QR / Cổng thanh toán</span>
              </label>

              <div v-if="paymentMethod === 'vnpay'" class="bg-blue-50/50 border border-blue-100 p-4 rounded-2xl flex flex-col gap-3 animate-fade-in md:col-span-2">
                <div class="flex items-center gap-3">
                  <div class="w-12 h-12 bg-blue-600 text-white rounded-xl flex items-center justify-center font-bold text-lg shadow-xs">VN</div>
                  <div class="space-y-0.5 text-xs">
                    <p class="font-bold text-slate-800">Thanh toán trực tuyến qua cổng VNPay</p>
                    <p class="text-slate-500">Hệ thống sẽ chuyển hướng sang trang thanh toán bảo mật của VNPay.</p>
                  </div>
                </div>
                <button 
                  @click="$emit('create-vnpay')"
                  class="w-full py-3 bg-blue-600 hover:bg-blue-700 active:bg-blue-800 text-white font-bold rounded-xl text-xs shadow-md shadow-blue-200 transition-all flex items-center justify-center gap-2"
                >
                  <span>Tiến hành thanh toán qua VNPay</span>
                  <i class="bi bi-arrow-right"></i>
                </button>
              </div>
            </div>
          </div>
        </div>

        <div class="border-t border-blue-50 pt-5 flex justify-between items-center">
          <button 
            @click="$emit('update:step', 'verify')"
            class="py-2.5 px-5 border border-slate-200 hover:bg-slate-50 text-slate-600 font-bold rounded-xl text-xs"
          >
            Quay lại bước 2 (Sửa SL)
          </button>
          <button 
            @click="$emit('confirm-checkout')"
            class="py-3 px-6 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md flex items-center gap-2"
          >
            <i class="bi bi-check-circle-fill"></i> Xác nhận thanh toán & Bàn giao
          </button>
        </div>
      </div>

      <!-- ==================== STEP 4: COMPLETE ==================== -->
      <div v-else-if="currentDispenseStep === 'complete'" class="space-y-6 flex-1 flex flex-col justify-between animate-fade-in">
        <div class="flex-1 flex flex-col items-center justify-center text-center space-y-6 py-8">
          <div class="w-20 h-20 rounded-full bg-emerald-50 border-2 border-emerald-100 flex items-center justify-center shadow-lg shadow-emerald-500/10">
            <span class="text-4xl animate-bounce">🎉</span>
          </div>
          <div class="space-y-1.5 max-w-sm">
            <h3 class="text-lg font-black text-emerald-650">Cấp phát & Thu phí thành công!</h3>
            <p class="text-xs text-slate-500 leading-normal">
              Đơn thuốc <strong class="text-slate-800">{{ receiptPrescription?.code }}</strong> đã chuyển sang trạng thái <strong>Đã nhận thuốc</strong>. Số lượng tồn kho tương ứng đã được khấu trừ trong hệ thống.
            </p>
          </div>
          <div class="w-full max-w-md pt-2">
            <button 
              @click="$emit('open-receipt', receiptPrescription)"
              class="w-full p-4 bg-linear-to-r/srgb from-blue-50 to-indigo-50/70 hover:from-blue-100 hover:to-indigo-100 border-2 border-blue-300 hover:border-blue-500 rounded-2xl flex items-center justify-between gap-4 text-left group transition-all hover:shadow-md"
            >
              <div class="flex items-center gap-3.5">
                <span class="text-3xl p-2.5 bg-white rounded-xl border border-blue-200 group-hover:scale-110 transition-transform">🖨️</span>
                <div>
                  <span class="font-black text-sm text-blue-800 block">In Đơn Thuốc & Hóa Đơn</span>
                  <span class="text-[10px] text-slate-500 font-normal leading-normal">In phiếu đơn thuốc chuẩn y tế kèm tiền thuốc và hướng dẫn liều dùng</span>
                </div>
              </div>
              <i class="bi bi-chevron-right text-blue-600 font-black text-lg"></i>
            </button>
          </div>
        </div>
        <div class="border-t border-blue-50 pt-5 flex justify-end">
          <button 
            @click="$emit('reset-flow')"
            class="py-3 px-8 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-2xl text-xs shadow-md transition-colors flex items-center gap-2"
          >
            <span>Hoàn tất & Cấp phát đơn tiếp theo</span>
            <i class="bi bi-arrow-right"></i>
          </button>
        </div>
      </div>
    </div>

    <!-- Empty state -->
    <div v-else class="flex-1 flex flex-col items-center justify-center text-center text-slate-400 p-12">
      <span class="text-5xl mb-4 filter drop-shadow-[0_0_15px_rgba(59,130,246,0.1)] animate-pulse">💊</span>
      <h3 class="text-base font-bold text-slate-700">Chưa chọn đơn thuốc cần phát</h3>
      <p class="text-xs mt-1.5 max-w-xs text-slate-400 leading-normal">
        Vui lòng chọn một đơn thuốc cần phát ở danh sách bên trái để bắt đầu quy trình kiểm tra số lượng, thanh toán quầy và in hóa đơn thuốc.
      </p>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  activePrescription: { type: Object, default: null },
  currentDispenseStep: { type: String, default: 'detail' },
  verifiedMedicines: { type: Array, default: () => [] },
  showAddExtraForm: { type: Boolean, default: false },
  selectedExtraMed: { type: String, default: '' },
  extraQty: { type: Number, default: 1 },
  availableExtraMedicines: { type: Array, default: () => [] },
  paymentMethod: { type: String, default: 'cash' },
  cashAmountGiven: { type: Number, default: 0 },
  changeAmountDue: { type: Number, default: 0 },
  activePrescriptionCosts: { type: Object, default: () => ({ base: 0, extra: 0, total: 0 }) },
  receiptPrescription: { type: Object, default: null },
  stock: { type: Array, default: () => [] }
})

const emit = defineEmits([
  'start-dispense', 'reset-flow', 'proceed-payment', 'call-patient',
  'confirm-checkout', 'open-receipt', 'update:step',
  'update:show-add-extra', 'update:selected-extra', 'update:extra-qty',
  'add-extra', 'remove-extra', 'update:payment-method', 'update:cash-amount',
  'create-vnpay', 'check-stock'
])

function checkStock(medName, neededQty) {
  const item = props.stock.find(s => s.name.toLowerCase() === medName.toLowerCase())
  if (!item) return { ok: false, available: 0, text: 'Hết hàng (Không có trong kho)' }
  if (item.qty >= neededQty) {
    return { ok: true, available: item.qty, text: `Đủ hàng (Tồn: ${item.qty} ${item.unit})` }
  }
  return { ok: false, available: item.qty, text: `Thiếu hàng (Chỉ còn: ${item.qty} ${item.unit})` }
}
</script>