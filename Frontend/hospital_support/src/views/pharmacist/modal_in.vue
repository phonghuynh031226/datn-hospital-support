<template>
  <div class="fixed inset-0 bg-black/60 flex items-center justify-center z-100 p-4 overflow-y-auto" @click.self="$emit('close')">
    <div class="bg-white rounded-2xl w-full max-w-2xl shadow-2xl p-6 md:p-8 space-y-6 my-8">
      <div id="printable-receipt" class="space-y-4 font-sans text-black">
        <!-- Header bệnh viện -->
        <div class="flex justify-between items-start border-b border-gray-300 pb-3">
          <div class="text-xs leading-relaxed uppercase">
            <strong class="font-bold text-base block text-slate-900">BỆNH VIỆN ĐA KHOA FPOLY</strong>
          </div>
          <div class="text-right text-xs">
            <div>Mã đơn: <strong class="font-mono text-sm font-bold text-slate-900">{{ receiptPrescription?.code }}</strong></div>
            <div class="text-gray-600">Ngày: {{ receiptPrescription?.date || new Date().toLocaleDateString('vi-VN') }}</div>
          </div>
        </div>

        <!-- Tiêu đề -->
        <div class="text-center py-1">
          <h2 class="text-2xl font-black uppercase tracking-wider text-slate-900">ĐƠN THUỐC</h2>
        </div>

        <!-- Thông tin hành chính bệnh nhân -->
        <div class="text-xs space-y-1.5 leading-normal">
          <div>Họ tên người bệnh: <strong class="uppercase text-sm font-bold">{{ receiptPrescription?.patientName }}</strong></div>
          <div>Chẩn đoán: <strong class="font-bold">{{ receiptPrescription?.diagnose || 'Không có' }}</strong></div>
        </div>

        <!-- Bảng danh sách thuốc -->
        <table class="w-full text-xs border-collapse mt-2">
          <thead>
            <tr class="bg-gray-100 font-bold text-slate-900">
              <th class="border border-black p-2 text-center w-10">STT</th>
              <th class="border border-black p-2 text-left">Tên thuốc</th>
              <th class="border border-black p-2 text-center w-14">ĐV</th>
              <th class="border border-black p-2 text-center w-12">SL</th>
              <th class="border border-black p-2 text-right w-24">Đơn giá</th>
              <th class="border border-black p-2 text-right w-28">Thành tiền</th>
              <th class="border border-black p-2 text-left">Cách dùng</th>
            </tr>
          </thead>
          <tbody>
            <!-- Thuốc trong đơn -->
            <tr v-for="(item, index) in receiptPrescription?.medicines" :key="'med-' + index">
              <td class="border border-black p-2 text-center">{{ index + 1 }}</td>
              <td class="border border-black p-2 font-bold">
                {{ item.medicine?.tenThuoc || item.medicine?.name || item.name || 'Thuốc' }}
              </td>
              <td class="border border-black p-2 text-center">{{ item.medicine?.donViTinh || item.donVi || item.unit || 'Viên' }}</td>
              <td class="border border-black p-2 text-center font-bold">{{ item.soLuong || item.qty || 1 }}</td>
              <td class="border border-black p-2 text-right font-mono">
                {{ getMedicineUnitPrice(item).toLocaleString('vi-VN') }}đ
              </td>
              <td class="border border-black p-2 text-right font-bold font-mono">
                {{ ((item.soLuong || item.qty || 1) * getMedicineUnitPrice(item)).toLocaleString('vi-VN') }}đ
              </td>
              <td class="border border-black p-2 font-medium">
                {{ item.huongDanSuDung || item.cachDung || item.lieuDung || item.instruction || 'Uống theo chỉ định của bác sĩ' }}
              </td>
            </tr>

            <!-- Thuốc mua thêm ngoài đơn -->
            <tr v-for="(em, index) in receiptPrescription?.extraMedicines" :key="'extra-' + index">
              <td class="border border-black p-2 text-center">
                {{ (receiptPrescription?.medicines?.length || 0) + index + 1 }}
              </td>
              <td class="border border-black p-2 font-bold">
                {{ em.name }} <span class="text-[10px] font-normal italic text-gray-600">(Mua thêm)</span>
              </td>
              <td class="border border-black p-2 text-center">{{ em.unit || 'Hộp' }}</td>
              <td class="border border-black p-2 text-center font-bold">{{ em.qty }}</td>
              <td class="border border-black p-2 text-right font-mono">{{ (em.price || 0).toLocaleString('vi-VN') }}đ</td>
              <td class="border border-black p-2 text-right font-bold font-mono">
                {{ ((em.qty || 1) * (em.price || 0)).toLocaleString('vi-VN') }}đ
              </td>
              <td class="border border-black p-2">
                {{ em.huongDanSuDung || em.instruction || em.cachDung || 'Sử dụng theo nhu cầu' }}
              </td>
            </tr>
          </tbody>
          <tfoot>
            <tr class="font-bold bg-gray-50">
              <td colspan="5" class="border border-black p-2.5 text-right uppercase">Tổng tiền thanh toán:</td>
              <td colspan="2" class="border border-black p-2.5 text-left text-red-700 text-sm font-mono font-black">
                {{ calculateReceiptTotal().toLocaleString('vi-VN') }} VNĐ
              </td>
            </tr>
          </tfoot>
        </table>
      </div>

      <!-- Thanh nút hành động -->
      <div class="flex justify-end gap-3 pt-4 border-t border-gray-100 no-print">
        <button 
          @click="$emit('close')" 
          class="px-5 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold rounded-xl text-xs transition-colors"
        >
          Đóng
        </button>
        <button 
          @click="$emit('print')" 
          class="px-6 py-2.5 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded-xl text-xs flex items-center gap-2 shadow-md transition-colors"
        >
          <i class="bi bi-printer-fill"></i> In Đơn Thuốc
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  receiptPrescription: { type: Object, default: null },
  stock: { type: Array, default: () => [] }
})

defineEmits(['close', 'print'])

function getMedicineUnitPrice(m) {
  const nameToMatch = m.medicine?.tenThuoc || m.medicine?.name || m.name
  if (!nameToMatch) return m.donGia || m.price || 0
  const stockItem = props.stock.find(s => s.name?.toLowerCase() === nameToMatch.toLowerCase())
  return stockItem ? stockItem.price : (m.donGia || m.price || 0)
}

function calculateReceiptTotal() {
  if (!props.receiptPrescription) return 0
  let total = 0
  if (props.receiptPrescription.medicines) {
    props.receiptPrescription.medicines.forEach(m => {
      total += (m.soLuong || m.qty || 1) * getMedicineUnitPrice(m)
    })
  }
  if (props.receiptPrescription.extraMedicines) {
    props.receiptPrescription.extraMedicines.forEach(em => {
      total += (em.qty || 0) * (em.price || 0)
    })
  }
  return total
}
</script>