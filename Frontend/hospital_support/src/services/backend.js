// Production API requests use the same-origin proxy configured in vercel.json.
export const BACKEND_URL = (import.meta.env.DEV
  ? (import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080')
  : '').replace(/\/+$/, '')

// WebSocket connects directly to Railway, independently of the HTTP proxy.
export const WEBSOCKET_URL = import.meta.env.VITE_WS_URL ||
  (import.meta.env.DEV
    ? 'ws://localhost:8080/ws/websocket'
    : 'wss://datn-hospital-support-production-5df3.up.railway.app/ws/websocket')
