<script setup>
import { ref, onMounted, onUnmounted } from "vue";
import axios from "axios";
import banner1 from "../../assets/img/banner1.png";
import banner2 from "../../assets/img/banner2.png";
import banner3 from "../../assets/img/banner3.png";

// ========== STATE VARIABLES ==========
const currentSlide = ref(0);
const slides = ref([]);
let slideInterval = null;
let doctorInterval = null;

// ========== WHY CHOOSE US ==========
const whyChooseUsTitle = ref("");
const whyChooseUsSubtitle = ref("");
const reasons = ref([]);

// ========== DOCTORS ==========
const doctors = ref([]);
const currentDoctorIndex = ref(0);
const displayCount = ref(4);

// ========== DEPARTMENTS ==========
const departments = ref([]);

// ========== NEWS ==========
const news = ref([]);

// ========== SCROLL ANIMATION & UI ==========
const visibleSections = ref(new Set());

// ========== BANNER CAROUSEL FUNCTIONS ==========
function nextSlide() {
  if (slides.value.length > 0) {
    currentSlide.value = (currentSlide.value + 1) % slides.value.length;
  }
}

function prevSlide() {
  if (slides.value.length > 0) {
    currentSlide.value =
      (currentSlide.value - 1 + slides.value.length) % slides.value.length;
  }
}

function goToSlide(index) {
  currentSlide.value = index;
}

// ========== DATA LOADING FUNCTIONS ==========

// Load banner
async function loadBanner() {
  try {
    const response = await axios.get("http://localhost:8080/api/cai-dat");
    slides.value = [];
    if (response.data) {
      if (response.data.banner1 != null && response.data.banner1 !== "") {
        slides.value.push({ image: response.data.banner1 });
      }
      if (response.data.banner2 != null && response.data.banner2 !== "") {
        slides.value.push({ image: response.data.banner2 });
      }
      if (response.data.banner3 != null && response.data.banner3 !== "") {
        slides.value.push({ image: response.data.banner3 });
      }
    }
  } catch (error) {
    console.error("Lỗi tải banner:", error);
  }

  // Rely only on API banners, no fallback data

  if (slides.value.length > 0) {
    if (slideInterval) clearInterval(slideInterval);
    slideInterval = setInterval(nextSlide, 5000);
  }
}

// Load Why Choose Us
function loadWhyChooseUs() {
  const data = localStorage.getItem('hospitalConfig');
  if (data) {
    try {
      const parsed = JSON.parse(data);
      whyChooseUsTitle.value = parsed.whyChooseUsTitle || 'Vì Sao Chọn Bệnh Viện Đa Khoa?';
      whyChooseUsSubtitle.value = parsed.whyChooseUsSubtitle || 'Chúng tôi cam kết mang đến dịch vụ y tế chất lượng cao nhất, vì sức khỏe của bạn và gia đình';
      reasons.value = parsed.reasons && parsed.reasons.length > 0 ? parsed.reasons : getDefaultReasons();
    } catch (e) {
      console.error("Lỗi đọc cấu hình localstorage:", e);
      setDefaultWhyChooseUs();
    }
  } else {
    setDefaultWhyChooseUs();
  }
}

function getDefaultReasons() {
  return [
    {
      icon: 'bi-people-fill',
      title: 'Đội Ngũ Chuyên Gia',
      desc: 'Hơn 50 bác sĩ đầu ngành, giàu kinh nghiệm, được đào tạo tại các trường y khoa hàng đầu trong và ngoài nước.',
      color: 'from-blue-500 to-blue-700'
    },
    {
      icon: 'bi-gpu-card',
      title: 'Thiết Bị Hiện Đại',
      desc: 'Hệ thống trang thiết bị y tế tiên tiến, nhập khẩu từ Đức, Nhật Bản, đảm bảo chẩn đoán chính xác nhất.',
      color: 'from-emerald-500 to-emerald-700'
    },
    {
      icon: 'bi-cash-coin',
      title: 'Chi Phí Hợp Lý',
      desc: 'Cam kết chi phí minh bạch, hợp lý. Hỗ trợ bảo hiểm y tế và các chương trình ưu đãi cho bệnh nhân.',
      color: 'from-amber-500 to-amber-700'
    },
    {
      icon: 'bi-heart-pulse-fill',
      title: 'Phục Vụ Tận Tâm',
      desc: 'Dịch vụ chăm sóc chu đáo, tận tâm từ khâu tiếp đón đến điều trị. Luôn lấy bệnh nhân làm trung tâm.',
      color: 'from-rose-500 to-rose-700'
    }
  ];
}

function setDefaultWhyChooseUs() {
  whyChooseUsTitle.value = 'Vì Sao Chọn Bệnh Viện Đa Khoa?';
  whyChooseUsSubtitle.value = 'Chúng tôi cam kết mang đến dịch vụ y tế chất lượng cao nhất, vì sức khỏe của bạn và gia đình';
  reasons.value = getDefaultReasons();
}

// Load Doctors
async function loadDoctors() {
  try {
    const response = await axios.get("http://localhost:8080/api/bac-si");
    const list = response.data || [];
    if (list.length > 0) {
      doctors.value = list.map(function (item, index) {
        return {
          name: item.hoTen,
          specialty: item.chuyenKhoa || "",
          experience: item.chucVu || "Bác sĩ điều trị",
          image: item.anhNhanVien || "",
          desc: item.bio || "Bác sĩ chuyên khoa giỏi, giàu kinh nghiệm, tận tâm phục vụ bệnh nhân.",
        };
      });
    } else {
      doctors.value = getDefaultDoctors();
    }
  } catch (error) {
    console.error("Lỗi tải bác sĩ:", error);
    doctors.value = getDefaultDoctors();
  }
}

function getDefaultDoctors() {
  return [
    {
      name: "PGS.TS Nguyễn Văn An",
      specialty: "Khoa Tim Mạch",
      experience: "Trưởng khoa - 20 năm kinh nghiệm",
      image: "/images/doctors/bacsi1.jpg",
      desc: "Nguyên Phó Giám dốc Bệnh viện Tim, Giáo sư thỉnh giảng Đại học Y Hà Nội. Chuyên sâu về can thiệp tim mạch, điều trị suy tim và tăng huyết áp."
    },
    {
      name: "TS.BS Trần Thị Mai",
      specialty: "Khoa Sản Phụ Khoa",
      experience: "Phó khoa - 15 năm kinh nghiệm",
      image: "/images/doctors/bacsi2.jpg",
      desc: "Tốt nghiệp Tiến sĩ tại Pháp. Hơn 20 năm kinh nghiệm trong chẩn đoán trước sinh và phẫu thuật phụ khoa nội soi phức tạp."
    },
    {
      name: "ThS.BS Phạm Thùy Linh",
      specialty: "Khoa Nhi",
      experience: "Bác sĩ điều trị - 10 năm kinh nghiệm",
      image: "/images/doctors/bacsi3.jpg",
      desc: "Thạc sĩ Nhi khoa Đại học Y Hà Nội. Yêu trẻ em, có kinh nghiệm chuyên sâu về dinh dưỡng, hô hấp và tiêm chủng trẻ em."
    },
    {
      name: "GS.TS Lê Hoàng Minh",
      specialty: "Khoa Ngoại Tổng Hợp",
      experience: "Cố vấn chuyên môn - 25 năm kinh nghiệm",
      image: "/images/doctors/bacsi4.jpg",
      desc: "Giáo sư đầu ngành ngoại khoa Việt Nam. Đã trực tiếp phẫu thuật thành công hàng ngàn ca ngoại tiêu hóa và chấn thương nặng."
    }
  ];
}

// Load Departments
async function loadDepartments() {
  try {
    const response = await axios.get("http://localhost:8080/api/khoa");
    const list = response.data || [];
    if (list.length > 0) {
      departments.value = list;
    } else {
      departments.value = getDefaultDepartments();
    }
  } catch (error) {
    console.error("Lỗi tải khoa:", error);
    departments.value = getDefaultDepartments();
  }
}

function getDefaultDepartments() {
  return [
    { tenKhoa: "Khoa Nội Tổng Hợp", moTaNgan: "Khám và điều trị bệnh nội khoa, chăm sóc sức khỏe toàn diện." },
    { tenKhoa: "Khoa Ngoại Tổng Hợp", moTaNgan: "Khám và thực hiện phẫu thuật ngoại khoa cho mọi lứa tuổi." },
    { tenKhoa: "Khoa Nhi", moTaNgan: "Chăm sóc sức khỏe y tế chuyên sâu cho trẻ sơ sinh và trẻ nhỏ." },
    { tenKhoa: "Khoa Tim Mạch", moTaNgan: "Chẩn đoán và điều trị hiệu quả các bệnh lý tim mạch phức tạp." },
    { tenKhoa: "Khoa Da Liễu", moTaNgan: "Khám và điều trị các bệnh về da, thẩm mỹ da liễu an toàn." },
    { tenKhoa: "Khoa Dược", moTaNgan: "Bộ phận phân tích, cấp phát thuốc chuẩn chỉnh và chất lượng." }
  ];
}

// Load News
async function loadNews() {
  try {
    const response = await axios.get("http://localhost:8080/api/tin-tuc?size=100");
    const list = (response.data && response.data.content) || [];
    const pinnedList = list.filter(item => item.ghim === true || item.ghim == 1);
    if (pinnedList.length > 0) {
      news.value = pinnedList.slice(0, 3).map(function (item) {
        let formattedDate = "";
        if (item.ngayTao) {
          const d = new Date(item.ngayTao);
          const day = String(d.getDate()).padStart(2, "0");
          const month = String(d.getMonth() + 1).padStart(2, "0");
          const year = d.getFullYear();
          formattedDate = day + "/" + month + "/" + year;
        }

        const plainText = item.noiDung ? item.noiDung.replace(/<[^>]*>/g, "") : "";
        const summary = plainText.length > 150 ? plainText.substring(0, 150) + "..." : plainText;

        return {
          id: item.id,
          image: item.anhDaiDien || "https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?w=500&auto=format&fit=crop&q=60&ixlib=rb-4.0.3",
          title: item.tieuDe,
          summary: summary,
          date: formattedDate,
          category: item.danhMuc ? item.danhMuc.tenDanhMuc : "Tin tức",
        };
      });
    } else {
      news.value = [];
    }
  } catch (error) {
    console.error("Lỗi tải tin tức:", error);
    news.value = [];
  }
}

function getDefaultNews() {
  return [
    {
      id: 1,
      image: "https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?w=500&auto=format&fit=crop&q=60&ixlib=rb-4.0.3",
      title: "Chương Trình Khám Sức Khỏe Miễn Phí Cho Người Cao Tuổi",
      summary: "Nhân ngày Người cao tuổi Việt Nam, bệnh viện tổ chức chương trình khám và tư vấn sức khỏe miễn phí cho người cao tuổi trên địa bàn...",
      date: "01/07/2026",
      category: "Sự kiện"
    },
    {
      id: 2,
      image: "https://images.unsplash.com/photo-1504813184591-01552ff75805?w=500&auto=format&fit=crop&q=60&ixlib=rb-4.0.3",
      title: "Tầm Quan Trọng Của Việc Kiểm Tra Sức Khỏe Định Kỳ",
      summary: "Khám sức khỏe định kỳ giúp phát hiện sớm các nguy cơ bệnh lý tiềm ẩn, từ đó đưa ra phác đồ điều trị kịp thời và bảo vệ sức khỏe tốt nhất...",
      date: "30/06/2026",
      category: "Y khoa"
    },
    {
      id: 3,
      image: "https://images.unsplash.com/photo-1584515979956-d9f6e5d09982?w=500&auto=format&fit=crop&q=60&ixlib=rb-4.0.3",
      title: "Bệnh Viện Đa Khoa Đầu Tư Hệ Thống Chụp Cắt Lớp Vi Tính 128 Dãy Hiện Đại",
      summary: "Hệ thống chụp CT 128 dãy giúp tăng tốc độ chụp, giảm lượng tia xạ và nâng cao độ chính xác trong việc chẩn đoán các tổn thương tinh vi...",
      date: "28/06/2026",
      category: "Tin tức"
    }
  ];
}

// ========== CAROUSEL NAVIGATION FUNCTIONS ==========
function updateDisplayCount() {
  if (window.innerWidth >= 1024) {
    displayCount.value = 4;
  } else if (window.innerWidth >= 640) {
    displayCount.value = 2;
  } else {
    displayCount.value = 1;
  }
}

function nextDoctor() {
  if (doctors.value.length <= displayCount.value) return;
  const maxIndex = doctors.value.length - displayCount.value;
  if (currentDoctorIndex.value >= maxIndex) {
    currentDoctorIndex.value = 0;
  } else {
    currentDoctorIndex.value++;
  }
}

function prevDoctor() {
  if (doctors.value.length <= displayCount.value) return;
  const maxIndex = doctors.value.length - displayCount.value;
  if (currentDoctorIndex.value <= 0) {
    currentDoctorIndex.value = maxIndex;
  } else {
    currentDoctorIndex.value--;
  }
}

// ========== LIFECYCLE HOOKS ==========
onMounted(() => {
  loadBanner();
  loadWhyChooseUs();
  loadDoctors();
  loadDepartments();
  loadNews();
  updateDisplayCount();
  window.addEventListener("resize", updateDisplayCount);
  doctorInterval = setInterval(nextDoctor, 4000);

  // Scroll animation
  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          visibleSections.value.add(entry.target.id);
        }
      });
    },
    { threshold: 0.1 }
  );
  document.querySelectorAll("[data-animate]").forEach((el) => observer.observe(el));
});

onUnmounted(() => {
  if (slideInterval) {
    clearInterval(slideInterval);
  }
  if (doctorInterval) {
    clearInterval(doctorInterval);
  }
  window.removeEventListener("resize", updateDisplayCount);
});
</script>

<template>
  <div>
    <!-- Banner -->
<section id="hero-banner" class="relative overflow-hidden">
  <div class="carousel-container">

    <!-- SLIDES -->
    <div
      class="carousel-track"
      :style="{ transform: `translateX(-${currentSlide * 100}%)` }"
    >
      <div
        v-for="(slide, index) in slides"
        :key="index"
        class="carousel-slide relative"
      >
        <!-- IMAGE -->
        <img
          :src="slide.image"
          class="w-full h-[500px] md:h-[560px] object-cover"
          alt="banner"
        />



      </div>
    </div>

    <!-- PREV -->
    <button
      @click="prevSlide"
      class="absolute left-4 top-1/2 -translate-y-1/2 w-12 h-12 rounded-full bg-white/20 text-white hover:bg-white/40 flex items-center justify-center"
    >
      <i class="bi bi-chevron-left text-xl"></i>
    </button>

    <!-- NEXT -->
    <button
      @click="nextSlide"
      class="absolute right-4 top-1/2 -translate-y-1/2 w-12 h-12 rounded-full bg-white/20 text-white hover:bg-white/40 flex items-center justify-center"
    >
      <i class="bi bi-chevron-right text-xl"></i>
    </button>

    <!-- DOTS -->
    <div class="absolute bottom-6 left-1/2 -translate-x-1/2 flex gap-2">
      <button
        v-for="(_, index) in slides"
        :key="index"
        @click="goToSlide(index)"
        class="h-2.5 rounded-full transition-all duration-300"
        :class="currentSlide === index
          ? 'w-8 bg-white'
          : 'w-2.5 bg-white/50'"
      ></button>
    </div>

  </div>
</section>

    <!-- mục vì sao chọn bệnh viện -->
    <section
      id="why-choose-us"
      data-animate
      class="pt-16 pb-8 md:pt-20 md:pb-10 bg-white"
    >
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="text-center mb-14">
          <span class="inline-block px-4 py-1.5 bg-primary-50 text-primary-700 text-sm font-semibold rounded-full mb-4">
            <i class="bi bi-star-fill mr-1"></i> Vì sao chọn chúng tôi
          </span>
          <h2 class="section-title">{{ whyChooseUsTitle }}</h2>
          <p class="section-subtitle">
            {{ whyChooseUsSubtitle }}
          </p>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 lg:gap-8">
          <div
            v-for="(reason, index) in reasons"
            :key="index"
            class="card-hover group bg-white rounded-2xl border border-gray-100 p-7 text-center"
            :class="visibleSections.has('why-choose-us') ? 'animate-fade-in-up' : 'opacity-0'"
            :style="{ animationDelay: `${index * 0.15}s` }"
          >
            <div
              class="w-16 h-16 mx-auto mb-5 rounded-2xl bg-gradient-to-br flex items-center justify-center shadow-lg group-hover:scale-110 transition-transform duration-300"
              :class="reason.color"
            >
              <i :class="'bi ' + reason.icon" class="text-2xl text-white"></i>
            </div>
            <h3 class="text-lg font-bold text-gray-800 mb-3">{{ reason.title }}</h3>
            <p class="text-sm text-gray-500 leading-relaxed">{{ reason.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- danh sách bác sĩ được ghim -->
    <section
      id="doctors-section"
      data-animate
      class="pt-8 pb-8 md:pt-10 md:pb-10 bg-gradient-to-b from-primary-50/50 to-white"
    >
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="text-center mb-14">
          <span class="inline-block px-4 py-1.5 bg-primary-100 text-primary-700 text-sm font-semibold rounded-full mb-4">
            <i class="bi bi-person-badge mr-1"></i> Đội ngũ bác sĩ
          </span>
          <h2 class="section-title">Bác Sĩ Đầu Ngành</h2>
          <p class="section-subtitle">
            Đội ngũ bác sĩ giỏi, giàu kinh nghiệm, luôn sẵn sàng đồng hành cùng bạn trong hành trình bảo vệ sức khỏe
          </p>
        </div>

        <div class="relative px-4 md:px-12" :class="visibleSections.has('doctors-section') ? 'animate-fade-in-up' : 'opacity-0'">
          <!-- Navigation buttons -->
          <button
            @click="prevDoctor"
            class="absolute left-0 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-full bg-white shadow-lg border border-gray-100 text-primary-700 hover:bg-primary-50 transition-all duration-300 flex items-center justify-center disabled:opacity-30 disabled:pointer-events-none"
            :disabled="doctors.length <= displayCount"
            aria-label="Bác sĩ trước"
          >
            <i class="bi bi-chevron-left text-lg"></i>
          </button>
          <button
            @click="nextDoctor"
            class="absolute right-0 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-full bg-white shadow-lg border border-gray-100 text-primary-700 hover:bg-primary-50 transition-all duration-300 flex items-center justify-center disabled:opacity-30 disabled:pointer-events-none"
            :disabled="doctors.length <= displayCount"
            aria-label="Bác sĩ tiếp"
          >
            <i class="bi bi-chevron-right text-lg"></i>
          </button>

          <!-- Carousel Window -->
          <div class="overflow-hidden">
            <div
              class="flex transition-transform duration-500 ease-in-out"
              :style="{ transform: `translateX(-${currentDoctorIndex * (100 / displayCount)}%)` }"
            >
              <div
                v-for="(doctor, index) in doctors"
                :key="index"
                class="w-full sm:w-1/2 lg:w-1/4 p-3 flex-shrink-0 animate-fade-in"
              >
                <div class="card-hover group bg-white rounded-2xl overflow-hidden border border-gray-100 h-full flex flex-col justify-between shadow-sm hover:shadow-md transition-all duration-300">
                  <!-- Doctor Image -->
                  <div class="relative overflow-hidden h-64 flex-shrink-0 bg-gray-50 flex items-center justify-center border-b">
                    <img
                      v-if="doctor.image"
                      :src="doctor.image"
                      :alt="doctor.name"
                      class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                    />
                    <div v-else class="text-gray-300 flex flex-col items-center justify-center">
                      <i class="bi bi-person text-7xl"></i>
                    </div>
                    <div class="absolute inset-0 bg-gradient-to-t from-primary-900/60 to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-300 flex items-end p-4">
                      <p class="text-white text-sm leading-relaxed line-clamp-4">{{ doctor.desc }}</p>
                    </div>
                  </div>
                  <!-- Doctor Info -->
                  <div class="p-5 flex-grow flex flex-col justify-between">
                    <div>
                      <h3 class="text-base font-bold text-gray-800 mb-1 line-clamp-1">{{ doctor.name }}</h3>
                      <p v-if="doctor.specialty" class="text-sm text-primary-600 font-medium mb-1 line-clamp-1">
                        <i class="bi bi-briefcase mr-1"></i>{{ doctor.specialty }}
                      </p>
                    </div>
                    <p class="text-xs text-gray-400 mt-2 border-t pt-2 border-gray-50 flex items-center gap-1">
                      <i class="bi bi-clock text-primary-500"></i>{{ doctor.experience }}
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="text-center mt-10">
          <RouterLink to="/bac-si" class="btn-outline">
            <i class="bi bi-arrow-right"></i>
            Xem tất cả bác sĩ
          </RouterLink>
        </div>
      </div>
    </section>

   <!-- danh sách các khoa đc ghim -->
    <section
      id="departments-section"
      data-animate
      class="pt-8 pb-8 md:pt-10 md:pb-10 bg-white"
    >
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="text-center mb-14">
          <span class="inline-block px-4 py-1.5 bg-primary-50 text-primary-700 text-sm font-semibold rounded-full mb-4">
            <i class="bi bi-building mr-1"></i> Chuyên khoa
          </span>
          <h2 class="section-title">Các Khoa Tiêu Biểu</h2>
          <p class="section-subtitle">
            Đa dạng chuyên khoa, đáp ứng mọi nhu cầu chăm sóc sức khỏe của bạn và gia đình
          </p>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          <div
            v-for="(dept, index) in departments"
            :key="index"
            class="card-hover group flex items-start gap-5 bg-white rounded-2xl border border-gray-100 p-6"
            :class="visibleSections.has('departments-section') ? 'animate-fade-in-up' : 'opacity-0'"
            :style="{ animationDelay: `${index * 0.1}s` }"
          >
            <div
              class="w-14 h-14 rounded-xl flex items-center justify-center flex-shrink-0 group-hover:scale-110 transition-transform duration-300 bg-primary-50 text-primary-600"
            >
              <i class="bi bi-building text-2xl"></i>
            </div>
            <div>
              <h3 class="text-lg font-bold text-gray-800 mb-2">{{ dept.tenKhoa }}</h3>
              <p class="text-sm text-gray-500 leading-relaxed">{{ dept.moTaNgan }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

     <!-- danh sách bài viết được ghim -->
    <section
      v-if="news.length > 0"
      id="news-section"
      data-animate
      class="pt-8 pb-8 md:pt-10 md:pb-10 bg-gradient-to-b from-gray-50 to-white"
    >
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="text-center mb-14">
          <span class="inline-block px-4 py-1.5 bg-primary-50 text-primary-700 text-sm font-semibold rounded-full mb-4">
            <i class="bi bi-newspaper mr-1"></i> Tin tức
          </span>
          <h2 class="section-title">Tin Tức & Sự Kiện</h2>
          <p class="section-subtitle">
            Cập nhật những tin tức y khoa mới nhất, sự kiện và hoạt động của bệnh viện
          </p>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6 lg:gap-8">
          <div
            v-for="(item, index) in news"
            :key="item.id"
            class="card-hover group bg-white rounded-2xl overflow-hidden border border-gray-100 animate-fade-in-up"
            :style="{ animationDelay: `${index * 0.15}s` }"
          >
            <div class="relative overflow-hidden h-48">
              <img
                :src="item.image"
                :alt="item.title"
                class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div class="absolute top-3 left-3 px-3 py-1 bg-primary-700 text-white text-xs font-semibold rounded-full">
                {{ item.category }}
              </div>
            </div>
            <div class="p-5">
              <p class="text-xs text-gray-400 mb-2 flex items-center gap-1">
                <i class="bi bi-calendar3"></i> {{ item.date }}
              </p>
              <h3 class="text-base font-bold text-gray-800 mb-2 line-clamp-2 group-hover:text-primary-700 transition-colors">
                {{ item.title }}
              </h3>
              <p class="text-sm text-gray-500 leading-relaxed line-clamp-3 mb-4">{{ item.summary }}</p>
              <RouterLink
                :to="`/tin-tuc/${item.id}`"
                class="inline-flex items-center gap-1.5 text-primary-700 text-sm font-semibold hover:gap-3 transition-all duration-300"
              >
                Đọc thêm <i class="bi bi-arrow-right"></i>
              </RouterLink>
            </div>
          </div>
        </div>

        <div class="text-center mt-10">
          <RouterLink to="/tin-tuc" class="btn-outline">
            <i class="bi bi-arrow-right"></i>
            Xem tất cả tin tức
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- liên hệ -->
    <section class="bg-gradient-to-r from-primary-700 via-primary-600 to-primary-800 py-10">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="flex flex-col md:flex-row items-center justify-between gap-6">
          <div class="text-center md:text-left">
            <h3 class="text-2xl md:text-3xl font-bold text-white mb-2">Cần tư vấn? Liên hệ ngay!</h3>
            <p class="text-blue-100 text-base">Đội ngũ hỗ trợ sẵn sàng giải đáp mọi thắc mắc của bạn 24/7</p>
          </div>
          <div class="flex flex-wrap gap-4">
            <a
              href="tel:19001234"
              class="inline-flex items-center gap-2 bg-white text-primary-700 font-bold px-7 py-3.5 rounded-xl hover:bg-blue-50 transition-all duration-300 shadow-lg hover:shadow-xl text-base"
            >
              <i class="bi bi-telephone-fill"></i>
              0123456789
            </a>
            <RouterLink
              to="/dat-lich"
              class="inline-flex items-center gap-2 border-2 border-white text-white font-semibold px-7 py-3.5 rounded-xl hover:bg-white/15 transition-all duration-300 text-base"
            >
              <i class="bi bi-calendar-check"></i>
              Đặt lịch khám
            </RouterLink>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>
