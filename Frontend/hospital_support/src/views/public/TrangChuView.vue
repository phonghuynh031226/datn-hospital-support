<script setup>
import { ref, onMounted, onUnmounted } from "vue";
import axios from "axios";


// ========== STATE VARIABLES ==========
const currentSlide = ref(0);
const slides = ref([]);
let slideInterval = null;
let doctorInterval = null;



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
    const response = await axios.get("https://datn-hospital-support-production.up.railway.app/api/cai-dat");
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



// Load Doctors
async function loadDoctors() {
  try {
    const response = await axios.get("https://datn-hospital-support-production.up.railway.app/api/bac-si");
    const list = response.data || [];
    doctors.value = list.map(function (item, index) {
      return {
        name: item.hoTen,
        specialty: item.chuyenKhoa || "",
        experience: item.chucVu || "Bác sĩ điều trị",
        image: item.anhNhanVien || "",
        desc: item.bio || "Bác sĩ chuyên khoa giỏi, giàu kinh nghiệm, tận tâm phục vụ bệnh nhân.",
      };
    });
  } catch (error) {
    console.error("Lỗi tải bác sĩ:", error);
    doctors.value = [];
  }
}

// Load Departments
async function loadDepartments() {
  try {
    const response = await axios.get("https://datn-hospital-support-production.up.railway.app/api/khoa");
    departments.value = response.data || [];
  } catch (error) {
    console.error("Lỗi tải khoa:", error);
    departments.value = [];
  }
}

// Load News
async function loadNews() {
  try {
    const response = await axios.get("https://datn-hospital-support-production.up.railway.app/api/tin-tuc?size=100");
    const list = (response.data && response.data.content) || [];
    const pinnedList = list.filter(item => item.ghim === true || item.ghim == 1);
    if (pinnedList.length > 0) {
      news.value = pinnedList.slice(0, 6).map(function (item) {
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
