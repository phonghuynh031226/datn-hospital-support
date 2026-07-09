package com.poly.hospital_support.service;

public interface QueueSyncService {
    String getQueueData(String queueKey);
    void saveQueueData(String queueKey, String queueData);
}
