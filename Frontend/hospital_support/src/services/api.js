import axios from 'axios';

const BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080'

const apiClient = axios.create({
  baseURL: `${BACKEND_URL}/api`,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

function resolveBackendImages(value) {
  if (typeof value === 'string' && value.startsWith('/images/')) {
    return `${BACKEND_URL}${value}`;
  }
  if (Array.isArray(value)) {
    return value.map(resolveBackendImages);
  }
  if (value && typeof value === 'object') {
    for (const key of Object.keys(value)) {
      value[key] = resolveBackendImages(value[key]);
    }
  }
  return value;
}





// Interceptor cho Request (nếu sau này bạn cần thêm Token xác thực)
// Interceptor cho Response (xử lý lỗi tập trung)
apiClient.interceptors.response.use(
  (response) => {
    response.data = resolveBackendImages(response.data);
    return response;
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('currentUser');
    }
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
