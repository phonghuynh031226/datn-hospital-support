package com.poly.hospital_support.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class NotificationPayload {
        private String type;
        private Object data;
        private long timestamp;
    }

    /**
     * Bắn event khi có lịch hẹn mới, cập nhật lịch, hoặc hủy lịch (dành cho Điều dưỡng)
     */
    public void notifyAppointmentChange(String eventType, Object data) {
        try {
            NotificationPayload payload = new NotificationPayload(eventType, data, System.currentTimeMillis());
            messagingTemplate.convertAndSend("/topic/dieu-duong", (Object) payload);
            log.info("WebSocket: Đã gửi event {} tới /topic/dieu-duong", eventType);
        } catch (Exception e) {
            log.error("WebSocket Error: Không thể gửi event tới /topic/dieu-duong: {}", e.getMessage());
        }
    }

    /**
     * Bắn event khi hàng đợi khám bệnh của Bác sĩ thay đổi (Làn 1 hoặc Làn 2)
     */
    public void notifyDoctorQueueChange(String eventType, Object data) {
        try {
            NotificationPayload payload = new NotificationPayload(eventType, data, System.currentTimeMillis());
            messagingTemplate.convertAndSend("/topic/bac-si", (Object) payload);
            log.info("WebSocket: Đã gửi event {} tới /topic/bac-si", eventType);
        } catch (Exception e) {
            log.error("WebSocket Error: Không thể gửi event tới /topic/bac-si: {}", e.getMessage());
        }
    }

    /**
     * Bắn event khi có chỉ định xét nghiệm hoặc có kết quả xét nghiệm (dành cho Điều dưỡng & Bác sĩ)
     */
    public void notifyLabRequestChange(String eventType, Object data) {
        try {
            NotificationPayload payload = new NotificationPayload(eventType, data, System.currentTimeMillis());
            messagingTemplate.convertAndSend("/topic/xet-nghiem", (Object) payload);
            messagingTemplate.convertAndSend("/topic/dieu-duong", (Object) payload);
            messagingTemplate.convertAndSend("/topic/bac-si", (Object) payload);
            log.info("WebSocket: Đã gửi event {} tới /topic/xet-nghiem", eventType);
        } catch (Exception e) {
            log.error("WebSocket Error: Không thể gửi event tới /topic/xet-nghiem: {}", e.getMessage());
        }
    }

    /**
     * Bắn event khi có đơn thuốc mới được kê hoặc hoàn tất cấp phát (dành cho Dược sĩ)
     */
    public void notifyPrescriptionChange(String eventType, Object data) {
        try {
            NotificationPayload payload = new NotificationPayload(eventType, data, System.currentTimeMillis());
            messagingTemplate.convertAndSend("/topic/duoc-si", (Object) payload);
            log.info("WebSocket: Đã gửi event {} tới /topic/duoc-si", eventType);
        } catch (Exception e) {
            log.error("WebSocket Error: Không thể gửi event tới /topic/duoc-si: {}", e.getMessage());
        }
    }
}
