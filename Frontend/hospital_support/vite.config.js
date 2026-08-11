import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      '/images': {
        target: 'https://datn-hospital-support-production.up.railway.app',
        changeOrigin: true
      }
    }
  }
})
