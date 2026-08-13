  <script setup>
  import { ref, computed, watch } from 'vue'

  const props = defineProps({
    suppliers: {
      type: Array,
      required: true
    },

    
    // Danh sách phiếu nhập kho
    stock: {
      type: Array,
      default: () => []
    }
    ,

    medicines: {
      type: Array,
      default: () => []
    }
  })
  watch(
      () => props.medicines,
      (value) => {
          console.log("MEDICINES TRONG IMPORT =", value)
          console.log("SỐ LƯỢNG =", value.length)
      },
      { immediate: true }
  )
  const emit = defineEmits(['submit-import'])

  const defaultForm = {
     selectedMedicineId: null,
    name: '',
    soLo: '',
    qty: 1,
    unit: 'Viên',
    price: 0,
    ngayNhap: new Date().toISOString().split('T')[0],
    expiryDate: ''
  }

<<<<<<< HEAD
  const importForm = ref({ ...defaultForm })
=======
  medicines: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['submit-import'])

const defaultForm = {
  id: null,
  name: '',
  soLo: '',
  qty: 1,
  unit: 'Viên',
  price: 0, // Giá nhập
  donGia: 0, // Giá bán
  soLuongToiThieu: 10,
  ngayNhap: new Date().toISOString().split('T')[0],
  expiryDate: ''
}

const importForm = ref({ ...defaultForm })
>>>>>>> develop


  // Danh sách thuốc đã tồn tại trong kho
  // Loại bỏ thuốc bị trùng tên
  const medicineList = computed(() => {

    const uniqueMedicines = []

    props.stock.forEach(item => {

      const medicine = item.thuoc

      if (!medicine) return

      const exists = uniqueMedicines.some(
        med => med.tenThuoc === medicine.tenThuoc
      )

      if (!exists) {
        uniqueMedicines.push(medicine)
      }

    })

    return uniqueMedicines
  })


  // Khi chọn thuốc trong danh sách
 function selectExistingMedicine(event) {

    const medicineId = Number(event.target.value)

    if (!medicineId) {

        // Người dùng muốn nhập thuốc mới
        importForm.value.medicineId = null
        importForm.value.name = ''
        importForm.value.unit = 'Viên'
        importForm.value.price = 0
        return
    }

    const medicine = props.medicines.find(
        item => item.id === medicineId
    )

    if (!medicine) return

    // Lưu id thuốc
    importForm.value.selectedMedicineId = medicine.id


    // Tự điền
    importForm.value.name = medicine.tenThuoc
    importForm.value.unit = medicine.donViTinh
    importForm.value.price = medicine.donGia
}


  function submitImport() {
    if (!importForm.value.name.trim()) {
      alert('Vui lòng nhập tên dược phẩm!')
      return
    }

    if (importForm.value.qty <= 0) {
      alert('Số lượng nhập lô phải lớn hơn 0!')
      return
    }

    if (!importForm.value.soLo.trim()) {
      alert('Vui lòng nhập số lô!')
      return
    }

  emit('submit-import', {
       medicineId: importForm.value.selectedMedicineId,
    
    tenThuoc: importForm.value.name,
    soLo: importForm.value.soLo,
    soLuongNhap: importForm.value.qty,
    soLuongConLai: importForm.value.qty,
    donViTinh: importForm.value.unit,
    donGiaNhap: importForm.value.price,
    ngayNhap: importForm.value.ngayNhap,
    hanSuDung: importForm.value.expiryDate,
    trangThai: 'HOAT_DONG'
  })
<<<<<<< HEAD
console.log(importForm.value.selectedMedicineId)
    // Reset form
    importForm.value = { ...defaultForm }
=======

  return uniqueMedicines
})


// Khi chọn thuốc trong danh sách
function selectExistingMedicine(event) {

  const medicineId = Number(event.target.value)

  if (!medicineId) {
    importForm.value.id = null
    return
>>>>>>> develop
  }
  </script>

<<<<<<< HEAD
  <template>
    <div class="max-w-xl mx-auto animate-fade-in">
      <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-4">
        <h3 class="text-xl font-bold text-gray-855 flex items-center gap-2 border-b pb-3 border-gray-100">
          <i class="bi bi-box-arrow-in-down text-amber-700 text-2xl"></i> Phiếu Nhập Lô Thuốc Mới
        </h3>
        <p class="text-xs text-gray-400">Ghi nhận thông tin nhập kho lô thuốc, HSD và phân nhóm ban đầu.</p>
        
        <form @submit.prevent="submitImport" class="space-y-4 text-sm">
          <div>
    <label
      class="block text-xs text-gray-450 font-bold uppercase mb-1"
    >
      Tên thuốc nhập kho
    </label>

    <div class="grid grid-cols-2 gap-4">

      <!-- Ô TÊN THUỐC hiện tại -->
      <input
        id="med-name-import"
        type="text"
        v-model="importForm.name"
        required
        class="w-full px-3 py-2.5 border border-gray-200
              focus:outline-none focus:ring-2
              focus:ring-amber-200 rounded-xl"
        placeholder="Ví dụ: Panadol Extra 500mg, Amoxicillin..."
      />

      <!-- DANH SÁCH THUỐC ĐÃ CÓ -->
      <select
    @change="selectExistingMedicine"
    class="w-full px-3 py-2.5 border border-gray-200
          focus:outline-none focus:ring-2
          focus:ring-amber-200 rounded-xl bg-white"
  >
    <option value="">
      -- Chọn thuốc đã có trong kho --
    </option>

    <option
      v-for="medicine in props.medicines"
      :key="medicine.id"
      :value="medicine.id"
    >
      {{ medicine.tenThuoc }}
    </option>
  </select>
=======
  const medicine = props.medicines.find(
    item => item.id === medicineId
  )

  if (!medicine) {
    return
  }

  importForm.value.id = medicine.id
  importForm.value.name = medicine.tenThuoc
  importForm.value.unit = medicine.donViTinh
  importForm.value.donGia = medicine.donGia // Giá bán
  importForm.value.soLuongToiThieu = medicine.soLuongToiThieu || 10
}

function submitImport() {
  if (!importForm.value.name.trim()) {
    alert('Vui lòng nhập tên dược phẩm!')
    return
  }

  if (importForm.value.qty <= 0) {
    alert('Số lượng nhập lô phải lớn hơn 0!')
    return
  }

  if (!importForm.value.soLo.trim()) {
    alert('Vui lòng nhập số lô!')
    return
  }

  // Tự động tìm kiếm nếu tên thuốc nhập khớp với thuốc đã có để tránh trùng
  let resolvedId = importForm.value.id
  let minQty = importForm.value.soLuongToiThieu
  if (!resolvedId && props.medicines) {
    const matchedMed = props.medicines.find(
      m => m.tenThuoc?.trim().toLowerCase() === importForm.value.name.trim().toLowerCase()
    )
    if (matchedMed) {
      resolvedId = matchedMed.id
      minQty = matchedMed.soLuongToiThieu || minQty
    }
  }

  emit('submit-import', {
    id: Date.now(),
    thuocId: resolvedId,
    tenThuoc: importForm.value.name,
    soLo: importForm.value.soLo,
    soLuongNhap: importForm.value.qty,
    soLuongConLai: importForm.value.qty,
    donViTinh: importForm.value.unit,
    donGiaNhap: importForm.value.price, // Giá nhập
    donGiaBan: importForm.value.donGia, // Giá bán
    soLuongToiThieu: minQty,
    ngayNhap: importForm.value.ngayNhap,
    hanSuDung: importForm.value.expiryDate,
    trangThai: 'HOAT_DONG'
  })

  // Reset form
  importForm.value = { ...defaultForm }
}
</script>

<template>
  <div class="max-w-xl mx-auto animate-fade-in">
    <div class="bg-white p-6 md:p-8 rounded-3xl border border-gray-100 shadow-sm space-y-4">
      <h3 class="text-xl font-bold text-gray-855 flex items-center gap-2 border-b pb-3 border-gray-100">
        <i class="bi bi-box-arrow-in-down text-amber-700 text-2xl"></i> Phiếu Nhập Lô Thuốc Mới
      </h3>
      <p class="text-xs text-gray-400">Ghi nhận thông tin nhập kho lô thuốc, HSD và phân nhóm ban đầu.</p>
      
      <form @submit.prevent="submitImport" class="space-y-4 text-sm">
        <div>
  <label
    class="block text-xs text-gray-450 font-bold uppercase mb-1"
  >
    Tên thuốc nhập kho
  </label>

  <div class="grid grid-cols-2 gap-4">

    <!-- Ô TÊN THUỐC hiện tại -->
    <input
      id="med-name-import"
      type="text"
      v-model="importForm.name"
      required
      class="w-full px-3 py-2.5 border border-gray-200
             focus:outline-none focus:ring-2
             focus:ring-amber-200 rounded-xl"
      placeholder="Ví dụ: Panadol Extra 500mg, Amoxicillin..."
    />

    <!-- DANH SÁCH THUỐC ĐÃ CÓ -->
    <select
  @change="selectExistingMedicine"
  class="w-full px-3 py-2.5 border border-gray-200
         focus:outline-none focus:ring-2
         focus:ring-amber-200 rounded-xl bg-white"
>
  <option value="">
    -- Chọn thuốc đã có trong kho --
  </option>

  <option
    v-for="medicine in props.medicines"
    :key="medicine.id"
    :value="medicine.id"
  >
    {{ medicine.tenThuoc }}
  </option>
</select>

  </div>
</div>
<div>
  <label class="block text-xs text-gray-450 font-bold uppercase mb-1">
    Số lô
  </label>

  <input
    type="text"
    v-model="importForm.soLo"
    required
    class="w-full px-3 py-2.5 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-200"
    placeholder="VD: LOT-2026-001"
  />
</div>
        <div class="grid grid-cols-2 gap-4">
          <div>
            <label for="med-qty-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Số lượng nhập</label>
            <input id="med-qty-import" type="number" min="1" v-model="importForm.qty" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center font-bold" />
          </div>
          <div>
            <label for="med-unit-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Đơn vị tính</label>
            <select id="med-unit-import" v-model="importForm.unit" class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl bg-white">
              <option value="Viên">Viên</option>
             <option value="Vỉ">Vỉ</option>
<option value="Hộp">Hộp</option>
<option value="Hộp thuốc">Hộp thuốc</option>
<option value="Bình">Bình</option>
<option value="Can">Can</option>
<option value="Lít">Lít</option>
<option value="ml">ml</option>
<option value="mg">mg</option>
<option value="g">g</option>
<option value="Kg">Kg</option>
<option value="Hộp tiêm">Hộp tiêm</option>
<option value="Ống tiêm">Ống tiêm</option>
<option value="Bơm tiêm">Bơm tiêm</option>
<option value="Viên nang">Viên nang</option>
<option value="Viên nén">Viên nén</option>
<option value="Giọt">Giọt</option>
<option value="Xịt">Xịt</option>
            </select>
          </div>
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <label for="med-price-import" class="block text-xs text-gray-400 font-bold uppercase mb-1">Giá nhập / Đơn vị (đ)</label>
            <input id="med-price-import" type="number" min="100" step="100" v-model="importForm.price" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center font-semibold" />
          </div>
          <div>
            <label for="med-selling-price-import" class="block text-xs text-gray-400 font-bold uppercase mb-1">Giá bán / Đơn vị (đ)</label>
            <input id="med-selling-price-import" type="number" min="100" step="100" v-model="importForm.donGia" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center font-semibold" />
          </div>
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <label for="med-min-qty-import" class="block text-xs text-gray-400 font-bold uppercase mb-1">SL tối thiểu cảnh báo</label>
            <input id="med-min-qty-import" type="number" min="0" v-model="importForm.soLuongToiThieu" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center font-semibold" />
          </div>
          <div>
            <label for="med-exp-import" class="block text-xs text-gray-400 font-bold uppercase mb-1">Hạn sử dụng (HSD)</label>
            <input id="med-exp-import" type="date" v-model="importForm.expiryDate" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl" />
          </div>
        </div>
>>>>>>> develop

    </div>
  </div>
  <div>
    <label class="block text-xs text-gray-450 font-bold uppercase mb-1">
      Số lô
    </label>

    <input
      type="text"
      v-model="importForm.soLo"
      required
      class="w-full px-3 py-2.5 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-amber-200"
      placeholder="VD: LOT-2026-001"
    />
  </div>
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label for="med-qty-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Số lượng nhập</label>
              <input id="med-qty-import" type="number" min="1" v-model="importForm.qty" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center font-bold" />
            </div>
            <div>
              <label for="med-unit-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Đơn vị tính</label>
              <select id="med-unit-import" v-model="importForm.unit" class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl bg-white">
                <option value="Viên">Viên</option>
              <option value="Vỉ">Vỉ</option>
  <option value="Hộp">Hộp</option>
  <option value="Hộp thuốc">Hộp thuốc</option>
  <option value="Bình">Bình</option>
  <option value="Can">Can</option>
  <option value="Lít">Lít</option>
  <option value="ml">ml</option>
  <option value="mg">mg</option>
  <option value="g">g</option>
  <option value="Kg">Kg</option>
  <option value="Hộp tiêm">Hộp tiêm</option>
  <option value="Ống tiêm">Ống tiêm</option>
  <option value="Bơm tiêm">Bơm tiêm</option>
  <option value="Viên nang">Viên nang</option>
  <option value="Viên nén">Viên nén</option>
  <option value="Giọt">Giọt</option>
  <option value="Xịt">Xịt</option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label for="med-price-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Giá bán / Đơn vị (đ)</label>
              <input id="med-price-import" type="number" min="500" step="500" v-model="importForm.price" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl text-center" />
            </div>
            
          </div>

          <div>
            <label for="med-exp-import" class="block text-xs text-gray-450 font-bold uppercase mb-1">Hạn sử dụng (HSD)</label>
            <input id="med-exp-import" type="date" v-model="importForm.expiryDate" required class="w-full px-3 py-2.5 border border-gray-200 focus:outline-none focus:ring-2 focus:ring-amber-200 rounded-xl" />
          </div>

          <div class="grid grid-cols-2 gap-4">
          
          </div>

          <button type="submit" class="w-full py-3 bg-amber-700 hover:bg-amber-850 text-white font-bold rounded-xl shadow-md transition-all mt-4">
            Xác nhận nhập kho lô thuốc
          </button>
        </form>
      </div>
    </div>
  </template>
