/**
 * Lightweight WebSocket STOMP Client for Hospital Support Realtime Notifications
 */
class RealtimeWebSocketService {
  constructor() {
    this.socket = null;
    this.connected = false;
    this.subscriptions = new Map(); // topic -> Set of callbacks
    this.reconnectInterval = 4000;
    this.reconnectTimer = null;
  }

  connect() {
    if (this.socket && (this.socket.readyState === WebSocket.OPEN || this.socket.readyState === WebSocket.CONNECTING)) {
      return;
    }

    const host = window.location.hostname || 'localhost';
    const wsUrl = `ws://${host}:8080/ws/websocket`;

    try {
      this.socket = new WebSocket(wsUrl);

      this.socket.onopen = () => {
        // Send STOMP CONNECT frame
        const connectFrame = "CONNECT\naccept-version:1.1,1.0\nheart-beat:10000,10000\n\n\0";
        this.socket.send(connectFrame);
      };

      this.socket.onmessage = (event) => {
        const data = event.data;
        if (data.startsWith("CONNECTED")) {
          this.connected = true;
          // Re-subscribe all existing topics
          for (const [topic, callbacks] of this.subscriptions.entries()) {
            this._sendSubscribeFrame(topic);
          }
        } else if (data.startsWith("MESSAGE")) {
          // Parse STOMP MESSAGE frame
          this._handleStompMessage(data);
        }
      };

      this.socket.onclose = () => {
        this.connected = false;
        this._scheduleReconnect();
      };

      this.socket.onerror = () => {
        this.socket?.close();
      };
    } catch (e) {
      this._scheduleReconnect();
    }
  }

  _scheduleReconnect() {
    if (this.reconnectTimer) clearTimeout(this.reconnectTimer);
    this.reconnectTimer = setTimeout(() => {
      this.connect();
    }, this.reconnectInterval);
  }

  _sendSubscribeFrame(topic) {
    if (this.connected && this.socket && this.socket.readyState === WebSocket.OPEN) {
      const subFrame = `SUBSCRIBE\nid:sub-${topic.replace(/[^a-zA-Z0-9]/g, '')}\ndestination:${topic}\n\n\0`;
      this.socket.send(subFrame);
    }
  }

  _handleStompMessage(rawMessage) {
    const headerBodySplit = rawMessage.indexOf("\n\n");
    if (headerBodySplit === -1) return;

    const headersPart = rawMessage.substring(0, headerBodySplit);
    const bodyPart = rawMessage.substring(headerBodySplit + 2).replace(/\0$/, '');

    // Extract destination topic
    const match = headersPart.match(/destination:(.+)/);
    const destination = match ? match[1].trim() : '';

    if (destination && this.subscriptions.has(destination)) {
      let parsedPayload = bodyPart;
      try {
        parsedPayload = JSON.parse(bodyPart);
      } catch (e) {
        // Raw text
      }

      const callbacks = this.subscriptions.get(destination);
      if (callbacks) {
        callbacks.forEach(cb => {
          try {
            cb(parsedPayload);
          } catch (err) {
            console.error(`Lỗi thực thi callback topic ${destination}:`, err);
          }
        });
      }
    }
  }

  /**
   * Đăng ký lắng nghe sự kiện từ một topic WebSocket
   * @param {string} topic - Ví dụ: '/topic/dieu-duong', '/topic/bac-si', '/topic/duoc-si', '/topic/xet-nghiem'
   * @param {Function} callback - Hàm xử lý khi nhận tin nhắn
   * @returns {Function} Hàm hủy đăng ký (unsubscribe)
   */
  subscribe(topic, callback) {
    if (!this.subscriptions.has(topic)) {
      this.subscriptions.set(topic, new Set());
    }
    this.subscriptions.get(topic).add(callback);

    if (this.connected) {
      this._sendSubscribeFrame(topic);
    } else {
      this.connect();
    }

    // Trả về hàm cleanup hủy subscription
    return () => {
      const cbs = this.subscriptions.get(topic);
      if (cbs) {
        cbs.delete(callback);
        if (cbs.size === 0) {
          this.subscriptions.delete(topic);
        }
      }
    };
  }
}

export const wsService = new RealtimeWebSocketService();
export default wsService;
