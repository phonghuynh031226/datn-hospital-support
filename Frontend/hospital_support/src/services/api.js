import axios from 'axios';

// Cấu hình instance Axios
// const apiClient = axios.create({
//   // Địa chỉ Backend Spring Boot
//   baseURL: 'https://datn-hospital-support-production.up.railway.app/api', 
//   headers: {
//     'Content-Type': 'application/json',
//     'Accept': 'application/json'
//   },
//   timeout: 10000 // Timeout sau 10 giây nếu không phản hồi
// });


const apiClient = axios.create({
  baseURL: 'https://datn-hospital-support-production.up.railway.app/api', // Đảm bảo trùng cổng
  headers: {
    'Content-Type': 'application/json',
  },
});





// Interceptor cho Request (nếu sau này bạn cần thêm Token xác thực)
apiClient.interceptors.request.use(
  (config) => {
    // Nếu có token lưu trong localStorage, bạn có thể thêm vào đây
    // const token = localStorage.getItem('token');
    // if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
  },
  (error) => Promise.reject(error)
);

// Interceptor cho Response (xử lý lỗi tập trung)
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      // Backend phản hồi lỗi (401, 403, 404, 500...)
      console.error('API Error:', error.response.status, error.response.data);
    } else if (error.request) {
      // Không nhận được phản hồi từ Backend
      console.error('Network Error: Không thể kết nối tới Server');
    }
    return Promise.reject(error);
  }
);

export default apiClient;