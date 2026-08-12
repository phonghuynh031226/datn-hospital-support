import axios from 'axios';

const apiClient = axios.create({
  baseURL: 'http://localhost:8080/api', // Đảm bảo trùng cổng
  headers: {
    'Content-Type': 'application/json',
  },
});





// Interceptor cho Request (nếu sau này bạn cần thêm Token xác thực)
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken');
    if (token) config.headers.Authorization = `Bearer ${token}`;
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
