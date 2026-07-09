package com.poly.hospital_support.impl;

import com.poly.hospital_support.entity.QueueSync;
import com.poly.hospital_support.repository.QueueSyncRepository;
import com.poly.hospital_support.service.QueueSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class QueueSyncServiceImpl implements QueueSyncService {

    private final QueueSyncRepository queueSyncRepository;

    @Override
    public String getQueueData(String queueKey) {
        return queueSyncRepository.findByQueueKey(queueKey)
                .map(QueueSync::getQueueData)
                .orElse(null);
    }

    @Override
    @Transactional
    public void saveQueueData(String queueKey, String queueData) {
        QueueSync sync = queueSyncRepository.findByQueueKey(queueKey)
                .orElse(QueueSync.builder().queueKey(queueKey).build());
        sync.setQueueData(queueData);
        sync.setUpdatedAt(LocalDateTime.now());
        queueSyncRepository.save(sync);
    }
}
